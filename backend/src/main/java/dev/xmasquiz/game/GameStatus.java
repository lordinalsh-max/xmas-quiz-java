package dev.xmasquiz.game;

import java.util.Optional;

/**
 * The game's state machine.
 * <pre>
 *   LOBBY ──openNext──▶ QUESTION_OPEN ──close (host or deadline)──▶ QUESTION_CLOSED
 *                             ▲                                          │
 *                             └──────────────── openNext ◀───────────────┘
 *   any state except FINISHED ──finish──▶ FINISHED
 * </pre>
 * Transitions are a pure function ({@link #after(Command)}), so they're unit-tested without a
 * database, and the nested switch expressions are checked for exhaustiveness by the compiler.
 */
public enum GameStatus {
    LOBBY,
    QUESTION_OPEN,
    QUESTION_CLOSED,
    FINISHED;

    public enum Command { OPEN_NEXT_QUESTION, CLOSE_QUESTION, FINISH }

    /** The state after {@code command}, or empty if the command isn't allowed in this state. */
    public Optional<GameStatus> after(Command command) {
        var next = switch (command) {
            case OPEN_NEXT_QUESTION -> switch (this) {
                case LOBBY, QUESTION_CLOSED -> QUESTION_OPEN;
                case QUESTION_OPEN, FINISHED -> null;
            };
            case CLOSE_QUESTION -> this == QUESTION_OPEN ? QUESTION_CLOSED : null;
            case FINISH -> this == FINISHED ? null : FINISHED;
        };
        return Optional.ofNullable(next);
    }
}
