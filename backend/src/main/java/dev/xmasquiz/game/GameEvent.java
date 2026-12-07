package dev.xmasquiz.game;

/**
 * Something that happened in a game. Published as a Spring application event by
 * {@link GameService} and, after the transaction commits, pushed to GraphQL subscribers
 * (Phase 3). The record names match the GraphQL types implementing {@code interface GameEvent}.
 * Each event carries only IDs; the GraphQL {@code game} field loads the fresh state.
 */
public sealed interface GameEvent {

    long gameId();

    record PlayerJoined(long gameId, long playerId) implements GameEvent {
    }

    record QuestionOpened(long gameId) implements GameEvent {
    }

    record AnswerSubmitted(long gameId, long questionId) implements GameEvent {
    }

    record QuestionClosed(long gameId) implements GameEvent {
    }

    record ScoresUpdated(long gameId) implements GameEvent {
    }

    record GameFinished(long gameId) implements GameEvent {
    }

    /** Events after which the leaderboard may have changed. */
    default boolean affectsLeaderboard() {
        return switch (this) {
            case PlayerJoined e -> true;
            case QuestionClosed e -> true;
            case ScoresUpdated e -> true;
            case GameFinished e -> true;
            case QuestionOpened e -> false;
            case AnswerSubmitted e -> false;   // points for the open question are hidden until it closes
        };
    }
}
