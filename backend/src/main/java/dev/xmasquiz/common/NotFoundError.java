package dev.xmasquiz.common;

public record NotFoundError(String message, String resourceType, String id) implements UserError {

    /** @param resourceType the GraphQL type name, e.g. {@code "Quiz"} */
    public static NotFoundError of(String resourceType, Object id) {
        return new NotFoundError("%s %s not found".formatted(resourceType, id), resourceType, String.valueOf(id));
    }
}
