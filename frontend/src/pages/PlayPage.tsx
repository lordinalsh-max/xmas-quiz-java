import { useMemo, useState, type FormEvent } from 'react';
import { ApolloProvider, useMutation, useQuery } from '@apollo/client';
import { Link, useParams } from 'react-router-dom';
import { createApolloClient } from '../apollo';
import { tokens } from '../tokens';
import { Countdown, ErrorNote, Leaderboard, payloadError, useGameEvents } from '../components';
import { PlayerGameQuery, SubmitAnswerMutation } from '../operations';

/** The player's phone: waits in the lobby, answers questions, sees the reveal and the scores. */
export function PlayPage() {
  const { gameId = '' } = useParams();
  const playerToken = tokens.player(gameId);
  const client = useMemo(() => createApolloClient(playerToken), [playerToken]);
  if (!playerToken) return <p className="card">You haven't joined this game. <Link to="/join">Join with a code</Link></p>;
  return <ApolloProvider client={client}><PlayerView gameId={gameId} /></ApolloProvider>;
}

function PlayerView({ gameId }: { gameId: string }) {
  const { data, error, refetch } = useQuery(PlayerGameQuery, { variables: { id: gameId } });
  useGameEvents(gameId, () => void refetch());
  const [submit, { loading }] = useMutation(SubmitAnswerMutation);
  const [text, setText] = useState('');
  const [problem, setProblem] = useState<string | null>(null);

  if (error) return <ErrorNote message={error.message} />;
  const game = data?.game;
  if (!game) return <p className="muted">Loading…</p>;
  const question = game.currentQuestion;
  const answered = game.myAnswer;

  async function send(input: { choiceId?: string; text?: string }) {
    if (!question) return;
    const result = await submit({ variables: { input: { questionId: question.id, ...input } } });
    const payload = result.data?.submitAnswer;
    setProblem(payload ? payloadError(payload) : 'Something went wrong');
    setText('');
    await refetch();
  }

  function onText(e: FormEvent) {
    e.preventDefault();
    if (text.trim()) void send({ text });
  }

  return (
    <section className="play">
      <p className="muted small">{game.quizTitle}{game.questionNumber > 0 && ` · Question ${game.questionNumber} of ${game.questionCount}`}</p>

      {game.status === 'LOBBY' && (
        <div className="card center">
          <h2>You're in! 🎉</h2>
          <p>Waiting for the quiz master to start…</p>
        </div>
      )}

      {question && game.status !== 'LOBBY' && game.status !== 'FINISHED' && (
        <div className="card">
          <div className="row spread">
            <span className="muted small">{question.points} pt</span>
            {game.status === 'QUESTION_OPEN' && <Countdown deadline={game.questionDeadline} />}
          </div>
          <p className="prompt">{question.prompt}</p>

          {game.status === 'QUESTION_OPEN' && !answered && question.__typename === 'MultipleChoiceQuestion' && (
            <div className="choices">
              {question.choices.map((choice, i) => (
                <button key={choice.id} className={`choice c${i}`} disabled={loading} onClick={() => send({ choiceId: choice.id })}>
                  {choice.label}
                </button>
              ))}
            </div>
          )}
          {game.status === 'QUESTION_OPEN' && !answered && question.__typename === 'FreeTextQuestion' && (
            <form className="row" onSubmit={onText}>
              <input className="grow" value={text} onChange={(e) => setText(e.target.value)} placeholder="Your answer" autoFocus maxLength={200} />
              <button className="button primary" disabled={loading || !text.trim()}>Send</button>
            </form>
          )}
          {game.status === 'QUESTION_OPEN' && answered && (
            <p className="center">🔒 Locked in: <strong>{answered.choice?.label ?? answered.text}</strong></p>
          )}
          {game.status === 'QUESTION_CLOSED' && (
            <div className="center reveal">
              <p>The answer was <strong>{game.revealedAnswer}</strong></p>
              {answered
                ? <p className="big-emoji">{answered.awardedPoints > 0 ? `✅ +${answered.awardedPoints}` : '❌ No points'}</p>
                : <p className="muted">You didn't answer in time</p>}
            </div>
          )}
          <ErrorNote message={problem} />
        </div>
      )}

      {(game.status === 'QUESTION_CLOSED' || game.status === 'FINISHED') && (
        <div className="card">
          <h3>{game.status === 'FINISHED' ? '🏆 Final scores' : 'Scores'}</h3>
          <Leaderboard entries={game.leaderboard} />
        </div>
      )}
    </section>
  );
}
