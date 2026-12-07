package dev.xmasquiz.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.xmasquiz.TestcontainersConfiguration;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.graphql.client.SubscriptionErrorException;
import org.springframework.graphql.client.WebSocketGraphQlClient;
import org.springframework.graphql.client.WebSocketGraphQlClientInterceptor;
import org.springframework.graphql.execution.ErrorType;
import reactor.core.publisher.Mono;
import org.springframework.web.reactive.socket.client.StandardWebSocketClient;

/**
 * Subscriptions over a real WebSocket. The host follows the game's events and the leaderboard
 * while players join, answer, and the host overrides a mark.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class GameSubscriptionIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @LocalServerPort
    int port;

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
    void hostSeesEventsAndALiveLeaderboard() throws Exception {
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var ws = webSocket(game.hostToken());

        BlockingQueue<String> events = new LinkedBlockingQueue<>();
        BlockingQueue<List<Integer>> leaderboards = new LinkedBlockingQueue<>();
        ws.document("subscription($id: ID!) { gameEvents(gameId: $id) { __typename game { status } } }")
                .variable("id", game.gameId())
                .retrieveSubscription("gameEvents.__typename")
                .toEntity(String.class)
                .subscribe(events::add);
        ws.document("subscription($id: ID!) { leaderboard(gameId: $id) { score } }")
                .variable("id", game.gameId())
                .retrieveSubscription("leaderboard")
                .toEntityList(Score.class)
                .subscribe(entries -> leaderboards.add(entries.stream().map(Score::score).toList()));

        // The leaderboard emits immediately. Operations on one connection are handled in order,
        // so by now the gameEvents subscription is active too.
        assertThat(leaderboards.poll(10, TimeUnit.SECONDS)).isEmpty();

        var alice = fixtures.as(fixtures.join(game.joinCode(), "Alice"));
        assertThat(events.poll(10, TimeUnit.SECONDS)).isEqualTo("PlayerJoined");
        assertThat(leaderboards.poll(10, TimeUnit.SECONDS)).containsExactly(0);

        var host = fixtures.as(game.hostToken());
        control(host, "openNextQuestion", game.gameId());
        assertThat(events.poll(10, TimeUnit.SECONDS)).isEqualTo("QuestionOpened");

        alice.document("""
                        mutation($input: SubmitAnswerInput!) { submitAnswer(input: $input) { __typename } }""")
                .variable("input", Map.of("questionId", quiz.multipleChoiceId(), "choiceId", quiz.multipleChoiceId() + ":1"))
                .execute()
                .path("submitAnswer.__typename").entity(String.class).isEqualTo("SubmitAnswerSuccess");
        assertThat(events.poll(10, TimeUnit.SECONDS)).isEqualTo("AnswerSubmitted");

        control(host, "closeQuestion", game.gameId());
        assertThat(events.poll(10, TimeUnit.SECONDS)).isEqualTo("QuestionClosed");
        assertThat(leaderboards.poll(10, TimeUnit.SECONDS)).containsExactly(2);

        control(host, "finishGame", game.gameId());
        assertThat(events.poll(10, TimeUnit.SECONDS)).isEqualTo("GameFinished");
    }

    @Test
    void strangersCantFollowAGamesEvents() {
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var otherHost = fixtures.createGame(quiz.quizId()).hostToken();

        var expected = new java.util.LinkedHashMap<String, ErrorType>();
        expected.put("", ErrorType.UNAUTHORIZED);           // no token
        expected.put(otherHost, ErrorType.FORBIDDEN);       // another game's host
        expected.forEach((token, errorType) -> {
            var flux = webSocket(token.isEmpty() ? null : token)
                    .document("subscription($id: ID!) { gameEvents(gameId: $id) { __typename } }")
                    .variable("id", game.gameId())
                    .retrieveSubscription("gameEvents")
                    .toEntity(Map.class);
            assertThatThrownBy(() -> flux.blockFirst(TIMEOUT))
                    .isInstanceOfSatisfying(SubscriptionErrorException.class,
                            e -> assertThat(e.getErrors().getFirst().getErrorType()).isEqualTo(errorType));
        });
    }

    // ---- helpers --------------------------------------------------------------------------

    private record Score(int score) {
    }

    /** A graphql-ws client that sends the token in connection_init, as the browser client does. */
    private WebSocketGraphQlClient webSocket(String token) {
        return WebSocketGraphQlClient.builder(URI.create("ws://localhost:" + port + "/graphql"), new StandardWebSocketClient())
                .interceptor(new WebSocketGraphQlClientInterceptor() {
                    @Override
                    public Mono<Object> connectionInitPayload() {
                        return token == null ? Mono.empty() : Mono.just(Map.of("Authorization", "Bearer " + token));
                    }
                })
                .build();
    }

    private static void control(HttpGraphQlTester host, String mutation, String gameId) {
        host.document("mutation($id: ID!) { %s(input: { gameId: $id }) { __typename } }".formatted(mutation))
                .variable("id", gameId)
                .execute()
                .path(mutation + ".__typename").entity(String.class).isEqualTo("GameControlSuccess");
    }
}
