package dev.xmasquiz.quiz;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/**
 * How a question is stored: one table for both kinds ("single-table inheritance"), with a
 * {@code kind} discriminator and kind-specific nullable columns. Spring Data JDBC can't map a
 * sealed hierarchy itself, so this flat record is the persistence model and
 * {@link #toQuestion()} / {@link #from(Question)} convert to and from the domain types.
 * <p>
 * {@code List<String>} fields map to PostgreSQL {@code TEXT[]} columns.
 */
@Table("quiz_question")
record QuestionRow(
        @Id Long id,
        Long roundId,
        int position,
        QuestionKind kind,
        String prompt,
        int points,
        int timeLimitSeconds,
        List<String> choices,
        Integer correctIndex,
        List<String> acceptedAnswers,
        @Version Integer version) {

    enum QuestionKind { MULTIPLE_CHOICE, FREE_TEXT }

    /** Exhaustive switch on an enum, used as an expression: no default branch needed. */
    Question toQuestion() {
        return switch (kind) {
            case MULTIPLE_CHOICE -> new MultipleChoiceQuestion(
                    id, roundId, position, prompt, points, timeLimitSeconds,
                    Choice.fromLabels(id, choices), correctIndex, version);
            case FREE_TEXT -> new FreeTextQuestion(
                    id, roundId, position, prompt, points, timeLimitSeconds,
                    acceptedAnswers, version);
        };
    }

    /**
     * Pattern matching for switch over a sealed interface. Each case binds a typed variable,
     * so no casts are needed, and the compiler checks every permitted subtype is covered.
     */
    static QuestionRow from(Question question) {
        return switch (question) {
            case MultipleChoiceQuestion mc -> new QuestionRow(
                    mc.id(), mc.roundId(), mc.position(), QuestionKind.MULTIPLE_CHOICE,
                    mc.prompt(), mc.points(), mc.timeLimitSeconds(),
                    mc.choices().stream().map(Choice::label).toList(), mc.correctIndex(), null,
                    mc.version());
            case FreeTextQuestion ft -> new QuestionRow(
                    ft.id(), ft.roundId(), ft.position(), QuestionKind.FREE_TEXT,
                    ft.prompt(), ft.points(), ft.timeLimitSeconds(),
                    null, null, ft.acceptedAnswers(),
                    ft.version());
        };
    }
}
