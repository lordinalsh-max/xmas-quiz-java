import { useMemo } from 'react';
import { ApolloProvider, useSubscription } from '@apollo/client';
import { useParams } from 'react-router-dom';
import { createApolloClient } from '../apollo';
import { Leaderboard } from '../components';
import { LeaderboardSubscription } from '../operations';

/** Big-screen leaderboard for the TV. Public, so it needs no token: just the subscription. */
export function BoardPage() {
  const { gameId = '' } = useParams();
  const client = useMemo(() => createApolloClient(null), []);
  return <ApolloProvider client={client}><Board gameId={gameId} /></ApolloProvider>;
}

function Board({ gameId }: { gameId: string }) {
  const { data, error } = useSubscription(LeaderboardSubscription, { variables: { gameId } });
  return (
    <section className="board">
      <h1>🎄 Leaderboard 🎄</h1>
      {error && <p className="error">{error.message}</p>}
      {data ? <Leaderboard entries={data.leaderboard} /> : <p className="muted">Connecting…</p>}
    </section>
  );
}
