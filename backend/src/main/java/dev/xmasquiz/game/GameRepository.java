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

    @Query("SELECT id FROM game WHERE status = 'QUESTION_OPEN' AND question_deadline < :cutoff")
    List<Long> findIdsWithOpenQuestionBefore(OffsetDateTime cutoff);
}
