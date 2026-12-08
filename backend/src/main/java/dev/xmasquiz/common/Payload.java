package dev.xmasquiz.common;

/**
 * Marker for any object a mutation can return as a member of its payload union
 * (a {@code ...Success} record or a {@link UserError}).
 * <p>
 * It gives controller methods a more meaningful return type than {@code Object}.
 * Spring for GraphQL works out the concrete union member from the runtime class name.
 */
public interface Payload {
}
