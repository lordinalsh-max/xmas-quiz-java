import { useState, type FormEvent } from 'react';
import { useMutation, useQuery } from '@apollo/client';
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom';
import { tokens } from '../tokens';
import { AdminArea } from './AdminPage';
import { ErrorNote, payloadError } from '../components';
import {
  AddFreeTextQuestionMutation,
  AddMultipleChoiceQuestionMutation,
  AddRoundMutation,
  CreateGameMutation,
  DeleteQuestionMutation,
  QuizEditorQuery,
} from '../operations';

export function QuizEditorPage() {
  const adminKey = tokens.admin();
  const { quizId = '' } = useParams();
  if (!adminKey) return <Navigate to="/admin" />;
  return <AdminArea adminKey={adminKey}><QuizEditor quizId={quizId} /></AdminArea>;
}

function QuizEditor({ quizId }: { quizId: string }) {
  const { data, loading, error } = useQuery(QuizEditorQuery, { variables: { id: quizId } });
  const refetch = { refetchQueries: [QuizEditorQuery] };
  const [addRound] = useMutation(AddRoundMutation, refetch);
  const [deleteQuestion] = useMutation(DeleteQuestionMutation, refetch);
  const [createGame, { loading: starting }] = useMutation(CreateGameMutation);
  const [roundTitle, setRoundTitle] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  const navigate = useNavigate();

  if (error) return <ErrorNote message={error.message} />;
  if (loading && !data) return <p className="muted">Loading…</p>;
  const quiz = data?.quiz;
  if (!quiz) return <p className="card">Quiz not found. <Link to="/admin">Back</Link></p>;

  async function onAddRound(e: FormEvent) {
    e.preventDefault();
    const result = await addRound({ variables: { input: { quizId, title: roundTitle } } });
    const payload = result.data?.addRound;
    setProblem(payload ? payloadError(payload) : null);
    if (payload?.__typename === 'AddRoundSuccess') setRoundTitle('');
  }

  async function onStartGame() {
    const result = await createGame({ variables: { input: { quizId } } });
    const payload = result.data?.createGame;
    if (payload?.__typename === 'CreateGameSuccess') {
      tokens.setHost(payload.game.id, payload.hostToken);   // shown once: keep it on this device
      navigate(`/host/${payload.game.id}`);
    } else {
      setProblem(payload ? payloadError(payload) : 'Something went wrong');
    }
  }

  return (
    <section>
      <Link to="/admin" className="muted small">← All quizzes</Link>
      <div className="row spread">
        <h2>{quiz.title}</h2>
        <button className="button primary" onClick={onStartGame} disabled={starting || quiz.questionCount === 0}>
          ▶ Start a game
        </button>
      </div>
      <ErrorNote message={problem} />

      {quiz.rounds.map((round) => (
        <div key={round.id} className="card">
          <h3>Round {round.position}: {round.title}</h3>
          <ol className="questions">
            {round.questions.map((question) => (
              <li key={question.id}>
                <div className="row spread">
                  <div>
                    <strong>{question.prompt}</strong>
                    <span className="muted small"> · {question.points} pt · {question.timeLimitSeconds}s</span>
                    {question.__typename === 'MultipleChoiceQuestion' && (
                      <div className="small">
                        {question.choices.map((choice) => (
                          <span key={choice.id} className={`chip ${choice.id === question.correctChoice?.id ? 'correct' : ''}`}>
                            {choice.label}
                          </span>
                        ))}
                      </div>
                    )}
                    {question.__typename === 'FreeTextQuestion' && (
                      <div className="small">Accepts: {question.acceptedAnswers?.join(', ')}</div>
                    )}
                  </div>
                  <button className="button small danger" aria-label="Delete question"
                          onClick={() => deleteQuestion({ variables: { input: { questionId: question.id } } })}>✕</button>
                </div>
              </li>
            ))}
          </ol>
          <AddQuestionForm roundId={round.id} />
        </div>
      ))}

      <form className="card row" onSubmit={onAddRound}>
        <input placeholder="New round, e.g. Christmas Films" value={roundTitle} onChange={(e) => setRoundTitle(e.target.value)} />
        <button className="button" disabled={!roundTitle.trim()}>Add round</button>
      </form>
    </section>
  );
}

function AddQuestionForm({ roundId }: { roundId: string }) {
  const [kind, setKind] = useState<'mc' | 'text'>('mc');
  const [prompt, setPrompt] = useState('');
  const [points, setPoints] = useState(1);
  const [seconds, setSeconds] = useState(30);
  const [choices, setChoices] = useState(['', '', '', '']);
  const [correctIndex, setCorrectIndex] = useState(0);
  const [accepted, setAccepted] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  const refetch = { refetchQueries: [QuizEditorQuery] };
  const [addMc] = useMutation(AddMultipleChoiceQuestionMutation, refetch);
  const [addText] = useMutation(AddFreeTextQuestionMutation, refetch);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    const common = { roundId, prompt, points, timeLimitSeconds: seconds };
    let error: string | null;
    if (kind === 'mc') {
      const filled = choices.map((c) => c.trim()).filter(Boolean);
      const result = await addMc({ variables: { input: { ...common, choices: filled, correctIndex } } });
      const payload = result.data?.addMultipleChoiceQuestion;
      error = payload ? payloadError(payload) : 'Something went wrong';
    } else {
      const acceptedAnswers = accepted.split(',').map((a) => a.trim()).filter(Boolean);
      const result = await addText({ variables: { input: { ...common, acceptedAnswers } } });
      const payload = result.data?.addFreeTextQuestion;
      error = payload ? payloadError(payload) : 'Something went wrong';
    }
    setProblem(error);
    if (!error) {
      setPrompt('');
      setChoices(['', '', '', '']);
      setCorrectIndex(0);
      setAccepted('');
    }
  }

  return (
    <form className="add-question" onSubmit={onSubmit}>
      <div className="row">
        <select value={kind} onChange={(e) => setKind(e.target.value as 'mc' | 'text')} aria-label="Question type">
          <option value="mc">Multiple choice</option>
          <option value="text">Free text</option>
        </select>
        <input className="grow" placeholder="Question" value={prompt} onChange={(e) => setPrompt(e.target.value)} />
      </div>
      {kind === 'mc' ? (
        <div className="choices-editor">
          {choices.map((choice, i) => (
            <label key={i} className="row">
              <input type="radio" name={`correct-${roundId}`} checked={correctIndex === i} onChange={() => setCorrectIndex(i)}
                     aria-label={`Choice ${i + 1} is correct`} />
              <input className="grow" placeholder={`Choice ${i + 1}${i >= 2 ? ' (optional)' : ''}`} value={choice}
                     onChange={(e) => setChoices(choices.map((c, j) => (j === i ? e.target.value : c)))} />
            </label>
          ))}
          <p className="muted small">Tick the correct choice.</p>
        </div>
      ) : (
        <input placeholder="Accepted answers, comma-separated (e.g. Charles Dickens, Dickens)" value={accepted}
               onChange={(e) => setAccepted(e.target.value)} />
      )}
      <div className="row">
        <label className="inline">Points <input type="number" min={1} max={100} value={points} onChange={(e) => setPoints(Number(e.target.value))} /></label>
        <label className="inline">Seconds <input type="number" min={5} max={300} value={seconds} onChange={(e) => setSeconds(Number(e.target.value))} /></label>
        <button className="button" disabled={!prompt.trim()}>Add question</button>
      </div>
      <ErrorNote message={problem} />
    </form>
  );
}
