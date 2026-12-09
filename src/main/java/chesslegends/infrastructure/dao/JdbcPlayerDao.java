package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.LeaderboardEntry;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcPlayerDao implements PlayerDao {

    private static final String SQL_INSERT =
            "INSERT INTO players (username, pin_hash, elo_rating) VALUES (?, ?, ?)";
    private static final String SQL_SELECT_COLUMNS =
            "SELECT player_id, username, pin_hash, elo_rating, created_at FROM players ";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_COLUMNS + "WHERE player_id = ?";
    private static final String SQL_FIND_BY_USERNAME = SQL_SELECT_COLUMNS + "WHERE username = ?";
    private static final String SQL_EXISTS_BY_USERNAME = "SELECT 1 FROM players WHERE username = ?";
    private static final String SQL_UPDATE_ELO = "UPDATE players SET elo_rating = ? WHERE player_id = ?";
    private static final String SQL_LEADERBOARD =
            "SELECT player_id, username, elo_rating, games_played, wins, losses, draws "
                    + "FROM v_leaderboard ORDER BY elo_rating DESC, wins DESC, username ASC LIMIT ?";

    private final MariaDbConnectionFactory connectionFactory;

    public JdbcPlayerDao(MariaDbConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public long insert(PlayerEntity player) throws SQLException {
        validateNewPlayer(player);
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, player.getUsername().trim());
            ps.setString(2, player.getPinHash());
            ps.setInt(3, player.getEloRating());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Insert into players returned no generated key");
                }
                long newId = keys.getLong(1);
                player.setPlayerId(newId);
                return newId;
            }
        }
    }

    @Override
    public Optional<PlayerEntity> findById(long playerId) throws SQLException {
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, playerId);
            return readSinglePlayer(ps);
        }
    }

    @Override
    public Optional<PlayerEntity> findByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USERNAME)) {
            ps.setString(1, username.trim());
            return readSinglePlayer(ps);
        }
    }

    @Override
    public boolean existsByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return false;
        }
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_EXISTS_BY_USERNAME)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public void updateElo(Connection conn, long playerId, int newElo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_ELO)) {
            ps.setInt(1, newElo);
            ps.setLong(2, playerId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("No player row updated for player_id " + playerId);
            }
        }
    }

    @Override
    public List<LeaderboardEntry> findLeaderboard(int limit) throws SQLException {
        List<LeaderboardEntry> entries = new ArrayList<>();
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_LEADERBOARD)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new LeaderboardEntry(
                            rs.getLong("player_id"),
                            rs.getString("username"),
                            rs.getInt("elo_rating"),
                            rs.getInt("games_played"),
                            rs.getInt("wins"),
                            rs.getInt("losses"),
                            rs.getInt("draws")));
                }
            }
        }
        return entries;
    }

    private Optional<PlayerEntity> readSinglePlayer(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            Timestamp createdAt = rs.getTimestamp("created_at");
            return Optional.of(new PlayerEntity(
                    rs.getLong("player_id"),
                    rs.getString("username"),
                    rs.getString("pin_hash"),
                    rs.getInt("elo_rating"),
                    createdAt == null ? null : createdAt.toLocalDateTime()));
        }
    }

    private void validateNewPlayer(PlayerEntity player) {
        if (player == null) {
            throw new IllegalArgumentException("player must not be null");
        }
        String username = player.getUsername();
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username must not be blank");
        }
        if (username.trim().length() > PlayerEntity.MAX_USERNAME_LENGTH) {
            throw new IllegalArgumentException(
                    "username must be at most " + PlayerEntity.MAX_USERNAME_LENGTH + " characters");
        }
        if (player.getPinHash() == null || player.getPinHash().length() != PinHasher.HASH_LENGTH) {
            throw new IllegalArgumentException("pinHash must be a SHA-256 hex string; use PinHasher.hash()");
        }
    }
}
