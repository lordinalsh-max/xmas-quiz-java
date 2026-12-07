package dev.xmasquiz.security;

/**
 * Who a host or player token belongs to. It becomes the {@code Authentication}'s principal,
 * so authorisation checks can compare {@link #gameId()} with the game being acted on.
 *
 * @param role     {@link Roles#HOST} or {@link Roles#PLAYER}
 * @param playerId the player's ID, or {@code null} for the host
 */
public record GamePrincipal(Roles role, Long gameId, Long playerId) {

    public static GamePrincipal host(long gameId) {
        return new GamePrincipal(Roles.HOST, gameId, null);
    }

    public static GamePrincipal player(long gameId, long playerId) {
        return new GamePrincipal(Roles.PLAYER, gameId, playerId);
    }
}
