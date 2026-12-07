package dev.xmasquiz.game;

import static dev.xmasquiz.game.GameStatus.Command.CLOSE_QUESTION;
import static dev.xmasquiz.game.GameStatus.Command.FINISH;
import static dev.xmasquiz.game.GameStatus.Command.OPEN_NEXT_QUESTION;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GameStatusTest {

    /** The whole transition table. An empty "to" means the command isn't allowed. */
    @ParameterizedTest(name = "{0} + {1} -> {2}")
    @CsvSource(textBlock = """
            LOBBY,           OPEN_NEXT_QUESTION, QUESTION_OPEN
            LOBBY,           CLOSE_QUESTION,
            LOBBY,           FINISH,             FINISHED
            QUESTION_OPEN,   OPEN_NEXT_QUESTION,
            QUESTION_OPEN,   CLOSE_QUESTION,     QUESTION_CLOSED
            QUESTION_OPEN,   FINISH,             FINISHED
            QUESTION_CLOSED, OPEN_NEXT_QUESTION, QUESTION_OPEN
            QUESTION_CLOSED, CLOSE_QUESTION,
            QUESTION_CLOSED, FINISH,             FINISHED
            FINISHED,        OPEN_NEXT_QUESTION,
            FINISHED,        CLOSE_QUESTION,
            FINISHED,        FINISH,
            """)
    void transitions(GameStatus from, GameStatus.Command command, GameStatus expected) {
        assertThat(from.after(command)).isEqualTo(java.util.Optional.ofNullable(expected));
    }

    @org.junit.jupiter.api.Test
    void everyCommandIsCovered() {
        assertThat(GameStatus.Command.values()).containsExactly(OPEN_NEXT_QUESTION, CLOSE_QUESTION, FINISH);
    }
}
