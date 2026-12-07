package dev.xmasquiz.quiz;

import java.util.ArrayList;
import java.util.List;

/**
 * One option of a multiple-choice question. Choices have no table of their own, so their ID
 * is derived: {@code "<questionId>:<index>"}. It stays stable as long as the options aren't
 * reordered.
 */
public record Choice(String id, String label) {

    static List<Choice> fromLabels(long questionId, List<String> labels) {
        var choices = new ArrayList<Choice>(labels.size());
        for (int i = 0; i < labels.size(); i++) {
            choices.add(new Choice(questionId + ":" + i, labels.get(i)));
        }
        return choices;
    }
}
