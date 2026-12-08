package dev.xmasquiz.common;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Runs Bean Validation ({@code @NotBlank}, {@code @Size}, ...) on a mutation input and
 * returns the problems as {@link FieldViolation}s, for an in-band {@link ValidationError}.
 * <p>
 * Why not {@code @Valid @Argument}? Spring for GraphQL then throws
 * {@code ConstraintViolationException}, which becomes a top-level error. We want validation
 * failures as typed payload errors that the client must handle, so validation is called
 * explicitly from the service.
 */
@Component
public class InputValidator {

    private final Validator validator;

    InputValidator(Validator validator) {
        this.validator = validator;
    }

    public List<FieldViolation> validate(Object input) {
        return validator.validate(input).stream()
                .map(InputValidator::toFieldViolation)
                .sorted(Comparator.comparing(v -> String.join(".", v.field())))  // stable order for clients/tests
                .toList();
    }

    /**
     * Converts a Bean Validation property path such as {@code choices[1].<list element>}
     * into a GraphQL-style path {@code ["choices", "1"]}.
     */
    private static FieldViolation toFieldViolation(ConstraintViolation<Object> violation) {
        var path = new ArrayList<String>();
        for (Path.Node node : violation.getPropertyPath()) {
            if (node.getName() != null && !node.getName().startsWith("<")) {
                path.add(node.getName());
            }
            if (node.getIndex() != null) {
                path.add(String.valueOf(node.getIndex()));
            }
        }
        return new FieldViolation(path, violation.getMessage());
    }
}
