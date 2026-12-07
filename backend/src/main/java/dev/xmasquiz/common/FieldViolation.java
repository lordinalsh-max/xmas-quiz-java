package dev.xmasquiz.common;

import java.util.List;

/** One invalid input field. {@code field} is the path within the mutation's {@code input}. */
public record FieldViolation(List<String> field, String message) {

    public FieldViolation {
        field = List.copyOf(field);
    }
}
