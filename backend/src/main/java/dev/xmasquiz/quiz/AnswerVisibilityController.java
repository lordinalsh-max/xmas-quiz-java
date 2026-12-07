package dev.xmasquiz.quiz;

import static dev.xmasquiz.security.Roles.ADMIN;
import static dev.xmasquiz.security.Roles.HOST;

import dev.xmasquiz.security.Roles;
import java.util.List;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/**
 * Field-level authorisation for the answer fields.
 * <p>
 * These resolvers apply wherever a question appears in a response, whichever query reached it.
 * From Phase 2 that includes the game's current question, as seen by players. So the class has
 * no {@code @PreAuthorize}: a player asking for the answer gets {@code null}, not an error that
 * would fail the whole question.
 * <p>
 * Both fields must be mapped explicitly. Without a mapping, the default data fetcher would
 * read {@code FreeTextQuestion.acceptedAnswers()} directly and leak the answers.
 */
@Controller
class AnswerVisibilityController {

    @SchemaMapping(typeName = "MultipleChoiceQuestion", field = "correctChoice")
    Choice correctChoice(MultipleChoiceQuestion question) {
        return canSeeAnswers() ? question.choices().get(question.correctIndex()) : null;
    }

    @SchemaMapping(typeName = "FreeTextQuestion", field = "acceptedAnswers")
    List<String> acceptedAnswers(FreeTextQuestion question) {
        return canSeeAnswers() ? question.acceptedAnswers() : null;
    }

    private static boolean canSeeAnswers() {
        return Roles.currentUserHasAny(ADMIN, HOST);
    }
}
