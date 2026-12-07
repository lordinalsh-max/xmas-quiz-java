package dev.xmasquiz.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import dev.xmasquiz.security.Roles;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** Plain unit test: no Spring context, just the visibility rule. */
class AnswerVisibilityControllerTest {

    private final AnswerVisibilityController controller = new AnswerVisibilityController();

    private final MultipleChoiceQuestion multipleChoice = new MultipleChoiceQuestion(1L, 1L, 1, "Q", 1, 30,
            Choice.fromLabels(1L, List.of("A", "B")), 1, 0);
    private final FreeTextQuestion freeText = new FreeTextQuestion(2L, 1L, 2, "Q", 1, 30, List.of("Answer"), 0);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @EnumSource(value = Roles.class, names = {"ADMIN", "HOST"})
    void adminAndHostCanSeeAnswers(Roles role) {
        authenticateAs(role);

        assertThat(controller.correctChoice(multipleChoice)).isEqualTo(new Choice("1:1", "B"));
        assertThat(controller.acceptedAnswers(freeText)).containsExactly("Answer");
    }

    @Test
    void playersCannotSeeAnswers() {
        authenticateAs(Roles.PLAYER);

        assertThat(controller.correctChoice(multipleChoice)).isNull();
        assertThat(controller.acceptedAnswers(freeText)).isNull();
    }

    @Test
    void anonymousCallersCannotSeeAnswers() {
        assertThat(controller.correctChoice(multipleChoice)).isNull();
        assertThat(controller.acceptedAnswers(freeText)).isNull();
    }

    private static void authenticateAs(Roles role) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "user", null, List.of(new SimpleGrantedAuthority(role.authority()))));
    }
}
