package chesslegends.domain.ai;

import chesslegends.domain.model.GameState;
import chesslegends.domain.model.actions.GameAction;
import java.util.function.BooleanSupplier;

public interface AiEngine {
    default GameAction chooseAction(GameState snapshot, long timeBudgetMs) {
        return chooseAction(snapshot, timeBudgetMs, () -> false);
    }

    GameAction chooseAction(GameState snapshot, long timeBudgetMs, BooleanSupplier cancelled);
}
