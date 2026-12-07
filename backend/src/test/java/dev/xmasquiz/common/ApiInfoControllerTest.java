package dev.xmasquiz.common;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest;
import org.springframework.graphql.test.tester.GraphQlTester;

/**
 * Slice test: {@code @GraphQlTest} loads only the GraphQL layer (schema plus this controller).
 * There is no web server, database or security, so it runs in milliseconds. This is the
 * pattern for resolver tests from Phase 1 onwards, with services mocked using @MockitoBean.
 */
@GraphQlTest(ApiInfoController.class)
class ApiInfoControllerTest {

    @Autowired
    GraphQlTester graphQlTester;

    @Test
    void returnsApiVersion() {
        graphQlTester.document("{ apiVersion }")
                .execute()
                .path("apiVersion").entity(String.class).isEqualTo(ApiInfoController.API_VERSION);
    }
}
