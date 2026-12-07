package dev.xmasquiz.game;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

interface GameRepository extends ListCrudRepository<Game, Long> {

    Optional<Game> findByJoinCode(String joinCode);

    Optional<Game> findByHostTokenHash(String hostTokenHash);

    boolean existsByJoinCode(String joinCode);

    // Keyset pagination: "rows after the last one I saw", using the (finished_at, id) index.
    // Unlike OFFSET, the cost doesn't grow with the page number, and rows finishing while
    // someone pages can't shift the pages and cause duplicates or gaps.

    @Query("""
            SELECT * FROM game
            WHERE status = 'FINISHED'
            ORDER BY finished_at DESC, id DESC
            LIMIT :limit
            """)
    List<Game> findFinishedFirstPage(int limit);

    @Query("""
            SELECT * FROM game
            WHERE status = 'FINISHED' AND (finished_at, id) < (:finishedAt, :id)
            ORDER BY finished_at DESC, id DESC
            LIMIT :limit
            """)
    List<Game> findFinishedAfter(OffsetDateTime finishedAt, long id, int limit);

    @Query("SELECT id FROM game WHERE status = 'QUESTION_OPEN' AND question_deadline < :cutoff")
    List<Long> findIdsWithOpenQuestionBefore(OffsetDateTime cutoff);
}
