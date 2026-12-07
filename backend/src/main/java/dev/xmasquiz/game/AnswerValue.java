package dev.xmasquiz.game;

/** What a player submitted. Sealed, so scoring switches over it exhaustively. */
public sealed interface AnswerValue {

    record ChoiceAnswer(int index) implements AnswerValue {
    }

    record TextAnswer(String text) implements AnswerValue {
    }
}
