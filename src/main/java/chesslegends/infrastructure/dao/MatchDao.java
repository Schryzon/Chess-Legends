package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.MatchEntity;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface MatchDao {

    // Runs on the caller's connection so it shares the post-match transaction.
    long insert(Connection conn, MatchEntity match) throws SQLException;

    Optional<MatchEntity> findById(long matchId) throws SQLException;

    List<MatchEntity> findRecent(int limit) throws SQLException;

    List<MatchEntity> findByPlayerId(long playerId, int limit) throws SQLException;
}
