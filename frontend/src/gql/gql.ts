/* eslint-disable */
import * as types from './graphql';
import type { TypedDocumentNode as DocumentNode } from '@graphql-typed-document-node/core';

/**
 * Map of all GraphQL operations in the project.
 *
 * This map has several performance disadvantages:
 * 1. It is not tree-shakeable, so it will include all operations in the project.
 * 2. It is not minifiable, so the string of a GraphQL query will be multiple times inside the bundle.
 * 3. It does not support dead code elimination, so it will add unused operations.
 *
 * Therefore it is highly recommended to use the babel or swc plugin for production.
 * Learn more about it here: https://the-guild.dev/graphql/codegen/plugins/presets/preset-client#reducing-bundle-size
 */
type Documents = {
    "\n  query Quizzes {\n    quizzes { id title description questionCount updatedAt }\n  }\n": typeof types.QuizzesDocument,
    "\n  query QuizEditor($id: ID!) {\n    quiz(id: $id) {\n      id title description questionCount\n      rounds {\n        id position title\n        questions {\n          __typename id position prompt points timeLimitSeconds\n          ... on MultipleChoiceQuestion { choices { id label } correctChoice { id label } }\n          ... on FreeTextQuestion { acceptedAnswers }\n        }\n      }\n    }\n  }\n": typeof types.QuizEditorDocument,
    "\n  mutation CreateQuiz($input: CreateQuizInput!) {\n    createQuiz(input: $input) {\n      __typename\n      ... on CreateQuizSuccess { quiz { id title } }\n      ... on ValidationError { message }\n    }\n  }\n": typeof types.CreateQuizDocument,
    "\n  mutation AddRound($input: AddRoundInput!) {\n    addRound(input: $input) {\n      __typename\n      ... on AddRoundSuccess { round { id } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n": typeof types.AddRoundDocument,
    "\n  mutation AddMultipleChoiceQuestion($input: AddMultipleChoiceQuestionInput!) {\n    addMultipleChoiceQuestion(input: $input) {\n      __typename\n      ... on AddMultipleChoiceQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n": typeof types.AddMultipleChoiceQuestionDocument,
    "\n  mutation AddFreeTextQuestion($input: AddFreeTextQuestionInput!) {\n    addFreeTextQuestion(input: $input) {\n      __typename\n      ... on AddFreeTextQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n": typeof types.AddFreeTextQuestionDocument,
    "\n  mutation DeleteQuestion($input: DeleteQuestionInput!) {\n    deleteQuestion(input: $input) {\n      __typename\n      ... on NotFoundError { message }\n    }\n  }\n": typeof types.DeleteQuestionDocument,
    "\n  mutation CreateGame($input: CreateGameInput!) {\n    createGame(input: $input) {\n      __typename\n      ... on CreateGameSuccess { hostToken game { id joinCode } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n": typeof types.CreateGameDocument,
    "\n  query HostGame($id: ID!) {\n    game(id: $id) {\n      id joinCode status quizTitle questionNumber questionCount questionDeadline answerCount revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } correctChoice { id } }\n        ... on FreeTextQuestion { acceptedAnswers }\n      }\n      players { id displayName }\n      leaderboard { rank score player { id displayName } }\n      answers { id text awardedPoints markedBy choice { label } player { id displayName } question { points } }\n    }\n  }\n": typeof types.HostGameDocument,
    "\n  mutation OpenNextQuestion($input: GameControlInput!) {\n    openNextQuestion(input: $input) { ...GameControlResult }\n  }\n": typeof types.OpenNextQuestionDocument,
    "\n  mutation CloseQuestion($input: GameControlInput!) {\n    closeQuestion(input: $input) { ...GameControlResult }\n  }\n": typeof types.CloseQuestionDocument,
    "\n  mutation FinishGame($input: GameControlInput!) {\n    finishGame(input: $input) { ...GameControlResult }\n  }\n": typeof types.FinishGameDocument,
    "\n  fragment GameControlResult on GameControlPayload {\n    __typename\n    ... on GameControlSuccess { game { id status questionNumber } }\n    ... on InvalidStateError { message }\n    ... on NotFoundError { message }\n  }\n": typeof types.GameControlResultFragmentDoc,
    "\n  mutation OverrideMark($input: OverrideMarkInput!) {\n    overrideMark(input: $input) {\n      __typename\n      ... on OverrideMarkSuccess { answer { id awardedPoints markedBy } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n": typeof types.OverrideMarkDocument,
    "\n  query GameByJoinCode($joinCode: String!) {\n    gameByJoinCode(joinCode: $joinCode) { id quizTitle status }\n  }\n": typeof types.GameByJoinCodeDocument,
    "\n  mutation JoinGame($input: JoinGameInput!) {\n    joinGame(input: $input) {\n      __typename\n      ... on JoinGameSuccess { playerToken game { id } player { id displayName } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n      ... on DisplayNameTakenError { message }\n      ... on InvalidStateError { message }\n    }\n  }\n": typeof types.JoinGameDocument,
    "\n  query PlayerGame($id: ID!) {\n    game(id: $id) {\n      id status quizTitle questionNumber questionCount questionDeadline revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } }\n      }\n      myAnswer { id text awardedPoints choice { id label } }\n      leaderboard { rank score player { id displayName } }\n    }\n  }\n": typeof types.PlayerGameDocument,
    "\n  mutation SubmitAnswer($input: SubmitAnswerInput!) {\n    submitAnswer(input: $input) {\n      __typename\n      ... on SubmitAnswerSuccess { answer { id } }\n      ... on ValidationError { message }\n      ... on InvalidStateError { message }\n      ... on AlreadyAnsweredError { message }\n    }\n  }\n": typeof types.SubmitAnswerDocument,
    "\n  subscription GameEvents($gameId: ID!) {\n    gameEvents(gameId: $gameId) { __typename game { id status } }\n  }\n": typeof types.GameEventsDocument,
    "\n  subscription Leaderboard($gameId: ID!) {\n    leaderboard(gameId: $gameId) { rank score player { id displayName } }\n  }\n": typeof types.LeaderboardDocument,
};
const documents: Documents = {
    "\n  query Quizzes {\n    quizzes { id title description questionCount updatedAt }\n  }\n": types.QuizzesDocument,
    "\n  query QuizEditor($id: ID!) {\n    quiz(id: $id) {\n      id title description questionCount\n      rounds {\n        id position title\n        questions {\n          __typename id position prompt points timeLimitSeconds\n          ... on MultipleChoiceQuestion { choices { id label } correctChoice { id label } }\n          ... on FreeTextQuestion { acceptedAnswers }\n        }\n      }\n    }\n  }\n": types.QuizEditorDocument,
    "\n  mutation CreateQuiz($input: CreateQuizInput!) {\n    createQuiz(input: $input) {\n      __typename\n      ... on CreateQuizSuccess { quiz { id title } }\n      ... on ValidationError { message }\n    }\n  }\n": types.CreateQuizDocument,
    "\n  mutation AddRound($input: AddRoundInput!) {\n    addRound(input: $input) {\n      __typename\n      ... on AddRoundSuccess { round { id } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n": types.AddRoundDocument,
    "\n  mutation AddMultipleChoiceQuestion($input: AddMultipleChoiceQuestionInput!) {\n    addMultipleChoiceQuestion(input: $input) {\n      __typename\n      ... on AddMultipleChoiceQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n": types.AddMultipleChoiceQuestionDocument,
    "\n  mutation AddFreeTextQuestion($input: AddFreeTextQuestionInput!) {\n    addFreeTextQuestion(input: $input) {\n      __typename\n      ... on AddFreeTextQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n": types.AddFreeTextQuestionDocument,
    "\n  mutation DeleteQuestion($input: DeleteQuestionInput!) {\n    deleteQuestion(input: $input) {\n      __typename\n      ... on NotFoundError { message }\n    }\n  }\n": types.DeleteQuestionDocument,
    "\n  mutation CreateGame($input: CreateGameInput!) {\n    createGame(input: $input) {\n      __typename\n      ... on CreateGameSuccess { hostToken game { id joinCode } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n": types.CreateGameDocument,
    "\n  query HostGame($id: ID!) {\n    game(id: $id) {\n      id joinCode status quizTitle questionNumber questionCount questionDeadline answerCount revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } correctChoice { id } }\n        ... on FreeTextQuestion { acceptedAnswers }\n      }\n      players { id displayName }\n      leaderboard { rank score player { id displayName } }\n      answers { id text awardedPoints markedBy choice { label } player { id displayName } question { points } }\n    }\n  }\n": types.HostGameDocument,
    "\n  mutation OpenNextQuestion($input: GameControlInput!) {\n    openNextQuestion(input: $input) { ...GameControlResult }\n  }\n": types.OpenNextQuestionDocument,
    "\n  mutation CloseQuestion($input: GameControlInput!) {\n    closeQuestion(input: $input) { ...GameControlResult }\n  }\n": types.CloseQuestionDocument,
    "\n  mutation FinishGame($input: GameControlInput!) {\n    finishGame(input: $input) { ...GameControlResult }\n  }\n": types.FinishGameDocument,
    "\n  fragment GameControlResult on GameControlPayload {\n    __typename\n    ... on GameControlSuccess { game { id status questionNumber } }\n    ... on InvalidStateError { message }\n    ... on NotFoundError { message }\n  }\n": types.GameControlResultFragmentDoc,
    "\n  mutation OverrideMark($input: OverrideMarkInput!) {\n    overrideMark(input: $input) {\n      __typename\n      ... on OverrideMarkSuccess { answer { id awardedPoints markedBy } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n": types.OverrideMarkDocument,
    "\n  query GameByJoinCode($joinCode: String!) {\n    gameByJoinCode(joinCode: $joinCode) { id quizTitle status }\n  }\n": types.GameByJoinCodeDocument,
    "\n  mutation JoinGame($input: JoinGameInput!) {\n    joinGame(input: $input) {\n      __typename\n      ... on JoinGameSuccess { playerToken game { id } player { id displayName } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n      ... on DisplayNameTakenError { message }\n      ... on InvalidStateError { message }\n    }\n  }\n": types.JoinGameDocument,
    "\n  query PlayerGame($id: ID!) {\n    game(id: $id) {\n      id status quizTitle questionNumber questionCount questionDeadline revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } }\n      }\n      myAnswer { id text awardedPoints choice { id label } }\n      leaderboard { rank score player { id displayName } }\n    }\n  }\n": types.PlayerGameDocument,
    "\n  mutation SubmitAnswer($input: SubmitAnswerInput!) {\n    submitAnswer(input: $input) {\n      __typename\n      ... on SubmitAnswerSuccess { answer { id } }\n      ... on ValidationError { message }\n      ... on InvalidStateError { message }\n      ... on AlreadyAnsweredError { message }\n    }\n  }\n": types.SubmitAnswerDocument,
    "\n  subscription GameEvents($gameId: ID!) {\n    gameEvents(gameId: $gameId) { __typename game { id status } }\n  }\n": types.GameEventsDocument,
    "\n  subscription Leaderboard($gameId: ID!) {\n    leaderboard(gameId: $gameId) { rank score player { id displayName } }\n  }\n": types.LeaderboardDocument,
};

/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 *
 *
 * @example
 * ```ts
 * const query = graphql(`query GetUser($id: ID!) { user(id: $id) { name } }`);
 * ```
 *
 * The query argument is unknown!
 * Please regenerate the types.
 */
export function graphql(source: string): unknown;

/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  query Quizzes {\n    quizzes { id title description questionCount updatedAt }\n  }\n"): (typeof documents)["\n  query Quizzes {\n    quizzes { id title description questionCount updatedAt }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  query QuizEditor($id: ID!) {\n    quiz(id: $id) {\n      id title description questionCount\n      rounds {\n        id position title\n        questions {\n          __typename id position prompt points timeLimitSeconds\n          ... on MultipleChoiceQuestion { choices { id label } correctChoice { id label } }\n          ... on FreeTextQuestion { acceptedAnswers }\n        }\n      }\n    }\n  }\n"): (typeof documents)["\n  query QuizEditor($id: ID!) {\n    quiz(id: $id) {\n      id title description questionCount\n      rounds {\n        id position title\n        questions {\n          __typename id position prompt points timeLimitSeconds\n          ... on MultipleChoiceQuestion { choices { id label } correctChoice { id label } }\n          ... on FreeTextQuestion { acceptedAnswers }\n        }\n      }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation CreateQuiz($input: CreateQuizInput!) {\n    createQuiz(input: $input) {\n      __typename\n      ... on CreateQuizSuccess { quiz { id title } }\n      ... on ValidationError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation CreateQuiz($input: CreateQuizInput!) {\n    createQuiz(input: $input) {\n      __typename\n      ... on CreateQuizSuccess { quiz { id title } }\n      ... on ValidationError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation AddRound($input: AddRoundInput!) {\n    addRound(input: $input) {\n      __typename\n      ... on AddRoundSuccess { round { id } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation AddRound($input: AddRoundInput!) {\n    addRound(input: $input) {\n      __typename\n      ... on AddRoundSuccess { round { id } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation AddMultipleChoiceQuestion($input: AddMultipleChoiceQuestionInput!) {\n    addMultipleChoiceQuestion(input: $input) {\n      __typename\n      ... on AddMultipleChoiceQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation AddMultipleChoiceQuestion($input: AddMultipleChoiceQuestionInput!) {\n    addMultipleChoiceQuestion(input: $input) {\n      __typename\n      ... on AddMultipleChoiceQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation AddFreeTextQuestion($input: AddFreeTextQuestionInput!) {\n    addFreeTextQuestion(input: $input) {\n      __typename\n      ... on AddFreeTextQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation AddFreeTextQuestion($input: AddFreeTextQuestionInput!) {\n    addFreeTextQuestion(input: $input) {\n      __typename\n      ... on AddFreeTextQuestionSuccess { question { id } }\n      ... on ValidationError { message violations { field message } }\n      ... on NotFoundError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation DeleteQuestion($input: DeleteQuestionInput!) {\n    deleteQuestion(input: $input) {\n      __typename\n      ... on NotFoundError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation DeleteQuestion($input: DeleteQuestionInput!) {\n    deleteQuestion(input: $input) {\n      __typename\n      ... on NotFoundError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation CreateGame($input: CreateGameInput!) {\n    createGame(input: $input) {\n      __typename\n      ... on CreateGameSuccess { hostToken game { id joinCode } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation CreateGame($input: CreateGameInput!) {\n    createGame(input: $input) {\n      __typename\n      ... on CreateGameSuccess { hostToken game { id joinCode } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  query HostGame($id: ID!) {\n    game(id: $id) {\n      id joinCode status quizTitle questionNumber questionCount questionDeadline answerCount revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } correctChoice { id } }\n        ... on FreeTextQuestion { acceptedAnswers }\n      }\n      players { id displayName }\n      leaderboard { rank score player { id displayName } }\n      answers { id text awardedPoints markedBy choice { label } player { id displayName } question { points } }\n    }\n  }\n"): (typeof documents)["\n  query HostGame($id: ID!) {\n    game(id: $id) {\n      id joinCode status quizTitle questionNumber questionCount questionDeadline answerCount revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } correctChoice { id } }\n        ... on FreeTextQuestion { acceptedAnswers }\n      }\n      players { id displayName }\n      leaderboard { rank score player { id displayName } }\n      answers { id text awardedPoints markedBy choice { label } player { id displayName } question { points } }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation OpenNextQuestion($input: GameControlInput!) {\n    openNextQuestion(input: $input) { ...GameControlResult }\n  }\n"): (typeof documents)["\n  mutation OpenNextQuestion($input: GameControlInput!) {\n    openNextQuestion(input: $input) { ...GameControlResult }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation CloseQuestion($input: GameControlInput!) {\n    closeQuestion(input: $input) { ...GameControlResult }\n  }\n"): (typeof documents)["\n  mutation CloseQuestion($input: GameControlInput!) {\n    closeQuestion(input: $input) { ...GameControlResult }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation FinishGame($input: GameControlInput!) {\n    finishGame(input: $input) { ...GameControlResult }\n  }\n"): (typeof documents)["\n  mutation FinishGame($input: GameControlInput!) {\n    finishGame(input: $input) { ...GameControlResult }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  fragment GameControlResult on GameControlPayload {\n    __typename\n    ... on GameControlSuccess { game { id status questionNumber } }\n    ... on InvalidStateError { message }\n    ... on NotFoundError { message }\n  }\n"): (typeof documents)["\n  fragment GameControlResult on GameControlPayload {\n    __typename\n    ... on GameControlSuccess { game { id status questionNumber } }\n    ... on InvalidStateError { message }\n    ... on NotFoundError { message }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation OverrideMark($input: OverrideMarkInput!) {\n    overrideMark(input: $input) {\n      __typename\n      ... on OverrideMarkSuccess { answer { id awardedPoints markedBy } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation OverrideMark($input: OverrideMarkInput!) {\n    overrideMark(input: $input) {\n      __typename\n      ... on OverrideMarkSuccess { answer { id awardedPoints markedBy } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  query GameByJoinCode($joinCode: String!) {\n    gameByJoinCode(joinCode: $joinCode) { id quizTitle status }\n  }\n"): (typeof documents)["\n  query GameByJoinCode($joinCode: String!) {\n    gameByJoinCode(joinCode: $joinCode) { id quizTitle status }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation JoinGame($input: JoinGameInput!) {\n    joinGame(input: $input) {\n      __typename\n      ... on JoinGameSuccess { playerToken game { id } player { id displayName } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n      ... on DisplayNameTakenError { message }\n      ... on InvalidStateError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation JoinGame($input: JoinGameInput!) {\n    joinGame(input: $input) {\n      __typename\n      ... on JoinGameSuccess { playerToken game { id } player { id displayName } }\n      ... on ValidationError { message }\n      ... on NotFoundError { message }\n      ... on DisplayNameTakenError { message }\n      ... on InvalidStateError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  query PlayerGame($id: ID!) {\n    game(id: $id) {\n      id status quizTitle questionNumber questionCount questionDeadline revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } }\n      }\n      myAnswer { id text awardedPoints choice { id label } }\n      leaderboard { rank score player { id displayName } }\n    }\n  }\n"): (typeof documents)["\n  query PlayerGame($id: ID!) {\n    game(id: $id) {\n      id status quizTitle questionNumber questionCount questionDeadline revealedAnswer\n      currentQuestion {\n        __typename id prompt points\n        ... on MultipleChoiceQuestion { choices { id label } }\n      }\n      myAnswer { id text awardedPoints choice { id label } }\n      leaderboard { rank score player { id displayName } }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  mutation SubmitAnswer($input: SubmitAnswerInput!) {\n    submitAnswer(input: $input) {\n      __typename\n      ... on SubmitAnswerSuccess { answer { id } }\n      ... on ValidationError { message }\n      ... on InvalidStateError { message }\n      ... on AlreadyAnsweredError { message }\n    }\n  }\n"): (typeof documents)["\n  mutation SubmitAnswer($input: SubmitAnswerInput!) {\n    submitAnswer(input: $input) {\n      __typename\n      ... on SubmitAnswerSuccess { answer { id } }\n      ... on ValidationError { message }\n      ... on InvalidStateError { message }\n      ... on AlreadyAnsweredError { message }\n    }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  subscription GameEvents($gameId: ID!) {\n    gameEvents(gameId: $gameId) { __typename game { id status } }\n  }\n"): (typeof documents)["\n  subscription GameEvents($gameId: ID!) {\n    gameEvents(gameId: $gameId) { __typename game { id status } }\n  }\n"];
/**
 * The graphql function is used to parse GraphQL queries into a document that can be used by GraphQL clients.
 */
export function graphql(source: "\n  subscription Leaderboard($gameId: ID!) {\n    leaderboard(gameId: $gameId) { rank score player { id displayName } }\n  }\n"): (typeof documents)["\n  subscription Leaderboard($gameId: ID!) {\n    leaderboard(gameId: $gameId) { rank score player { id displayName } }\n  }\n"];

export function graphql(source: string) {
  return (documents as any)[source] ?? {};
}

export type DocumentType<TDocumentNode extends DocumentNode<any, any>> = TDocumentNode extends DocumentNode<  infer TType,  any>  ? TType  : never;