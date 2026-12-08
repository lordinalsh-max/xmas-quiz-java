package dev.xmasquiz.game;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Marks free-text answers leniently, because family members type on phones:
 * <ul>
 *   <li>case, accents, punctuation and extra spaces are ignored ("Père Noël!" = "pere noel")</li>
 *   <li>a leading "the", "a" or "an" is ignored ("The Grinch" = "grinch")</li>
 *   <li>"&amp;" equals "and"</li>
 *   <li>small typos are forgiven: 1 edit for answers of 5+ characters, 2 for 10+</li>
 * </ul>
 * The host can override any mark, so the matcher errs towards being generous but simple.
 */
final class FreeTextMatcher {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern APOSTROPHES = Pattern.compile("['’`]");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern LEADING_ARTICLE = Pattern.compile("^(the|a|an) ");

    private FreeTextMatcher() {
    }

    static boolean matches(String answer, List<String> acceptedAnswers) {
        var given = normalise(answer);
        if (given.isEmpty()) {
            return false;
        }
        return acceptedAnswers.stream()
                .map(FreeTextMatcher::normalise)
                .anyMatch(accepted -> withinTypoTolerance(given, accepted));
    }

    static String normalise(String text) {
        var s = Normalizer.normalize(text, Normalizer.Form.NFKD);    // "é" -> "e" + combining accent
        s = MARKS.matcher(s).replaceAll("");                          // drop the accents
        s = s.toLowerCase(Locale.ROOT).replace("&", " and ");
        s = APOSTROPHES.matcher(s).replaceAll("");                    // "rudolph's" -> "rudolphs"
        s = NON_ALPHANUMERIC.matcher(s).replaceAll(" ").strip();      // punctuation and runs of spaces -> one space
        return LEADING_ARTICLE.matcher(s).replaceFirst("");
    }

    private static boolean withinTypoTolerance(String given, String accepted) {
        int allowed = accepted.length() >= 10 ? 2 : accepted.length() >= 5 ? 1 : 0;
        return Math.abs(given.length() - accepted.length()) <= allowed
                && levenshtein(given, accepted) <= allowed;
    }

    /** Classic edit distance with two rolling rows: O(n·m) time, O(m) memory. */
    static int levenshtein(String a, String b) {
        var previous = new int[b.length() + 1];
        var current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            var swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
