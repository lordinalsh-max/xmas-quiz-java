package dev.xmasquiz.common;

import dev.xmasquiz.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

/** Over-deep and over-complex queries are rejected before anything runs. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@Import(TestcontainersConfiguration.class)
class QueryLimitsTest {

    @Autowired
    HttpGraphQlTester anonymous;

    @Test
    void tooDeepIsRejected() {
        // Introspection types nest without limit: type { ofType { ofType { ... } } }
        var query = "{ __schema { types { fields { type " + "{ ofType ".repeat(20) + "{ name }" + " }".repeat(20) + " } } } }";
        anonymous.document(query).execute()
                .errors().expect(error -> error.getMessage().contains("depth")).verify();
    }

    @Test
    void tooComplexIsRejected() {
        var query = new StringBuilder("{");
        for (int i = 0; i < 600; i++) {
            query.append(" a").append(i).append(": apiVersion");
        }
        anonymous.document(query.append(" }").toString()).execute()
                .errors().expect(error -> error.getMessage().contains("complexity")).verify();
    }

    @Test
    void aNormalIntrospectionQueryIsAllowed() {
        // GraphiQL and codegen tools send this kind of query: it must stay under the limits.
        anonymous.document("""
                        { __schema { types { name fields { name type { name ofType { name ofType { name ofType { name } } } } } } } }""")
                .execute()
                .path("__schema.types").entityList(Object.class).hasSizeGreaterThan(10);
    }
}
