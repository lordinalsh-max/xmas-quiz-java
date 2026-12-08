package dev.xmasquiz.quiz;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/** A round within a quiz. A separate aggregate that refers to its quiz by ID. */
@Table("quiz_round")
public record Round(
        @Id Long id,
        Long quizId,
        int position,
        String title,
        @Version Integer version) {

    static Round create(long quizId, int position, String title) {
        return new Round(null, quizId, position, title, null);
    }

    Round withTitle(String newTitle) {
        return new Round(id, quizId, position, newTitle, version);
    }
}
