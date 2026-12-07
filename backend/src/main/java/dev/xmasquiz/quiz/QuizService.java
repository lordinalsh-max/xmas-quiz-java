package dev.xmasquiz.quiz;

import dev.xmasquiz.common.FieldViolation;
import dev.xmasquiz.common.InputValidator;
import dev.xmasquiz.common.NotFoundError;
import dev.xmasquiz.common.Result;
import dev.xmasquiz.common.ValidationError;
import dev.xmasquiz.quiz.QuizInputs.AddFreeTextQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.AddMultipleChoiceQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.AddRoundInput;
import dev.xmasquiz.quiz.QuizInputs.CreateQuizInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateFreeTextQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateMultipleChoiceQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateQuizInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateRoundInput;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quiz authoring use cases. Commands return {@link Result}: a value, or an expected
 * {@code UserError} (validation failure, not found). Each command runs in one transaction,
 * so a failure halfway through, such as while shifting positions, rolls back everything.
 * <p>
 * Authorisation isn't checked here. It's enforced on the GraphQL controllers, which are the
 * only callers. If another entry point is added (e.g. REST), {@code @PreAuthorize} should move
 * down to this class.
 */
@Service
@Transactional
public class QuizService {

    private static final String CHOICES_FIELD = "choices";

    private final QuizRepository quizzes;
    private final RoundRepository rounds;
    private final QuestionRepository questions;
    private final InputValidator validator;
    private final Clock clock;

    QuizService(QuizRepository quizzes, RoundRepository rounds, QuestionRepository questions,
                InputValidator validator, Clock clock) {
        this.quizzes = quizzes;
        this.rounds = rounds;
        this.questions = questions;
        this.validator = validator;
        this.clock = clock;
    }

    // -------------------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<Quiz> findQuiz(long quizId) {
        return quizzes.findById(quizId);
    }

    @Transactional(readOnly = true)
    public List<Quiz> listQuizzes() {
        return quizzes.findAllByOrderByUpdatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Optional<Round> findRound(long roundId) {
        return rounds.findById(roundId);
    }

    @Transactional(readOnly = true)
    public List<Round> roundsOf(long quizId) {
        return rounds.findByQuizIdOrderByPosition(quizId);
    }

    @Transactional(readOnly = true)
    public List<Question> questionsOf(long roundId) {
        return questions.findByRoundIdOrderByPosition(roundId).stream()
                .map(QuestionRow::toQuestion)
                .toList();
    }

    // Batch versions of the three lookups above, for @BatchMapping (DataLoader): one query for
    // every parent in the response instead of one query per parent. Results are grouped by
    // parent ID; a parent with no children is simply absent from the map.

    @Transactional(readOnly = true)
    public Map<Long, List<Round>> roundsOfQuizzes(Collection<Long> quizIds) {
        return rounds.findByQuizIdInOrderByPosition(quizIds).stream()
                .collect(Collectors.groupingBy(Round::quizId));
    }

    @Transactional(readOnly = true)
    public Map<Long, List<Question>> questionsOfRounds(Collection<Long> roundIds) {
        return questions.findByRoundIdInOrderByPosition(roundIds).stream()
                .map(QuestionRow::toQuestion)
                .collect(Collectors.groupingBy(Question::roundId));
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> questionCounts(Collection<Long> quizIds) {
        return questions.countByQuizIds(quizIds).stream()
                .collect(Collectors.toMap(QuestionRepository.QuestionCount::quizId,
                        QuestionRepository.QuestionCount::questionCount));
    }

    @Transactional(readOnly = true)
    public Optional<Question> findQuestion(long questionId) {
        return questions.findById(questionId).map(QuestionRow::toQuestion);
    }

    /** Used by games to step through a quiz: round 1's questions, then round 2's, and so on. */
    @Transactional(readOnly = true)
    public List<Question> questionsInPlayOrder(long quizId) {
        return questions.findByQuizIdInPlayOrder(quizId).stream()
                .map(QuestionRow::toQuestion)
                .toList();
    }

    @Transactional(readOnly = true)
    public int questionCount(long quizId) {
        return questions.countByQuizId(quizId);
    }

    // -------------------------------------------------------------------------------------
    // Quiz commands
    // -------------------------------------------------------------------------------------

    public Result<Quiz> createQuiz(CreateQuizInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        return Result.success(quizzes.save(Quiz.create(input.title().strip(), stripToNull(input.description()), now())));
    }

    public Result<Quiz> updateQuiz(UpdateQuizInput input) {
        var violations = new ArrayList<>(validator.validate(input));
        // Bean Validation can't see inside ArgumentValue, so check the description here.
        if (input.description() != null && input.description().isPresent()
                && input.description().value().length() > 500) {
            violations.add(new FieldViolation(List.of("description"), "size must be between 0 and 500"));
        }
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var existing = quizzes.findById(input.quizId());
        if (existing.isEmpty()) {
            return Result.failure(NotFoundError.of("Quiz", input.quizId()));
        }
        var quiz = existing.get();

        var title = input.title() != null ? input.title().strip() : quiz.title();
        // The three states of a nullable field in an update:
        //   omitted        -> keep the current value
        //   explicit null  -> clear it
        //   a value        -> set it
        var description = input.description() == null || input.description().isOmitted()
                ? quiz.description()
                : stripToNull(input.description().value());

        return Result.success(quizzes.save(quiz.withDetails(title, description, now())));
    }

    public Result<Long> deleteQuiz(long quizId) {
        if (!quizzes.existsById(quizId)) {
            return Result.failure(NotFoundError.of("Quiz", quizId));
        }
        quizzes.deleteById(quizId);   // rounds and questions go with it (ON DELETE CASCADE)
        return Result.success(quizId);
    }

    // -------------------------------------------------------------------------------------
    // Round commands
    // -------------------------------------------------------------------------------------

    public Result<Round> addRound(AddRoundInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        if (!quizzes.existsById(input.quizId())) {
            return Result.failure(NotFoundError.of("Quiz", input.quizId()));
        }
        int position = rounds.maxPosition(input.quizId()) + 1;
        var round = rounds.save(Round.create(input.quizId(), position, input.title().strip()));
        quizzes.touch(round.quizId(), now());
        return Result.success(round);
    }

    public Result<Round> updateRound(UpdateRoundInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var existing = rounds.findById(input.roundId());
        if (existing.isEmpty()) {
            return Result.failure(NotFoundError.of("Round", input.roundId()));
        }
        var round = existing.get();
        if (input.title() == null) {
            return Result.success(round);   // nothing to change
        }
        var updated = rounds.save(round.withTitle(input.title().strip()));
        quizzes.touch(updated.quizId(), now());
        return Result.success(updated);
    }

    /** @return the quiz the round belonged to, for the payload's {@code quiz} field */
    public Result<Long> deleteRound(long roundId) {
        var existing = rounds.findById(roundId);
        if (existing.isEmpty()) {
            return Result.failure(NotFoundError.of("Round", roundId));
        }
        var round = existing.get();
        rounds.deleteById(roundId);
        rounds.shiftUpAfter(round.quizId(), round.position());
        quizzes.touch(round.quizId(), now());
        return Result.success(round.quizId());
    }

    // -------------------------------------------------------------------------------------
    // Question commands
    // -------------------------------------------------------------------------------------

    public Result<MultipleChoiceQuestion> addMultipleChoiceQuestion(AddMultipleChoiceQuestionInput input) {
        var violations = new ArrayList<>(validator.validate(input));
        violations.addAll(checkChoicesIfWellFormed(violations, input.choices(), input.correctIndex()));
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var round = rounds.findById(input.roundId());
        if (round.isEmpty()) {
            return Result.failure(NotFoundError.of("Round", input.roundId()));
        }
        var row = new QuestionRow(null, input.roundId(), questions.maxPosition(input.roundId()) + 1,
                QuestionRow.QuestionKind.MULTIPLE_CHOICE, input.prompt().strip(), input.points(),
                input.timeLimitSeconds(), strip(input.choices()), input.correctIndex(), null, null);
        var saved = (MultipleChoiceQuestion) questions.save(row).toQuestion();
        quizzes.touch(round.get().quizId(), now());
        return Result.success(saved);
    }

    public Result<FreeTextQuestion> addFreeTextQuestion(AddFreeTextQuestionInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var round = rounds.findById(input.roundId());
        if (round.isEmpty()) {
            return Result.failure(NotFoundError.of("Round", input.roundId()));
        }
        var row = new QuestionRow(null, input.roundId(), questions.maxPosition(input.roundId()) + 1,
                QuestionRow.QuestionKind.FREE_TEXT, input.prompt().strip(), input.points(),
                input.timeLimitSeconds(), null, null, strip(input.acceptedAnswers()), null);
        var saved = (FreeTextQuestion) questions.save(row).toQuestion();
        quizzes.touch(round.get().quizId(), now());
        return Result.success(saved);
    }

    /**
     * Partial update of a free-text question. {@code updateMultipleChoiceQuestion} follows the
     * same shape, plus the cross-field rule for {@code choices}/{@code correctIndex}.
     */
    public Result<FreeTextQuestion> updateFreeTextQuestion(UpdateFreeTextQuestionInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        // Type pattern in an `instanceof`: the check and the cast in one step. An ID that
        // belongs to a multiple-choice question is reported as "no FreeTextQuestion with this ID".
        var existing = questions.findById(input.questionId()).map(QuestionRow::toQuestion);
        if (!(existing.orElse(null) instanceof FreeTextQuestion current)) {
            return Result.failure(NotFoundError.of("FreeTextQuestion", input.questionId()));
        }

        var updated = new FreeTextQuestion(
                current.id(),
                current.roundId(),
                current.position(),
                orElse(input.prompt(), String::strip, current.prompt()),
                input.points() != null ? input.points() : current.points(),
                input.timeLimitSeconds() != null ? input.timeLimitSeconds() : current.timeLimitSeconds(),
                orElse(input.acceptedAnswers(), QuizService::strip, current.acceptedAnswers()),
                current.version());

        var saved = (FreeTextQuestion) questions.save(QuestionRow.from(updated)).toQuestion();
        touchQuizOfRound(saved.roundId());
        return Result.success(saved);
    }

    /**
     * Partial update of a multiple-choice question. Omitted fields keep their stored value, and
     * the cross-field rules are checked against the merged result, not the input alone.
     */
    public Result<MultipleChoiceQuestion> updateMultipleChoiceQuestion(UpdateMultipleChoiceQuestionInput input) {
        // Stage 1: per-field rules from the annotations on the input record (sizes, ranges,
        // non-blank). They're collected, not returned yet, so that the cross-field violations
        // below can be reported in the same response (ADR-006), as addMultipleChoiceQuestion does.
        var violations = new ArrayList<>(validator.validate(input));

        // Load and narrow in one step. A missing ID and an ID belonging to a free-text question
        // are both reported as "no MultipleChoiceQuestion with this ID" (ADR-007). If the input
        // is also invalid, the ValidationError wins, matching updateFreeTextQuestion, which
        // validates before it looks the question up.
        var existing = questions.findById(input.questionId()).map(QuestionRow::toQuestion);
        if (!(existing.orElse(null) instanceof MultipleChoiceQuestion current)) {
            return violations.isEmpty()
                    ? Result.failure(NotFoundError.of("MultipleChoiceQuestion", input.questionId()))
                    : Result.failure(ValidationError.of(violations));
        }

        // Merge input with stored values. Choices are merged as labels (List<String>) because
        // that's the form both the input and checkChoices use. The stored List<Choice> is
        // converted to labels the same way QuestionRow.from does it.
        var currentLabels = current.choices().stream().map(Choice::label).toList();
        var finalChoices = orElse(input.choices(), QuizService::strip, currentLabels);
        int finalCorrectIndex = input.correctIndex() != null ? input.correctIndex() : current.correctIndex();

        // Stage 2: cross-field rules on the *resulting* question. This catches the cases the
        // input alone can't, e.g. choices shrinking from 4 to 2 while the stored correctIndex
        // is 3. The violation is reported on correctIndex even if the client omitted it, which
        // tells the client to send a new index along with the shorter list. Both stages'
        // violations are returned together.
        violations.addAll(checkChoicesIfWellFormed(violations, finalChoices, finalCorrectIndex));
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }

        // id, roundId, position and version are carried over unchanged. Keeping version means
        // the save is an optimistic-locking update of this row, not an insert. The same
        // finalChoices and finalCorrectIndex that were validated are the ones saved.
        var updated = new MultipleChoiceQuestion(
                current.id(),
                current.roundId(),
                current.position(),
                orElse(input.prompt(), String::strip, current.prompt()),
                input.points() != null ? input.points() : current.points(),
                input.timeLimitSeconds() != null ? input.timeLimitSeconds() : current.timeLimitSeconds(),
                Choice.fromLabels(current.id(), finalChoices),
                finalCorrectIndex,
                current.version());

        var saved = (MultipleChoiceQuestion) questions.save(QuestionRow.from(updated)).toQuestion();
        touchQuizOfRound(saved.roundId());
        return Result.success(saved);
    }

    /** @return the round the question belonged to, for the payload's {@code round} field */
    public Result<Long> deleteQuestion(long questionId) {
        var existing = questions.findById(questionId);
        if (existing.isEmpty()) {
            return Result.failure(NotFoundError.of("Question", questionId));
        }
        var question = existing.get();
        questions.deleteById(questionId);
        questions.shiftUpAfter(question.roundId(), question.position());
        touchQuizOfRound(question.roundId());
        return Result.success(question.roundId());
    }

    // -------------------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------------------

    /**
     * Cross-field rules for multiple-choice options, which per-field annotations can't express.
     * Package-private so {@code updateMultipleChoiceQuestion} can reuse it.
     */
    static List<FieldViolation> checkChoices(List<String> choices, int correctIndex) {
        var violations = new ArrayList<FieldViolation>();
        if (correctIndex < 0 || correctIndex >= choices.size()) {
            violations.add(new FieldViolation(List.of("correctIndex"),
                    "must be between 0 and " + (choices.size() - 1)));
        }
        var seen = new HashSet<String>();
        for (var choice : choices) {
            if (choice != null && !seen.add(choice.strip().toLowerCase(Locale.ROOT))) {
                violations.add(new FieldViolation(List.of("choices"), "options must be distinct"));
                break;
            }
        }
        return violations;
    }

    /**
     * Runs {@link #checkChoices} unless the choices list itself already failed per-field
     * validation (or is absent). Checking an index against a list that is too short, or has a
     * blank entry, only adds a confusing second error such as "must be between 0 and 0".
     */
    private static List<FieldViolation> checkChoicesIfWellFormed(
            List<FieldViolation> fieldViolations, List<String> choices, int correctIndex) {
        // Element violations have paths like ["choices", "1"], so match on the first segment.
        boolean choicesAlreadyInvalid = fieldViolations.stream()
                .anyMatch(v -> !v.field().isEmpty() && CHOICES_FIELD.equals(v.field().getFirst()));
        if (choices == null || choicesAlreadyInvalid) {
            return List.of();
        }
        return checkChoices(choices, correctIndex);
    }

    private void touchQuizOfRound(long roundId) {
        rounds.findById(roundId).ifPresent(round -> quizzes.touch(round.quizId(), now()));
    }

    /** Postgres stores microseconds. Truncating means the value we return equals the value stored. */
    private OffsetDateTime now() {
        return OffsetDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private static <T> T orElse(T value, Function<T, T> normalise, T fallback) {
        return value != null ? normalise.apply(value) : fallback;
    }

    private static List<String> strip(List<String> values) {
        return values.stream().map(String::strip).toList();
    }

    private static String stripToNull(String value) {
        if (value == null) {
            return null;
        }
        var stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
