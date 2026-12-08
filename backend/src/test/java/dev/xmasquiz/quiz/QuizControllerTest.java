package dev.xmasquiz.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.xmasquiz.common.FieldViolation;
import dev.xmasquiz.common.Result;
import dev.xmasquiz.common.ValidationError;
import dev.xmasquiz.quiz.QuizInputs.CreateQuizInput;
import dev.xmasquiz.quiz.QuizInputs.UpdateQuizInput;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Slice test for the GraphQL layer only: schema, argument binding, union/interface type
 * resolution and field resolvers. The service is a Mockito mock, so there's no database or
 * web server, and security isn't configured (method security is tested end-to-end in
 * {@link QuizApiIntegrationTest}).
 * <p>
 * What it proves that a service unit test can't: the schema and the Java code agree.
 */
@GraphQlTest({QuizController.class, AnswerVisibilityController.class})
class QuizControllerTest {

    private static final OffsetDateTime NOW = OffsetDateTime.of(2026, 12, 7, 10, 15, 30, 0, ZoneOffset.UTC);

    @Autowired
    GraphQlTester graphQlTester;

    @MockitoBean
    QuizService service;

    @Test
    void createQuizBindsInputAndReturnsSuccessMember() {
        when(service.createQuiz(any())).thenReturn(Result.success(new Quiz(1L, "Christmas 2026", null, NOW, NOW, 0)));

        graphQlTester.document("""
                        mutation {
                          createQuiz(input: { title: "Christmas 2026" }) {
                            __typename
                            ... on CreateQuizSuccess { quiz { id title description createdAt } }
                          }
                        }""")
                .execute()
                .path("createQuiz.__typename").entity(String.class).isEqualTo("CreateQuizSuccess")
                .path("createQuiz.quiz.id").entity(String.class).isEqualTo("1")
                .path("createQuiz.quiz.description").valueIsNull()
                .path("createQuiz.quiz.createdAt").entity(String.class)
                .satisfies(value -> assertThat(value).startsWith("2026-12-07T10:15:30"));

        // Proves the GraphQL input object was bound to the Java record as expected.
        verify(service).createQuiz(new CreateQuizInput("Christmas 2026", null));
    }

    @Test
    void validationFailureIsReturnedInBandAsTypedError() {
        when(service.createQuiz(any())).thenReturn(Result.failure(
                ValidationError.of(List.of(new FieldViolation(List.of("title"), "must not be blank")))));

        graphQlTester.document("""
                        mutation {
                          createQuiz(input: { title: " " }) {
                            __typename
                            ... on UserError { message }
                            ... on ValidationError { violations { field message } }
                          }
                        }""")
                .execute()
                .path("createQuiz.__typename").entity(String.class).isEqualTo("ValidationError")
                .path("createQuiz.message").entity(String.class).isEqualTo("Invalid input: must not be blank")
                .path("createQuiz.violations[0].field").entityList(String.class).containsExactly("title");
    }

    /**
     * Decision 4 in action: the same GraphQL field arrives in Java as three distinguishable
     * states (omitted, explicit null, value) thanks to {@code ArgumentValue}.
     */
    @Test
    void updateQuizDistinguishesOmittedDescriptionFromExplicitNull() {
        when(service.updateQuiz(any())).thenReturn(Result.success(new Quiz(1L, "T", null, NOW, NOW, 1)));
        var captor = ArgumentCaptor.forClass(UpdateQuizInput.class);

        graphQlTester.document("""
                        mutation { updateQuiz(input: { quizId: "1", title: "T" }) { __typename } }""")
                .execute().path("updateQuiz.__typename").entity(String.class).isEqualTo("UpdateQuizSuccess");
        graphQlTester.document("""
                        mutation { updateQuiz(input: { quizId: "1", description: null }) { __typename } }""")
                .execute().path("updateQuiz.__typename").entity(String.class).isEqualTo("UpdateQuizSuccess");
        graphQlTester.document("""
                        mutation { updateQuiz(input: { quizId: "1", description: "New" }) { __typename } }""")
                .execute().path("updateQuiz.__typename").entity(String.class).isEqualTo("UpdateQuizSuccess");

        verify(service, org.mockito.Mockito.times(3)).updateQuiz(captor.capture());
        var omitted = captor.getAllValues().get(0).description();
        var explicitNull = captor.getAllValues().get(1).description();
        var value = captor.getAllValues().get(2).description();

        assertThat(omitted.isOmitted()).isTrue();
        assertThat(explicitNull.isOmitted()).isFalse();
        assertThat(explicitNull.isPresent()).isFalse();   // present in the request, but null
        assertThat(value.value()).isEqualTo("New");
        // A plain String field couldn't tell the first two apart: both would be null.
        assertThat(captor.getAllValues().get(1).title()).isNull();
    }

    @Test
    void quizQueryResolvesNestedRoundsAndConcreteQuestionTypes() {
        var quiz = new Quiz(1L, "Christmas 2026", "Family quiz", NOW, NOW, 0);
        var round = new Round(10L, 1L, 1, "Films", 0);
        var multipleChoice = new MultipleChoiceQuestion(100L, 10L, 1, "Which reindeer has a red nose?", 2, 20,
                Choice.fromLabels(100L, List.of("Dasher", "Rudolph", "Comet")), 1, 0);
        var freeText = new FreeTextQuestion(101L, 10L, 2, "Kevin is left behind in which film?", 1, 30,
                List.of("Home Alone"), 0);
        when(service.findQuiz(1L)).thenReturn(Optional.of(quiz));
        when(service.roundsOfQuizzes(List.of(1L))).thenReturn(Map.of(1L, List.of(round)));
        when(service.questionsOfRounds(List.of(10L))).thenReturn(Map.of(10L, List.of(multipleChoice, freeText)));
        when(service.questionCounts(List.of(1L))).thenReturn(Map.of(1L, 2));

        graphQlTester.document("""
                        query {
                          quiz(id: "1") {
                            title
                            questionCount
                            rounds {
                              title
                              questions {
                                __typename
                                prompt
                                ... on MultipleChoiceQuestion { choices { id label } correctChoice { label } }
                                ... on FreeTextQuestion { acceptedAnswers }
                              }
                            }
                          }
                        }""")
                .execute()
                .path("quiz.questionCount").entity(Integer.class).isEqualTo(2)
                .path("quiz.rounds[0].questions[0].__typename").entity(String.class).isEqualTo("MultipleChoiceQuestion")
                .path("quiz.rounds[0].questions[0].choices[1].id").entity(String.class).isEqualTo("100:1")
                .path("quiz.rounds[0].questions[0].choices[1].label").entity(String.class).isEqualTo("Rudolph")
                .path("quiz.rounds[0].questions[1].__typename").entity(String.class).isEqualTo("FreeTextQuestion")
                // No authenticated user in this slice test, so the answer fields come back null.
                .path("quiz.rounds[0].questions[0].correctChoice").valueIsNull()
                .path("quiz.rounds[0].questions[1].acceptedAnswers").valueIsNull();
    }
}
