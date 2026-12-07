// Tokens live in localStorage, so a refreshed phone or host laptop picks up where it left off.
// They're only ever returned once by the API, so this is the only copy.

const ADMIN_KEY = 'xmasquiz.adminKey';

export const tokens = {
  admin: () => localStorage.getItem(ADMIN_KEY),
  setAdmin: (key: string) => localStorage.setItem(ADMIN_KEY, key),
  clearAdmin: () => localStorage.removeItem(ADMIN_KEY),
  host: (gameId: string) => localStorage.getItem(`xmasquiz.host.${gameId}`),
  setHost: (gameId: string, token: string) => localStorage.setItem(`xmasquiz.host.${gameId}`, token),
  player: (gameId: string) => localStorage.getItem(`xmasquiz.player.${gameId}`),
  setPlayer: (gameId: string, token: string) => localStorage.setItem(`xmasquiz.player.${gameId}`, token),
};
