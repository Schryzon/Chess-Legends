package chesslegends.domain.rules;

import chesslegends.domain.model.enums.RankTier;

public record EloOutcome(
        int whiteNewElo,
        int whiteDelta,
        int blackNewElo,
        int blackDelta) {

    public RankTier getWhiteRankTier() {
        return RankTier.fromElo(whiteNewElo);
    }

    public RankTier getBlackRankTier() {
        return RankTier.fromElo(blackNewElo);
    }
}
