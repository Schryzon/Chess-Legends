package chesslegends.infrastructure.dao;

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
import java.util.Set;
import java.util.TreeSet;

// Freeze-day regression for the DAO lane: clean schema import, input safety, and batch load.
// Run: java -cp "out;lib/*" chesslegends.infrastructure.dao.DaoRegressionTest
// Rows it creates use the "rg_" username prefix and are deleted at the end.
public final class DaoRegressionTest {

    private static final String TEST_LIKE = "rg\\_%";
    private static final int LOAD_PLIES = 400;
    private static final long LOAD_BUDGET_MS = 2000;

    private final MariaDbConnectionFactory factory = new MariaDbConnectionFactory();
    private final PlayerDao playerDao = new JdbcPlayerDao(factory);
    private final TimeControlDao timeControlDao = new JdbcTimeControlDao(factory);
    private final MatchDao matchDao = new JdbcMatchDao(factory);
    private final MatchMoveDao matchMoveDao = new JdbcMatchMoveDao(factory);
    private final MatchPersistenceService service = new MatchPersistenceService(factory);
    private int failures;

    public static void main(String[] args) throws SQLException {
        DaoRegressionTest test = new DaoRegressionTest();
        if (!test.factory.isAvailable()) {
            System.out.println("FAIL database not reachable at " + test.factory.getUrl());
            System.exit(1);
        }
        try {
            test.checkSchema();
            test.checkInputSafety();
            test.checkBatchLoad();
        } finally {
            test.cleanup();
        }
        System.out.println(test.failures == 0 ? "ALL PASS" : test.failures + " FAILED");
        System.exit(test.failures == 0 ? 0 : 1);
    }

    private void checkSchema() throws SQLException {
        Set<String> objects = new TreeSet<>();
        try (Connection conn = factory.openConnection();
                PreparedStatement ps = conn.prepareStatement(
                        "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                objects.add(rs.getString(1).toLowerCase());
            }
        }
        check(objects.containsAll(Set.of("players", "time_controls", "matches", "match_moves", "v_leaderboard")),
                "schema has 4 tables and v_leaderboard: " + objects);
        check(timeControlDao.findAll().size() == 3, "time_controls seeded with NORMAL, BLITZ, FLASH");
    }

    private void checkInputSafety() throws SQLException {
        cleanup();
        playerDao.insert(new PlayerEntity("rg_user", PinHasher.hash("4321")));
        PlayerEntity stored = playerDao.findByUsername("rg_user").orElseThrow();
        check(PinHasher.matches("4321", stored.getPinHash()), "correct PIN accepted");
        check(!PinHasher.matches("1234", stored.getPinHash()), "wrong PIN rejected");
        check(!PinHasher.isValidPin("12a4") && !PinHasher.isValidPin("123") && !PinHasher.isValidPin("12345"),
                "malformed PINs rejected");
        check(stored.getPinHash().length() == PinHasher.HASH_LENGTH && !stored.getPinHash().contains("4321"),
                "PIN stored as 64-char hash, never as plain text");
        try {
            playerDao.insert(new PlayerEntity("rg_user", PinHasher.hash("1111")));
            check(false, "duplicate username must fail");
        } catch (SQLException ex) {
            check("23000".equals(ex.getSQLState()), "duplicate username rejected with SQLState 23000");
        }
        try {
            playerDao.insert(new PlayerEntity("rg_" + "x".repeat(PlayerEntity.MAX_USERNAME_LENGTH), PinHasher.hash("1111")));
            check(false, "over-long username must fail");
        } catch (IllegalArgumentException ex) {
            check(true, "username over 32 chars rejected before reaching the database");
        }
        check(playerDao.findByUsername("rg_user' OR '1'='1").isEmpty(), "SQL injection text matches no account");
        check(playerDao.findByUsername("rg_missing").isEmpty() && playerDao.findById(Long.MAX_VALUE).isEmpty(),
                "unknown account returns empty Optional");
    }

    private void checkBatchLoad() throws SQLException {
        long white = playerDao.insert(new PlayerEntity("rg_white", PinHasher.hash("1111")));
        long black = playerDao.insert(new PlayerEntity("rg_black", PinHasher.hash("2222")));
        MatchEntity match = new MatchEntity();
        match.setWhitePlayerId(white);
        match.setBlackPlayerId(black);
        match.setTimeControlCode("NORMAL");
        match.setEndReason("FIFTY_MOVE_RULE");
        match.setStartedAt(LocalDateTime.now().minusMinutes(30));

        long start = System.nanoTime();
        long matchId = service.recordCompletedMatch(match, buildMoves(LOAD_PLIES),
                List.of(new PlayerEloChange(white, 1200), new PlayerEloChange(black, 1200)));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        List<MatchMoveEntity> saved = matchMoveDao.findByMatchId(matchId);
        boolean ordered = true;
        for (int i = 0; i < saved.size(); i++) {
            ordered &= saved.get(i).getPlyNumber() == i + 1;
        }
        check(saved.size() == LOAD_PLIES && ordered, LOAD_PLIES + " plies saved in one batch, in ply order");
        check(elapsedMs < LOAD_BUDGET_MS, "batch transaction finished in " + elapsedMs + " ms (budget "
                + LOAD_BUDGET_MS + " ms)");
        check(matchDao.findById(matchId).orElseThrow().isDraw(), "draw stored with NULL winner_color");
    }

    private List<MatchMoveEntity> buildMoves(int plies) {
        List<MatchMoveEntity> moves = new ArrayList<>();
        for (int ply = 1; ply <= plies; ply++) {
            String file = String.valueOf((char) ('a' + ply % 8));
            moves.add(new MatchMoveEntity(ply, "ROOK", MatchMoveEntity.ACTION_NORMAL_MOVE, file + "1", file + "8", null));
        }
        return moves;
    }

    private void cleanup() throws SQLException {
        try (Connection conn = factory.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE m FROM matches m JOIN players p "
                            + "ON p.player_id IN (m.white_player_id, m.black_player_id) WHERE p.username LIKE ?")) {
                ps.setString(1, TEST_LIKE);
                ps.executeUpdate();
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
