package dev.xmasquiz.common;

/** The player has already answered this question. Answers can't be changed. */
public record AlreadyAnsweredError(String message) implements UserError {

    public static AlreadyAnsweredError create() {
        return new AlreadyAnsweredError("You've already answered this question");
    }
}
