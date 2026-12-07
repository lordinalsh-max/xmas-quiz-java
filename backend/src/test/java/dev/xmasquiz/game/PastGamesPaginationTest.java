package dev.xmasquiz.game;

import static org.assertj.core.api.Assertions.assertThat;

import dev.xmasquiz.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class PastGamesPaginationTest {

    private static final String PAGE = """
            query($first: Int!, $after: String) {
              pastGames(first: $first, after: $after) {
                edges { cursor node { id status } }
                pageInfo { hasNextPage endCursor }
              }
            }""";

    @Autowired
    HttpGraphQlTester anonymous;

    @Value("${xmasquiz.security.admin-key}")
    String adminKey;

    @Test
    void pagesThroughFinishedGamesNewestFirstWithoutGapsOrDuplicates() {
        var fixtures = new GameFixtures(anonymous, adminKey);
        var quiz = fixtures.quizWithTwoQuestions();
        var finishedInOrder = new ArrayList<String>();
        for (int i = 0; i < 3; i++) {
            var game = fixtures.createGame(quiz.quizId());
            fixtures.as(game.hostToken()).document("mutation($id: ID!) { finishGame(input: { gameId: $id }) { __typename } }")
                    .variable("id", game.gameId()).execute();
            finishedInOrder.add(game.gameId());
        }
        fixtures.createGame(quiz.quizId());   // still in the lobby: never listed

        // Walk every page, two games at a time. Other tests may have finished games too.
        var seen = new ArrayList<String>();
        String after = null;
        boolean hasNext = true;
        while (hasNext) {
            var response = fixtures.admin().document(PAGE).variable("first", 2).variable("after", after).execute();
            seen.addAll(response.path("pastGames.edges[*].node.id").entityList(String.class).get());
            response.path("pastGames.edges[*].node.status").entityList(String.class)
                    .satisfies(statuses -> assertThat(statuses).containsOnly("FINISHED"));
            hasNext = response.path("pastGames.pageInfo.hasNextPage").entity(Boolean.class).get();
            after = response.path("pastGames.pageInfo.endCursor").entity(String.class).get();
        }

        assertThat(seen).doesNotHaveDuplicates();
        var mine = seen.stream().filter(finishedInOrder::contains).toList();
        assertThat(mine).containsExactlyElementsOf(finishedInOrder.reversed());   // newest first
    }

    @Test
    void rejectsATamperedCursorAndBadPageSizes() {
        var admin = new GameFixtures(anonymous, adminKey).admin();
        for (var request : List.of(
                admin.document(PAGE).variable("first", 2).variable("after", "not-a-cursor"),
                admin.document(PAGE).variable("first", 0),
                admin.document(PAGE).variable("first", 51))) {
            request.execute().errors().expect(error -> error.getErrorType() == ErrorType.BAD_REQUEST).verify();
        }
    }

    @Test
    void isAdminOnly() {
        anonymous.document(PAGE).variable("first", 2).execute()
                .errors().expect(error -> error.getErrorType() == ErrorType.UNAUTHORIZED).verify();
    }
}
