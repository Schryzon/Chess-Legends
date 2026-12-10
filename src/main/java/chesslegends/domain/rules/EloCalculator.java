package chesslegends.domain.rules;

import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import java.util.Objects;

public final class EloCalculator {
    public static final int INITIAL_ELO = 1200;
    public static final int MIN_ELO = 100;
    public static final int K_FACTOR_PVP = 32;
    public static final int K_FACTOR_VS_AI = 16;

    private EloCalculator() {
    }

    public static double expectedScore(int ratingA, int ratingB) {
        return 1.0 / (1.0 + Math.pow(10.0, (ratingB - ratingA) / 400.0));
    }

    public static int computeDelta(int ratingA, int ratingB, double actualScoreA, int kFactor) {
        double expected = expectedScore(ratingA, ratingB);
        return (int) Math.round(kFactor * (actualScoreA - expected));
    }

    public static int applyDelta(int currentRating, int delta) {
        return Math.max(MIN_ELO, currentRating + delta);
    }

    public static EloOutcome calculatePvp(int whiteElo, int blackElo, MatchStatus terminalStatus) {
        requireTerminal(terminalStatus);
        double whiteScore = scoreFor(PlayerColor.WHITE, terminalStatus);
        double blackScore = scoreFor(PlayerColor.BLACK, terminalStatus);

        int rawWhiteDelta = computeDelta(whiteElo, blackElo, whiteScore, K_FACTOR_PVP);
        int rawBlackDelta = computeDelta(blackElo, whiteElo, blackScore, K_FACTOR_PVP);

        int newWhite = applyDelta(whiteElo, rawWhiteDelta);
        int newBlack = applyDelta(blackElo, rawBlackDelta);
        return new EloOutcome(newWhite, newWhite - whiteElo, newBlack, newBlack - blackElo);
    }

    public static EloOutcome calculateVsAi(
            int humanElo,
            PlayerColor humanColor,
            AiDifficulty difficulty,
            MatchStatus terminalStatus) {
        Objects.requireNonNull(humanColor, "humanColor must not be null");
        Objects.requireNonNull(difficulty, "difficulty must not be null");
        requireTerminal(terminalStatus);

        int aiVirtualElo = difficulty.getVirtualElo();
        double humanScore = scoreFor(humanColor, terminalStatus);
        int rawHumanDelta = computeDelta(humanElo, aiVirtualElo, humanScore, K_FACTOR_VS_AI);
        int newHuman = applyDelta(humanElo, rawHumanDelta);
        int appliedDelta = newHuman - humanElo;

        if (humanColor == PlayerColor.WHITE) {
            return new EloOutcome(newHuman, appliedDelta, aiVirtualElo, 0);
        }
        return new EloOutcome(aiVirtualElo, 0, newHuman, appliedDelta);
    }

    private static double scoreFor(PlayerColor color, MatchStatus terminalStatus) {
        if (terminalStatus == MatchStatus.DRAW) {
            return 0.5;
        }
        return terminalStatus.getWinnerColor() == color ? 1.0 : 0.0;
    }

    private static void requireTerminal(MatchStatus status) {
        if (status == null || !status.isTerminal()) {
            throw new IllegalArgumentException("Expected terminal MatchStatus, got: " + status);
        }
    }
}
