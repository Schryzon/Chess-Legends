package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.LeaderboardEntry;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PlayerDao {

    long insert(PlayerEntity player) throws SQLException;

    Optional<PlayerEntity> findById(long playerId) throws SQLException;

    Optional<PlayerEntity> findByUsername(String username) throws SQLException;

    boolean existsByUsername(String username) throws SQLException;

    // Takes the caller's connection so the update joins the post-match transaction.
    void updateElo(Connection conn, long playerId, int newElo) throws SQLException;

    List<LeaderboardEntry> findLeaderboard(int limit) throws SQLException;
}
