package dev.xmasquiz.game;

import dev.xmasquiz.quiz.FreeTextQuestion;
import dev.xmasquiz.quiz.MultipleChoiceQuestion;
import dev.xmasquiz.quiz.Question;

/**
 * Automatic marking. Both inputs are sealed types, so pairing them in a record and switching
 * with nested record patterns reads like a decision table. The last case covers mismatched
 * pairs (a text answer to a multiple-choice question); the service rejects those before
 * scoring, so reaching it is a bug.
 */
final class Scorer {

    private record Attempt(Question question, AnswerValue value) {
    }

    private Scorer() {
    }

    static int score(Question question, AnswerValue value) {
        return switch (new Attempt(question, value)) {
            case Attempt(MultipleChoiceQuestion mc, AnswerValue.ChoiceAnswer(int index)) ->
                    index == mc.correctIndex() ? mc.points() : 0;
            case Attempt(FreeTextQuestion ft, AnswerValue.TextAnswer(String text)) ->
                    FreeTextMatcher.matches(text, ft.acceptedAnswers()) ? ft.points() : 0;
            case Attempt(var q, var v) -> throw new IllegalArgumentException(
                    "%s can't answer a %s".formatted(v.getClass().getSimpleName(), q.getClass().getSimpleName()));
        };
    }
}
