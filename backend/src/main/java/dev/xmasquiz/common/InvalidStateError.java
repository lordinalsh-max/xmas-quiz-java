package dev.xmasquiz.common;

/**
 * The operation isn't allowed in the game's current state, e.g. answering a closed question.
 *
 * @param status the game's current {@code GameStatus} name, so the client can resync its UI
 */
public record InvalidStateError(String message, String status) implements UserError {
}
