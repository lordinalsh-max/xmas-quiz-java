package dev.xmasquiz.game;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

interface PlayerRepository extends ListCrudRepository<Player, Long> {

    Optional<Player> findByTokenHash(String tokenHash);

    List<Player> findByGameIdOrderByJoinedAt(long gameId);

    @Query("SELECT EXISTS (SELECT 1 FROM player WHERE game_id = :gameId AND lower(display_name) = lower(:displayName))")
    boolean isNameTaken(long gameId, String displayName);
}
