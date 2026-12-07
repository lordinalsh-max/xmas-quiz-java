package dev.xmasquiz.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.xmasquiz.quiz.Choice;
import dev.xmasquiz.quiz.FreeTextQuestion;
import dev.xmasquiz.quiz.MultipleChoiceQuestion;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScorerTest {

    private final MultipleChoiceQuestion reindeer = new MultipleChoiceQuestion(1L, 1L, 1, "Red nose?", 2, 30,
            List.of(new Choice("1:0", "Dasher"), new Choice("1:1", "Rudolph")), 1, 0);
    private final FreeTextQuestion author = new FreeTextQuestion(2L, 1L, 2, "Who wrote A Christmas Carol?", 3, 30,
            List.of("Charles Dickens"), 0);

    @Test
    void correctChoiceScoresTheQuestionsPoints() {
        assertThat(Scorer.score(reindeer, new AnswerValue.ChoiceAnswer(1))).isEqualTo(2);
        assertThat(Scorer.score(reindeer, new AnswerValue.ChoiceAnswer(0))).isZero();
    }

    @Test
    void freeTextIsMarkedLeniently() {
        assertThat(Scorer.score(author, new AnswerValue.TextAnswer("charles dikens"))).isEqualTo(3);
        assertThat(Scorer.score(author, new AnswerValue.TextAnswer("Shakespeare"))).isZero();
    }

    @Test
    void mismatchedKindsAreABug() {
        assertThatThrownBy(() -> Scorer.score(reindeer, new AnswerValue.TextAnswer("Rudolph")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
