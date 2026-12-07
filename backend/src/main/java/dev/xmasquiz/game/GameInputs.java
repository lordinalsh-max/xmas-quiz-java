package dev.xmasquiz.game;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Mutation inputs from game.graphqls, with Bean Validation for the per-field rules. */
final class GameInputs {

    private GameInputs() {
    }

    record CreateGameInput(@NotNull Long quizId) {
    }

    record JoinGameInput(
            @NotBlank @Size(max = 10) String joinCode,
            @NotBlank @Size(max = 20) String displayName) {
    }

    record GameControlInput(@NotNull Long gameId) {
    }

    /** Exactly one of {@code choiceId} and {@code text} must be given, matching the question's kind. */
    record SubmitAnswerInput(@NotNull Long questionId, String choiceId, @Size(max = 200) String text) {
    }

    record OverrideMarkInput(@NotNull Long answerId, @NotNull @Min(0) @Max(100) Integer awardedPoints) {
    }
}
