package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.MatchMoveEntity;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class JdbcMatchMoveDao implements MatchMoveDao {

    private static final String SQL_INSERT =
            "INSERT INTO match_moves (match_id, ply_number, piece_type, action_type, "
                    + "from_square, to_square, captured_piece) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_FIND_BY_MATCH =
            "SELECT match_id, ply_number, piece_type, action_type, from_square, to_square, captured_piece "
                    + "FROM match_moves WHERE match_id = ? ORDER BY ply_number ASC";

    private final MariaDbConnectionFactory connectionFactory;

    public JdbcMatchMoveDao(MariaDbConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    // One round trip for the whole game instead of one INSERT per ply.
    @Override
    public void insertBatch(Connection conn, long matchId, List<MatchMoveEntity> moves) throws SQLException {
        if (moves == null || moves.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT)) {
            for (MatchMoveEntity move : moves) {
                ps.setLong(1, matchId);
                ps.setInt(2, move.getPlyNumber());
                ps.setString(3, move.getPieceType());
                ps.setString(4, move.getActionType());
                ps.setString(5, move.getFromSquare());
                ps.setString(6, move.getToSquare());
                if (move.getCapturedPiece() == null) {
                    ps.setNull(7, Types.VARCHAR);
                } else {
                    ps.setString(7, move.getCapturedPiece());
                }
                ps.addBatch();
                move.setMatchId(matchId);
            }
            ps.executeBatch();
        }
    }

    @Override
    public List<MatchMoveEntity> findByMatchId(long matchId) throws SQLException {
        List<MatchMoveEntity> result = new ArrayList<>();
        try (Connection conn = connectionFactory.openConnection();
                PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_MATCH)) {
            ps.setLong(1, matchId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MatchMoveEntity move = new MatchMoveEntity(
                            rs.getInt("ply_number"),
                            rs.getString("piece_type"),
                            rs.getString("action_type"),
                            rs.getString("from_square"),
                            rs.getString("to_square"),
                            rs.getString("captured_piece"));
                    move.setMatchId(rs.getLong("match_id"));
                    result.add(move);
                }
            }
        }
        return result;
    }
}
