package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.MatchMoveEntity;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface MatchMoveDao {

    void insertBatch(Connection conn, long matchId, List<MatchMoveEntity> moves) throws SQLException;

    List<MatchMoveEntity> findByMatchId(long matchId) throws SQLException;
}
