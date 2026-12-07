import { Link, Route, Routes } from 'react-router-dom';
import { AdminPage } from './pages/AdminPage';
import { QuizEditorPage } from './pages/QuizEditorPage';
import { HostPage } from './pages/HostPage';
import { JoinPage } from './pages/JoinPage';
import { PlayPage } from './pages/PlayPage';
import { BoardPage } from './pages/BoardPage';

export function App() {
  return (
    <div className="app">
      <header className="topbar">
        <Link to="/" className="brand">🎄 Xmas Quiz</Link>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/admin" element={<AdminPage />} />
          <Route path="/admin/quiz/:quizId" element={<QuizEditorPage />} />
          <Route path="/host/:gameId" element={<HostPage />} />
          <Route path="/join" element={<JoinPage />} />
          <Route path="/join/:code" element={<JoinPage />} />
          <Route path="/play/:gameId" element={<PlayPage />} />
          <Route path="/board/:gameId" element={<BoardPage />} />
          <Route path="*" element={<p className="card">Page not found. <Link to="/">Go home</Link></p>} />
        </Routes>
      </main>
      <Snow />
    </div>
  );
}

function HomePage() {
  return (
    <section className="home">
      <h1>Ho ho ho! 🎅</h1>
      <p className="lead">The family Christmas quiz. Grab your phone and join in.</p>
      <div className="home-actions">
        <Link to="/join" className="button big primary">Join a game</Link>
        <Link to="/admin" className="button big">Host a quiz</Link>
      </div>
    </section>
  );
}

/** Decorative falling snow, pure CSS. Hidden from screen readers and when motion is reduced. */
function Snow() {
  return (
    <div className="snow" aria-hidden="true">
      {Array.from({ length: 24 }, (_, i) => (
        <span key={i} style={{ left: `${(i * 37) % 100}%`, animationDelay: `${(i * 0.7) % 9}s`, animationDuration: `${8 + (i % 5) * 2}s` }}>❄</span>
      ))}
    </div>
  );
}
