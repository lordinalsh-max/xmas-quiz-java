package dev.xmasquiz.quiz;

import java.util.List;

/**
 * A question answered by typing. {@code acceptedAnswers} has the same name as the GraphQL
 * field, so that field must always be resolved explicitly (see {@link AnswerVisibilityController}).
 * Otherwise the default data fetcher would read this component directly and show the answers
 * to players.
 */
public record FreeTextQuestion(
        Long id,
        Long roundId,
        int position,
        String prompt,
        int points,
        int timeLimitSeconds,
        List<String> acceptedAnswers,
        Integer version) implements Question {

    public FreeTextQuestion {
        acceptedAnswers = List.copyOf(acceptedAnswers);
    }
}
