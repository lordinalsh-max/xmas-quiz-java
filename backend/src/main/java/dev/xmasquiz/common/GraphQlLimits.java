package dev.xmasquiz.common;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Protects the single GraphQL endpoint from expensive queries. A REST API's cost is fixed per
 * endpoint; a GraphQL client chooses the shape, so the server must bound it:
 * <ul>
 *   <li><b>Depth</b>: nesting levels. The schema has no cycles, but introspection does
 *       ({@code type { ofType { ofType ... } }}), so depth is capped.</li>
 *   <li><b>Complexity</b>: graphql-java scores every selected field (1 each by default) and
 *       rejects the query before running it if the total is too high.</li>
 * </ul>
 * Both are graphql-java {@code Instrumentation}s; Spring Boot registers any such bean.
 * Rejected queries get a top-level error and nothing executes.
 */
@Configuration
class GraphQlLimits {

    @Bean
    MaxQueryDepthInstrumentation maxQueryDepth(@Value("${xmasquiz.graphql.max-depth:20}") int maxDepth) {
        return new MaxQueryDepthInstrumentation(maxDepth);
    }

    @Bean
    MaxQueryComplexityInstrumentation maxQueryComplexity(@Value("${xmasquiz.graphql.max-complexity:500}") int maxComplexity) {
        return new MaxQueryComplexityInstrumentation(maxComplexity);
    }
}
