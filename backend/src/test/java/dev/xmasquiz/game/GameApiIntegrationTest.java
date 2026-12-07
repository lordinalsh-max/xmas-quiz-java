package dev.xmasquiz.game;

import static org.assertj.core.api.Assertions.assertThat;

import dev.xmasquiz.TestcontainersConfiguration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.http.HttpHeaders;

/**
 * A whole game over HTTP against real Postgres: the admin creates it, two players join, the
 * host runs two questions, answers are marked, the host overrides a mark, and the game ends.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class GameApiIntegrationTest {

    @Autowired
    HttpGraphQlTester anonymous;

    @Value("${xmasquiz.security.admin-key}")
    String adminKey;

    GameFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new GameFixtures(anonymous, adminKey);
    }

    @Test
    void playsAWholeGame() {
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var host = fixtures.as(game.hostToken());

        var alice = fixtures.as(fixtures.join(game.joinCode(), "Alice"));
        var bob = fixtures.as(fixtures.join(game.joinCode().toLowerCase(), "Bob"));   // codes are case-insensitive

        // Names are unique per game, ignoring case.
        anonymous.document(JOIN).variable("input", Map.of("joinCode", game.joinCode(), "displayName", "ALICE"))
                .execute()
                .path("joinGame.__typename").entity(String.class).isEqualTo("DisplayNameTakenError");

        // Question 1: multiple choice. Players see the choices but not the answer.
        control(host, "openNextQuestion", game.gameId())
                .path("openNextQuestion.game.status").entity(String.class).isEqualTo("QUESTION_OPEN")
                .path("openNextQuestion.game.questionNumber").entity(Integer.class).isEqualTo(1);
        alice.document("""
                        query($id: ID!) { game(id: $id) {
                          currentQuestion { id ... on MultipleChoiceQuestion { choices { label } correctChoice { label } } }
                        } }""")
                .variable("id", game.gameId())
                .execute()
                .path("game.currentQuestion.id").entity(String.class).isEqualTo(quiz.multipleChoiceId())
                .path("game.currentQuestion.choices[*].label").entityList(String.class).hasSize(3)
                .path("game.currentQuestion.correctChoice").valueIsNull();

        submitChoice(alice, quiz.multipleChoiceId(), 1)
                .path("submitAnswer.answer.awardedPoints").entity(Integer.class).isEqualTo(2);
        submitChoice(alice, quiz.multipleChoiceId(), 0)
                .path("submitAnswer.__typename").entity(String.class).isEqualTo("AlreadyAnsweredError");
        submitChoice(bob, quiz.multipleChoiceId(), 0)
                .path("submitAnswer.answer.awardedPoints").entity(Integer.class).isEqualTo(0);

        // While the question is open, its points stay off the leaderboard.
        leaderboardScores(host, game.gameId()).containsExactly(0, 0);

        control(host, "closeQuestion", game.gameId())
                .path("closeQuestion.game.revealedAnswer").entity(String.class).isEqualTo("Rudolph");
        leaderboardScores(host, game.gameId()).containsExactly(2, 0);
        submitChoice(bob, quiz.multipleChoiceId(), 1)
                .path("submitAnswer.__typename").entity(String.class).isEqualTo("InvalidStateError");

        // Question 2: free text, marked leniently; the host then overrides Bob's mark.
        control(host, "openNextQuestion", game.gameId());
        submitText(alice, quiz.freeTextId(), "charles dikens")
                .path("submitAnswer.answer.awardedPoints").entity(Integer.class).isEqualTo(3);
        var bobsAnswerId = submitText(bob, quiz.freeTextId(), "Dickens")
                .path("submitAnswer.answer.awardedPoints").entity(Integer.class).isEqualTo(0)
                .path("submitAnswer.answer.id").entity(String.class).get();
        control(host, "closeQuestion", game.gameId());

        host.document("""
                        query($id: ID!) { game(id: $id) { answers { text player { displayName } } } }""")
                .variable("id", game.gameId())
                .execute()
                .path("game.answers[*].player.displayName").entityList(String.class).containsExactly("Alice", "Bob");

        host.document("""
                        mutation($id: ID!) { overrideMark(input: { answerId: $id, awardedPoints: 3 }) {
                          ... on OverrideMarkSuccess { answer { awardedPoints markedBy } }
                        } }""")
                .variable("id", bobsAnswerId)
                .execute()
                .path("overrideMark.answer.awardedPoints").entity(Integer.class).isEqualTo(3)
                .path("overrideMark.answer.markedBy").entity(String.class).isEqualTo("HOST");

        host.document("""
                        query($id: ID!) { game(id: $id) { leaderboard { rank score player { displayName } } } }""")
                .variable("id", game.gameId())
                .execute()
                .path("game.leaderboard[*].player.displayName").entityList(String.class).containsExactly("Alice", "Bob")
                .path("game.leaderboard[*].score").entityList(Integer.class).containsExactly(5, 3)
                .path("game.leaderboard[*].rank").entityList(Integer.class).containsExactly(1, 2);

        // No questions left: the host must finish.
        control(host, "openNextQuestion", game.gameId())
                .path("openNextQuestion.__typename").entity(String.class).isEqualTo("InvalidStateError");
        control(host, "finishGame", game.gameId())
                .path("finishGame.game.status").entity(String.class).isEqualTo("FINISHED");
        anonymous.document(JOIN).variable("input", Map.of("joinCode", game.joinCode(), "displayName", "Late"))
                .execute()
                .path("joinGame.__typename").entity(String.class).isEqualTo("InvalidStateError");
    }

    @Test
    void onlyThisGamesHostCanControlIt() {
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var otherHost = fixtures.as(fixtures.createGame(quiz.quizId()).hostToken());
        var player = fixtures.as(fixtures.join(game.joinCode(), "Sneaky"));

        for (var caller : List.of(otherHost, player)) {
            caller.document("""
                            mutation($id: ID!) { openNextQuestion(input: { gameId: $id }) { __typename } }""")
                    .variable("id", game.gameId())
                    .execute()
                    .errors()
                    .expect(error -> error.getErrorType() == ErrorType.FORBIDDEN)
                    .verify();
        }
    }

    @Test
    void playersCanOnlySeeTheirOwnGame() {
        var quiz = fixtures.quizWithTwoQuestions();
        var mine = fixtures.createGame(quiz.quizId());
        var other = fixtures.createGame(quiz.quizId());
        var player = fixtures.as(fixtures.join(mine.joinCode(), "Gran"));

        player.document("query($id: ID!) { game(id: $id) { joinCode } }").variable("id", mine.gameId())
                .execute()
                .path("game.joinCode").entity(String.class).isEqualTo(mine.joinCode());
        player.document("query($id: ID!) { game(id: $id) { joinCode } }").variable("id", other.gameId())
                .execute()
                .errors()
                .expect(error -> error.getErrorType() == ErrorType.FORBIDDEN)
                .verify();
    }

    @Test
    void anAnswerMustMatchTheQuestionKind() {
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var host = fixtures.as(game.hostToken());
        var player = fixtures.as(fixtures.join(game.joinCode(), "Uncle"));
        control(host, "openNextQuestion", game.gameId());

        submitText(player, quiz.multipleChoiceId(), "Rudolph")
                .path("submitAnswer.__typename").entity(String.class).isEqualTo("ValidationError")
                .path("submitAnswer.violations[0].field").entityList(String.class).containsExactly("choiceId");
    }

    @Test
    void aQuizWithoutQuestionsCantBePlayed() {
        var emptyQuizId = fixtures.createQuiz("Empty");
        fixtures.admin().document("""
                        mutation($id: ID!) { createGame(input: { quizId: $id }) { __typename } }""")
                .variable("id", emptyQuizId)
                .execute()
                .path("createGame.__typename").entity(String.class).isEqualTo("ValidationError");
    }

    // ---- helpers --------------------------------------------------------------------------

    private static final String JOIN = """
            mutation($input: JoinGameInput!) { joinGame(input: $input) { __typename } }""";

    private static org.springframework.graphql.test.tester.GraphQlTester.Response control(
            HttpGraphQlTester host, String mutation, String gameId) {
        return host.document("""
                        mutation($id: ID!) { %s(input: { gameId: $id }) {
                          __typename
                          ... on GameControlSuccess { game { status questionNumber revealedAnswer } }
                        } }""".formatted(mutation))
                .variable("id", gameId)
                .execute();
    }

    private static org.springframework.graphql.test.tester.GraphQlTester.Response submitChoice(
            HttpGraphQlTester player, String questionId, int index) {
        return submit(player, Map.of("questionId", questionId, "choiceId", questionId + ":" + index));
    }

    private static org.springframework.graphql.test.tester.GraphQlTester.Response submitText(
            HttpGraphQlTester player, String questionId, String text) {
        return submit(player, Map.of("questionId", questionId, "text", text));
    }

    private static org.springframework.graphql.test.tester.GraphQlTester.Response submit(
            HttpGraphQlTester player, Map<String, Object> input) {
        return player.document("""
                        mutation($input: SubmitAnswerInput!) { submitAnswer(input: $input) {
                          __typename
                          ... on SubmitAnswerSuccess { answer { id awardedPoints } }
                          ... on ValidationError { violations { field } }
                        } }""")
                .variable("input", input)
                .execute();
    }

    private static org.assertj.core.api.ListAssert<Integer> leaderboardScores(HttpGraphQlTester host, String gameId) {
        var scores = host.document("query($id: ID!) { game(id: $id) { leaderboard { score } } }")
                .variable("id", gameId)
                .execute()
                .path("game.leaderboard[*].score").entityList(Integer.class).get();
        return assertThat(scores);
    }
}
