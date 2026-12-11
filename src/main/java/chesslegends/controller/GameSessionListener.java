package chesslegends.controller;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;

public interface GameSessionListener {

    void onMatchStarted(MatchConfig config, GameSnapshot initialSnapshot);

    void onSnapshotUpdated(GameSnapshot snapshot);

    void onClockUpdated(long whiteTimeMs, long blackTimeMs, TimeControl timeControl, PlayerColor activeColor);

    void onBattleLog(String message);

    void onAiThinkingChanged(boolean thinking);

    void onDatabaseStatusChanged(boolean online, String statusMessage);

    void onMatchEnded(GameSnapshot finalSnapshot, String summaryMessage);

    default void onSeatsUpdated(MatchConfig config) {
    }
}
