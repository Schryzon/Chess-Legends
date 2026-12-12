package chesslegends.domain.rules;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.StatusEffect;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.actions.SkillAction;
import chesslegends.domain.model.enums.EndReason;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.model.pieces.King;
import chesslegends.domain.model.pieces.Queen;
import chesslegends.domain.skills.Skill;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RuleEngine {
    public boolean isSquareAttacked(ChessBoard board, Position target, PlayerColor attackerColor) {
        if (target == null || !target.isValid()) {
            return false;
        }
        for (ChessPiece piece : board.getPieces(attackerColor)) {
            if (piece.attacksSquare(board, target)) {
                return true;
            }
        }
        return false;
    }

    public boolean isKingInCheck(ChessBoard board, PlayerColor kingColor) {
        King king = board.findKing(kingColor);
        if (king == null) {
            return false;
        }
        return isSquareAttacked(board, king.getPosition(), kingColor.opponent());
    }

    public boolean isKingInCheck(GameState state, PlayerColor kingColor) {
        return isKingInCheck(state.getBoard(), kingColor);
    }

    public List<GameAction> generateLegalActions(GameState state) {
        if (state.getStatus() != MatchStatus.IN_PROGRESS) {
            return Collections.emptyList();
        }
        List<GameAction> legal = new ArrayList<>();
        for (ChessPiece piece : state.getBoard().getPieces(state.getActiveColor())) {
            legal.addAll(generateLegalActionsForPiece(state, piece.getPosition()));
        }
        return legal;
    }

    // Fast tactical move generator for AI quiescence: captures, en passant, and Queen promotions only.
    public List<NormalMove> generateLegalTacticalMoves(GameState state) {
        if (state.getStatus() != MatchStatus.IN_PROGRESS) {
            return Collections.emptyList();
        }
        ChessBoard board = state.getBoard();
        List<NormalMove> tactical = new ArrayList<>();
        for (ChessPiece piece : board.getPieces(state.getActiveColor())) {
            for (NormalMove move : piece.getPseudoLegalMoves(board)) {
                boolean isCapture = board.getPiece(move.to()) != null;
                if ((isCapture || move.promotionToQueen()) && leavesOwnKingSafe(state, move)) {
                    tactical.add(move);
                }
            }
            if (piece.getPieceType() == PieceType.PAWN) {
                List<GameAction> epCandidates = new ArrayList<>(2);
                addEnPassantMoves(state, piece, epCandidates);
                for (GameAction ep : epCandidates) {
                    if (ep instanceof NormalMove move && leavesOwnKingSafe(state, move)) {
                        tactical.add(move);
                    }
                }
            }
        }
        return tactical;
    }

    public List<GameAction> generateLegalActionsForPiece(GameState state, Position piecePosition) {
        if (state.getStatus() != MatchStatus.IN_PROGRESS || piecePosition == null || !piecePosition.isValid()) {
            return Collections.emptyList();
        }
        ChessPiece piece = state.getBoard().getPiece(piecePosition);
        if (piece == null || piece.getOwner() != state.getActiveColor()) {
            return Collections.emptyList();
        }

        List<GameAction> candidates = new ArrayList<>(piece.getPseudoLegalMoves(state.getBoard()));
        if (piece.getPieceType() == PieceType.KING) {
            addCastlingMoves(state.getBoard(), (King) piece, candidates);
        } else if (piece.getPieceType() == PieceType.PAWN) {
            addEnPassantMoves(state, piece, candidates);
        }
        addSkillActions(state, piece, candidates);

        List<GameAction> legal = new ArrayList<>();
        for (GameAction candidate : candidates) {
            if (leavesOwnKingSafe(state, candidate)) {
                legal.add(candidate);
            }
        }
        return legal;
    }

    public boolean isActionLegal(GameState state, GameAction action) {
        if (action == null || state.getStatus() != MatchStatus.IN_PROGRESS) {
            return false;
        }
        if (action.getActorColor() != state.getActiveColor()) {
            return false;
        }
        return generateLegalActionsForPiece(state, action.getFrom()).contains(action);
    }

    public boolean applyAction(GameState state, GameAction action) {
        if (!isActionLegal(state, action)) {
            return false;
        }

        PieceType capturedType = executeUnchecked(state, action);
        state.setEnPassantTarget(computeNextEnPassantTarget(action));
        if (capturedType != null || action.getPieceType() == PieceType.PAWN) {
            state.resetHalfMoveClock();
        } else {
            state.incrementHalfMoveClock();
        }

        int plyNumber = (int) (state.getCurrentPly() + 1L);
        state.recordMove(new RecordedMove(
                plyNumber,
                action.getPieceType(),
                action.isSkillAction(),
                action.getFrom().toAlgebraic(),
                action.getTo().toAlgebraic(),
                capturedType));

        String actionSummary = formatActionSummary(state, action, capturedType);
        state.advancePly();
        sweepExpiredStatuses(state);
        state.switchActiveColor();
        tickCooldownsForActivePlayer(state);

        state.setLastEventSummary(actionSummary);
        evaluateTerminalState(state);
        state.incrementRevision();
        return true;
    }

    public boolean isInsufficientMaterial(ChessBoard board) {
        List<ChessPiece> all = board.getAllPieces();
        if (all.size() <= 2) {
            return true;
        }
        if (all.size() > 3) {
            return false;
        }
        for (ChessPiece piece : all) {
            PieceType type = piece.getPieceType();
            if (type != PieceType.KING && type != PieceType.BISHOP && type != PieceType.KNIGHT) {
                return false;
            }
        }
        return true;
    }

    private boolean leavesOwnKingSafe(GameState state, GameAction candidate) {
        GameState simulation = state.deepCopy();
        executeUnchecked(simulation, candidate);
        return !isKingInCheck(simulation.getBoard(), candidate.getActorColor());
    }

    private PieceType executeUnchecked(GameState state, GameAction action) {
        if (action instanceof NormalMove move) {
            return executeNormalMove(state.getBoard(), move);
        }
        if (action instanceof SkillAction skillAction) {
            executeSkillAction(state, skillAction);
            return null;
        }
        throw new IllegalArgumentException("Unsupported GameAction: " + action);
    }

    private void executeSkillAction(GameState state, SkillAction skillAction) {
        ChessPiece caster = state.getBoard().getPiece(skillAction.casterPosition());
        if (caster == null) {
            throw new IllegalStateException("No caster at " + skillAction.casterPosition().toAlgebraic());
        }
        Skill skill = caster.getSignatureSkill();
        if (skill == null) {
            throw new IllegalStateException("Piece has no signature skill: " + caster.getPieceType());
        }
        skill.applyEffect(state, caster, skillAction.targetPosition());
    }

    private void addSkillActions(GameState state, ChessPiece piece, List<GameAction> candidates) {
        Skill skill = piece.getSignatureSkill();
        if (skill == null || !skill.canActivate(state, piece)) {
            return;
        }
        for (Position target : skill.getLegalTargets(state, piece)) {
            candidates.add(new SkillAction(
                    piece.getOwner(),
                    piece.getPosition(),
                    target,
                    piece.getPieceType()));
        }
    }

    private void tickCooldownsForActivePlayer(GameState state) {
        for (ChessPiece piece : state.getBoard().getPieces(state.getActiveColor())) {
            piece.tickSkillCooldownOnTurnStart();
        }
    }

    private PieceType executeNormalMove(ChessBoard board, NormalMove move) {
        if (move.castling()) {
            executeCastling(board, move);
            return null;
        }
        if (move.enPassant()) {
            board.movePiece(move.from(), move.to());
            Position capturedSquare = new Position(move.from().row(), move.to().col());
            ChessPiece capturedPawn = board.removePiece(capturedSquare);
            return capturedPawn == null ? PieceType.PAWN : capturedPawn.getPieceType();
        }
        ChessPiece moving = board.getPiece(move.from());
        ChessPiece captured = board.movePiece(move.from(), move.to());
        if (move.promotionToQueen()) {
            promoteToQueen(board, moving, move.to());
        }
        return captured == null ? null : captured.getPieceType();
    }

    private void addEnPassantMoves(GameState state, ChessPiece pawn, List<GameAction> candidates) {
        Position target = state.getEnPassantTarget();
        if (target == null || pawn.isImmobilized()) {
            return;
        }
        int expectedRow = pawn.getPosition().row() + pawn.getOwner().getPawnDirection();
        if (target.row() != expectedRow || Math.abs(target.col() - pawn.getPosition().col()) != 1) {
            return;
        }
        ChessBoard board = state.getBoard();
        if (!board.isEmpty(target)) {
            return;
        }
        Position victimSquare = new Position(pawn.getPosition().row(), target.col());
        ChessPiece victim = board.getPiece(victimSquare);
        if (victim == null || victim.getOwner() == pawn.getOwner() || victim.getPieceType() != PieceType.PAWN) {
            return;
        }
        if (victim.isProtectedFromCapture()) {
            return;
        }
        candidates.add(NormalMove.enPassant(pawn.getOwner(), pawn.getPosition(), target));
    }

    // Only a standard initial 2-square pawn advance opens an en passant window; Double March does not.
    private Position computeNextEnPassantTarget(GameAction action) {
        if (!(action instanceof NormalMove move)) {
            return null;
        }
        if (move.pieceType() != PieceType.PAWN || move.castling() || move.enPassant()) {
            return null;
        }
        if (Math.abs(move.to().row() - move.from().row()) != 2) {
            return null;
        }
        return new Position((move.from().row() + move.to().row()) / 2, move.from().col());
    }

    private void executeCastling(ChessBoard board, NormalMove move) {
        int backRow = move.actorColor().getBackRankRow();
        board.movePiece(move.from(), move.to());
        if (move.to().col() == 6) {
            board.movePiece(new Position(backRow, 7), new Position(backRow, 5));
            return;
        }
        board.movePiece(new Position(backRow, 0), new Position(backRow, 3));
    }

    private void promoteToQueen(ChessBoard board, ChessPiece pawn, Position target) {
        Queen promoted = new Queen(pawn.getPieceId() + "_Q", pawn.getOwner(), target);
        promoted.markMoved();
        for (StatusEffect effect : pawn.getStatuses()) {
            promoted.applyStatus(effect.getType(), effect.getExpiresAtPly());
        }
        board.placePiece(promoted, target);
    }

    private void addCastlingMoves(ChessBoard board, King king, List<GameAction> candidates) {
        if (king.hasMoved()) {
            return;
        }
        int backRow = king.getOwner().getBackRankRow();
        if (king.getPosition().row() != backRow || king.getPosition().col() != 4) {
            return;
        }
        if (isKingInCheck(board, king.getOwner())) {
            return;
        }
        PlayerColor opponent = king.getOwner().opponent();

        // Kingside castling (e -> g, rook h -> f)
        if (canCastleWithRook(board, king.getOwner(), backRow, 7)
                && board.isEmpty(new Position(backRow, 5))
                && board.isEmpty(new Position(backRow, 6))
                && !isSquareAttacked(board, new Position(backRow, 5), opponent)
                && !isSquareAttacked(board, new Position(backRow, 6), opponent)) {
            candidates.add(NormalMove.castle(king.getOwner(), king.getPosition(), new Position(backRow, 6)));
        }

        // Queenside castling (e -> c, rook a -> d)
        if (canCastleWithRook(board, king.getOwner(), backRow, 0)
                && board.isEmpty(new Position(backRow, 1))
                && board.isEmpty(new Position(backRow, 2))
                && board.isEmpty(new Position(backRow, 3))
                && !isSquareAttacked(board, new Position(backRow, 3), opponent)
                && !isSquareAttacked(board, new Position(backRow, 2), opponent)) {
            candidates.add(NormalMove.castle(king.getOwner(), king.getPosition(), new Position(backRow, 2)));
        }
    }

    private boolean canCastleWithRook(ChessBoard board, PlayerColor owner, int backRow, int rookCol) {
        ChessPiece rook = board.getPiece(new Position(backRow, rookCol));
        if (rook == null || rook.getOwner() != owner || rook.getPieceType() != PieceType.ROOK) {
            return false;
        }
        return !rook.hasMoved() && !rook.isImmobilized();
    }

    private void sweepExpiredStatuses(GameState state) {
        long currentPly = state.getCurrentPly();
        for (ChessPiece piece : state.getBoard().getAllPieces()) {
            piece.removeExpiredStatuses(currentPly);
        }
    }

    private void evaluateTerminalState(GameState state) {
        PlayerColor sideToMove = state.getActiveColor();
        List<GameAction> legalReplies = generateLegalActions(state);
        if (legalReplies.isEmpty()) {
            if (isKingInCheck(state.getBoard(), sideToMove)) {
                PlayerColor winner = sideToMove.opponent();
                MatchStatus winStatus = winner == PlayerColor.WHITE ? MatchStatus.WHITE_WIN : MatchStatus.BLACK_WIN;
                state.markFinished(winStatus, EndReason.CHECKMATE, Instant.now());
                state.setLastEventSummary("Checkmate! " + winner + " wins");
                return;
            }
            state.markFinished(MatchStatus.DRAW, EndReason.STALEMATE, Instant.now());
            state.setLastEventSummary("Draw by stalemate");
            return;
        }
        if (isInsufficientMaterial(state.getBoard())) {
            state.markFinished(MatchStatus.DRAW, EndReason.INSUFFICIENT_MATERIAL, Instant.now());
            state.setLastEventSummary("Draw by insufficient material");
            return;
        }
        if (state.getHalfMoveClock() >= GameState.FIFTY_MOVE_MAX_PLIES) {
            state.markFinished(MatchStatus.DRAW, EndReason.FIFTY_MOVE_RULE, Instant.now());
            state.setLastEventSummary("Draw by 50-move rule");
        }
    }

    private String formatActionSummary(GameState state, GameAction action, PieceType capturedType) {
        if (action instanceof SkillAction skillAction) {
            ChessPiece caster = state.getBoard().getPiece(skillAction.targetPosition());
            if (caster == null || caster.getPieceType() != skillAction.casterPieceType()) {
                caster = state.getBoard().getPiece(skillAction.casterPosition());
            }
            String skillName = (caster != null && caster.getSignatureSkill() != null)
                    ? caster.getSignatureSkill().getName()
                    : "Skill";
            if (skillAction.casterPosition().equals(skillAction.targetPosition())) {
                return skillAction.actorColor() + " " + skillAction.casterPieceType()
                        + " cast " + skillName + " at " + skillAction.casterPosition().toAlgebraic();
            }
            return skillAction.actorColor() + " " + skillAction.casterPieceType()
                    + " cast " + skillName + " (" + skillAction.casterPosition().toAlgebraic()
                    + " -> " + skillAction.targetPosition().toAlgebraic() + ")";
        }
        if (action instanceof NormalMove move && move.castling()) {
            String side = move.to().col() == 6 ? "O-O" : "O-O-O";
            return action.getActorColor() + " castled " + side;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(action.getActorColor())
                .append(' ')
                .append(action.getPieceType())
                .append(' ')
                .append(action.getFrom().toAlgebraic())
                .append(" -> ")
                .append(action.getTo().toAlgebraic());
        if (capturedType != null) {
            sb.append(" (captured ").append(capturedType).append(')');
        }
        if (action instanceof NormalMove move && move.enPassant()) {
            sb.append(" [En Passant]");
        }
        if (action instanceof NormalMove move && move.promotionToQueen()) {
            sb.append(" [Promoted to QUEEN]");
        }
        return sb.toString();
    }
}
