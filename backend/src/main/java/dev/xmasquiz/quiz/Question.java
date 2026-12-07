package dev.xmasquiz.quiz;

/**
 * Domain model for a question, mirroring the GraphQL {@code interface Question}.
 * <p>
 * {@code sealed} lists every kind. A {@code switch} over a {@code Question} with no
 * {@code default} branch is checked by the compiler, so adding a third kind would turn every
 * switch that forgets it into a compile error instead of a runtime surprise.
 * <p>
 * The record names match the GraphQL type names exactly, so Spring for GraphQL's default
 * {@code ClassNameTypeResolver} picks the concrete GraphQL type for this interface with
 * no extra code.
 */
public sealed interface Question permits MultipleChoiceQuestion, FreeTextQuestion {

    Long id();

    Long roundId();

    int position();

    String prompt();

    int points();

    int timeLimitSeconds();

    Integer version();
}
