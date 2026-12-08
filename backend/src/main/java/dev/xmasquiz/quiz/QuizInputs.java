package dev.xmasquiz.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.graphql.data.ArgumentValue;

/**
 * GraphQL input types as Java records. Spring for GraphQL binds each {@code input: {...}}
 * argument to the matching record through its canonical constructor, converting {@code ID}
 * strings to {@code Long} on the way.
 * <p>
 * Bean Validation annotations hold the per-field rules. Cross-field rules, such as
 * "correctIndex must point into choices", are checked in {@link QuizService}.
 * <p>
 * Update inputs use nullable fields for "omit to leave unchanged". The annotations accept
 * {@code null}: {@code @Size} and {@code @Pattern} skip null values, while {@code @NotBlank}
 * would reject them.
 */
final class QuizInputs {

    private QuizInputs() {
    }

    /** At least one non-whitespace character. Unlike @NotBlank, it lets null through. */
    static final String NOT_BLANK_IF_PRESENT = "(?s).*\\S.*";

    record CreateQuizInput(
            @NotBlank @Size(max = 100) String title,
            @Size(max = 500) String description) {
    }

    /**
     * {@code description} is an {@link ArgumentValue} because "omitted" and "explicit null"
     * mean different things for a nullable field: leave unchanged vs clear it. A plain
     * {@code String} would be {@code null} in both cases.
     */
    record UpdateQuizInput(
            @NotNull Long quizId,
            @Size(max = 100) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank") String title,
            ArgumentValue<String> description) {
    }

    record DeleteQuizInput(@NotNull Long quizId) {
    }

    record AddRoundInput(
            @NotNull Long quizId,
            @NotBlank @Size(max = 100) String title) {
    }

    record UpdateRoundInput(
            @NotNull Long roundId,
            @Size(max = 100) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank") String title) {
    }

    record DeleteRoundInput(@NotNull Long roundId) {
    }

    record AddMultipleChoiceQuestionInput(
            @NotNull Long roundId,
            @NotBlank @Size(max = 500) String prompt,
            @Min(1) @Max(100) int points,
            @Min(5) @Max(300) int timeLimitSeconds,
            @NotNull @Size(min = 2, max = 6) List<@NotBlank @Size(max = 100) String> choices,
            @Min(0) int correctIndex) {
    }

    record AddFreeTextQuestionInput(
            @NotNull Long roundId,
            @NotBlank @Size(max = 500) String prompt,
            @Min(1) @Max(100) int points,
            @Min(5) @Max(300) int timeLimitSeconds,
            @NotNull @Size(min = 1, max = 10) List<@NotBlank @Size(max = 100) String> acceptedAnswers) {
    }

    record UpdateMultipleChoiceQuestionInput(
            @NotNull Long questionId,
            @Size(max = 500) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank") String prompt,
            @Min(1) @Max(100) Integer points,
            @Min(5) @Max(300) Integer timeLimitSeconds,
            @Size(min = 2, max = 6) List<@NotBlank @Size(max = 100) String> choices,
            @Min(0) Integer correctIndex) {
    }

    record UpdateFreeTextQuestionInput(
            @NotNull Long questionId,
            @Size(max = 500) @Pattern(regexp = NOT_BLANK_IF_PRESENT, message = "must not be blank") String prompt,
            @Min(1) @Max(100) Integer points,
            @Min(5) @Max(300) Integer timeLimitSeconds,
            @Size(min = 1, max = 10) List<@NotBlank @Size(max = 100) String> acceptedAnswers) {
    }

    record DeleteQuestionInput(@NotNull Long questionId) {
    }
}
