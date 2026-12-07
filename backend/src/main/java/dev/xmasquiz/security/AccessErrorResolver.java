package dev.xmasquiz.security;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.SubscriptionExceptionResolver;
import org.springframework.graphql.execution.SubscriptionExceptionResolverAdapter;

/**
 * Maps {@link CallerNotAllowedException} to a classified GraphQL error. Without a resolver,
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
                return ex instanceof CallerNotAllowedException denied
                        ? GraphqlErrorBuilder.newError(env).errorType(denied.errorType()).message(denied.getMessage()).build()
                        : null;   // not ours: let the next resolver (or the default) handle it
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
