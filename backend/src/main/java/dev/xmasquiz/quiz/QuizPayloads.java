package dev.xmasquiz.quiz;

import dev.xmasquiz.common.Payload;

/**
 * The {@code ...Success} members of the mutation payload unions. The record names must match
 * the GraphQL type names, because {@code ClassNameTypeResolver} resolves a union member from
 * the Java class's simple name.
 * <p>
 * Parent objects aren't loaded eagerly. {@code AddRoundSuccess} carries the {@link Round}, and
 * its GraphQL {@code quiz} field is resolved by a {@code @SchemaMapping} in
 * {@link QuizController}. The quiz is then only loaded if the client selects it.
 */
final class QuizPayloads {

    private QuizPayloads() {
    }

    record CreateQuizSuccess(Quiz quiz) implements Payload {
    }

    record UpdateQuizSuccess(Quiz quiz) implements Payload {
    }

    record DeleteQuizSuccess(Long deletedQuizId) implements Payload {
    }

    record AddRoundSuccess(Round round) implements Payload {
    }

    record UpdateRoundSuccess(Round round) implements Payload {
    }

    record DeleteRoundSuccess(Long deletedRoundId, Long quizId) implements Payload {
    }

    record AddMultipleChoiceQuestionSuccess(MultipleChoiceQuestion question) implements Payload {
    }

    record AddFreeTextQuestionSuccess(FreeTextQuestion question) implements Payload {
    }

    record UpdateFreeTextQuestionSuccess(FreeTextQuestion question) implements Payload {
    }

    record UpdateMultipleChoiceQuestionSuccess(MultipleChoiceQuestion question) implements Payload {
    }

    record DeleteQuestionSuccess(Long deletedQuestionId, Long roundId) implements Payload {
    }
}
