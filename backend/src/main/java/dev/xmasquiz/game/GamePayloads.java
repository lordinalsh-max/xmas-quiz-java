package dev.xmasquiz.game;

import dev.xmasquiz.common.Payload;

/** Success members of the game payload unions; names match the GraphQL types. */
final class GamePayloads {

    private GamePayloads() {
    }

    /** {@code hostToken} is returned once, here, and never again: only its hash is stored. */
    record CreateGameSuccess(Game game, String hostToken) implements Payload {
    }

    record JoinGameSuccess(Game game, Player player, String playerToken) implements Payload {
    }

    record GameControlSuccess(Game game) implements Payload {
    }

    record SubmitAnswerSuccess(Answer answer) implements Payload {
    }

    record OverrideMarkSuccess(Answer answer) implements Payload {
    }
}
