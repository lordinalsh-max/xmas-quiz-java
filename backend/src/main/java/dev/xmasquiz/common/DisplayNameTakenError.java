package dev.xmasquiz.common;

/** Another player in the same game already uses this name (compared case-insensitively). */
public record DisplayNameTakenError(String message, String displayName) implements UserError {

    public static DisplayNameTakenError of(String displayName) {
        return new DisplayNameTakenError("The name \"%s\" is already taken in this game".formatted(displayName), displayName);
    }
}
