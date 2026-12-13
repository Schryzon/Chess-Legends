package chesslegends.controller;

import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import java.util.Objects;

public record MatchConfig(
        TimeControl timeControl,
        AiDifficulty aiDifficulty,
        PlayerSeat whiteSeat,
        PlayerSeat blackSeat) {

    public MatchConfig {
        Objects.requireNonNull(timeControl, "timeControl must not be null");
        Objects.requireNonNull(whiteSeat, "whiteSeat must not be null");
        Objects.requireNonNull(blackSeat, "blackSeat must not be null");
    }

    public static MatchConfig defaultLocalGuest(TimeControl timeControl) {
        return new MatchConfig(
                timeControl,
                null,
                PlayerSeat.guest(PlayerColor.WHITE),
                PlayerSeat.guest(PlayerColor.BLACK));
    }

    public boolean isVsAi() {
        return aiDifficulty != null;
    }

    public PlayerColor getAiColor() {
        if (!isVsAi()) {
            return null;
        }
        return whiteSeat.ai() ? PlayerColor.WHITE : PlayerColor.BLACK;
    }

    public PlayerColor getHumanColorInVsAi() {
        PlayerColor aiColor = getAiColor();
        return aiColor == null ? null : aiColor.opponent();
    }

    public boolean isAiTurn(PlayerColor activeColor) {
        return isVsAi() && activeColor != null && activeColor == getAiColor();
    }

    public MatchConfig withSwappedSides() {
        return new MatchConfig(
                timeControl,
                aiDifficulty,
                blackSeat.withColor(PlayerColor.WHITE),
                whiteSeat.withColor(PlayerColor.BLACK));
    }

    public boolean isRankedMatch(boolean databaseOnline) {
        if (!databaseOnline) {
            return false;
        }
        if (isVsAi()) {
            PlayerSeat human = whiteSeat.ai() ? blackSeat : whiteSeat;
            return human.isRegisteredHuman();
        }
        if (!whiteSeat.isRegisteredHuman() || !blackSeat.isRegisteredHuman()) {
            return false;
        }
        return whiteSeat.registeredPlayer().getPlayerId() != blackSeat.registeredPlayer().getPlayerId();
    }
}
