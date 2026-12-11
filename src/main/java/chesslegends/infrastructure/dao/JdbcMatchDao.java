package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.MatchEntity;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcMatchDao implements MatchDao {

    private static final String SQL_INSERT =
            "INSERT INTO matches (white_player_id, black_player_id, time_control_code, ai_difficulty, "
                    + "winner_color, end_reason, white_elo_delta, black_elo_delta, started_at, finished_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_SELECT_COLUMNS =
            "SELECT match_id, white_player_id, black_player_id, time_control_code, ai_difficulty, "
                    + "winner_color, end_reason, white_elo_delta, black_elo_delta, started_at, finished_at "
                    + "FROM matches ";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_COLUMNS + "WHERE match_id = ?";
    private static final String SQL_FIND_RECENT =
            SQL_SELECT_COLUMNS + "ORDER BY finished_at DESC, match_id DESC LIMIT ?";
    private static final String SQL_FIND_BY_PLAYER =
            SQL_SELECT_COLUMNS + "WHERE white_player_id = ? OR black_player_id = ? "
                    + "ORDER BY finished_at DESC, match_id DESC LIMIT ?";

    private final MariaDbConnectionFactory connectionFactory;

    public JdbcMatchDao(MariaDbConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public long insert(Connection conn, MatchEntity match) throws SQLException {
        validate(match);
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            setNullableLong(ps, 1, match.getWhitePlayerId());
            setNullableLong(ps, 2, match.getBlackPlayerId());
            ps.setString(3, match.getTimeControlCode());
            setNullableString(ps, 4, match.getAiDifficulty());
            setNullableString(ps, 5, match.getWinnerColor());
            ps.setString(6, match.getEndReason());
            ps.setInt(7, match.getWhiteEloDelta());
            ps.setInt(8, match.getBlackEloDelta());
            ps.setTimestamp(9, Timestamp.valueOf(match.getStartedAt()));
            LocalDateTime finishedAt = match.getFinishedAt() != null ? match.getFinishedAt() : LocalDateTime.now();
            ps.setTimestamp(10, Timestamp.valueOf(finishedAt));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Insert into matches returned no generated key");
                }
                long newId = keys.getLong(1);
                match.setMatchId(newId);
                match.setFinishedAt(finishedAt);
                return newId;
            }
        }
    }

    @Override
    public Optional<MatchEntity> findById(long matchId) throws SQLException {
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, matchId);
            List<MatchEntity> rows = readAll(ps);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        }
    }

    @Override
    public List<MatchEntity> findRecent(int limit) throws SQLException {
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_RECENT)) {
            ps.setInt(1, Math.max(1, limit));
            return readAll(ps);
        }
    }

    @Override
    public List<MatchEntity> findByPlayerId(long playerId, int limit) throws SQLException {
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_PLAYER)) {
            ps.setLong(1, playerId);
            ps.setLong(2, playerId);
            ps.setInt(3, Math.max(1, limit));
            return readAll(ps);
        }
    }

    private List<MatchEntity> readAll(PreparedStatement ps) throws SQLException {
        List<MatchEntity> result = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        }
        return result;
    }

    private MatchEntity mapRow(ResultSet rs) throws SQLException {
        MatchEntity match = new MatchEntity();
        match.setMatchId(rs.getLong("match_id"));
        match.setWhitePlayerId(getNullableLong(rs, "white_player_id"));
        match.setBlackPlayerId(getNullableLong(rs, "black_player_id"));
        match.setTimeControlCode(rs.getString("time_control_code"));
        match.setAiDifficulty(rs.getString("ai_difficulty"));
        match.setWinnerColor(rs.getString("winner_color"));
        match.setEndReason(rs.getString("end_reason"));
        match.setWhiteEloDelta(rs.getInt("white_elo_delta"));
        match.setBlackEloDelta(rs.getInt("black_elo_delta"));
        match.setStartedAt(rs.getTimestamp("started_at").toLocalDateTime());
        match.setFinishedAt(rs.getTimestamp("finished_at").toLocalDateTime());
        return match;
    }

    private void validate(MatchEntity match) {
        if (match == null) {
            throw new IllegalArgumentException("match must not be null");
        }
        if (match.getTimeControlCode() == null || match.getEndReason() == null) {
            throw new IllegalArgumentException("timeControlCode and endReason are required");
        }
        if (match.getStartedAt() == null) {
            throw new IllegalArgumentException("startedAt is required");
        }
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setLong(index, value);
        }
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }
}
