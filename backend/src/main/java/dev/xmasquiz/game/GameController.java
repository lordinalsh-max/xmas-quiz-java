package dev.xmasquiz.game;

import dev.xmasquiz.common.Connection;
import dev.xmasquiz.common.Payload;
import dev.xmasquiz.game.GameInputs.CreateGameInput;
import dev.xmasquiz.game.GameInputs.GameControlInput;
import dev.xmasquiz.game.GameInputs.JoinGameInput;
import dev.xmasquiz.game.GameInputs.OverrideMarkInput;
import dev.xmasquiz.game.GameInputs.SubmitAnswerInput;
import dev.xmasquiz.game.GamePayloads.CreateGameSuccess;
import dev.xmasquiz.game.GamePayloads.GameControlSuccess;
import dev.xmasquiz.game.GamePayloads.JoinGameSuccess;
import dev.xmasquiz.game.GamePayloads.OverrideMarkSuccess;
import dev.xmasquiz.game.GamePayloads.SubmitAnswerSuccess;
import dev.xmasquiz.quiz.Choice;
import dev.xmasquiz.quiz.MultipleChoiceQuestion;
import dev.xmasquiz.quiz.Question;
import dev.xmasquiz.quiz.Quiz;
import dev.xmasquiz.quiz.QuizService;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

/**
 * GraphQL resolvers for game.graphqls.
 * <p>
 * Authorisation is per operation, because the callers differ: the admin creates games,
 * anyone with the code can join, only that game's host controls it, and players answer.
 */
@Controller
class GameController {

    private final GameService games;
    private final QuizService quizzes;

    GameController(GameService games, QuizService quizzes) {
        this.games = games;
        this.quizzes = quizzes;
    }

    // ---- Queries ----------------------------------------------------------------------------

    @QueryMapping
    @PreAuthorize("@gameAccess.canView(#id)")
    Game game(@Argument long id) {
        return games.findGame(id).orElse(null);
    }

    /** Public: the join screen uses it to show which quiz the code is for. */
    @QueryMapping
    Game gameByJoinCode(@Argument String joinCode) {
        return games.findGameByJoinCode(joinCode).orElse(null);
    }

    @QueryMapping
    @PreAuthorize("hasRole('ADMIN')")
    Connection<Game> pastGames(@Argument int first, @Argument String after) {
        return games.pastGames(first, after);
    }

    // ---- Mutations --------------------------------------------------------------------------

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    Payload createGame(@Argument CreateGameInput input) {
        return games.createGame(input).toPayload(created -> new CreateGameSuccess(created.game(), created.hostToken()));
    }

    @MutationMapping
    Payload joinGame(@Argument JoinGameInput input) {
        return games.joinGame(input)
                .toPayload(joined -> new JoinGameSuccess(joined.game(), joined.player(), joined.playerToken()));
    }

    @MutationMapping
    @PreAuthorize("@gameAccess.isHost(#input.gameId())")
    Payload openNextQuestion(@Argument GameControlInput input) {
        return games.openNextQuestion(input.gameId()).toPayload(GameControlSuccess::new);
    }

    @MutationMapping
    @PreAuthorize("@gameAccess.isHost(#input.gameId())")
    Payload closeQuestion(@Argument GameControlInput input) {
        return games.closeQuestion(input.gameId()).toPayload(GameControlSuccess::new);
    }

    @MutationMapping
    @PreAuthorize("@gameAccess.isHost(#input.gameId())")
    Payload finishGame(@Argument GameControlInput input) {
        return games.finishGame(input.gameId()).toPayload(GameControlSuccess::new);
    }

    @MutationMapping
    @PreAuthorize("hasRole('PLAYER')")
    Payload submitAnswer(@Argument SubmitAnswerInput input) {
        var player = GameAccess.currentPrincipal().orElseThrow();
        return games.submitAnswer(input, player).toPayload(SubmitAnswerSuccess::new);
    }

    @MutationMapping
    @PreAuthorize("hasRole('HOST') and @gameAccess.isHostOfAnswer(#input.answerId())")
    Payload overrideMark(@Argument OverrideMarkInput input) {
        return games.overrideMark(input).toPayload(OverrideMarkSuccess::new);
    }

    // ---- Game fields ------------------------------------------------------------------------

    @SchemaMapping(typeName = "Game", field = "quizTitle")
    String quizTitle(Game game) {
        return quizzes.findQuiz(game.quizId()).map(Quiz::title).orElse("");
    }

    @SchemaMapping(typeName = "Game", field = "questionCount")
    int questionCount(Game game) {
        return quizzes.questionCount(game.quizId());
    }

    @SchemaMapping(typeName = "Game", field = "currentQuestion")
    Question currentQuestion(Game game) {
        return games.currentQuestion(game).orElse(null);
    }

    @SchemaMapping(typeName = "Game", field = "answerCount")
    int answerCount(Game game) {
        return games.answerCount(game);
    }

    @SchemaMapping(typeName = "Game", field = "revealedAnswer")
    String revealedAnswer(Game game) {
        return games.revealedAnswer(game).orElse(null);
    }

    @SchemaMapping(typeName = "Game", field = "players")
    List<Player> players(Game game) {
        return games.playersOf(game.id());
    }

    @SchemaMapping(typeName = "Game", field = "leaderboard")
    List<LeaderboardEntry> leaderboard(Game game) {
        return games.leaderboard(game.id());
    }

    /** The calling player's answer to the current question, so a reloaded phone knows it already answered. */
    @SchemaMapping(typeName = "Game", field = "myAnswer")
    Answer myAnswer(Game game) {
        return GameAccess.currentPrincipal()
                .filter(p -> p.playerId() != null && p.gameId().equals(game.id()) && game.currentQuestionId() != null)
                .flatMap(p -> games.answerOf(p.playerId(), game.currentQuestionId()))
                .orElse(null);
    }

    /** Host only: every answer to a question (default: the current one), for marking. */
    @SchemaMapping(typeName = "Game", field = "answers")
    @PreAuthorize("@gameAccess.isHost(#game.id())")
    List<Answer> answers(Game game, @Argument Long questionId) {
        var id = questionId != null ? questionId : game.currentQuestionId();
        return id == null ? List.of() : games.answersTo(game.id(), id);
    }

    // ---- Player and Answer fields -----------------------------------------------------------

    /**
     * {@code @BatchMapping}: one call for all players in the response, instead of one query per
     * player. Spring for GraphQL registers a DataLoader for it behind the scenes.
     */
    @BatchMapping(typeName = "Player", field = "score")
    Map<Player, Integer> score(List<Player> players) {
        var scores = games.scoresOf(players.stream().map(Player::id).toList());
        return players.stream().collect(Collectors.toMap(
                p -> p, p -> scores.getOrDefault(p.id(), 0), (a, b) -> a));
    }

    @SchemaMapping(typeName = "Answer", field = "player")
    Player answerPlayer(Answer answer) {
        return games.findPlayer(answer.playerId()).orElseThrow();
    }

    @SchemaMapping(typeName = "Answer", field = "question")
    Question answerQuestion(Answer answer) {
        return quizzes.findQuestion(answer.questionId()).orElseThrow();
    }

    @SchemaMapping(typeName = "Answer", field = "choice")
    Choice answerChoice(Answer answer) {
        if (answer.choiceIndex() == null) {
            return null;
        }
        return quizzes.findQuestion(answer.questionId()).orElse(null) instanceof MultipleChoiceQuestion mc
                ? mc.choices().get(answer.choiceIndex())
                : null;
    }
}
