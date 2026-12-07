import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { ApolloProvider, useLazyQuery, useMutation } from '@apollo/client';
import { useNavigate, useParams } from 'react-router-dom';
import { createApolloClient } from '../apollo';
import { tokens } from '../tokens';
import { ErrorNote, payloadError } from '../components';
import { GameByJoinCodeQuery, JoinGameMutation } from '../operations';

export function JoinPage() {
  const client = useMemo(() => createApolloClient(null), []);
  return <ApolloProvider client={client}><JoinForm /></ApolloProvider>;
}

function JoinForm() {
  const { code: codeFromLink = '' } = useParams();
  const [code, setCode] = useState(codeFromLink.toUpperCase());
  const [name, setName] = useState(localStorage.getItem('xmasquiz.lastName') ?? '');
  const [problem, setProblem] = useState<string | null>(null);
  const [lookup, { data: preview }] = useLazyQuery(GameByJoinCodeQuery);
  const [joinGame, { loading }] = useMutation(JoinGameMutation);
  const navigate = useNavigate();

  // A shared link (/join/XMAS42) arrives with the code filled in: show its quiz straight away.
  useEffect(() => {
    if (codeFromLink.length === 6) void lookup({ variables: { joinCode: codeFromLink.toUpperCase() } });
  }, [codeFromLink, lookup]);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    const result = await joinGame({ variables: { input: { joinCode: code, displayName: name } } });
    const payload = result.data?.joinGame;
    if (payload?.__typename === 'JoinGameSuccess') {
      tokens.setPlayer(payload.game.id, payload.playerToken);
      localStorage.setItem('xmasquiz.lastName', name.trim());
      navigate(`/play/${payload.game.id}`);
    } else {
      setProblem(payload ? payloadError(payload) : 'Something went wrong');
    }
  }

  function onCodeChange(value: string) {
    const upper = value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6);
    setCode(upper);
    if (upper.length === 6) void lookup({ variables: { joinCode: upper } });
  }

  const game = preview?.gameByJoinCode;
  return (
    <form className="card narrow" onSubmit={onSubmit}>
      <h2>Join the quiz 🎁</h2>
      <label>Game code
        <input className="code-input" value={code} onChange={(e) => onCodeChange(e.target.value)} inputMode="text"
               autoCapitalize="characters" autoComplete="off" placeholder="XMAS42" />
      </label>
      {code.length === 6 && preview && (game
        ? <p className="muted">🎄 {game.quizTitle}</p>
        : <p className="error">No game with that code</p>)}
      <label>Your name
        <input value={name} onChange={(e) => setName(e.target.value)} maxLength={20} autoComplete="nickname" placeholder="Grandma" />
      </label>
      <button className="button primary big" disabled={loading || code.length !== 6 || !name.trim()}>Join</button>
      <ErrorNote message={problem} />
    </form>
  );
}
