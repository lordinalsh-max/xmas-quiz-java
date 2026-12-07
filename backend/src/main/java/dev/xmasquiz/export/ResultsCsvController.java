package dev.xmasquiz.export;

import dev.xmasquiz.game.GameService;
import dev.xmasquiz.quiz.Question;
import dev.xmasquiz.quiz.QuizService;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * A REST endpoint next to GraphQL: the results of a game as a CSV file, for a spreadsheet.
 * <p>
 * Why REST here? A file download is a natural fit for a plain {@code GET}: the browser can
 * save it from a link, the response has a content type and filename, and HTTP caching and
 * standard tooling work. GraphQL responses are always JSON, so a CSV would have to be wrapped
 * in a string. The same services and authorisation rules serve both APIs.
 */
@RestController
class ResultsCsvController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8);

    private final GameService games;
    private final QuizService quizzes;

    ResultsCsvController(GameService games, QuizService quizzes) {
        this.games = games;
        this.quizzes = quizzes;
    }

    @GetMapping("/api/games/{gameId}/results.csv")
    @PreAuthorize("hasRole('ADMIN') or @gameAccess.isHost(#gameId)")
    ResponseEntity<String> results(@PathVariable long gameId) {
        var game = games.findGame(gameId).orElse(null);
        if (game == null) {
            return ResponseEntity.notFound().build();
        }
        var questions = quizzes.questionsInPlayOrder(game.quizId());
        // points[playerId][questionId]
        var points = new HashMap<Long, Map<Long, Integer>>();
        for (var answer : games.allAnswers(gameId)) {
            points.computeIfAbsent(answer.playerId(), id -> new HashMap<>()).put(answer.questionId(), answer.awardedPoints());
        }

        var csv = new StringBuilder();
        csv.append("Rank,Player,");
        for (int i = 1; i <= questions.size(); i++) {
            csv.append('Q').append(i).append(',');
        }
        csv.append("Total\r\n");
        for (var entry : games.leaderboard(gameId)) {
            var playerPoints = points.getOrDefault(entry.player().id(), Map.of());
            csv.append(entry.rank()).append(',').append(escape(entry.player().displayName())).append(',');
            csv.append(questions.stream().map(Question::id)
                    .map(id -> playerPoints.containsKey(id) ? String.valueOf(playerPoints.get(id)) : "")
                    .collect(Collectors.joining(",")));
            csv.append(',').append(entry.score()).append("\r\n");
        }

        return ResponseEntity.ok()
                .contentType(TEXT_CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("game-" + game.joinCode() + "-results.csv").build().toString())
                .body(csv.toString());
    }

    /** RFC 4180: quote a field containing a comma, quote or newline, doubling inner quotes. */
    static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        // A leading =, +, - or @ would be run as a formula by Excel ("CSV injection").
        return value.matches("^[=+\\-@].*") ? "'" + value : value;
    }
}
