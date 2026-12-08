package dev.xmasquiz.quiz;

import java.time.OffsetDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * Quiz aggregate root, and also the object returned to GraphQL for {@code type Quiz}.
 * Spring Data JDBC maps immutable records directly. After an insert it builds a new record
 * with the generated {@code id} and {@code version} through the canonical constructor.
 * <p>
 * {@code id == null} means "not yet saved". {@code version} gives optimistic locking: saving
 * a stale copy throws {@code OptimisticLockingFailureException} instead of overwriting.
 */
@Table("quiz")
public record Quiz(
        @Id Long id,
        String title,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        @Version Integer version) {

    static Quiz create(String title, String description, OffsetDateTime now) {
        return new Quiz(null, title, description, now, now, null);
    }

    Quiz withDetails(String newTitle, String newDescription, OffsetDateTime now) {
        return new Quiz(id, newTitle, newDescription, createdAt, now, version);
    }
}
