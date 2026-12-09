package chesslegends.infrastructure.dao;

import chesslegends.infrastructure.dao.entity.TimeControlEntity;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface TimeControlDao {

    List<TimeControlEntity> findAll() throws SQLException;

    Optional<TimeControlEntity> findByCode(String timeControlCode) throws SQLException;
}
