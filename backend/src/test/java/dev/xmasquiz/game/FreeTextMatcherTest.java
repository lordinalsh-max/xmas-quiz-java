package dev.xmasquiz.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FreeTextMatcherTest {

    @ParameterizedTest(name = "\"{0}\" matches \"{1}\"")
    @CsvSource(delimiter = '|', textBlock = """
            Rudolph              | Rudolph
            rudolph              | Rudolph
            '  RUDOLPH!  '       | Rudolph
            The Grinch           | Grinch
            grinch               | The Grinch
            Pere Noel            | Père Noël
            Rudolphs nose        | Rudolph's nose
            Charles Dikens       | Charles Dickens
            Chrles Dikens        | Charles Dickens
            Rudolh               | Rudolph
            Home  Alone          | home alone
            Rock & Roll          | rock and roll
            """)
    void acceptsEquivalentAnswers(String given, String accepted) {
        assertThat(FreeTextMatcher.matches(given, List.of(accepted))).isTrue();
    }

    @ParameterizedTest(name = "\"{0}\" doesn't match \"{1}\"")
    @CsvSource(delimiter = '|', textBlock = """
            Dasher               | Rudolph
            Dickens              | Charles Dickens
            cat                  | car
            Elf                  | Elves
            '   '                | Rudolph
            !!!                  | Rudolph
            """)
    void rejectsDifferentAnswers(String given, String accepted) {
        assertThat(FreeTextMatcher.matches(given, List.of(accepted))).isFalse();
    }

    @Test
    void anyAcceptedAnswerCounts() {
        assertThat(FreeTextMatcher.matches("Dickens", List.of("Charles Dickens", "Dickens"))).isTrue();
    }

    @Test
    void levenshteinCountsInsertionsDeletionsAndSubstitutions() {
        assertThat(FreeTextMatcher.levenshtein("kitten", "sitting")).isEqualTo(3);
        assertThat(FreeTextMatcher.levenshtein("", "abc")).isEqualTo(3);
        assertThat(FreeTextMatcher.levenshtein("same", "same")).isZero();
    }
}
