import { ApolloClient, HttpLink, InMemoryCache, split } from '@apollo/client';
import { GraphQLWsLink } from '@apollo/client/link/subscriptions';
import { getMainDefinition } from '@apollo/client/utilities';
import { createClient } from 'graphql-ws';

/**
 * One Apollo client per token: the admin key, a host token or a player token.
 * Queries and mutations go over HTTP with an `Authorization` header. Subscriptions go over
 * a WebSocket (graphql-transport-ws), where browsers can't set headers, so the token goes in
 * the `connection_init` payload instead.
 */
export function createApolloClient(token?: string | null) {
  const authHeader = token ? { Authorization: `Bearer ${token}` } : undefined;

  const http = new HttpLink({ uri: '/graphql', headers: authHeader });

  const wsUrl = `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/graphql`;
  const ws = new GraphQLWsLink(
    createClient({ url: wsUrl, connectionParams: authHeader ?? {}, retryAttempts: Infinity, shouldRetry: () => true }),
  );

  const link = split(
    ({ query }) => {
      const definition = getMainDefinition(query);
      return definition.kind === 'OperationDefinition' && definition.operation === 'subscription';
    },
    ws,
    http,
  );

  return new ApolloClient({
    link,
    cache: new InMemoryCache({
      typePolicies: {
        // Lists returned by the server replace what's cached rather than being merged.
        Game: { fields: { players: { merge: false }, leaderboard: { merge: false }, answers: { merge: false } } },
        Quiz: { fields: { rounds: { merge: false } } },
        Round: { fields: { questions: { merge: false } } },
        // Leaderboard entries have no ID of their own.
        LeaderboardEntry: { keyFields: false },
      },
    }),
    defaultOptions: { watchQuery: { fetchPolicy: 'cache-and-network' } },
  });
}
