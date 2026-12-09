package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.TimeControlEntity;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTimeControlDao implements TimeControlDao {

    private static final String SQL_FIND_ALL =
            "SELECT time_control_code, initial_time_ms, ai_max_think_ms FROM time_controls "
                    + "ORDER BY initial_time_ms DESC";
    private static final String SQL_FIND_BY_CODE =
            "SELECT time_control_code, initial_time_ms, ai_max_think_ms FROM time_controls "
                    + "WHERE time_control_code = ?";

    private final MariaDbConnectionFactory connectionFactory;

    public JdbcTimeControlDao(MariaDbConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public List<TimeControlEntity> findAll() throws SQLException {
        List<TimeControlEntity> result = new ArrayList<>();
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        }
        return result;
    }

    @Override
    public Optional<TimeControlEntity> findByCode(String timeControlCode) throws SQLException {
        if (timeControlCode == null || timeControlCode.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_CODE)) {
            ps.setString(1, timeControlCode.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    private TimeControlEntity mapRow(ResultSet rs) throws SQLException {
        return new TimeControlEntity(
                rs.getString("time_control_code"),
                rs.getInt("initial_time_ms"),
                rs.getInt("ai_max_think_ms"));
    }
}
