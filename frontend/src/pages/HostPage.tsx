import { useMemo, useState } from 'react';
import { ApolloProvider, useMutation, useQuery } from '@apollo/client';
import { Link, useParams } from 'react-router-dom';
import { createApolloClient } from '../apollo';
import { tokens } from '../tokens';
import type { HostGameQuery as HostGameQueryResult } from '../gql/graphql';
import { Countdown, ErrorNote, Leaderboard, payloadError, useGameEvents } from '../components';
import {
  CloseQuestionMutation,
  FinishGameMutation,
  HostGameQuery,
  OpenNextQuestionMutation,
  OverrideMarkMutation,
} from '../operations';

/** The host's console: lobby, question controls, marking and the leaderboard. */
export function HostPage() {
  const { gameId = '' } = useParams();
  const hostToken = tokens.host(gameId);
  const client = useMemo(() => createApolloClient(hostToken), [hostToken]);
  if (!hostToken) {
    return <p className="card">This device isn't the host of game {gameId}. The host token is only kept on the device that started it.</p>;
  }
  return <ApolloProvider client={client}><HostConsole gameId={gameId} /></ApolloProvider>;
}

function HostConsole({ gameId }: { gameId: string }) {
  const { data, error, refetch } = useQuery(HostGameQuery, { variables: { id: gameId } });
  useGameEvents(gameId, () => void refetch());
  const [problem, setProblem] = useState<string | null>(null);
  const control = { variables: { input: { gameId } } };
  const [openNext] = useMutation(OpenNextQuestionMutation, control);
  const [close] = useMutation(CloseQuestionMutation, control);
  const [finish] = useMutation(FinishGameMutation, control);

  if (error) return <ErrorNote message={error.message} />;
  const game = data?.game;
  if (!game) return <p className="muted">Loading…</p>;

  /** Runs a host control and shows its error member, if it returned one. */
  async function run(action: () => Promise<{ data?: unknown }>) {
    const result = await action();
    const data = result.data as Record<string, { __typename: string; message?: string }> | null | undefined;
    const payload = data && Object.values(data)[0];
    setProblem(payload ? payloadError(payload) : null);
    await refetch();
  }

  const joinUrl = `${location.origin}/join/${game.joinCode}`;
  const isLastQuestion = game.questionNumber >= game.questionCount;
  const question = game.currentQuestion;

  return (
    <section className="host">
      <div className="row spread">
        <h2>{game.quizTitle}</h2>
        <Link className="button small" to={`/board/${game.id}`} target="_blank">📺 TV leaderboard</Link>
      </div>

      <div className="card join-banner">
        <div>Join at <strong>{location.host}/join</strong> with code</div>
        <div className="join-code">{game.joinCode}</div>
        <div className="muted small">or open <a href={joinUrl}>{joinUrl}</a> · {game.players.length} {game.players.length === 1 ? 'player' : 'players'}</div>
      </div>

      <div className="card">
        <div className="row spread">
          <strong>{statusLabel(game.status)}{game.questionNumber > 0 && ` · Question ${game.questionNumber} of ${game.questionCount}`}</strong>
          {game.status === 'QUESTION_OPEN' && <Countdown deadline={game.questionDeadline} />}
        </div>

        {question && (
          <div className="question-view">
            <p className="prompt">{question.prompt}</p>
            {question.__typename === 'MultipleChoiceQuestion' && (
              <ul className="choices static">
                {question.choices.map((c) => (
                  <li key={c.id} className={c.id === question.correctChoice?.id ? 'correct' : ''}>{c.label}</li>
                ))}
              </ul>
            )}
            {question.__typename === 'FreeTextQuestion' && <p className="small">Accepts: {question.acceptedAnswers?.join(', ')}</p>}
            {game.status === 'QUESTION_OPEN' && <p className="muted">{game.answerCount} of {game.players.length} answered</p>}
          </div>
        )}

        <div className="row controls">
          {(game.status === 'LOBBY' || game.status === 'QUESTION_CLOSED') && !isLastQuestion && (
            <button className="button primary big" onClick={() => run(openNext)}>
              {game.status === 'LOBBY' ? '▶ Start: first question' : '▶ Next question'}
            </button>
          )}
          {game.status === 'QUESTION_OPEN' && <button className="button big" onClick={() => run(close)}>⏹ Close question</button>}
          {game.status !== 'FINISHED' && (
            <button className={`button ${isLastQuestion && game.status === 'QUESTION_CLOSED' ? 'primary big' : 'small'}`}
                    onClick={() => run(finish)}>🏁 Finish game</button>
          )}
        </div>
        <ErrorNote message={problem} />
      </div>

      {game.status !== 'LOBBY' && game.answers && game.answers.length > 0 && (
        <div className="card">
          <h3>Answers</h3>
          <table className="answers">
            <tbody>
              {game.answers.map((answer) => (
                <AnswerRow key={answer.id} answer={answer} canMark={game.status !== 'QUESTION_OPEN'} />
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="card">
        <h3>{game.status === 'FINISHED' ? '🏆 Final scores' : 'Leaderboard'}</h3>
        <Leaderboard entries={game.leaderboard} />
      </div>
    </section>
  );
}

type HostAnswer = NonNullable<NonNullable<HostGameQueryResult['game']>['answers']>[number];

/** One answer, with buttons for the host to award full or zero points. */
function AnswerRow({ answer, canMark }: { answer: HostAnswer; canMark: boolean }) {
  const [overrideMark, { loading }] = useMutation(OverrideMarkMutation);
  const max = answer.question.points;
  const mark = (points: number) => overrideMark({ variables: { input: { answerId: answer.id, awardedPoints: points } } });
  return (
    <tr className={answer.awardedPoints > 0 ? 'right' : 'wrong'}>
      <td>{answer.player.displayName}</td>
      <td>{answer.choice?.label ?? answer.text}</td>
      <td>{answer.awardedPoints > 0 ? '✅' : '❌'} {answer.awardedPoints}{answer.markedBy === 'HOST' && ' (host)'}</td>
      <td>
        {canMark && (answer.awardedPoints > 0
          ? <button className="button small" disabled={loading} onClick={() => mark(0)}>Mark wrong</button>
          : <button className="button small" disabled={loading} onClick={() => mark(max)}>Mark right</button>)}
      </td>
    </tr>
  );
}

function statusLabel(status: string) {
  switch (status) {
    case 'LOBBY': return '🛋 Waiting for players';
    case 'QUESTION_OPEN': return '❓ Question open';
    case 'QUESTION_CLOSED': return '✋ Question closed';
    default: return '🏁 Finished';
  }
}
