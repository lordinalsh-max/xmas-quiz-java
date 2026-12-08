package dev.xmasquiz;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.schema.DataFetcher;
import graphql.schema.FieldCoordinates;
import graphql.schema.GraphQLObjectType;
import graphql.schema.GraphQLSchema;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.execution.SchemaMappingInspector;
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

    @Autowired
    GraphQlSource graphQlSource;

    @Test
    void apiVersionQueryIsServedOverHttp() {
        graphQlTester.document("{ apiVersion }")
                .execute()
                .path("apiVersion").entity(String.class).isEqualTo("0.1.0");
    }

    /**
     * Every schema field must have a resolver: a controller method, or a property on the Java
     * type the parent field returns. Spring logs the same report at startup but doesn't fail.
     * This runs against the full context, because {@code @GraphQlTest} slices load only some
     * controllers on purpose.
     */
    @Test
    void everySchemaFieldHasAResolver() {
        GraphQLSchema schema = graphQlSource.schema();
        var registry = schema.getCodeRegistry();
        Map<String, Map<String, DataFetcher>> fetchers = new HashMap<>();
        for (var type : schema.getAllTypesAsList()) {
            if (type instanceof GraphQLObjectType objectType && !objectType.getName().startsWith("__")) {
                for (var field : objectType.getFieldDefinitions()) {
                    var coordinates = FieldCoordinates.coordinates(objectType, field);
                    if (registry.hasDataFetcher(coordinates)) {
                        fetchers.computeIfAbsent(objectType.getName(), name -> new HashMap<>())
                                .put(field.getName(), registry.getDataFetcher(coordinates, field));
                    }
                }
            }
        }

        var report = SchemaMappingInspector.inspect(schema, fetchers);

        assertThat(report.unmappedFields()).as(report.toString()).isEmpty();
        assertThat(report.unmappedRegistrations()).as(report.toString()).isEmpty();
        assertThat(report.unmappedArguments()).as(report.toString()).isEmpty();
    }
}
