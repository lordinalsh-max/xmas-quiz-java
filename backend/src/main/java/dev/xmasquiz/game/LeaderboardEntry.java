package dev.xmasquiz.game;

/** @param rank competition ranking: two players on 10 points are both 1st, the next is 3rd */
public record LeaderboardEntry(int rank, Player player, int score) {
}
