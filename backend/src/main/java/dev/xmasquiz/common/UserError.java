package dev.xmasquiz.common;

/**
 * Expected, user-fixable error, returned in-band as a member of a mutation's payload union.
 * Mirrors {@code interface UserError} in common.graphqls. The interface is sealed so a
 * {@code switch} over errors is exhaustive. New error types are added here and in the schema
 * together. Permitted subtypes of a sealed interface must live in the same package (outside a
 * named module), which is why the game errors are in {@code common} too.
 */
public sealed interface UserError extends Payload
        permits ValidationError, NotFoundError, InvalidStateError, AlreadyAnsweredError, DisplayNameTakenError {

    String message();
}
