package chesslegends.controller;

import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.RankTier;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import java.util.Objects;

public record PlayerSeat(
        PlayerColor color,
        boolean guest,
        boolean ai,
        AiDifficulty aiDifficulty,
        PlayerEntity registeredPlayer) {

    public PlayerSeat {
        Objects.requireNonNull(color, "color must not be null");
        if (ai && aiDifficulty == null) {
            throw new IllegalArgumentException("AI seat requires non-null aiDifficulty");
        }
        if (!guest && !ai && registeredPlayer == null) {
            throw new IllegalArgumentException("Registered human seat requires non-null registeredPlayer");
        }
    }

    public static PlayerSeat guest(PlayerColor color) {
        return new PlayerSeat(color, true, false, null, null);
    }

    public static PlayerSeat registered(PlayerColor color, PlayerEntity player) {
        return new PlayerSeat(color, false, false, null, player);
    }

    public static PlayerSeat ai(PlayerColor color, AiDifficulty difficulty) {
        return new PlayerSeat(color, false, true, difficulty, null);
    }

    public boolean isRegisteredHuman() {
        return !guest && !ai && registeredPlayer != null;
    }

    public PlayerSeat withColor(PlayerColor newColor) {
        return new PlayerSeat(newColor, guest, ai, aiDifficulty, registeredPlayer);
    }

    public String getDisplayName() {
        if (ai) {
            return "Bot (" + aiDifficulty.name() + ")";
        }
        if (guest || registeredPlayer == null) {
            return "Guest (" + color.name() + ")";
        }
        return registeredPlayer.getUsername();
    }

    public String getRankBadgeText() {
        if (ai) {
            int elo = aiDifficulty.getVirtualElo();
            return RankTier.fromElo(elo).getDisplayName() + " | " + elo + " ELO";
        }
        if (guest || registeredPlayer == null) {
            return "Unranked Guest";
        }
        int elo = registeredPlayer.getEloRating();
        return RankTier.fromElo(elo).getDisplayName() + " | " + elo + " ELO";
    }
}
