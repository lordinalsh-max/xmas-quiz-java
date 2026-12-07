import { useEffect, useState } from 'react';
import { useSubscription } from '@apollo/client';
import { GameEventsSubscription } from './operations';

/** Seconds left until the server's deadline, ticking every 250 ms. */
export function Countdown({ deadline }: { deadline: string | null | undefined }) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 250);
    return () => clearInterval(timer);
  }, []);
  if (!deadline) return null;
  const seconds = Math.max(0, Math.ceil((Date.parse(deadline) - now) / 1000));
  return <div className={`countdown ${seconds <= 5 ? 'urgent' : ''}`} aria-live="polite">⏱ {seconds}s</div>;
}

/**
 * Follows the game's events over the WebSocket and calls `onEvent` for each one. Events mean
 * "something changed", so callers simply refetch their query (over HTTP, with their token).
 */
export function useGameEvents(gameId: string, onEvent: () => void) {
  useSubscription(GameEventsSubscription, {
    variables: { gameId },
    onData: () => onEvent(),
  });
}

export function Leaderboard({ entries, highlightPlayerId }: {
  entries: ReadonlyArray<{ rank: number; score: number; player: { id: string; displayName: string } }>;
  highlightPlayerId?: string;
}) {
  if (entries.length === 0) return <p className="muted">No players yet.</p>;
  return (
    <ol className="leaderboard">
      {entries.map((entry) => (
        <li key={entry.player.id} className={entry.player.id === highlightPlayerId ? 'me' : undefined}>
          <span className="rank">{medal(entry.rank)}</span>
          <span className="name">{entry.player.displayName}</span>
          <span className="score">{entry.score}</span>
        </li>
      ))}
    </ol>
  );
}

function medal(rank: number) {
  return rank === 1 ? '🥇' : rank === 2 ? '🥈' : rank === 3 ? '🥉' : `${rank}.`;
}

export function ErrorNote({ message }: { message?: string | null }) {
  return message ? <p className="error" role="alert">{message}</p> : null;
}

/** Reads `message` from a payload's error member, or returns null for a success member. */
export function payloadError(payload: { __typename: string } & { message?: string }): string | null {
  return payload.__typename.endsWith('Success') ? null : payload.message ?? 'Something went wrong';
}
