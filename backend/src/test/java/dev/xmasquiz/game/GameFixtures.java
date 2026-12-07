package dev.xmasquiz.game;

import java.util.List;
import java.util.Map;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.http.HttpHeaders;

/** Builds quizzes and games through the public API, for game tests over HTTP and WebSocket. */
public class GameFixtures {

    public record QuizIds(String quizId, String multipleChoiceId, String freeTextId) {
    }

    public record GameIds(String gameId, String joinCode, String hostToken) {
    }

    private final HttpGraphQlTester anonymous;
    private final HttpGraphQlTester admin;

    public GameFixtures(HttpGraphQlTester anonymous, String adminKey) {
        this.anonymous = anonymous;
        this.admin = as(adminKey);
    }

    public HttpGraphQlTester as(String token) {
        return anonymous.mutate().header(HttpHeaders.AUTHORIZATION, "Bearer " + token).build();
    }

    public HttpGraphQlTester admin() {
        return admin;
    }

    /** Q1: "Which reindeer has a red nose?" (Rudolph, 2 points). Q2: "Who wrote A Christmas Carol?" (3 points). */
    public QuizIds quizWithTwoQuestions() {
        var quizId = createQuiz("Family quiz");
        var roundId = admin.document("""
                        mutation($id: ID!) { addRound(input: { quizId: $id, title: "Round 1" }) {
                          ... on AddRoundSuccess { round { id } } } }""")
                .variable("id", quizId)
                .execute()
                .path("addRound.round.id").entity(String.class).get();
        var mcId = admin.document("""
                        mutation($input: AddMultipleChoiceQuestionInput!) { addMultipleChoiceQuestion(input: $input) {
                          ... on AddMultipleChoiceQuestionSuccess { question { id } } } }""")
                .variable("input", Map.of("roundId", roundId, "prompt", "Which reindeer has a red nose?", "points", 2,
                        "choices", List.of("Dasher", "Rudolph", "Comet"), "correctIndex", 1))
                .execute()
                .path("addMultipleChoiceQuestion.question.id").entity(String.class).get();
        var ftId = admin.document("""
                        mutation($input: AddFreeTextQuestionInput!) { addFreeTextQuestion(input: $input) {
                          ... on AddFreeTextQuestionSuccess { question { id } } } }""")
                .variable("input", Map.of("roundId", roundId, "prompt", "Who wrote A Christmas Carol?", "points", 3,
                        "acceptedAnswers", List.of("Charles Dickens")))
                .execute()
                .path("addFreeTextQuestion.question.id").entity(String.class).get();
        return new QuizIds(quizId, mcId, ftId);
    }

    public String createQuiz(String title) {
        return admin.document("""
                        mutation($title: String!) { createQuiz(input: { title: $title }) {
                          ... on CreateQuizSuccess { quiz { id } } } }""")
                .variable("title", title)
                .execute()
                .path("createQuiz.quiz.id").entity(String.class).get();
    }

    public GameIds createGame(String quizId) {
        var response = admin.document("""
                        mutation($id: ID!) { createGame(input: { quizId: $id }) {
                          ... on CreateGameSuccess { hostToken game { id joinCode status } } } }""")
                .variable("id", quizId)
                .execute();
        response.path("createGame.game.status").entity(String.class).isEqualTo("LOBBY");
        return new GameIds(
                response.path("createGame.game.id").entity(String.class).get(),
                response.path("createGame.game.joinCode").entity(String.class).get(),
                response.path("createGame.hostToken").entity(String.class).get());
    }

    /** @return the new player's token */
    public String join(String joinCode, String displayName) {
        return anonymous.document("""
                        mutation($input: JoinGameInput!) { joinGame(input: $input) {
                          ... on JoinGameSuccess { playerToken } } }""")
                .variable("input", Map.of("joinCode", joinCode, "displayName", displayName))
                .execute()
                .path("joinGame.playerToken").entity(String.class).get();
    }
}
