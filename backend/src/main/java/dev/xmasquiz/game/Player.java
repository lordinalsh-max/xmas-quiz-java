package dev.xmasquiz.game;

import java.time.OffsetDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** @param tokenHash SHA-256 of the player token. Not in the GraphQL schema. */
@Table("player")
public record Player(@Id Long id, Long gameId, String displayName, String tokenHash, OffsetDateTime joinedAt) {

    static Player create(long gameId, String displayName, String tokenHash, OffsetDateTime now) {
        return new Player(null, gameId, displayName, tokenHash, now);
    }
}
