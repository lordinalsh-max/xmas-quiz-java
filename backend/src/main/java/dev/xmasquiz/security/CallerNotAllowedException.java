package dev.xmasquiz.security;

import org.springframework.graphql.execution.ErrorType;

/**
 * Thrown by resolvers that check access themselves (subscriptions, where Spring Security's
 * context isn't available). {@link AccessErrorResolver} turns it into a top-level error with
 * the same classification a failed {@code @PreAuthorize} gets over HTTP.
 */
public class CallerNotAllowedException extends RuntimeException {

    private final ErrorType errorType;

    private CallerNotAllowedException(String message, ErrorType errorType) {
        super(message);
        this.errorType = errorType;
    }

    /** UNAUTHORIZED for an anonymous caller (no or unknown token), FORBIDDEN otherwise. */
    public static CallerNotAllowedException of(String message, boolean authenticated) {
        return new CallerNotAllowedException(message, authenticated ? ErrorType.FORBIDDEN : ErrorType.UNAUTHORIZED);
    }

    public ErrorType errorType() {
        return errorType;
    }
}
