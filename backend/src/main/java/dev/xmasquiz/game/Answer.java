package dev.xmasquiz.game;

import java.time.OffsetDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * A player's answer to one question. Its own aggregate (not part of Game), so a burst of
 * submissions inserts independent rows instead of all updating one game row. The database
 * enforces one answer per player per question.
 *
 * @param choiceIndex set for multiple-choice answers
 * @param text        set for free-text answers
 */
@Table("answer")
public record Answer(
        @Id Long id,
        Long gameId,
        Long playerId,
        Long questionId,
        Integer choiceIndex,
        String text,
        int awardedPoints,
        MarkedBy markedBy,
        OffsetDateTime submittedAt,
        @Version Integer version) {

    static Answer submitted(long gameId, long playerId, long questionId, AnswerValue value, int points,
                            OffsetDateTime now) {
        // Record deconstruction patterns pull the fields straight out of the sealed value.
        return switch (value) {
            case AnswerValue.ChoiceAnswer(int index) ->
                    new Answer(null, gameId, playerId, questionId, index, null, points, MarkedBy.AUTO, now, null);
            case AnswerValue.TextAnswer(String text) ->
                    new Answer(null, gameId, playerId, questionId, null, text, points, MarkedBy.AUTO, now, null);
        };
    }

    Answer withHostMark(int points) {
        return new Answer(id, gameId, playerId, questionId, choiceIndex, text, points, MarkedBy.HOST, submittedAt, version);
    }
}
