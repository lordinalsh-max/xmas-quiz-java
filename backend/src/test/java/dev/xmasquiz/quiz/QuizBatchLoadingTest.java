package dev.xmasquiz.quiz;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.xmasquiz.TestcontainersConfiguration;
import dev.xmasquiz.game.GameFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * The N+1 fix, proven. Listing several quizzes with their rounds and questions calls each
 * batch loader once for the whole response, never the per-parent lookups.
 * <p>
 * With the old {@code @SchemaMapping} resolvers the same query ran one rounds query per quiz
 * and one questions query per round. Turn on SQL logging to see it:
 * {@code logging.level.org.springframework.jdbc.core=DEBUG}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class QuizBatchLoadingTest {

    @Autowired
    HttpGraphQlTester anonymous;

    @Value("${xmasquiz.security.admin-key}")
    String adminKey;

    @MockitoSpyBean
    QuizService service;

    @Test
    void nestedListsAreLoadedInOneBatchPerLevel() {
        var fixtures = new GameFixtures(anonymous, adminKey);
        for (int i = 0; i < 3; i++) {
            fixtures.quizWithTwoQuestions();
        }

        fixtures.admin().document("""
                        { quizzes { title questionCount rounds { title questions { prompt } } } }""")
                .execute()
                .path("quizzes").entityList(Object.class).hasSizeGreaterThan(2);

        verify(service, times(1)).roundsOfQuizzes(anyCollection());
        verify(service, times(1)).questionsOfRounds(anyCollection());
        verify(service, times(1)).questionCounts(anyCollection());
        verify(service, never()).roundsOf(anyLong());
        verify(service, never()).questionsOf(anyLong());
    }
}
