package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.MatchEntity;
import chesslegends.infrastructure.dao.entity.MatchMoveEntity;
import chesslegends.infrastructure.dao.entity.PlayerEloChange;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// Must run off the Swing EDT (wrap calls in DbWorkerThread).
public class MatchPersistenceService {

    private final MariaDbConnectionFactory connectionFactory;
    private final MatchDao matchDao;
    private final MatchMoveDao matchMoveDao;
    private final PlayerDao playerDao;

    public MatchPersistenceService(MariaDbConnectionFactory connectionFactory) {
        this(connectionFactory,
                new JdbcMatchDao(connectionFactory),
                new JdbcMatchMoveDao(connectionFactory),
                new JdbcPlayerDao(connectionFactory));
    }

    public MatchPersistenceService(
            MariaDbConnectionFactory connectionFactory,
            MatchDao matchDao,
            MatchMoveDao matchMoveDao,
            PlayerDao playerDao) {
        this.connectionFactory = connectionFactory;
        this.matchDao = matchDao;
        this.matchMoveDao = matchMoveDao;
        this.playerDao = playerDao;
    }

    // Header, every ply and every ELO update land together or not at all.
    public long recordCompletedMatch(
            MatchEntity match,
            List<MatchMoveEntity> moves,
            List<PlayerEloChange> eloChanges) throws SQLException {
        if (match == null) {
            throw new IllegalArgumentException("match must not be null");
        }
        try (Connection conn = connectionFactory.openConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                long matchId = matchDao.insert(conn, match);
                matchMoveDao.insertBatch(conn, matchId, moves == null ? List.of() : moves);
                if (eloChanges != null) {
                    for (PlayerEloChange change : eloChanges) {
                        playerDao.updateElo(conn, change.getPlayerId(), change.getNewElo());
                    }
                }
                conn.commit();
                return matchId;
            } catch (SQLException | RuntimeException ex) {
                rollbackQuietly(conn, ex);
                match.setMatchId(0L);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    private void rollbackQuietly(Connection conn, Exception cause) {
        try {
            conn.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }
}
