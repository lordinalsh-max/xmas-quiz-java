package dev.xmasquiz.quiz;

import dev.xmasquiz.common.Payload;
import dev.xmasquiz.quiz.QuizInputs.AddFreeTextQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.AddMultipleChoiceQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.AddRoundInput;
import dev.xmasquiz.quiz.QuizInputs.CreateQuizInput;
import dev.xmasquiz.quiz.QuizInputs.DeleteQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.DeleteQuizInput;
import dev.xmasquiz.quiz.QuizInputs.DeleteRoundInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateFreeTextQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateMultipleChoiceQuestionInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateQuizInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateRoundInput;
import dev.xmasquiz.quiz.QuizPayloads.AddFreeTextQuestionSuccess;
import dev.xmasquiz.quiz.QuizPayloads.AddMultipleChoiceQuestionSuccess;
import dev.xmasquiz.quiz.QuizPayloads.AddRoundSuccess;
import dev.xmasquiz.quiz.QuizPayloads.CreateQuizSuccess;
import dev.xmasquiz.quiz.QuizPayloads.DeleteQuestionSuccess;
import dev.xmasquiz.quiz.QuizPayloads.DeleteQuizSuccess;
import dev.xmasquiz.quiz.QuizPayloads.DeleteRoundSuccess;
import dev.xmasquiz.quiz.QuizPayloads.UpdateFreeTextQuestionSuccess;
import dev.xmasquiz.quiz.QuizPayloads.UpdateMultipleChoiceQuestionSuccess;
import dev.xmasquiz.quiz.QuizPayloads.UpdateQuizSuccess;
import dev.xmasquiz.quiz.QuizPayloads.UpdateRoundSuccess;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

/**
 * GraphQL resolvers for quiz authoring (quiz.graphqls).
 * <ul>
 *   <li>{@code @QueryMapping} / {@code @MutationMapping}: root fields, matched by method name.</li>
 *   <li>{@code @SchemaMapping}: a field on another type, e.g. {@code Quiz.rounds}. The method
 *       receives the parent object, here a {@link Quiz}.</li>
 * </ul>
 * The class-level {@code @PreAuthorize} applies to every resolver here: only the quiz admin
 * can read or edit quizzes in Phase 1.
 * <p>
 * Nested lists ({@code Quiz.rounds}, {@code Round.questions}) are batched with
 * {@code @BatchMapping} to avoid the N+1 query problem; see README "N+1 demo".
 */
@Controller
@PreAuthorize("hasRole('ADMIN')")
class QuizController {

    private final QuizService service;

    QuizController(QuizService service) {
        this.service = service;
    }

    // ---- Queries ----------------------------------------------------------------------------

    @QueryMapping
    Quiz quiz(@Argument long id) {
        return service.findQuiz(id).orElse(null);
    }

    @QueryMapping
    List<Quiz> quizzes() {
        return service.listQuizzes();
    }

    // ---- Field resolvers --------------------------------------------------------------------
    // @BatchMapping registers a DataLoader: graphql-java collects every Quiz (or Round) in the
    // response, then calls the method once with all of them. Listing 10 quizzes with rounds and
    // questions is 3 queries in total, instead of 1 + 10 + (one per round) with @SchemaMapping.
    // The method returns one value per parent, in the same order as the parents.

    @BatchMapping(typeName = "Quiz", field = "rounds")
    List<List<Round>> rounds(List<Quiz> quizzes) {
        var byQuiz = service.roundsOfQuizzes(quizzes.stream().map(Quiz::id).toList());
        return quizzes.stream().map(quiz -> byQuiz.getOrDefault(quiz.id(), List.of())).toList();
    }

    @BatchMapping(typeName = "Quiz", field = "questionCount")
    List<Integer> questionCount(List<Quiz> quizzes) {
        var counts = service.questionCounts(quizzes.stream().map(Quiz::id).toList());
        return quizzes.stream().map(quiz -> counts.getOrDefault(quiz.id(), 0)).toList();
    }

    @BatchMapping(typeName = "Round", field = "questions")
    List<List<Question>> questions(List<Round> rounds) {
        var byRound = service.questionsOfRounds(rounds.stream().map(Round::id).toList());
        return rounds.stream().map(round -> byRound.getOrDefault(round.id(), List.of())).toList();
    }

    // ---- Quiz mutations ---------------------------------------------------------------------
    // Each mutation is one line: call the service, then turn the Result into a union member.

    @MutationMapping
    Payload createQuiz(@Argument CreateQuizInput input) {
        return service.createQuiz(input).toPayload(CreateQuizSuccess::new);
    }

    @MutationMapping
    Payload updateQuiz(@Argument UpdateQuizInput input) {
        return service.updateQuiz(input).toPayload(UpdateQuizSuccess::new);
    }

    @MutationMapping
    Payload deleteQuiz(@Argument DeleteQuizInput input) {
        return service.deleteQuiz(input.quizId()).toPayload(DeleteQuizSuccess::new);
    }

    // ---- Round mutations --------------------------------------------------------------------

    @MutationMapping
    Payload addRound(@Argument AddRoundInput input) {
        return service.addRound(input).toPayload(AddRoundSuccess::new);
    }

    @MutationMapping
    Payload updateRound(@Argument UpdateRoundInput input) {
        return service.updateRound(input).toPayload(UpdateRoundSuccess::new);
    }

    @MutationMapping
    Payload deleteRound(@Argument DeleteRoundInput input) {
        return service.deleteRound(input.roundId())
                .toPayload(quizId -> new DeleteRoundSuccess(input.roundId(), quizId));
    }

    // ---- Question mutations -----------------------------------------------------------------

    @MutationMapping
    Payload addMultipleChoiceQuestion(@Argument AddMultipleChoiceQuestionInput input) {
        return service.addMultipleChoiceQuestion(input).toPayload(AddMultipleChoiceQuestionSuccess::new);
    }

    @MutationMapping
    Payload addFreeTextQuestion(@Argument AddFreeTextQuestionInput input) {
        return service.addFreeTextQuestion(input).toPayload(AddFreeTextQuestionSuccess::new);
    }

    @MutationMapping
    Payload updateFreeTextQuestion(@Argument UpdateFreeTextQuestionInput input) {
        return service.updateFreeTextQuestion(input).toPayload(UpdateFreeTextQuestionSuccess::new);
    }

    // Same one-line shape as the other mutations: the service returns a Result, and
    // toPayload picks the union member (UpdateMultipleChoiceQuestionSuccess, ValidationError
    // or NotFoundError) from the Java class name.
    @MutationMapping
    Payload updateMultipleChoiceQuestion(@Argument UpdateMultipleChoiceQuestionInput input) {
        return service.updateMultipleChoiceQuestion(input).toPayload(UpdateMultipleChoiceQuestionSuccess::new);
    }

    @MutationMapping
    Payload deleteQuestion(@Argument DeleteQuestionInput input) {
        return service.deleteQuestion(input.questionId())
                .toPayload(roundId -> new DeleteQuestionSuccess(input.questionId(), roundId));
    }

    // ---- Parent objects in success payloads (loaded only if the client selects them) -------

    @SchemaMapping(typeName = "AddRoundSuccess", field = "quiz")
    Quiz addRoundQuiz(AddRoundSuccess payload) {
        return service.findQuiz(payload.round().quizId()).orElseThrow();
    }

    @SchemaMapping(typeName = "DeleteRoundSuccess", field = "quiz")
    Quiz deleteRoundQuiz(DeleteRoundSuccess payload) {
        return service.findQuiz(payload.quizId()).orElseThrow();
    }

    @SchemaMapping(typeName = "AddMultipleChoiceQuestionSuccess", field = "round")
    Round addMultipleChoiceQuestionRound(AddMultipleChoiceQuestionSuccess payload) {
        return service.findRound(payload.question().roundId()).orElseThrow();
    }

    @SchemaMapping(typeName = "AddFreeTextQuestionSuccess", field = "round")
    Round addFreeTextQuestionRound(AddFreeTextQuestionSuccess payload) {
        return service.findRound(payload.question().roundId()).orElseThrow();
    }

    @SchemaMapping(typeName = "DeleteQuestionSuccess", field = "round")
    Round deleteQuestionRound(DeleteQuestionSuccess payload) {
        return service.findRound(payload.roundId()).orElseThrow();
    }
}
