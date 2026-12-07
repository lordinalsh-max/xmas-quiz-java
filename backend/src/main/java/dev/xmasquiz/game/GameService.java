package dev.xmasquiz.game;

import dev.xmasquiz.common.AlreadyAnsweredError;
import dev.xmasquiz.common.Connection;
import dev.xmasquiz.common.Cursors;
import dev.xmasquiz.common.InvalidArgumentException;
import dev.xmasquiz.common.DisplayNameTakenError;
import dev.xmasquiz.common.InputValidator;
import dev.xmasquiz.common.InvalidStateError;
import dev.xmasquiz.common.NotFoundError;
import dev.xmasquiz.common.Result;
import dev.xmasquiz.common.ValidationError;
import dev.xmasquiz.game.GameInputs.CreateGameInput;
import dev.xmasquiz.game.GameInputs.JoinGameInput;
import dev.xmasquiz.game.GameInputs.OverrideMarkInput;
import dev.xmasquiz.game.GameInputs.SubmitAnswerInput;
import dev.xmasquiz.game.GameStatus.Command;
import dev.xmasquiz.quiz.FreeTextQuestion;
import dev.xmasquiz.quiz.MultipleChoiceQuestion;
import dev.xmasquiz.quiz.Question;
import dev.xmasquiz.quiz.QuizService;
import dev.xmasquiz.security.GamePrincipal;
import dev.xmasquiz.security.Tokens;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Running games: creating and joining, the host's controls, answering and marking.
 * <p>
 * Like {@code QuizService}, expected failures come back as {@link Result} failures. Every
 * state change also publishes a {@link GameEvent}; subscribers only hear about it after the
 * transaction commits (see {@code GameEventBus}).
 * <p>
 * The server owns time: opening a question sets its deadline, and answers after the deadline
 * (plus a short grace period for network lag) are rejected, whatever the client's clock says.
 */
@Service
@Transactional
public class GameService {

    static final Duration ANSWER_GRACE = Duration.ofSeconds(1);
    private static final int JOIN_CODE_ATTEMPTS = 5;
    static final int MAX_PAGE_SIZE = 50;

    record CreatedGame(Game game, String hostToken) {
    }

    record JoinedGame(Game game, Player player, String playerToken) {
    }

    private final GameRepository games;
    private final PlayerRepository players;
    private final AnswerRepository answers;
    private final Leaderboards leaderboards;
    private final QuizService quizzes;
    private final InputValidator validator;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    GameService(GameRepository games, PlayerRepository players, AnswerRepository answers, Leaderboards leaderboards,
                QuizService quizzes, InputValidator validator, ApplicationEventPublisher events, Clock clock) {
        this.games = games;
        this.players = players;
        this.answers = answers;
        this.leaderboards = leaderboards;
        this.quizzes = quizzes;
        this.validator = validator;
        this.events = events;
        this.clock = clock;
    }

    // -------------------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<Game> findGame(long gameId) {
        return games.findById(gameId);
    }

    @Transactional(readOnly = true)
    public Optional<Game> findGameByJoinCode(String joinCode) {
        return games.findByJoinCode(normaliseJoinCode(joinCode));
    }

    /**
     * Finished games, newest first, one page at a time. Fetches one extra row to learn whether
     * there's a next page without a separate COUNT query.
     */
    @Transactional(readOnly = true)
    public Connection<Game> pastGames(int first, String after) {
        if (first < 1 || first > MAX_PAGE_SIZE) {
            throw new InvalidArgumentException("first must be between 1 and " + MAX_PAGE_SIZE);
        }
        var rows = after == null
                ? games.findFinishedFirstPage(first + 1)
                : findFinishedAfter(Cursors.decode(after), first + 1);
        var page = rows.subList(0, Math.min(first, rows.size()));
        var edges = page.stream()
                .map(game -> new Connection.Edge<>(Cursors.encode(game.finishedAt(), game.id()), game))
                .toList();
        var endCursor = edges.isEmpty() ? null : edges.getLast().cursor();
        return new Connection<>(edges, new Connection.PageInfo(rows.size() > first, endCursor));
    }

    private List<Game> findFinishedAfter(Cursors.Position position, int limit) {
        return games.findFinishedAfter(position.timestamp(), position.id(), limit);
    }

    @Transactional(readOnly = true)
    public Optional<Player> findPlayer(long playerId) {
        return players.findById(playerId);
    }

    @Transactional(readOnly = true)
    public List<Player> playersOf(long gameId) {
        return players.findByGameIdOrderByJoinedAt(gameId);
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> leaderboard(long gameId) {
        return leaderboards.forGame(gameId);
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> scoresOf(Collection<Long> playerIds) {
        return leaderboards.scoresOf(playerIds);
    }

    @Transactional(readOnly = true)
    public Optional<Question> currentQuestion(Game game) {
        return Optional.ofNullable(game.currentQuestionId()).flatMap(quizzes::findQuestion);
    }

    @Transactional(readOnly = true)
    public Optional<Answer> answerOf(long playerId, long questionId) {
        return answers.findByPlayerIdAndQuestionId(playerId, questionId);
    }

    @Transactional(readOnly = true)
    public List<Answer> answersTo(long gameId, long questionId) {
        return answers.findByGameIdAndQuestionIdOrderBySubmittedAt(gameId, questionId);
    }

    @Transactional(readOnly = true)
    public List<Answer> allAnswers(long gameId) {
        return answers.findByGameIdOrderBySubmittedAt(gameId);
    }

    @Transactional(readOnly = true)
    public int answerCount(Game game) {
        return game.currentQuestionId() == null ? 0 : answers.countByGameIdAndQuestionId(game.id(), game.currentQuestionId());
    }

    /**
     * The correct answer to the current question, but only once it's closed, so every player
     * can be shown it on their phone. While the question is open this is {@code null}.
     */
    @Transactional(readOnly = true)
    public Optional<String> revealedAnswer(Game game) {
        if (game.status() != GameStatus.QUESTION_CLOSED && game.status() != GameStatus.FINISHED) {
            return Optional.empty();
        }
        return currentQuestion(game).map(question -> switch (question) {
            case MultipleChoiceQuestion mc -> mc.choices().get(mc.correctIndex()).label();
            case FreeTextQuestion ft -> String.join(" / ", ft.acceptedAnswers());
        });
    }

    // -------------------------------------------------------------------------------------
    // Commands
    // -------------------------------------------------------------------------------------

    public Result<CreatedGame> createGame(CreateGameInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        if (quizzes.findQuiz(input.quizId()).isEmpty()) {
            return Result.failure(NotFoundError.of("Quiz", input.quizId()));
        }
        if (quizzes.questionCount(input.quizId()) == 0) {
            return Result.failure(ValidationError.of("quizId", "the quiz has no questions yet"));
        }
        var hostToken = Tokens.newToken();
        var game = games.save(Game.create(input.quizId(), uniqueJoinCode(), Tokens.hash(hostToken), now()));
        return Result.success(new CreatedGame(game, hostToken));
    }

    public Result<JoinedGame> joinGame(JoinGameInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var code = normaliseJoinCode(input.joinCode());
        var found = games.findByJoinCode(code);
        if (found.isEmpty()) {
            return Result.failure(NotFoundError.of("Game", code));
        }
        var game = found.get();
        if (game.status() == GameStatus.FINISHED) {
            return Result.failure(new InvalidStateError("This game has already finished", game.status().name()));
        }
        // Late joiners are welcome: they just start on zero points.
        var name = input.displayName().strip();
        if (players.isNameTaken(game.id(), name)) {
            return Result.failure(DisplayNameTakenError.of(name));
        }
        var token = Tokens.newToken();
        var player = players.save(Player.create(game.id(), name, Tokens.hash(token), now()));
        events.publishEvent(new GameEvent.PlayerJoined(game.id(), player.id()));
        return Result.success(new JoinedGame(game, player, token));
    }

    public Result<Game> openNextQuestion(long gameId) {
        var found = games.findById(gameId);
        if (found.isEmpty()) {
            return Result.failure(NotFoundError.of("Game", gameId));
        }
        var game = found.get();
        if (game.status().after(Command.OPEN_NEXT_QUESTION).isEmpty()) {
            return Result.failure(invalidTransition(game, "open the next question"));
        }
        var questions = quizzes.questionsInPlayOrder(game.quizId());
        if (game.questionNumber() >= questions.size()) {
            return Result.failure(new InvalidStateError(
                    "There are no more questions: finish the game instead", game.status().name()));
        }
        var question = questions.get(game.questionNumber());
        var deadline = now().plusSeconds(question.timeLimitSeconds());
        var saved = games.save(game.withQuestionOpen(question.id(), game.questionNumber() + 1, deadline));
        events.publishEvent(new GameEvent.QuestionOpened(gameId));
        return Result.success(saved);
    }

    public Result<Game> closeQuestion(long gameId) {
        return transition(gameId, Command.CLOSE_QUESTION, "close the question", new GameEvent.QuestionClosed(gameId));
    }

    public Result<Game> finishGame(long gameId) {
        return transition(gameId, Command.FINISH, "finish the game", new GameEvent.GameFinished(gameId));
    }

    public Result<Answer> submitAnswer(SubmitAnswerInput input, GamePrincipal player) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var game = games.findById(player.gameId()).orElseThrow();
        if (!Objects.equals(game.currentQuestionId(), input.questionId()) || !game.acceptsAnswersAt(now(), ANSWER_GRACE)) {
            return Result.failure(new InvalidStateError("This question is closed", game.status().name()));
        }
        if (answers.existsByPlayerIdAndQuestionId(player.playerId(), input.questionId())) {
            return Result.failure(AlreadyAnsweredError.create());
        }
        var question = quizzes.findQuestion(input.questionId()).orElseThrow();
        // Record patterns on the sealed Result: no casts, and both outcomes must be handled.
        return switch (toAnswerValue(question, input)) {
            case Result.Failure<AnswerValue>(var error) -> Result.failure(error);
            case Result.Success<AnswerValue>(var value) -> {
                var saved = answers.save(Answer.submitted(game.id(), player.playerId(), question.id(), value,
                        Scorer.score(question, value), now()));
                events.publishEvent(new GameEvent.AnswerSubmitted(game.id(), question.id()));
                yield Result.success(saved);
            }
        };
    }

    /** The host's override for a free-text mark the matcher got wrong (or any other mark). */
    public Result<Answer> overrideMark(OverrideMarkInput input) {
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            return Result.failure(ValidationError.of(violations));
        }
        var found = answers.findById(input.answerId());
        if (found.isEmpty()) {
            return Result.failure(NotFoundError.of("Answer", input.answerId()));
        }
        var answer = found.get();
        var maxPoints = quizzes.findQuestion(answer.questionId()).map(Question::points).orElse(0);
        if (input.awardedPoints() > maxPoints) {
            return Result.failure(ValidationError.of("awardedPoints", "must be between 0 and " + maxPoints));
        }
        var saved = answers.save(answer.withHostMark(input.awardedPoints()));
        events.publishEvent(new GameEvent.ScoresUpdated(answer.gameId()));
        return Result.success(saved);
    }

    /** IDs of games whose open question is past its deadline. Each is then closed on its own. */
    @Transactional(readOnly = true)
    public List<Long> gamesWithExpiredQuestions() {
        return games.findIdsWithOpenQuestionBefore(now().minus(ANSWER_GRACE));
    }

    // -------------------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------------------

    private Result<Game> transition(long gameId, Command command, String action, GameEvent event) {
        var found = games.findById(gameId);
        if (found.isEmpty()) {
            return Result.failure(NotFoundError.of("Game", gameId));
        }
        var game = found.get();
        var next = game.status().after(command);
        if (next.isEmpty()) {
            return Result.failure(invalidTransition(game, action));
        }
        var saved = games.save(game.withStatus(next.get(), now()));
        events.publishEvent(event);
        return Result.success(saved);
    }

    private static InvalidStateError invalidTransition(Game game, String action) {
        var status = game.status().name();
        return new InvalidStateError("Can't %s while the game is %s".formatted(action, status), status);
    }

    /** Checks the submitted value matches the question's kind, and turns it into an {@link AnswerValue}. */
    private static Result<AnswerValue> toAnswerValue(Question question, SubmitAnswerInput input) {
        return switch (question) {
            case MultipleChoiceQuestion mc -> {
                var prefix = mc.id() + ":";
                if (input.text() != null || input.choiceId() == null || !input.choiceId().startsWith(prefix)) {
                    yield Result.failure(ValidationError.of("choiceId", "pick one of this question's choices"));
                }
                try {
                    int index = Integer.parseInt(input.choiceId().substring(prefix.length()));
                    yield index >= 0 && index < mc.choices().size()
                            ? Result.success(new AnswerValue.ChoiceAnswer(index))
                            : Result.failure(ValidationError.of("choiceId", "pick one of this question's choices"));
                } catch (NumberFormatException e) {
                    yield Result.failure(ValidationError.of("choiceId", "pick one of this question's choices"));
                }
            }
            case FreeTextQuestion ft -> input.choiceId() != null || input.text() == null || input.text().isBlank()
                    ? Result.failure(ValidationError.of("text", "type an answer"))
                    : Result.success(new AnswerValue.TextAnswer(input.text().strip()));
        };
    }

    private String uniqueJoinCode() {
        for (int attempt = 0; attempt < JOIN_CODE_ATTEMPTS; attempt++) {
            var code = JoinCodes.next();
            if (!games.existsByJoinCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Couldn't generate a unique join code");
    }

    private static String normaliseJoinCode(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
