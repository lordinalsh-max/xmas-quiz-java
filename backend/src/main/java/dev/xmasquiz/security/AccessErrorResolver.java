package dev.xmasquiz.security;

import dev.xmasquiz.common.InvalidArgumentException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.execution.SubscriptionExceptionResolver;
import org.springframework.graphql.execution.SubscriptionExceptionResolverAdapter;

/**
 * Maps {@link CallerNotAllowedException} and {@link InvalidArgumentException} to classified
 * GraphQL errors. Without a resolver,
 * any exception from a resolver becomes a generic {@code INTERNAL_ERROR} with no detail, which
 * is the safe default for unexpected faults.
 * <p>
 * Subscriptions need their own resolver: an exception from a subscription resolver ends the
 * stream, and Spring for GraphQL hands it to {@link SubscriptionExceptionResolver}s, not to
 * the data fetcher ones.
 */
@Configuration
class AccessErrorResolver {

    @Bean
    DataFetcherExceptionResolverAdapter accessDataFetcherExceptionResolver() {
        return new DataFetcherExceptionResolverAdapter() {
            @Override
            protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
                return switch (ex) {
                    case CallerNotAllowedException denied ->
                            GraphqlErrorBuilder.newError(env).errorType(denied.errorType()).message(denied.getMessage()).build();
                    case InvalidArgumentException invalid ->
                            GraphqlErrorBuilder.newError(env).errorType(ErrorType.BAD_REQUEST).message(invalid.getMessage()).build();
                    default -> null;   // not ours: let the next resolver (or the default) handle it
                };
            }
        };
    }

    @Bean
    SubscriptionExceptionResolver accessSubscriptionExceptionResolver() {
        return new SubscriptionExceptionResolverAdapter() {
            @Override
            protected GraphQLError resolveToSingleError(Throwable ex) {
                return ex instanceof CallerNotAllowedException denied
                        ? GraphqlErrorBuilder.newError().errorType(denied.errorType()).message(denied.getMessage()).build()
                        : null;
            }
        };
    }
}
