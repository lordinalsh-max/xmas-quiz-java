package dev.xmasquiz.common;

import java.util.List;

public record ValidationError(String message, List<FieldViolation> violations) implements UserError {

    public ValidationError {
        violations = List.copyOf(violations);
    }

    public static ValidationError of(List<FieldViolation> violations) {
        var message = violations.size() == 1
                ? "Invalid input: " + violations.getFirst().message()
                : "Invalid input: " + violations.size() + " problems";
        return new ValidationError(message, violations);
    }

    public static ValidationError of(String field, String message) {
        return of(List.of(new FieldViolation(List.of(field), message)));
    }
}
