import { useMemo, useState, type FormEvent, type ReactNode } from 'react';
import { ApolloProvider, useMutation, useQuery } from '@apollo/client';
import { Link, useNavigate } from 'react-router-dom';
import { createApolloClient } from '../apollo';
import { tokens } from '../tokens';
import { CreateQuizMutation, QuizzesQuery } from '../operations';
import { ErrorNote, payloadError } from '../components';

/** Quiz list for the admin. Asks for the admin key first and keeps it on this device. */
export function AdminPage() {
  const [adminKey, setAdminKey] = useState(tokens.admin());
  if (!adminKey) return <AdminKeyForm onSave={(key) => { tokens.setAdmin(key); setAdminKey(key); }} />;
  return <AdminArea adminKey={adminKey} onSignOut={() => { tokens.clearAdmin(); setAdminKey(null); }} />;
}

export function AdminArea({ adminKey, onSignOut, children }: {
  adminKey: string; onSignOut?: () => void; children?: ReactNode;
}) {
  const client = useMemo(() => createApolloClient(adminKey), [adminKey]);
  return <ApolloProvider client={client}>{children ?? <QuizList onSignOut={onSignOut} />}</ApolloProvider>;
}

function AdminKeyForm({ onSave }: { onSave: (key: string) => void }) {
  const [key, setKey] = useState('');
  return (
    <form className="card narrow" onSubmit={(e) => { e.preventDefault(); if (key.trim()) onSave(key.trim()); }}>
      <h2>Quiz master sign-in</h2>
      <label>Admin key
        <input type="password" value={key} onChange={(e) => setKey(e.target.value)} autoFocus />
      </label>
      <p className="muted small">Locally it's <code>dev-admin-key-change-me</code>.</p>
      <button className="button primary" type="submit">Continue</button>
    </form>
  );
}

function QuizList({ onSignOut }: { onSignOut?: () => void }) {
  const { data, loading, error } = useQuery(QuizzesQuery);
  const [createQuiz, { loading: creating }] = useMutation(CreateQuizMutation, { refetchQueries: [QuizzesQuery] });
  const [title, setTitle] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  const navigate = useNavigate();

  async function onCreate(e: FormEvent) {
    e.preventDefault();
    const result = await createQuiz({ variables: { input: { title } } });
    const payload = result.data?.createQuiz;
    if (payload?.__typename === 'CreateQuizSuccess') navigate(`/admin/quiz/${payload.quiz.id}`);
    else setProblem(payload ? payloadError(payload) : 'Something went wrong');
  }

  if (error) {
    return (
      <div className="card">
        <ErrorNote message={error.message.includes('nauthori') ? 'That admin key was rejected.' : error.message} />
        <button className="button" onClick={onSignOut}>Try another key</button>
      </div>
    );
  }

  return (
    <section>
      <div className="row spread">
        <h2>Your quizzes</h2>
        <button className="button small" onClick={onSignOut}>Sign out</button>
      </div>
      {loading && !data && <p className="muted">Loading…</p>}
      <ul className="list">
        {data?.quizzes.map((quiz) => (
          <li key={quiz.id} className="card row spread">
            <div>
              <strong>{quiz.title}</strong>
              <div className="muted small">{quiz.questionCount} questions</div>
            </div>
            <Link className="button" to={`/admin/quiz/${quiz.id}`}>Open</Link>
          </li>
        ))}
      </ul>
      <form className="card row" onSubmit={onCreate}>
        <input placeholder="New quiz title, e.g. Christmas 2026" value={title} onChange={(e) => setTitle(e.target.value)} />
        <button className="button primary" disabled={creating || !title.trim()}>Create</button>
      </form>
      <ErrorNote message={problem} />
    </section>
  );
}
