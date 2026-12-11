package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.LeaderboardEntry;
import chesslegends.infrastructure.dao.entity.MatchEntity;
import chesslegends.infrastructure.dao.entity.MatchMoveEntity;
import chesslegends.infrastructure.dao.entity.PlayerEloChange;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Console check against a live MariaDB: java -cp "out;lib/*" chesslegends.infrastructure.dao.DaoIntegrationTest
// Every row it creates uses the "it_" username prefix and is deleted at the end.
public final class DaoIntegrationTest {

    private static final String TEST_PREFIX = "it_";
    private static final String TEST_LIKE = "it\\_%";
    private static final int LONG_GAME_PLIES = 120;

    private final MariaDbConnectionFactory factory = new MariaDbConnectionFactory();
    private final PlayerDao playerDao = new JdbcPlayerDao(factory);
    private final TimeControlDao timeControlDao = new JdbcTimeControlDao(factory);
    private final MatchDao matchDao = new JdbcMatchDao(factory);
    private final MatchMoveDao matchMoveDao = new JdbcMatchMoveDao(factory);
    private final MatchPersistenceService service = new MatchPersistenceService(factory);
    private final List<Long> createdMatchIds = new ArrayList<>();
    private int failures;

    public static void main(String[] args) throws SQLException {
        DaoIntegrationTest test = new DaoIntegrationTest();
        if (!test.factory.isAvailable()) {
            System.out.println("FAIL database not reachable at " + test.factory.getUrl());
            System.exit(1);
        }
        try {
            test.run();
        } finally {
            test.cleanup();
        }
        System.out.println(test.failures == 0 ? "ALL PASS" : test.failures + " FAILED");
        System.exit(test.failures == 0 ? 0 : 1);
    }

    private void run() throws SQLException {
        cleanup();
        long white = register("alpha", "1111");
        long black = register("beta", "2222");
        check(timeControlDao.findByCode("NORMAL").isPresent(), "time control NORMAL exists");

        long pvpId = service.recordCompletedMatch(
                newMatch(white, black, null, "WHITE", "CHECKMATE"),
                buildMoves(LONG_GAME_PLIES),
                List.of(new PlayerEloChange(white, 1216), new PlayerEloChange(black, 1184)));
        createdMatchIds.add(pvpId);
        check(pvpId > 0, "PvP match saved with id " + pvpId);
        check(matchMoveDao.findByMatchId(pvpId).size() == LONG_GAME_PLIES,
                "batch saved " + LONG_GAME_PLIES + " plies");
        check(matchMoveDao.findByMatchId(pvpId).get(1).getActorColor().equals("BLACK"),
                "ply 2 belongs to BLACK");
        check(playerDao.findById(white).get().getEloRating() == 1216, "white ELO updated to 1216");
        check(playerDao.findById(black).get().getEloRating() == 1184, "black ELO updated to 1184");
        check(matchDao.findById(pvpId).get().getWhiteEloDelta() == 16, "ELO delta stored on match");
        check(!matchDao.findByPlayerId(white, 10).isEmpty(), "match history by player");

        long aiId = service.recordCompletedMatch(
                newMatch(white, null, "HARD", null, "STALEMATE"), buildMoves(10), List.of());
        createdMatchIds.add(aiId);
        MatchEntity aiMatch = matchDao.findById(aiId).get();
        check(aiMatch.getBlackPlayerId() == null && aiMatch.isDraw() && aiMatch.isVsAi(),
                "vs AI draw keeps NULL seat and NULL winner");

        LeaderboardEntry alpha = findOnLeaderboard(TEST_PREFIX + "alpha");
        check(alpha != null && alpha.getWins() == 1 && alpha.getDraws() == 1 && alpha.getGamesPlayed() == 2,
                "leaderboard derives W1 D1 for alpha: " + alpha);

        checkRollback(white);
    }

    private void checkRollback(long playerId) throws SQLException {
        int matchesBefore = countMatches();
        List<MatchMoveEntity> brokenMoves = buildMoves(4);
        brokenMoves.add(new MatchMoveEntity(4, "PAWN", MatchMoveEntity.ACTION_NORMAL_MOVE, "a2", "a3", null));
        try {
            service.recordCompletedMatch(
                    newMatch(playerId, null, "EASY", "WHITE", "TIMEOUT"),
                    brokenMoves,
                    List.of(new PlayerEloChange(playerId, 9999)));
            check(false, "duplicate ply must fail");
        } catch (SQLException expected) {
            check(countMatches() == matchesBefore, "rollback removed the match header");
            check(playerDao.findById(playerId).get().getEloRating() == 1216, "rollback kept the old ELO");
        }
    }

    private long register(String name, String pin) throws SQLException {
        PlayerEntity player = new PlayerEntity(TEST_PREFIX + name, PinHasher.hash(pin));
        long id = playerDao.insert(player);
        check(PinHasher.matches(pin, playerDao.findById(id).get().getPinHash()), "register and login " + name);
        return id;
    }

    private MatchEntity newMatch(Long white, Long black, String ai, String winner, String reason) {
        MatchEntity match = new MatchEntity();
        match.setWhitePlayerId(white);
        match.setBlackPlayerId(black);
        match.setTimeControlCode("NORMAL");
        match.setAiDifficulty(ai);
        match.setWinnerColor(winner);
        match.setEndReason(reason);
        match.setWhiteEloDelta(white != null && winner != null ? 16 : 0);
        match.setBlackEloDelta(black != null && winner != null ? -16 : 0);
        match.setStartedAt(LocalDateTime.now().minusMinutes(5));
        return match;
    }

    private List<MatchMoveEntity> buildMoves(int plies) {
        List<MatchMoveEntity> moves = new ArrayList<>();
        for (int ply = 1; ply <= plies; ply++) {
            String file = String.valueOf((char) ('a' + ply % 8));
            String action = ply % 10 == 0 ? MatchMoveEntity.ACTION_SKILL : MatchMoveEntity.ACTION_NORMAL_MOVE;
            moves.add(new MatchMoveEntity(ply, "KNIGHT", action, file + "1", file + "3", null));
        }
        return moves;
    }

    private LeaderboardEntry findOnLeaderboard(String username) throws SQLException {
        for (LeaderboardEntry entry : playerDao.findLeaderboard(1000)) {
            if (entry.getUsername().equals(username)) {
                return entry;
            }
        }
        return null;
    }

    private int countMatches() throws SQLException {
        try (Connection conn = factory.openConnection();
                PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM matches");
                ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // matches.player FKs are ON DELETE SET NULL, so test matches are removed explicitly first.
    private void cleanup() throws SQLException {
        try (Connection conn = factory.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE m FROM matches m JOIN players p "
                            + "ON p.player_id IN (m.white_player_id, m.black_player_id) WHERE p.username LIKE ?")) {
                ps.setString(1, TEST_LIKE);
                ps.executeUpdate();
            }
            for (Long id : createdMatchIds) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM matches WHERE match_id = ?")) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM players WHERE username LIKE ?")) {
                ps.setString(1, TEST_LIKE);
                ps.executeUpdate();
            }
        }
    }

    private void check(boolean condition, String label) {
        System.out.println((condition ? "PASS " : "FAIL ") + label);
        if (!condition) {
            failures++;
        }
    }
}
