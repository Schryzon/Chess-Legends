package chesslegends.controller;

import chesslegends.concurrency.DbWorkerThread;
import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.rules.EloCalculator;
import chesslegends.domain.rules.EloOutcome;
import chesslegends.infrastructure.dao.MariaDbConnectionFactory;
import chesslegends.infrastructure.dao.MatchPersistenceService;
import chesslegends.infrastructure.dao.entity.MatchEntity;
import chesslegends.infrastructure.dao.entity.MatchMoveEntity;
import chesslegends.infrastructure.dao.entity.PlayerEloChange;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// Converts a finished domain match into DAO entities and saves it on a DbWorkerThread.
public final class MatchRecorder {

    private final MatchPersistenceService persistenceService;

    public MatchRecorder(MariaDbConnectionFactory connectionFactory) {
        this.persistenceService = new MatchPersistenceService(connectionFactory);
    }

    public void saveAsync(MatchConfig config, GameSnapshot finalSnapshot, Consumer<String> logOnEdt) {
        saveAsync(config, finalSnapshot, logOnEdt, null);
    }

    public void saveAsync(
            MatchConfig config,
            GameSnapshot finalSnapshot,
            Consumer<String> logOnEdt,
            Runnable onSavedEdt) {
        if (config == null || finalSnapshot == null || !finalSnapshot.getStatus().isTerminal()) {
            return;
        }
        MatchRecord record = buildRecord(config, finalSnapshot);
        if (!record.isRanked()) {
            logOnEdt.accept("Unranked match: result and ELO are not stored.");
            return;
        }
        DbWorkerThread.runAsync(
                "save-match",
                () -> persistenceService.recordCompletedMatch(record.match(), record.moves(), record.eloChanges()),
                matchId -> {
                    applyNewRatings(config, record.outcome());
                    logOnEdt.accept("Match #" + matchId + " saved. " + describeDeltas(record.match()));
                    if (onSavedEdt != null) {
                        onSavedEdt.run();
                    }
                },
                error -> logOnEdt.accept("Match not saved: " + error.getMessage()));
    }

    public static MatchRecord buildRecord(MatchConfig config, GameSnapshot snapshot) {
        MatchStatus status = snapshot.getStatus();
        PlayerSeat white = config.whiteSeat();
        PlayerSeat black = config.blackSeat();
        EloOutcome outcome = calculateEloOutcome(config, status);

        MatchEntity match = new MatchEntity();
        match.setWhitePlayerId(white.isRegisteredHuman() ? white.registeredPlayer().getPlayerId() : null);
        match.setBlackPlayerId(black.isRegisteredHuman() ? black.registeredPlayer().getPlayerId() : null);
        match.setTimeControlCode(config.timeControl().name());
        match.setAiDifficulty(config.isVsAi() ? config.aiDifficulty().name() : null);
        PlayerColor winner = status.getWinnerColor();
        match.setWinnerColor(winner == null ? null : winner.name());
        match.setEndReason(snapshot.getEndReason() == null ? "RESIGNATION" : snapshot.getEndReason().name());
        match.setStartedAt(toLocal(snapshot.getStartedAt()));
        match.setFinishedAt(toLocal(snapshot.getFinishedAt()));

        List<PlayerEloChange> eloChanges = new ArrayList<>();
        if (outcome != null) {
            if (white.isRegisteredHuman()) {
                match.setWhiteEloDelta(outcome.whiteDelta());
                eloChanges.add(new PlayerEloChange(white.registeredPlayer().getPlayerId(), outcome.whiteNewElo()));
            }
            if (black.isRegisteredHuman()) {
                match.setBlackEloDelta(outcome.blackDelta());
                eloChanges.add(new PlayerEloChange(black.registeredPlayer().getPlayerId(), outcome.blackNewElo()));
            }
        }
        return new MatchRecord(match, toMoveEntities(snapshot.getMoveHistory()), eloChanges, outcome);
    }

    // Ranked only when every human seat holds a distinct registered account: PvP K=32, vs AI K=16.
    public static EloOutcome calculateEloOutcome(MatchConfig config, MatchStatus status) {
        if (config == null || status == null || !status.isTerminal()) {
            return null;
        }
        PlayerSeat white = config.whiteSeat();
        PlayerSeat black = config.blackSeat();
        if (config.isVsAi()) {
            PlayerSeat human = white.ai() ? black : white;
            if (!human.isRegisteredHuman()) {
                return null;
            }
            return EloCalculator.calculateVsAi(
                    human.registeredPlayer().getEloRating(), human.color(), config.aiDifficulty(), status);
        }
        if (!white.isRegisteredHuman() || !black.isRegisteredHuman()) {
            return null;
        }
        if (white.registeredPlayer().getPlayerId() == black.registeredPlayer().getPlayerId()) {
            return null;
        }
        return EloCalculator.calculatePvp(
                white.registeredPlayer().getEloRating(), black.registeredPlayer().getEloRating(), status);
    }

    private static List<MatchMoveEntity> toMoveEntities(List<RecordedMove> history) {
        List<MatchMoveEntity> moves = new ArrayList<>();
        for (RecordedMove move : history) {
            moves.add(new MatchMoveEntity(
                    move.plyNumber(),
                    move.pieceType().name(),
                    move.skillAction() ? MatchMoveEntity.ACTION_SKILL : MatchMoveEntity.ACTION_NORMAL_MOVE,
                    move.fromSquare(),
                    move.toSquare(),
                    move.capturedPiece() == null ? null : move.capturedPiece().name()));
        }
        return moves;
    }

    // Keeps the seat's cached rating in sync so a rematch starts from the stored ELO.
    private static void applyNewRatings(MatchConfig config, EloOutcome outcome) {
        if (outcome == null) {
            return;
        }
        PlayerEntity white = config.whiteSeat().registeredPlayer();
        PlayerEntity black = config.blackSeat().registeredPlayer();
        if (white != null) {
            white.setEloRating(outcome.whiteNewElo());
        }
        if (black != null) {
            black.setEloRating(outcome.blackNewElo());
        }
    }

    private static String describeDeltas(MatchEntity match) {
        return "ELO White " + signed(match.getWhiteEloDelta()) + ", Black " + signed(match.getBlackEloDelta());
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : String.valueOf(value);
    }

    private static LocalDateTime toLocal(Instant instant) {
        return instant == null ? LocalDateTime.now() : LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    public record MatchRecord(
            MatchEntity match,
            List<MatchMoveEntity> moves,
            List<PlayerEloChange> eloChanges,
            EloOutcome outcome) {

        public boolean isRanked() {
            return outcome != null;
        }
    }
}
