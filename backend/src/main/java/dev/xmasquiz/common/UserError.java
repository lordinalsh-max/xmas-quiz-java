package dev.xmasquiz.common;

/**
 * Expected, user-fixable error, returned in-band as a member of a mutation's payload union.
 * Mirrors {@code interface UserError} in common.graphqls. The interface is sealed so a
 * {@code switch} over errors is exhaustive. New error types are added here and in the schema
 * together.
 */
public sealed interface UserError extends Payload permits ValidationError, NotFoundError {

    String message();
}
