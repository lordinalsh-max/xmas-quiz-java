package dev.xmasquiz.quiz;

import java.util.List;

/**
 * A question with 2–6 options, one of them correct.
 * <p>
 * The correct option is stored as {@code correctIndex}, deliberately not named
 * {@code correctChoice}. Spring for GraphQL's default data fetcher resolves a GraphQL field
 * from any accessor with the same name, so a record component called {@code correctChoice}
 * would be served to anyone who asks. The GraphQL {@code correctChoice} field is resolved by
 * {@link AnswerVisibilityController}, which checks the caller's role first.
 */
public record MultipleChoiceQuestion(
        Long id,
        Long roundId,
        int position,
        String prompt,
        int points,
        int timeLimitSeconds,
        List<Choice> choices,
        int correctIndex,
        Integer version) implements Question {

    public MultipleChoiceQuestion {
        choices = List.copyOf(choices);   // defensive copy: records should be truly immutable
    }
}
