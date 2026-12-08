package dev.xmasquiz.common;

import graphql.scalars.ExtendedScalars;
import graphql.schema.idl.RuntimeWiring;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.springframework.stereotype.Component;

/**
 * Binds the custom scalars declared in common.graphqls to their Java implementations.
 * {@code DateTime} maps to {@link java.time.OffsetDateTime}. Declared as a
 * {@code @Component} so {@code @GraphQlTest} slice tests pick it up too.
 */
@Component
class ScalarWiring implements RuntimeWiringConfigurer {

    @Override
    public void configure(RuntimeWiring.Builder builder) {
        builder.scalar(ExtendedScalars.DateTime);
    }
}
