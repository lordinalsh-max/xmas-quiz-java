package dev.xmasquiz.game;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Leaderboard read model: computed in SQL with {@code SUM ... GROUP BY}, not stored. With a
 * family-sized game that's a trivial query, and it can never drift out of sync with answers.
 * <p>
 * Uses {@link JdbcClient} rather than a repository: this is a read-only projection across
 * three tables, which is exactly what plain SQL is good at.
 * <p>
 * Points for the question that's currently open are left out, so the leaderboard doesn't
 * reveal who answered correctly before the host closes the question.
 */
@Component
class Leaderboards {

    private static final String SCORED_ANSWERS = """
            LEFT JOIN answer a ON a.player_id = p.id
                AND NOT (g.status = 'QUESTION_OPEN' AND a.question_id = g.current_question_id)
            """;

    private record ScoredPlayer(Player player, int score) {
    }

    private final JdbcClient jdbc;

    Leaderboards(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<LeaderboardEntry> forGame(long gameId) {
        var rows = jdbc.sql("""
                        SELECT p.id, p.game_id, p.display_name, p.joined_at, COALESCE(SUM(a.awarded_points), 0) AS score
                        FROM player p
                        JOIN game g ON g.id = p.game_id
                        """ + SCORED_ANSWERS + """
                        WHERE p.game_id = :gameId
                        GROUP BY p.id
                        ORDER BY score DESC, lower(p.display_name)
                        """)
                .param("gameId", gameId)
                .query((rs, n) -> new ScoredPlayer(
                        new Player(rs.getLong("id"), rs.getLong("game_id"), rs.getString("display_name"), null,
                                rs.getObject("joined_at", OffsetDateTime.class)),
                        rs.getInt("score")))
                .list();

        var entries = new ArrayList<LeaderboardEntry>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            int score = rows.get(i).score();
            // Competition ranking: a tie shares the rank of the first player on that score.
            int rank = i > 0 && score == entries.get(i - 1).score() ? entries.get(i - 1).rank() : i + 1;
            entries.add(new LeaderboardEntry(rank, rows.get(i).player(), score));
        }
        return entries;
    }

    /** Scores of many players in one query: used by the {@code Player.score} batch loader. */
    Map<Long, Integer> scoresOf(Collection<Long> playerIds) {
        if (playerIds.isEmpty()) {
            return Map.of();
        }
        var scores = new HashMap<Long, Integer>();
        jdbc.sql("""
                        SELECT p.id, COALESCE(SUM(a.awarded_points), 0) AS score
                        FROM player p
                        JOIN game g ON g.id = p.game_id
                        """ + SCORED_ANSWERS + """
                        WHERE p.id IN (:ids)
                        GROUP BY p.id
                        """)
                .param("ids", playerIds)
                .query(rs -> {
                    scores.put(rs.getLong("id"), rs.getInt("score"));
                });
        return scores;
    }
}
