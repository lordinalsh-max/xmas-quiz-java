package dev.xmasquiz.export;

import static org.assertj.core.api.Assertions.assertThat;

import dev.xmasquiz.TestcontainersConfiguration;
import dev.xmasquiz.game.GameFixtures;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class ResultsCsvTest {

    @Autowired
    HttpGraphQlTester anonymous;

    @Autowired
    TestRestTemplate rest;

    @Value("${xmasquiz.security.admin-key}")
    String adminKey;

    @Test
    void hostDownloadsResultsAsCsv() {
        var fixtures = new GameFixtures(anonymous, adminKey);
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var host = fixtures.as(game.hostToken());
        var player = fixtures.as(fixtures.join(game.joinCode(), "Smith, Jo"));
        host.document("mutation($id: ID!) { openNextQuestion(input: { gameId: $id }) { __typename } }")
                .variable("id", game.gameId()).execute();
        player.document("mutation($input: SubmitAnswerInput!) { submitAnswer(input: $input) { __typename } }")
                .variable("input", Map.of("questionId", quiz.multipleChoiceId(), "choiceId", quiz.multipleChoiceId() + ":1"))
                .execute();
        host.document("mutation($id: ID!) { closeQuestion(input: { gameId: $id }) { __typename } }")
                .variable("id", game.gameId()).execute();

        var response = get(game.gameId(), game.hostToken());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().toString()).startsWith("text/csv");
        assertThat(response.getHeaders().getContentDisposition().getFilename()).isEqualTo("game-" + game.joinCode() + "-results.csv");
        assertThat(response.getBody()).isEqualTo("""
                Rank,Player,Q1,Q2,Total\r
                1,"Smith, Jo",2,,2\r
                """);
    }

    @Test
    void onlyTheHostOrAdminMayDownload() {
        var fixtures = new GameFixtures(anonymous, adminKey);
        var quiz = fixtures.quizWithTwoQuestions();
        var game = fixtures.createGame(quiz.quizId());
        var otherHost = fixtures.createGame(quiz.quizId()).hostToken();

        assertThat(get(game.gameId(), null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(get(game.gameId(), otherHost).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get(game.gameId(), adminKey).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void escapesFieldsPerRfc4180AndDefusesFormulas() {
        assertThat(ResultsCsvController.escape("Gran")).isEqualTo("Gran");
        assertThat(ResultsCsvController.escape("Smith, Jo")).isEqualTo("\"Smith, Jo\"");
        assertThat(ResultsCsvController.escape("The \"Elf\"")).isEqualTo("\"The \"\"Elf\"\"\"");
        assertThat(ResultsCsvController.escape("=1+1")).isEqualTo("'=1+1");
    }

    private org.springframework.http.ResponseEntity<String> get(String gameId, String token) {
        var headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return rest.exchange("/api/games/{id}/results.csv", HttpMethod.GET, new HttpEntity<>(headers), String.class, gameId);
    }
}
