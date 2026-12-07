package dev.xmasquiz.common;

import java.util.function.Function;

/**
 * Outcome of a service operation: either a value or an expected {@link UserError}.
 * <p>
 * Expected failures are values here, not exceptions. The service signature then states that
 * an operation can fail, and the compiler makes callers handle both cases. Exceptions are kept
 * for unexpected faults (bugs, database outages), which become top-level GraphQL errors.
 * <p>
 * The interface is sealed with two record implementations, so callers can deconstruct it with
 * record patterns, e.g. {@code case Result.Success(var quiz) -> ...}.
 */
public sealed interface Result<T> {

    record Success<T>(T value) implements Result<T> {
    }

    record Failure<T>(UserError error) implements Result<T> {
    }

    static <T> Result<T> success(T value) {
        return new Success<>(value);
    }

    static <T> Result<T> failure(UserError error) {
        return new Failure<>(error);
    }

    /**
     * Converts to a GraphQL payload union member. On success the value is wrapped by
     * {@code onSuccess}, typically a {@code ...Success} record constructor. On failure the
     * {@link UserError} itself is the union member.
     */
    default Payload toPayload(Function<? super T, ? extends Payload> onSuccess) {
        return switch (this) {
            case Success<T>(var value) -> onSuccess.apply(value);
            case Failure<T>(var error) -> error;
        };
    }
}
