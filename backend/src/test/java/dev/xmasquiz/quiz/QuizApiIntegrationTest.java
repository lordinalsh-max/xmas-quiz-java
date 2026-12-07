package dev.xmasquiz.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import dev.xmasquiz.TestcontainersConfiguration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.http.HttpHeaders;

/**
 * End-to-end tests over HTTP against a real PostgreSQL (Testcontainers). Each request goes
 * through the security filter, method security, GraphQL, the service, Spring Data JDBC, Flyway's
 * schema and the database constraints.
 * <p>
 * Every test creates its own quiz, so tests don't depend on each other or on execution order,
 * even though they share one database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class QuizApiIntegrationTest {

    @Autowired
    HttpGraphQlTester anonymous;

    @Value("${xmasquiz.security.admin-key}")
    String adminKey;

    HttpGraphQlTester admin;

    @BeforeEach
    void setUp() {
        admin = anonymous.mutate().header(HttpHeaders.AUTHORIZATION, "Bearer " + adminKey).build();
    }

    @Test
    void authorsAQuizAndReadsItBackWithBothQuestionKinds() {
        var quizId = createQuiz("Christmas 2026");
        var roundId = addRound(quizId, "Films");
        addMultipleChoiceQuestion(roundId, "Which reindeer has a red nose?", List.of("Dasher", "Rudolph", "Comet"), 1);
        addFreeTextQuestion(roundId, "Kevin is left behind in which film?", List.of("Home Alone"));

        admin.document("""
                        query($id: ID!) {
                          quiz(id: $id) {
                            title
                            questionCount
                            rounds {
                              position
                              title
                              questions {
                                __typename
                                position
                                points
                                timeLimitSeconds
                                ... on MultipleChoiceQuestion { choices { label } correctChoice { label } }
                                ... on FreeTextQuestion { acceptedAnswers }
                              }
                            }
                          }
                        }""")
                .variable("id", quizId)
                .execute()
                .path("quiz.title").entity(String.class).isEqualTo("Christmas 2026")
                .path("quiz.questionCount").entity(Integer.class).isEqualTo(2)
                .path("quiz.rounds[0].title").entity(String.class).isEqualTo("Films")
                .path("quiz.rounds[0].questions[0].__typename").entity(String.class).isEqualTo("MultipleChoiceQuestion")
                .path("quiz.rounds[0].questions[0].choices[*].label").entityList(String.class)
                .containsExactly("Dasher", "Rudolph", "Comet")
                .path("quiz.rounds[0].questions[0].correctChoice.label").entity(String.class).isEqualTo("Rudolph")
                .path("quiz.rounds[0].questions[1].__typename").entity(String.class).isEqualTo("FreeTextQuestion")
                .path("quiz.rounds[0].questions[1].position").entity(Integer.class).isEqualTo(2)
                // Schema defaults applied because points/timeLimitSeconds were omitted.
                .path("quiz.rounds[0].questions[1].points").entity(Integer.class).isEqualTo(1)
                .path("quiz.rounds[0].questions[1].timeLimitSeconds").entity(Integer.class).isEqualTo(30)
                .path("quiz.rounds[0].questions[1].acceptedAnswers").entityList(String.class).containsExactly("Home Alone");
    }

    @Test
    void deletingARoundClosesTheGapInPositions() {
        var quizId = createQuiz("Positions");
        addRound(quizId, "A");
        var b = addRound(quizId, "B");
        addRound(quizId, "C");

        admin.document("""
                        mutation($roundId: ID!) {
                          deleteRound(input: { roundId: $roundId }) {
                            __typename
                            ... on DeleteRoundSuccess { deletedRoundId quiz { rounds { position title } } }
                          }
                        }""")
                .variable("roundId", b)
                .execute()
                .path("deleteRound.__typename").entity(String.class).isEqualTo("DeleteRoundSuccess")
                .path("deleteRound.deletedRoundId").entity(String.class).isEqualTo(b)
                .path("deleteRound.quiz.rounds[*].title").entityList(String.class).containsExactly("A", "C")
                .path("deleteRound.quiz.rounds[*].position").entityList(Integer.class).containsExactly(1, 2);
    }

    @Test
    void deletingAQuestionClosesTheGapInPositions() {
        var roundId = addRound(createQuiz("Question positions"), "Round");
        addFreeTextQuestion(roundId, "Q1", List.of("a"));
        var q2 = addFreeTextQuestion(roundId, "Q2", List.of("b"));
        addFreeTextQuestion(roundId, "Q3", List.of("c"));

        admin.document("""
                        mutation($questionId: ID!) {
                          deleteQuestion(input: { questionId: $questionId }) {
                            ... on DeleteQuestionSuccess { round { questions { position prompt } } }
                          }
                        }""")
                .variable("questionId", q2)
                .execute()
                .path("deleteQuestion.round.questions[*].prompt").entityList(String.class).containsExactly("Q1", "Q3")
                .path("deleteQuestion.round.questions[*].position").entityList(Integer.class).containsExactly(1, 2);
    }

    /** Decision 4 end-to-end: omitted keeps the value, explicit null clears it. */
    @Test
    void updateQuizTreatsOmittedAndNullDescriptionDifferently() {
        var quizId = createQuiz("Original", "Keep me");
        var mutation = """
                mutation($input: UpdateQuizInput!) {
                  updateQuiz(input: $input) { ... on UpdateQuizSuccess { quiz { title description } } }
                }""";

        // description omitted: unchanged
        admin.document(mutation).variable("input", Map.of("quizId", quizId, "title", "Renamed"))
                .execute()
                .path("updateQuiz.quiz.title").entity(String.class).isEqualTo("Renamed")
                .path("updateQuiz.quiz.description").entity(String.class).isEqualTo("Keep me");

        // description: null, cleared (Map.of doesn't allow null values, hence HashMap)
        var clear = new HashMap<String, Object>();
        clear.put("quizId", quizId);
        clear.put("description", null);
        admin.document(mutation).variable("input", clear)
                .execute()
                .path("updateQuiz.quiz.title").entity(String.class).isEqualTo("Renamed")
                .path("updateQuiz.quiz.description").valueIsNull();
    }

    @Test
    void updateFreeTextQuestionChangesOnlyTheGivenFields() {
        var roundId = addRound(createQuiz("Partial update"), "Round");
        var questionId = addFreeTextQuestion(roundId, "Who wrote A Christmas Carol?", List.of("Dickens"));

        admin.document("""
                        mutation($id: ID!) {
                          updateFreeTextQuestion(input: { questionId: $id, acceptedAnswers: ["Dickens", "Charles Dickens"] }) {
                            __typename
                            ... on UpdateFreeTextQuestionSuccess { question { prompt acceptedAnswers } }
                          }
                        }""")
                .variable("id", questionId)
                .execute()
                .path("updateFreeTextQuestion.__typename").entity(String.class).isEqualTo("UpdateFreeTextQuestionSuccess")
                .path("updateFreeTextQuestion.question.prompt").entity(String.class).isEqualTo("Who wrote A Christmas Carol?")
                .path("updateFreeTextQuestion.question.acceptedAnswers").entityList(String.class)
                .containsExactly("Dickens", "Charles Dickens");
    }

    @Test
    void updateMultipleChoiceQuestionChangesOnlyTheGivenFields() {
        var roundId = addRound(createQuiz("Partial MC update"), "Round");
        var questionId = addMultipleChoiceQuestion(roundId, "Which reindeer has a red nose?",
                List.of("Dasher", "Rudolph", "Comet"), 1);

        admin.document("""
                        mutation($id: ID!) {
                          updateMultipleChoiceQuestion(input: { questionId: $id, prompt: "  Whose nose glows?  " }) {
                            __typename
                            ... on UpdateMultipleChoiceQuestionSuccess {
                              question { id prompt points choices { label } correctChoice { label } }
                            }
                          }
                        }""")
                .variable("id", questionId)
                .execute()
                .path("updateMultipleChoiceQuestion.__typename").entity(String.class)
                .isEqualTo("UpdateMultipleChoiceQuestionSuccess")
                .path("updateMultipleChoiceQuestion.question.id").entity(String.class).isEqualTo(questionId)
                .path("updateMultipleChoiceQuestion.question.prompt").entity(String.class).isEqualTo("Whose nose glows?")
                .path("updateMultipleChoiceQuestion.question.points").entity(Integer.class).isEqualTo(2)
                .path("updateMultipleChoiceQuestion.question.choices[*].label").entityList(String.class)
                .containsExactly("Dasher", "Rudolph", "Comet")
                .path("updateMultipleChoiceQuestion.question.correctChoice.label").entity(String.class).isEqualTo("Rudolph");
    }

    @Test
    void updateMultipleChoiceQuestionAcceptsNewChoicesWithANewIndex() {
        var roundId = addRound(createQuiz("Replace choices"), "Round");
        var questionId = addMultipleChoiceQuestion(roundId, "Q", List.of("A", "B", "C", "D"), 3);

        admin.document("""
                        mutation($id: ID!) {
                          updateMultipleChoiceQuestion(input: { questionId: $id, choices: ["Yes", "No"], correctIndex: 0 }) {
                            ... on UpdateMultipleChoiceQuestionSuccess { question { choices { label } correctChoice { label } } }
                          }
                        }""")
                .variable("id", questionId)
                .execute()
                .path("updateMultipleChoiceQuestion.question.choices[*].label").entityList(String.class)
                .containsExactly("Yes", "No")
                .path("updateMultipleChoiceQuestion.question.correctChoice.label").entity(String.class).isEqualTo("Yes");
    }

    @Nested
    class ExpectedErrorsAreTypedPayloadMembers {

        @Test
        void blankTitleIsAValidationError() {
            admin.document("""
                            mutation {
                              createQuiz(input: { title: "   " }) {
                                __typename
                                ... on ValidationError { violations { field message } }
                              }
                            }""")
                    .execute()
                    .path("createQuiz.__typename").entity(String.class).isEqualTo("ValidationError")
                    .path("createQuiz.violations[0].field").entityList(String.class).containsExactly("title");
        }

        @Test
        void crossFieldChoiceRulesAreAllReportedTogether() {
            var roundId = addRound(createQuiz("Bad choices"), "Round");

            admin.document("""
                            mutation($roundId: ID!) {
                              addMultipleChoiceQuestion(input: {
                                roundId: $roundId, prompt: "Q", choices: ["Yes", "yes"], correctIndex: 5
                              }) {
                                __typename
                                ... on ValidationError { violations { field } }
                              }
                            }""")
                    .variable("roundId", roundId)
                    .execute()
                    .path("addMultipleChoiceQuestion.__typename").entity(String.class).isEqualTo("ValidationError")
                    .path("addMultipleChoiceQuestion.violations[*].field[0]").entityList(String.class)
                    .satisfies(fields -> assertThat(fields).containsExactlyInAnyOrder("correctIndex", "choices"));
        }

        @Test
        void unknownQuizIsANotFoundError() {
            admin.document("""
                            mutation {
                              addRound(input: { quizId: "999999", title: "Lost" }) {
                                __typename
                                ... on NotFoundError { resourceType id message }
                              }
                            }""")
                    .execute()
                    .path("addRound.__typename").entity(String.class).isEqualTo("NotFoundError")
                    .path("addRound.resourceType").entity(String.class).isEqualTo("Quiz")
                    .path("addRound.id").entity(String.class).isEqualTo("999999");
        }

        @Test
        void updatingAQuestionAsTheWrongKindIsANotFoundError() {
            var roundId = addRound(createQuiz("Wrong kind"), "Round");
            var multipleChoiceId = addMultipleChoiceQuestion(roundId, "Q", List.of("A", "B"), 0);

            admin.document("""
                            mutation($id: ID!) {
                              updateFreeTextQuestion(input: { questionId: $id, prompt: "New" }) {
                                __typename
                                ... on NotFoundError { resourceType }
                              }
                            }""")
                    .variable("id", multipleChoiceId)
                    .execute()
                    .path("updateFreeTextQuestion.__typename").entity(String.class).isEqualTo("NotFoundError")
                    .path("updateFreeTextQuestion.resourceType").entity(String.class).isEqualTo("FreeTextQuestion");
        }

        @Test
        void updatingAFreeTextQuestionAsMultipleChoiceIsANotFoundError() {
            var roundId = addRound(createQuiz("Wrong kind MC"), "Round");
            var freeTextId = addFreeTextQuestion(roundId, "Q", List.of("A"));

            admin.document("""
                            mutation($id: ID!) {
                              updateMultipleChoiceQuestion(input: { questionId: $id, prompt: "New" }) {
                                __typename
                                ... on NotFoundError { resourceType id }
                              }
                            }""")
                    .variable("id", freeTextId)
                    .execute()
                    .path("updateMultipleChoiceQuestion.__typename").entity(String.class).isEqualTo("NotFoundError")
                    .path("updateMultipleChoiceQuestion.resourceType").entity(String.class)
                    .isEqualTo("MultipleChoiceQuestion")
                    .path("updateMultipleChoiceQuestion.id").entity(String.class).isEqualTo(freeTextId);
        }

        /** The README edge case: the stored correctIndex no longer fits the new, shorter list. */
        @Test
        void shrinkingChoicesBelowTheStoredCorrectIndexIsAValidationErrorAndSavesNothing() {
            var quizId = createQuiz("Shrinking choices");
            var roundId = addRound(quizId, "Round");
            var questionId = addMultipleChoiceQuestion(roundId, "Q", List.of("A", "B", "C", "D"), 3);

            admin.document("""
                            mutation($id: ID!) {
                              updateMultipleChoiceQuestion(input: { questionId: $id, choices: ["A", "B"] }) {
                                __typename
                                ... on ValidationError { violations { field message } }
                              }
                            }""")
                    .variable("id", questionId)
                    .execute()
                    .path("updateMultipleChoiceQuestion.__typename").entity(String.class).isEqualTo("ValidationError")
                    .path("updateMultipleChoiceQuestion.violations[*].field[0]").entityList(String.class)
                    .containsExactly("correctIndex")
                    .path("updateMultipleChoiceQuestion.violations[0].message").entity(String.class)
                    .isEqualTo("must be between 0 and 1");

            admin.document("""
                            query($id: ID!) {
                              quiz(id: $id) { rounds { questions { ... on MultipleChoiceQuestion { choices { label } } } } }
                            }""")
                    .variable("id", quizId)
                    .execute()
                    .path("quiz.rounds[0].questions[0].choices[*].label").entityList(String.class)
                    .containsExactly("A", "B", "C", "D");
        }

        /** A malformed list is reported once, without a knock-on "must be between 0 and 0". */
        @Test
        void malformedChoicesSkipTheCrossFieldCheck() {
            var roundId = addRound(createQuiz("One choice"), "Round");
            var questionId = addMultipleChoiceQuestion(roundId, "Q", List.of("A", "B"), 1);

            admin.document("""
                            mutation($id: ID!) {
                              updateMultipleChoiceQuestion(input: { questionId: $id, choices: ["Only"] }) {
                                __typename
                                ... on ValidationError { violations { field } }
                              }
                            }""")
                    .variable("id", questionId)
                    .execute()
                    .path("updateMultipleChoiceQuestion.__typename").entity(String.class).isEqualTo("ValidationError")
                    .path("updateMultipleChoiceQuestion.violations[*].field[0]").entityList(String.class)
                    .containsExactly("choices");
        }
    }

    @Nested
    class AuthorisationFailuresAreTopLevelErrors {

        @Test
        void anonymousCallerIsUnauthorised() {
            anonymous.document("{ quizzes { id } }")
                    .execute()
                    .errors()
                    .expect(error -> error.getErrorType() == ErrorType.UNAUTHORIZED)
                    .verify();
        }

        @Test
        void wrongAdminKeyIsTreatedAsAnonymous() {
            anonymous.mutate().header(HttpHeaders.AUTHORIZATION, "Bearer not-the-key").build()
                    .document("""
                            mutation { createQuiz(input: { title: "Nope" }) { __typename } }""")
                    .execute()
                    .errors()
                    .expect(error -> error.getErrorType() == ErrorType.UNAUTHORIZED)
                    .verify();
        }

        @Test
        void publicFieldsStillWorkWithoutAuthentication() {
            anonymous.document("{ apiVersion }").execute()
                    .path("apiVersion").entity(String.class).satisfies(version -> assertThat(version).isNotBlank());
        }
    }

    // ---- helpers: each runs a mutation and returns the new object's ID --------------------

    private String createQuiz(String title) {
        return createQuiz(title, null);
    }

    private String createQuiz(String title, String description) {
        var input = new HashMap<String, Object>();
        input.put("title", title);
        input.put("description", description);
        return admin.document("""
                        mutation($input: CreateQuizInput!) {
                          createQuiz(input: $input) { ... on CreateQuizSuccess { quiz { id } } }
                        }""")
                .variable("input", input)
                .execute()
                .path("createQuiz.quiz.id").entity(String.class).get();
    }

    private String addRound(String quizId, String title) {
        return admin.document("""
                        mutation($quizId: ID!, $title: String!) {
                          addRound(input: { quizId: $quizId, title: $title }) { ... on AddRoundSuccess { round { id } } }
                        }""")
                .variable("quizId", quizId)
                .variable("title", title)
                .execute()
                .path("addRound.round.id").entity(String.class).get();
    }

    private String addMultipleChoiceQuestion(String roundId, String prompt, List<String> choices, int correctIndex) {
        return admin.document("""
                        mutation($input: AddMultipleChoiceQuestionInput!) {
                          addMultipleChoiceQuestion(input: $input) {
                            ... on AddMultipleChoiceQuestionSuccess { question { id } }
                          }
                        }""")
                .variable("input", Map.of("roundId", roundId, "prompt", prompt, "points", 2,
                        "choices", choices, "correctIndex", correctIndex))
                .execute()
                .path("addMultipleChoiceQuestion.question.id").entity(String.class).get();
    }

    private String addFreeTextQuestion(String roundId, String prompt, List<String> acceptedAnswers) {
        return admin.document("""
                        mutation($input: AddFreeTextQuestionInput!) {
                          addFreeTextQuestion(input: $input) { ... on AddFreeTextQuestionSuccess { question { id } } }
                        }""")
                .variable("input", Map.of("roundId", roundId, "prompt", prompt, "acceptedAnswers", acceptedAnswers))
                .execute()
                .path("addFreeTextQuestion.question.id").entity(String.class).get();
    }
}
