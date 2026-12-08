/* eslint-disable */
import type { TypedDocumentNode as DocumentNode } from '@graphql-typed-document-node/core';
export type Maybe<T> = T | null;
export type InputMaybe<T> = Maybe<T>;
export type Exact<T extends { [key: string]: unknown }> = { [K in keyof T]: T[K] };
export type MakeOptional<T, K extends keyof T> = Omit<T, K> & { [SubKey in K]?: Maybe<T[SubKey]> };
export type MakeMaybe<T, K extends keyof T> = Omit<T, K> & { [SubKey in K]: Maybe<T[SubKey]> };
export type MakeEmpty<T extends { [key: string]: unknown }, K extends keyof T> = { [_ in K]?: never };
export type Incremental<T> = T | { [P in keyof T]?: P extends ' $fragmentName' | '__typename' ? T[P] : never };
/** All built-in and custom scalars, mapped to their actual values */
export type Scalars = {
  ID: { input: string; output: string; }
  String: { input: string; output: string; }
  Boolean: { input: boolean; output: boolean; }
  Int: { input: number; output: number; }
  Float: { input: number; output: number; }
  /** An ISO-8601 date-time with a UTC offset, e.g. `2026-12-25T15:00:00Z`. */
  DateTime: { input: string; output: string; }
};

export type AddFreeTextQuestionInput = {
  /** 1–10 accepted answers, e.g. ["Rudolph", "Rudolf"]. */
  acceptedAnswers: Array<Scalars['String']['input']>;
  points?: Scalars['Int']['input'];
  prompt: Scalars['String']['input'];
  roundId: Scalars['ID']['input'];
  timeLimitSeconds?: Scalars['Int']['input'];
};

export type AddFreeTextQuestionPayload = AddFreeTextQuestionSuccess | NotFoundError | ValidationError;

export type AddFreeTextQuestionSuccess = {
  __typename?: 'AddFreeTextQuestionSuccess';
  question: FreeTextQuestion;
  round: Round;
};

export type AddMultipleChoiceQuestionInput = {
  /** 2–6 distinct option labels, in display order. */
  choices: Array<Scalars['String']['input']>;
  /** 0-based index into `choices` of the correct option. */
  correctIndex: Scalars['Int']['input'];
  points?: Scalars['Int']['input'];
  prompt: Scalars['String']['input'];
  roundId: Scalars['ID']['input'];
  timeLimitSeconds?: Scalars['Int']['input'];
};

export type AddMultipleChoiceQuestionPayload = AddMultipleChoiceQuestionSuccess | NotFoundError | ValidationError;

export type AddMultipleChoiceQuestionSuccess = {
  __typename?: 'AddMultipleChoiceQuestionSuccess';
  question: MultipleChoiceQuestion;
  round: Round;
};

export type AddRoundInput = {
  quizId: Scalars['ID']['input'];
  title: Scalars['String']['input'];
};

export type AddRoundPayload = AddRoundSuccess | NotFoundError | ValidationError;

export type AddRoundSuccess = {
  __typename?: 'AddRoundSuccess';
  quiz: Quiz;
  round: Round;
};

/** Answers can't be changed once submitted. */
export type AlreadyAnsweredError = UserError & {
  __typename?: 'AlreadyAnsweredError';
  message: Scalars['String']['output'];
};

export type Answer = Node & {
  __typename?: 'Answer';
  awardedPoints: Scalars['Int']['output'];
  /** The chosen option, for a multiple-choice question. */
  choice?: Maybe<Choice>;
  id: Scalars['ID']['output'];
  markedBy: MarkedBy;
  player: Player;
  question: Question;
  submittedAt: Scalars['DateTime']['output'];
  /** The typed answer, for a free-text question. */
  text?: Maybe<Scalars['String']['output']>;
};

/** A player answered. Which player and what they answered stay hidden until the question closes. */
export type AnswerSubmitted = GameEvent & {
  __typename?: 'AnswerSubmitted';
  game: Game;
};

/** One option of a multiple-choice question. */
export type Choice = {
  __typename?: 'Choice';
  id: Scalars['ID']['output'];
  /** 1–100 characters. */
  label: Scalars['String']['output'];
};

export type CreateGameInput = {
  quizId: Scalars['ID']['input'];
};

export type CreateGamePayload = CreateGameSuccess | NotFoundError | ValidationError;

export type CreateGameSuccess = {
  __typename?: 'CreateGameSuccess';
  game: Game;
  /** Secret for controlling this game. Returned only once: store it on the host's device. */
  hostToken: Scalars['String']['output'];
};

export type CreateQuizInput = {
  description?: InputMaybe<Scalars['String']['input']>;
  title: Scalars['String']['input'];
};

export type CreateQuizPayload = CreateQuizSuccess | ValidationError;

export type CreateQuizSuccess = {
  __typename?: 'CreateQuizSuccess';
  quiz: Quiz;
};

export type DeleteQuestionInput = {
  questionId: Scalars['ID']['input'];
};

export type DeleteQuestionPayload = DeleteQuestionSuccess | NotFoundError;

export type DeleteQuestionSuccess = {
  __typename?: 'DeleteQuestionSuccess';
  deletedQuestionId: Scalars['ID']['output'];
  round: Round;
};

export type DeleteQuizInput = {
  quizId: Scalars['ID']['input'];
};

export type DeleteQuizPayload = DeleteQuizSuccess | NotFoundError;

export type DeleteQuizSuccess = {
  __typename?: 'DeleteQuizSuccess';
  deletedQuizId: Scalars['ID']['output'];
};

export type DeleteRoundInput = {
  roundId: Scalars['ID']['input'];
};

export type DeleteRoundPayload = DeleteRoundSuccess | NotFoundError;

export type DeleteRoundSuccess = {
  __typename?: 'DeleteRoundSuccess';
  deletedRoundId: Scalars['ID']['output'];
  quiz: Quiz;
};

export type DisplayNameTakenError = UserError & {
  __typename?: 'DisplayNameTakenError';
  displayName: Scalars['String']['output'];
  message: Scalars['String']['output'];
};

/** A single invalid input field. */
export type FieldViolation = {
  __typename?: 'FieldViolation';
  /** Path to the field within the mutation's input, e.g. `["kind", "multipleChoice", "choices"]`. */
  field: Array<Scalars['String']['output']>;
  message: Scalars['String']['output'];
};

export type FreeTextQuestion = Node & Question & {
  __typename?: 'FreeTextQuestion';
  /**
   * Answers marked correct automatically, compared after normalising case, spacing and
   * punctuation. The host can still override any mark. Visible only to the admin or host; null for players.
   */
  acceptedAnswers?: Maybe<Array<Scalars['String']['output']>>;
  id: Scalars['ID']['output'];
  points: Scalars['Int']['output'];
  position: Scalars['Int']['output'];
  prompt: Scalars['String']['output'];
  timeLimitSeconds: Scalars['Int']['output'];
};

export type Game = Node & {
  __typename?: 'Game';
  /** How many players have answered the current question. */
  answerCount: Scalars['Int']['output'];
  /** Host only: all answers to a question, by default the current one. */
  answers?: Maybe<Array<Answer>>;
  createdAt: Scalars['DateTime']['output'];
  /** The question being asked, or last asked. Its answer fields are null for players. */
  currentQuestion?: Maybe<Question>;
  finishedAt?: Maybe<Scalars['DateTime']['output']>;
  id: Scalars['ID']['output'];
  /** Six characters, e.g. `XMAS42`. Players type it to join. */
  joinCode: Scalars['String']['output'];
  /** Best first. Points for the question that's still open aren't counted yet. */
  leaderboard: Array<LeaderboardEntry>;
  /** The calling player's answer to the current question, or null. */
  myAnswer?: Maybe<Answer>;
  players: Array<Player>;
  questionCount: Scalars['Int']['output'];
  /** When the current question stops accepting answers (server time). */
  questionDeadline?: Maybe<Scalars['DateTime']['output']>;
  /** 1-based number of the current question; 0 in the lobby. */
  questionNumber: Scalars['Int']['output'];
  quizTitle: Scalars['String']['output'];
  /** The current question's answer, once it's closed. Null while it's open. */
  revealedAnswer?: Maybe<Scalars['String']['output']>;
  status: GameStatus;
};


export type GameAnswersArgs = {
  questionId?: InputMaybe<Scalars['ID']['input']>;
};

export type GameConnection = {
  __typename?: 'GameConnection';
  edges: Array<GameEdge>;
  pageInfo: PageInfo;
};

/** Shared by the three host controls, which all just name the game. */
export type GameControlInput = {
  gameId: Scalars['ID']['input'];
};

/** Shared by openNextQuestion, closeQuestion and finishGame, which have identical outcomes. */
export type GameControlPayload = GameControlSuccess | InvalidStateError | NotFoundError;

export type GameControlSuccess = {
  __typename?: 'GameControlSuccess';
  game: Game;
};

export type GameEdge = {
  __typename?: 'GameEdge';
  /** Opaque: pass it back unchanged. */
  cursor: Scalars['String']['output'];
  node: Game;
};

/** Something happened in a game. `game` is its state after the event. */
export type GameEvent = {
  game: Game;
};

/** The last event for a game: the subscription completes after it. */
export type GameFinished = GameEvent & {
  __typename?: 'GameFinished';
  game: Game;
};

export type GameStatus =
  | 'FINISHED'
  /** Waiting for players. No question has been asked yet. */
  | 'LOBBY'
  /** The last question is closed and its answer revealed; the host can open the next one. */
  | 'QUESTION_CLOSED'
  /** A question is accepting answers until `questionDeadline`. */
  | 'QUESTION_OPEN';

/** The game isn't in a state that allows this, e.g. the question has closed. */
export type InvalidStateError = UserError & {
  __typename?: 'InvalidStateError';
  message: Scalars['String']['output'];
  /** The game's current status, so the client can catch up. */
  status: GameStatus;
};

export type JoinGameInput = {
  /** 1–20 characters, unique within the game (ignoring case). */
  displayName: Scalars['String']['input'];
  joinCode: Scalars['String']['input'];
};

export type JoinGamePayload = DisplayNameTakenError | InvalidStateError | JoinGameSuccess | NotFoundError | ValidationError;

export type JoinGameSuccess = {
  __typename?: 'JoinGameSuccess';
  game: Game;
  player: Player;
  /** Secret identifying this player. Returned only once: store it on the phone. */
  playerToken: Scalars['String']['output'];
};

export type LeaderboardEntry = {
  __typename?: 'LeaderboardEntry';
  player: Player;
  /** Competition ranking: two players tied on top are both 1, and the next player is 3. */
  rank: Scalars['Int']['output'];
  score: Scalars['Int']['output'];
};

export type MarkedBy =
  /** Marked automatically when submitted. */
  | 'AUTO'
  /** The host overrode the automatic mark. */
  | 'HOST';

export type MultipleChoiceQuestion = Node & Question & {
  __typename?: 'MultipleChoiceQuestion';
  /** 2–6 options, in display order. */
  choices: Array<Choice>;
  /**
   * The correct option. Visible only to the quiz admin or the game host; null for players,
   * so the answer can't be read from the API during a game.
   */
  correctChoice?: Maybe<Choice>;
  id: Scalars['ID']['output'];
  points: Scalars['Int']['output'];
  position: Scalars['Int']['output'];
  prompt: Scalars['String']['output'];
  timeLimitSeconds: Scalars['Int']['output'];
};

export type Mutation = {
  __typename?: 'Mutation';
  /** Appends a free-text question to the end of a round. */
  addFreeTextQuestion: AddFreeTextQuestionPayload;
  /** Appends a multiple-choice question to the end of a round. */
  addMultipleChoiceQuestion: AddMultipleChoiceQuestionPayload;
  /** Appends a round to the end of a quiz. */
  addRound: AddRoundPayload;
  /** Stops accepting answers to the current question (also happens automatically at the deadline). Host only. */
  closeQuestion: GameControlPayload;
  /** Starts a new game of a quiz, in the lobby. Admin only. */
  createGame: CreateGamePayload;
  createQuiz: CreateQuizPayload;
  /** Deletes a question of either kind. Later questions in the round move up one position. */
  deleteQuestion: DeleteQuestionPayload;
  /** Deletes the quiz with all its rounds and questions. */
  deleteQuiz: DeleteQuizPayload;
  /** Deletes the round and its questions. Later rounds move up one position. */
  deleteRound: DeleteRoundPayload;
  /** Ends the game. Host only. */
  finishGame: GameControlPayload;
  /** Joins a game with its code and a display name. Allowed until the game finishes. */
  joinGame: JoinGamePayload;
  /** Opens the next question and starts its timer. Host only. */
  openNextQuestion: GameControlPayload;
  /** Changes the points for an answer, e.g. accepting a misspelt free-text answer. Host only. */
  overrideMark: OverrideMarkPayload;
  /** Answers the current question. Player only; one answer per question, and it can't be changed. */
  submitAnswer: SubmitAnswerPayload;
  updateFreeTextQuestion: UpdateFreeTextQuestionPayload;
  updateMultipleChoiceQuestion: UpdateMultipleChoiceQuestionPayload;
  updateQuiz: UpdateQuizPayload;
  updateRound: UpdateRoundPayload;
};


export type MutationAddFreeTextQuestionArgs = {
  input: AddFreeTextQuestionInput;
};


export type MutationAddMultipleChoiceQuestionArgs = {
  input: AddMultipleChoiceQuestionInput;
};


export type MutationAddRoundArgs = {
  input: AddRoundInput;
};


export type MutationCloseQuestionArgs = {
  input: GameControlInput;
};


export type MutationCreateGameArgs = {
  input: CreateGameInput;
};


export type MutationCreateQuizArgs = {
  input: CreateQuizInput;
};


export type MutationDeleteQuestionArgs = {
  input: DeleteQuestionInput;
};


export type MutationDeleteQuizArgs = {
  input: DeleteQuizInput;
};


export type MutationDeleteRoundArgs = {
  input: DeleteRoundInput;
};


export type MutationFinishGameArgs = {
  input: GameControlInput;
};


export type MutationJoinGameArgs = {
  input: JoinGameInput;
};


export type MutationOpenNextQuestionArgs = {
  input: GameControlInput;
};


export type MutationOverrideMarkArgs = {
  input: OverrideMarkInput;
};


export type MutationSubmitAnswerArgs = {
  input: SubmitAnswerInput;
};


export type MutationUpdateFreeTextQuestionArgs = {
  input: UpdateFreeTextQuestionInput;
};


export type MutationUpdateMultipleChoiceQuestionArgs = {
  input: UpdateMultipleChoiceQuestionInput;
};


export type MutationUpdateQuizArgs = {
  input: UpdateQuizInput;
};


export type MutationUpdateRoundArgs = {
  input: UpdateRoundInput;
};

/**
 * An object with a stable, unique ID. Lets clients normalise their cache by `id` and leaves
 * room for a Relay-style `node(id:)` query later without a breaking change.
 */
export type Node = {
  id: Scalars['ID']['output'];
};

/** The object the mutation refers to doesn't exist (or was deleted). */
export type NotFoundError = UserError & {
  __typename?: 'NotFoundError';
  id: Scalars['ID']['output'];
  message: Scalars['String']['output'];
  /** GraphQL type name of the missing object, e.g. `Quiz`. */
  resourceType: Scalars['String']['output'];
};

export type OverrideMarkInput = {
  answerId: Scalars['ID']['input'];
  /** Between 0 and the question's points. */
  awardedPoints: Scalars['Int']['input'];
};

export type OverrideMarkPayload = NotFoundError | OverrideMarkSuccess | ValidationError;

export type OverrideMarkSuccess = {
  __typename?: 'OverrideMarkSuccess';
  answer: Answer;
};

/** Pagination info for a connection (Relay cursor connections spec). */
export type PageInfo = {
  __typename?: 'PageInfo';
  /** Cursor of the last edge on this page; pass it as `after` for the next page. */
  endCursor?: Maybe<Scalars['String']['output']>;
  hasNextPage: Scalars['Boolean']['output'];
};

export type Player = Node & {
  __typename?: 'Player';
  displayName: Scalars['String']['output'];
  id: Scalars['ID']['output'];
  /** Total points so far (excluding the question that's still open). */
  score: Scalars['Int']['output'];
};

export type PlayerJoined = GameEvent & {
  __typename?: 'PlayerJoined';
  game: Game;
  player: Player;
};

export type Query = {
  __typename?: 'Query';
  /** Version of the running API, useful as a smoke test. */
  apiVersion: Scalars['String']['output'];
  /** A game by ID. Requires the admin key, or the host or a player token for this game. */
  game?: Maybe<Game>;
  /** A game by its join code (case-insensitive). Public, so the join screen can show the quiz title. */
  gameByJoinCode?: Maybe<Game>;
  /**
   * Finished games, newest first. Admin only. Cursor-based: pass `pageInfo.endCursor` as
   * `after` to get the next page. `first` is 1–50.
   */
  pastGames: GameConnection;
  /** A quiz by ID, or null if there is no such quiz. */
  quiz?: Maybe<Quiz>;
  /** All quizzes, most recently updated first. A family has only a handful, so this isn't paginated. */
  quizzes: Array<Quiz>;
};


export type QueryGameArgs = {
  id: Scalars['ID']['input'];
};


export type QueryGameByJoinCodeArgs = {
  joinCode: Scalars['String']['input'];
};


export type QueryPastGamesArgs = {
  after?: InputMaybe<Scalars['String']['input']>;
  first?: Scalars['Int']['input'];
};


export type QueryQuizArgs = {
  id: Scalars['ID']['input'];
};

/**
 * Fields shared by every kind of question. Concrete types add the answer data.
 * Clients select those fields with inline fragments, e.g. `... on MultipleChoiceQuestion { choices { label } }`.
 */
export type Question = {
  id: Scalars['ID']['output'];
  /** Points for a correct answer, 1–100. */
  points: Scalars['Int']['output'];
  /** 1-based position within the round. */
  position: Scalars['Int']['output'];
  /** The question text, 1–500 characters. */
  prompt: Scalars['String']['output'];
  /** Seconds players have to answer, 5–300. */
  timeLimitSeconds: Scalars['Int']['output'];
};

export type QuestionClosed = GameEvent & {
  __typename?: 'QuestionClosed';
  game: Game;
};

export type QuestionOpened = GameEvent & {
  __typename?: 'QuestionOpened';
  game: Game;
};

export type Quiz = Node & {
  __typename?: 'Quiz';
  createdAt: Scalars['DateTime']['output'];
  /** Up to 500 characters. */
  description?: Maybe<Scalars['String']['output']>;
  id: Scalars['ID']['output'];
  /** Total number of questions across all rounds. */
  questionCount: Scalars['Int']['output'];
  /** Rounds in play order. */
  rounds: Array<Round>;
  /** 1–100 characters. */
  title: Scalars['String']['output'];
  /** When the quiz, or any of its rounds or questions, last changed. */
  updatedAt: Scalars['DateTime']['output'];
};

export type Round = Node & {
  __typename?: 'Round';
  id: Scalars['ID']['output'];
  /** 1-based position within the quiz. */
  position: Scalars['Int']['output'];
  /** Questions in play order. */
  questions: Array<Question>;
  /** 1–100 characters, e.g. "Christmas Films". */
  title: Scalars['String']['output'];
};

/** The host changed a mark. */
export type ScoresUpdated = GameEvent & {
  __typename?: 'ScoresUpdated';
  game: Game;
};

/**
 * Give `choiceId` for a multiple-choice question, or `text` for a free-text one.
 * `questionId` must be the game's current question, which guards against answering a
 * question that moved on while the phone was offline.
 */
export type SubmitAnswerInput = {
  choiceId?: InputMaybe<Scalars['ID']['input']>;
  questionId: Scalars['ID']['input'];
  /** Up to 200 characters. */
  text?: InputMaybe<Scalars['String']['input']>;
};

export type SubmitAnswerPayload = AlreadyAnsweredError | InvalidStateError | SubmitAnswerSuccess | ValidationError;

export type SubmitAnswerSuccess = {
  __typename?: 'SubmitAnswerSuccess';
  answer: Answer;
};

export type Subscription = {
  __typename?: 'Subscription';
  /**
   * Everything that happens in a game, as it happens. For the game's host and players: send the
   * token in the `connection_init` payload. Treat each event as "this changed" and use its
   * `game` field (or re-query) for the new state.
   */
  gameEvents: GameEvent;
  /** The leaderboard now, then again whenever it changes. Public, for a TV screen. */
  leaderboard: Array<LeaderboardEntry>;
};


export type SubscriptionGameEventsArgs = {
  gameId: Scalars['ID']['input'];
};


export type SubscriptionLeaderboardArgs = {
  gameId: Scalars['ID']['input'];
};

/** Omitted fields are left unchanged. */
export type UpdateFreeTextQuestionInput = {
  /** Replaces the whole list of accepted answers. */
  acceptedAnswers?: InputMaybe<Array<Scalars['String']['input']>>;
  points?: InputMaybe<Scalars['Int']['input']>;
  prompt?: InputMaybe<Scalars['String']['input']>;
  questionId: Scalars['ID']['input'];
  timeLimitSeconds?: InputMaybe<Scalars['Int']['input']>;
};

/** NotFoundError is also returned when the ID belongs to a multiple-choice question. */
export type UpdateFreeTextQuestionPayload = NotFoundError | UpdateFreeTextQuestionSuccess | ValidationError;

export type UpdateFreeTextQuestionSuccess = {
  __typename?: 'UpdateFreeTextQuestionSuccess';
  question: FreeTextQuestion;
};

/**
 * Omitted fields are left unchanged. `choices` and `correctIndex` can be changed separately,
 * but the result must still be valid: `correctIndex` must point into the final list of choices.
 */
export type UpdateMultipleChoiceQuestionInput = {
  /** Replaces the whole list of options. */
  choices?: InputMaybe<Array<Scalars['String']['input']>>;
  correctIndex?: InputMaybe<Scalars['Int']['input']>;
  points?: InputMaybe<Scalars['Int']['input']>;
  prompt?: InputMaybe<Scalars['String']['input']>;
  questionId: Scalars['ID']['input'];
  timeLimitSeconds?: InputMaybe<Scalars['Int']['input']>;
};

/**
 * NotFoundError is also returned when the ID belongs to a question of the other kind,
 * because there is no multiple-choice question with that ID.
 */
export type UpdateMultipleChoiceQuestionPayload = NotFoundError | UpdateMultipleChoiceQuestionSuccess | ValidationError;

export type UpdateMultipleChoiceQuestionSuccess = {
  __typename?: 'UpdateMultipleChoiceQuestionSuccess';
  question: MultipleChoiceQuestion;
};

export type UpdateQuizInput = {
  /** Omit to leave unchanged; send null to clear. */
  description?: InputMaybe<Scalars['String']['input']>;
  quizId: Scalars['ID']['input'];
  /** Omit to leave unchanged. */
  title?: InputMaybe<Scalars['String']['input']>;
};

export type UpdateQuizPayload = NotFoundError | UpdateQuizSuccess | ValidationError;

export type UpdateQuizSuccess = {
  __typename?: 'UpdateQuizSuccess';
  quiz: Quiz;
};

export type UpdateRoundInput = {
  roundId: Scalars['ID']['input'];
  /** Omit to leave unchanged. */
  title?: InputMaybe<Scalars['String']['input']>;
};

export type UpdateRoundPayload = NotFoundError | UpdateRoundSuccess | ValidationError;

export type UpdateRoundSuccess = {
  __typename?: 'UpdateRoundSuccess';
  round: Round;
};

/**
 * The common shape of every expected error returned in a mutation payload union.
 * Clients can select `... on UserError { message }` to show any error without knowing its exact type.
 */
export type UserError = {
  /** Human-readable message, safe to show to the user. */
  message: Scalars['String']['output'];
};

/**
 * One or more input fields failed validation. All violations are returned at once, so a form
 * can highlight every bad field in a single round trip.
 */
export type ValidationError = UserError & {
  __typename?: 'ValidationError';
  message: Scalars['String']['output'];
  violations: Array<FieldViolation>;
};

export type QuizzesQueryVariables = Exact<{ [key: string]: never; }>;


export type QuizzesQuery = { __typename?: 'Query', quizzes: Array<{ __typename?: 'Quiz', id: string, title: string, description?: string | null, questionCount: number, updatedAt: string }> };

export type QuizEditorQueryVariables = Exact<{
  id: Scalars['ID']['input'];
}>;


export type QuizEditorQuery = { __typename?: 'Query', quiz?: { __typename?: 'Quiz', id: string, title: string, description?: string | null, questionCount: number, rounds: Array<{ __typename?: 'Round', id: string, position: number, title: string, questions: Array<{ __typename: 'FreeTextQuestion', acceptedAnswers?: Array<string> | null, id: string, position: number, prompt: string, points: number, timeLimitSeconds: number } | { __typename: 'MultipleChoiceQuestion', id: string, position: number, prompt: string, points: number, timeLimitSeconds: number, choices: Array<{ __typename?: 'Choice', id: string, label: string }>, correctChoice?: { __typename?: 'Choice', id: string, label: string } | null }> }> } | null };

export type CreateQuizMutationVariables = Exact<{
  input: CreateQuizInput;
}>;


export type CreateQuizMutation = { __typename?: 'Mutation', createQuiz: { __typename: 'CreateQuizSuccess', quiz: { __typename?: 'Quiz', id: string, title: string } } | { __typename: 'ValidationError', message: string } };

export type AddRoundMutationVariables = Exact<{
  input: AddRoundInput;
}>;


export type AddRoundMutation = { __typename?: 'Mutation', addRound: { __typename: 'AddRoundSuccess', round: { __typename?: 'Round', id: string } } | { __typename: 'NotFoundError', message: string } | { __typename: 'ValidationError', message: string } };

export type AddMultipleChoiceQuestionMutationVariables = Exact<{
  input: AddMultipleChoiceQuestionInput;
}>;


export type AddMultipleChoiceQuestionMutation = { __typename?: 'Mutation', addMultipleChoiceQuestion: { __typename: 'AddMultipleChoiceQuestionSuccess', question: { __typename?: 'MultipleChoiceQuestion', id: string } } | { __typename: 'NotFoundError', message: string } | { __typename: 'ValidationError', message: string, violations: Array<{ __typename?: 'FieldViolation', field: Array<string>, message: string }> } };

export type AddFreeTextQuestionMutationVariables = Exact<{
  input: AddFreeTextQuestionInput;
}>;


export type AddFreeTextQuestionMutation = { __typename?: 'Mutation', addFreeTextQuestion: { __typename: 'AddFreeTextQuestionSuccess', question: { __typename?: 'FreeTextQuestion', id: string } } | { __typename: 'NotFoundError', message: string } | { __typename: 'ValidationError', message: string, violations: Array<{ __typename?: 'FieldViolation', field: Array<string>, message: string }> } };

export type DeleteQuestionMutationVariables = Exact<{
  input: DeleteQuestionInput;
}>;


export type DeleteQuestionMutation = { __typename?: 'Mutation', deleteQuestion: { __typename: 'DeleteQuestionSuccess' } | { __typename: 'NotFoundError', message: string } };

export type CreateGameMutationVariables = Exact<{
  input: CreateGameInput;
}>;


export type CreateGameMutation = { __typename?: 'Mutation', createGame: { __typename: 'CreateGameSuccess', hostToken: string, game: { __typename?: 'Game', id: string, joinCode: string } } | { __typename: 'NotFoundError', message: string } | { __typename: 'ValidationError', message: string } };

export type HostGameQueryVariables = Exact<{
  id: Scalars['ID']['input'];
}>;


export type HostGameQuery = { __typename?: 'Query', game?: { __typename?: 'Game', id: string, joinCode: string, status: GameStatus, quizTitle: string, questionNumber: number, questionCount: number, questionDeadline?: string | null, answerCount: number, revealedAnswer?: string | null, currentQuestion?: { __typename: 'FreeTextQuestion', acceptedAnswers?: Array<string> | null, id: string, prompt: string, points: number } | { __typename: 'MultipleChoiceQuestion', id: string, prompt: string, points: number, choices: Array<{ __typename?: 'Choice', id: string, label: string }>, correctChoice?: { __typename?: 'Choice', id: string } | null } | null, players: Array<{ __typename?: 'Player', id: string, displayName: string }>, leaderboard: Array<{ __typename?: 'LeaderboardEntry', rank: number, score: number, player: { __typename?: 'Player', id: string, displayName: string } }>, answers?: Array<{ __typename?: 'Answer', id: string, text?: string | null, awardedPoints: number, markedBy: MarkedBy, choice?: { __typename?: 'Choice', label: string } | null, player: { __typename?: 'Player', id: string, displayName: string }, question: { __typename?: 'FreeTextQuestion', points: number } | { __typename?: 'MultipleChoiceQuestion', points: number } }> | null } | null };

export type OpenNextQuestionMutationVariables = Exact<{
  input: GameControlInput;
}>;


export type OpenNextQuestionMutation = { __typename?: 'Mutation', openNextQuestion: { __typename: 'GameControlSuccess', game: { __typename?: 'Game', id: string, status: GameStatus, questionNumber: number } } | { __typename: 'InvalidStateError', message: string } | { __typename: 'NotFoundError', message: string } };

export type CloseQuestionMutationVariables = Exact<{
  input: GameControlInput;
}>;


export type CloseQuestionMutation = { __typename?: 'Mutation', closeQuestion: { __typename: 'GameControlSuccess', game: { __typename?: 'Game', id: string, status: GameStatus, questionNumber: number } } | { __typename: 'InvalidStateError', message: string } | { __typename: 'NotFoundError', message: string } };

export type FinishGameMutationVariables = Exact<{
  input: GameControlInput;
}>;


export type FinishGameMutation = { __typename?: 'Mutation', finishGame: { __typename: 'GameControlSuccess', game: { __typename?: 'Game', id: string, status: GameStatus, questionNumber: number } } | { __typename: 'InvalidStateError', message: string } | { __typename: 'NotFoundError', message: string } };

type GameControlResult_GameControlSuccess_Fragment = { __typename: 'GameControlSuccess', game: { __typename?: 'Game', id: string, status: GameStatus, questionNumber: number } };

type GameControlResult_InvalidStateError_Fragment = { __typename: 'InvalidStateError', message: string };

type GameControlResult_NotFoundError_Fragment = { __typename: 'NotFoundError', message: string };

export type GameControlResultFragment = GameControlResult_GameControlSuccess_Fragment | GameControlResult_InvalidStateError_Fragment | GameControlResult_NotFoundError_Fragment;

export type OverrideMarkMutationVariables = Exact<{
  input: OverrideMarkInput;
}>;


export type OverrideMarkMutation = { __typename?: 'Mutation', overrideMark: { __typename: 'NotFoundError', message: string } | { __typename: 'OverrideMarkSuccess', answer: { __typename?: 'Answer', id: string, awardedPoints: number, markedBy: MarkedBy } } | { __typename: 'ValidationError', message: string } };

export type GameByJoinCodeQueryVariables = Exact<{
  joinCode: Scalars['String']['input'];
}>;


export type GameByJoinCodeQuery = { __typename?: 'Query', gameByJoinCode?: { __typename?: 'Game', id: string, quizTitle: string, status: GameStatus } | null };

export type JoinGameMutationVariables = Exact<{
  input: JoinGameInput;
}>;


export type JoinGameMutation = { __typename?: 'Mutation', joinGame: { __typename: 'DisplayNameTakenError', message: string } | { __typename: 'InvalidStateError', message: string } | { __typename: 'JoinGameSuccess', playerToken: string, game: { __typename?: 'Game', id: string }, player: { __typename?: 'Player', id: string, displayName: string } } | { __typename: 'NotFoundError', message: string } | { __typename: 'ValidationError', message: string } };

export type PlayerGameQueryVariables = Exact<{
  id: Scalars['ID']['input'];
}>;


export type PlayerGameQuery = { __typename?: 'Query', game?: { __typename?: 'Game', id: string, status: GameStatus, quizTitle: string, questionNumber: number, questionCount: number, questionDeadline?: string | null, revealedAnswer?: string | null, currentQuestion?: { __typename: 'FreeTextQuestion', id: string, prompt: string, points: number } | { __typename: 'MultipleChoiceQuestion', id: string, prompt: string, points: number, choices: Array<{ __typename?: 'Choice', id: string, label: string }> } | null, myAnswer?: { __typename?: 'Answer', id: string, text?: string | null, awardedPoints: number, choice?: { __typename?: 'Choice', id: string, label: string } | null } | null, leaderboard: Array<{ __typename?: 'LeaderboardEntry', rank: number, score: number, player: { __typename?: 'Player', id: string, displayName: string } }> } | null };

export type SubmitAnswerMutationVariables = Exact<{
  input: SubmitAnswerInput;
}>;


export type SubmitAnswerMutation = { __typename?: 'Mutation', submitAnswer: { __typename: 'AlreadyAnsweredError', message: string } | { __typename: 'InvalidStateError', message: string } | { __typename: 'SubmitAnswerSuccess', answer: { __typename?: 'Answer', id: string } } | { __typename: 'ValidationError', message: string } };

export type GameEventsSubscriptionVariables = Exact<{
  gameId: Scalars['ID']['input'];
}>;


export type GameEventsSubscription = { __typename?: 'Subscription', gameEvents: { __typename: 'AnswerSubmitted', game: { __typename?: 'Game', id: string, status: GameStatus } } | { __typename: 'GameFinished', game: { __typename?: 'Game', id: string, status: GameStatus } } | { __typename: 'PlayerJoined', game: { __typename?: 'Game', id: string, status: GameStatus } } | { __typename: 'QuestionClosed', game: { __typename?: 'Game', id: string, status: GameStatus } } | { __typename: 'QuestionOpened', game: { __typename?: 'Game', id: string, status: GameStatus } } | { __typename: 'ScoresUpdated', game: { __typename?: 'Game', id: string, status: GameStatus } } };

export type LeaderboardSubscriptionVariables = Exact<{
  gameId: Scalars['ID']['input'];
}>;


export type LeaderboardSubscription = { __typename?: 'Subscription', leaderboard: Array<{ __typename?: 'LeaderboardEntry', rank: number, score: number, player: { __typename?: 'Player', id: string, displayName: string } }> };

export const GameControlResultFragmentDoc = {"kind":"Document","definitions":[{"kind":"FragmentDefinition","name":{"kind":"Name","value":"GameControlResult"},"typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlPayload"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"status"}},{"kind":"Field","name":{"kind":"Name","value":"questionNumber"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"InvalidStateError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]} as unknown as DocumentNode<GameControlResultFragment, unknown>;
export const QuizzesDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Quizzes"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"quizzes"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"title"}},{"kind":"Field","name":{"kind":"Name","value":"description"}},{"kind":"Field","name":{"kind":"Name","value":"questionCount"}},{"kind":"Field","name":{"kind":"Name","value":"updatedAt"}}]}}]}}]} as unknown as DocumentNode<QuizzesQuery, QuizzesQueryVariables>;
export const QuizEditorDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"QuizEditor"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"quiz"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"title"}},{"kind":"Field","name":{"kind":"Name","value":"description"}},{"kind":"Field","name":{"kind":"Name","value":"questionCount"}},{"kind":"Field","name":{"kind":"Name","value":"rounds"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"position"}},{"kind":"Field","name":{"kind":"Name","value":"title"}},{"kind":"Field","name":{"kind":"Name","value":"questions"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"position"}},{"kind":"Field","name":{"kind":"Name","value":"prompt"}},{"kind":"Field","name":{"kind":"Name","value":"points"}},{"kind":"Field","name":{"kind":"Name","value":"timeLimitSeconds"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"MultipleChoiceQuestion"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"choices"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"label"}}]}},{"kind":"Field","name":{"kind":"Name","value":"correctChoice"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"label"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"FreeTextQuestion"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"acceptedAnswers"}}]}}]}}]}}]}}]}}]} as unknown as DocumentNode<QuizEditorQuery, QuizEditorQueryVariables>;
export const CreateQuizDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"CreateQuiz"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"CreateQuizInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"createQuiz"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"CreateQuizSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"quiz"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"title"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<CreateQuizMutation, CreateQuizMutationVariables>;
export const AddRoundDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"AddRound"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"AddRoundInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"addRound"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"AddRoundSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"round"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<AddRoundMutation, AddRoundMutationVariables>;
export const AddMultipleChoiceQuestionDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"AddMultipleChoiceQuestion"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"AddMultipleChoiceQuestionInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"addMultipleChoiceQuestion"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"AddMultipleChoiceQuestionSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"question"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}},{"kind":"Field","name":{"kind":"Name","value":"violations"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"field"}},{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<AddMultipleChoiceQuestionMutation, AddMultipleChoiceQuestionMutationVariables>;
export const AddFreeTextQuestionDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"AddFreeTextQuestion"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"AddFreeTextQuestionInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"addFreeTextQuestion"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"AddFreeTextQuestionSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"question"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}},{"kind":"Field","name":{"kind":"Name","value":"violations"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"field"}},{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<AddFreeTextQuestionMutation, AddFreeTextQuestionMutationVariables>;
export const DeleteQuestionDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"DeleteQuestion"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"DeleteQuestionInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"deleteQuestion"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<DeleteQuestionMutation, DeleteQuestionMutationVariables>;
export const CreateGameDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"CreateGame"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"CreateGameInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"createGame"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"CreateGameSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"hostToken"}},{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"joinCode"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<CreateGameMutation, CreateGameMutationVariables>;
export const HostGameDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"HostGame"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"game"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"joinCode"}},{"kind":"Field","name":{"kind":"Name","value":"status"}},{"kind":"Field","name":{"kind":"Name","value":"quizTitle"}},{"kind":"Field","name":{"kind":"Name","value":"questionNumber"}},{"kind":"Field","name":{"kind":"Name","value":"questionCount"}},{"kind":"Field","name":{"kind":"Name","value":"questionDeadline"}},{"kind":"Field","name":{"kind":"Name","value":"answerCount"}},{"kind":"Field","name":{"kind":"Name","value":"revealedAnswer"}},{"kind":"Field","name":{"kind":"Name","value":"currentQuestion"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"prompt"}},{"kind":"Field","name":{"kind":"Name","value":"points"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"MultipleChoiceQuestion"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"choices"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"label"}}]}},{"kind":"Field","name":{"kind":"Name","value":"correctChoice"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"FreeTextQuestion"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"acceptedAnswers"}}]}}]}},{"kind":"Field","name":{"kind":"Name","value":"players"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}},{"kind":"Field","name":{"kind":"Name","value":"leaderboard"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"rank"}},{"kind":"Field","name":{"kind":"Name","value":"score"}},{"kind":"Field","name":{"kind":"Name","value":"player"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}},{"kind":"Field","name":{"kind":"Name","value":"answers"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"text"}},{"kind":"Field","name":{"kind":"Name","value":"awardedPoints"}},{"kind":"Field","name":{"kind":"Name","value":"markedBy"}},{"kind":"Field","name":{"kind":"Name","value":"choice"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"label"}}]}},{"kind":"Field","name":{"kind":"Name","value":"player"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}},{"kind":"Field","name":{"kind":"Name","value":"question"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"points"}}]}}]}}]}}]}}]} as unknown as DocumentNode<HostGameQuery, HostGameQueryVariables>;
export const OpenNextQuestionDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"OpenNextQuestion"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"openNextQuestion"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"FragmentSpread","name":{"kind":"Name","value":"GameControlResult"}}]}}]}},{"kind":"FragmentDefinition","name":{"kind":"Name","value":"GameControlResult"},"typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlPayload"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"status"}},{"kind":"Field","name":{"kind":"Name","value":"questionNumber"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"InvalidStateError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]} as unknown as DocumentNode<OpenNextQuestionMutation, OpenNextQuestionMutationVariables>;
export const CloseQuestionDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"CloseQuestion"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"closeQuestion"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"FragmentSpread","name":{"kind":"Name","value":"GameControlResult"}}]}}]}},{"kind":"FragmentDefinition","name":{"kind":"Name","value":"GameControlResult"},"typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlPayload"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"status"}},{"kind":"Field","name":{"kind":"Name","value":"questionNumber"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"InvalidStateError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]} as unknown as DocumentNode<CloseQuestionMutation, CloseQuestionMutationVariables>;
export const FinishGameDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"FinishGame"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"finishGame"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"FragmentSpread","name":{"kind":"Name","value":"GameControlResult"}}]}}]}},{"kind":"FragmentDefinition","name":{"kind":"Name","value":"GameControlResult"},"typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlPayload"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"GameControlSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"status"}},{"kind":"Field","name":{"kind":"Name","value":"questionNumber"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"InvalidStateError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]} as unknown as DocumentNode<FinishGameMutation, FinishGameMutationVariables>;
export const OverrideMarkDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"OverrideMark"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"OverrideMarkInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"overrideMark"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"OverrideMarkSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"answer"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"awardedPoints"}},{"kind":"Field","name":{"kind":"Name","value":"markedBy"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<OverrideMarkMutation, OverrideMarkMutationVariables>;
export const GameByJoinCodeDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"GameByJoinCode"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"joinCode"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"String"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"gameByJoinCode"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"joinCode"},"value":{"kind":"Variable","name":{"kind":"Name","value":"joinCode"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"quizTitle"}},{"kind":"Field","name":{"kind":"Name","value":"status"}}]}}]}}]} as unknown as DocumentNode<GameByJoinCodeQuery, GameByJoinCodeQueryVariables>;
export const JoinGameDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"JoinGame"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"JoinGameInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"joinGame"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"JoinGameSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"playerToken"}},{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}}]}},{"kind":"Field","name":{"kind":"Name","value":"player"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"NotFoundError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"DisplayNameTakenError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"InvalidStateError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<JoinGameMutation, JoinGameMutationVariables>;
export const PlayerGameDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"PlayerGame"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"game"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"status"}},{"kind":"Field","name":{"kind":"Name","value":"quizTitle"}},{"kind":"Field","name":{"kind":"Name","value":"questionNumber"}},{"kind":"Field","name":{"kind":"Name","value":"questionCount"}},{"kind":"Field","name":{"kind":"Name","value":"questionDeadline"}},{"kind":"Field","name":{"kind":"Name","value":"revealedAnswer"}},{"kind":"Field","name":{"kind":"Name","value":"currentQuestion"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"prompt"}},{"kind":"Field","name":{"kind":"Name","value":"points"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"MultipleChoiceQuestion"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"choices"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"label"}}]}}]}}]}},{"kind":"Field","name":{"kind":"Name","value":"myAnswer"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"text"}},{"kind":"Field","name":{"kind":"Name","value":"awardedPoints"}},{"kind":"Field","name":{"kind":"Name","value":"choice"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"label"}}]}}]}},{"kind":"Field","name":{"kind":"Name","value":"leaderboard"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"rank"}},{"kind":"Field","name":{"kind":"Name","value":"score"}},{"kind":"Field","name":{"kind":"Name","value":"player"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}}]}}]}}]} as unknown as DocumentNode<PlayerGameQuery, PlayerGameQueryVariables>;
export const SubmitAnswerDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"SubmitAnswer"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"SubmitAnswerInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"submitAnswer"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"SubmitAnswerSuccess"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"answer"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}}]}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"ValidationError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"InvalidStateError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}},{"kind":"InlineFragment","typeCondition":{"kind":"NamedType","name":{"kind":"Name","value":"AlreadyAnsweredError"}},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"message"}}]}}]}}]}}]} as unknown as DocumentNode<SubmitAnswerMutation, SubmitAnswerMutationVariables>;
export const GameEventsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"subscription","name":{"kind":"Name","value":"GameEvents"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"gameId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"gameEvents"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"gameId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"gameId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"__typename"}},{"kind":"Field","name":{"kind":"Name","value":"game"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"status"}}]}}]}}]}}]} as unknown as DocumentNode<GameEventsSubscription, GameEventsSubscriptionVariables>;
export const LeaderboardDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"subscription","name":{"kind":"Name","value":"Leaderboard"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"gameId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"leaderboard"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"gameId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"gameId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"rank"}},{"kind":"Field","name":{"kind":"Name","value":"score"}},{"kind":"Field","name":{"kind":"Name","value":"player"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}}]}}]} as unknown as DocumentNode<LeaderboardSubscription, LeaderboardSubscriptionVariables>;