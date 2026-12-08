package dev.xmasquiz.game;

import java.time.OffsetDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * One play-through of a quiz. References the quiz by ID only: it's a separate aggregate, so
 * starting a game never loads or locks the quiz.
 *
 * @param hostTokenHash   SHA-256 of the host token. Not in the GraphQL schema, so never served.
 * @param questionNumber  1-based number of the current question; 0 while in the lobby
 * @param questionDeadline when the current question stops accepting answers (server time)
 */
@Table("game")
public record Game(
        @Id Long id,
        Long quizId,
        String joinCode,
        String hostTokenHash,
        GameStatus status,
        Long currentQuestionId,
        int questionNumber,
        OffsetDateTime questionDeadline,
        OffsetDateTime createdAt,
        OffsetDateTime finishedAt,
        @Version Integer version) {

    static Game create(long quizId, String joinCode, String hostTokenHash, OffsetDateTime now) {
        return new Game(null, quizId, joinCode, hostTokenHash, GameStatus.LOBBY, null, 0, null, now, null, null);
    }

    Game withQuestionOpen(long questionId, int number, OffsetDateTime deadline) {
        return new Game(id, quizId, joinCode, hostTokenHash, GameStatus.QUESTION_OPEN, questionId, number,
                deadline, createdAt, finishedAt, version);
    }

    Game withStatus(GameStatus newStatus, OffsetDateTime now) {
        var finished = newStatus == GameStatus.FINISHED ? now : finishedAt;
        return new Game(id, quizId, joinCode, hostTokenHash, newStatus, currentQuestionId, questionNumber,
                questionDeadline, createdAt, finished, version);
    }

    /** True while the current question accepts answers, allowing a little grace for network lag. */
    boolean acceptsAnswersAt(OffsetDateTime now, java.time.Duration grace) {
        return status == GameStatus.QUESTION_OPEN
                && questionDeadline != null
                && !now.isAfter(questionDeadline.plus(grace));
    }
}
