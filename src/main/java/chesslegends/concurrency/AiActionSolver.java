package chesslegends.concurrency;

import chesslegends.domain.model.GameState;
import chesslegends.domain.model.actions.GameAction;
import java.util.function.BooleanSupplier;

@FunctionalInterface
public interface AiActionSolver {

    GameAction chooseAction(GameState snapshotCopy, long budgetMs, BooleanSupplier cancelled);
}
