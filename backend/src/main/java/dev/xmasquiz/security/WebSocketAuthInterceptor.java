package dev.xmasquiz.security;

import java.util.Map;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.graphql.server.WebSocketGraphQlInterceptor;
import org.springframework.graphql.server.WebSocketGraphQlRequest;
import org.springframework.graphql.server.WebSocketSessionInfo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Authentication for GraphQL over WebSocket.
 * <p>
 * Browsers can't set an {@code Authorization} header on a WebSocket, so graphql-ws clients send
 * the token in the {@code connection_init} payload instead:
 * {@code { "Authorization": "Bearer <token>" }}. It's checked once per connection and stored
 * on the session; each operation on that connection then gets it as a GraphQL context value.
 * An unknown token isn't rejected: like HTTP, the connection continues as anonymous.
 */
@Component
public class WebSocketAuthInterceptor implements WebSocketGraphQlInterceptor {

    public static final String AUTHENTICATION = "xmasquiz.authentication";

    private final TokenAuthenticator authenticator;

    WebSocketAuthInterceptor(TokenAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    public Mono<Object> handleConnectionInitialization(WebSocketSessionInfo session, Map<String, Object> payload) {
        TokenAuthenticator.bearerToken(payload.get("Authorization"))
                .flatMap(authenticator::authenticate)
                .ifPresent(auth -> session.getAttributes().put(AUTHENTICATION, auth));
        return Mono.empty();
    }

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, WebGraphQlInterceptor.Chain chain) {
        if (request instanceof WebSocketGraphQlRequest ws
                && ws.getSessionInfo().getAttributes().get(AUTHENTICATION) instanceof Authentication auth) {
            request.configureExecutionInput((input, builder) -> builder.graphQLContext(Map.of(AUTHENTICATION, auth)).build());
        }
        return chain.next(request);
    }
}
