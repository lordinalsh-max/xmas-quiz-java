package dev.xmasquiz;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

/**
 * End-to-end smoke test: full application context and a real Postgres (Testcontainers),
 * with Flyway applied, then a GraphQL query sent over HTTP to /graphql through the
 * security filter chain.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class XmasQuizJavaApplicationTests {

    @Autowired
    HttpGraphQlTester graphQlTester;

    @Test
    void apiVersionQueryIsServedOverHttp() {
        graphQlTester.document("{ apiVersion }")
                .execute()
                .path("apiVersion").entity(String.class).isEqualTo("0.1.0");
    }
}
