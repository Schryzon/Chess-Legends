package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.StatusEffect;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.skills.Skill;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class ChessPiece {
    protected final String pieceId;
    protected final PlayerColor owner;
    protected Position position;
    protected boolean hasMoved;
    protected Skill signatureSkill;
    protected final List<StatusEffect> statuses = new ArrayList<>();

    protected ChessPiece(String pieceId, PlayerColor owner, Position position, Skill signatureSkill) {
        this.pieceId = Objects.requireNonNull(pieceId, "pieceId must not be null");
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.signatureSkill = Objects.requireNonNull(signatureSkill, "signatureSkill must not be null");
    }

    public abstract PieceType getPieceType();

    public abstract List<NormalMove> getPseudoLegalMoves(ChessBoard board);

    // Pure geometric attack check; ROOTED pieces still threaten squares for King-safety checks.
    public abstract boolean attacksSquare(ChessBoard board, Position target);

    public abstract ChessPiece deepCopy();

    public String getPieceId() {
        return pieceId;
    }

    public PlayerColor getOwner() {
        return owner;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = Objects.requireNonNull(position, "position must not be null");
    }

    public boolean hasMoved() {
        return hasMoved;
    }

    public void markMoved() {
        this.hasMoved = true;
    }

    public String getRoleName() {
        return getPieceType().getRoleName();
    }

    public int getMaterialValue() {
        return getPieceType().getMaterialValue();
    }

    public Skill getSignatureSkill() {
        return signatureSkill;
    }

    public void tickSkillCooldownOnTurnStart() {
        if (signatureSkill != null) {
            signatureSkill.tickOnOwnerTurnStart();
        }
    }

    public List<StatusEffect> getStatuses() {
        return Collections.unmodifiableList(statuses);
    }

    public boolean hasStatus(StatusType type) {
        for (StatusEffect effect : statuses) {
            if (effect.getType() == type) {
                return true;
            }
        }
        return false;
    }

    public boolean applyStatus(StatusType type, long expiresAtPly) {
        if (getPieceType() == PieceType.KING && !type.isAllowedOnKing()) {
            return false;
        }
        if (type.isDebuff() && isProtectedFromEnemySkills()) {
            return false;
        }
        for (StatusEffect existing : statuses) {
            if (existing.getType() == type) {
                existing.extendExpiry(expiresAtPly);
                return true;
            }
        }
        statuses.add(new StatusEffect(type, expiresAtPly));
        return true;
    }

    public void removeStatus(StatusType type) {
        statuses.removeIf(effect -> effect.getType() == type);
    }

    public void cleanseDebuffs() {
        statuses.removeIf(effect -> effect.getType().isDebuff());
    }

    public void removeExpiredStatuses(long currentPly) {
        statuses.removeIf(effect -> effect.isExpiredAt(currentPly));
    }

    public boolean isProtectedFromCapture() {
        return hasStatus(StatusType.SHIELDED);
    }

    public boolean isProtectedFromEnemySkills() {
        return hasStatus(StatusType.SHIELDED) || hasStatus(StatusType.IMMUNE);
    }

    public boolean isImmobilized() {
        return hasStatus(StatusType.ROOTED);
    }

    public boolean isSilenced() {
        return hasStatus(StatusType.SILENCED);
    }

    protected boolean canLandOnForNormalMove(ChessBoard board, Position target) {
        if (!target.isValid()) {
            return false;
        }
        ChessPiece occupant = board.getPiece(target);
        if (occupant == null) {
            return true;
        }
        if (occupant.getOwner() == owner) {
            return false;
        }
        return !occupant.isProtectedFromCapture();
    }

    protected List<NormalMove> addSlidingMoves(ChessBoard board, int[][] directions) {
        if (isImmobilized()) {
            return Collections.emptyList();
        }
        List<NormalMove> moves = new ArrayList<>();
        for (int[] dir : directions) {
            Position current = position.offset(dir[0], dir[1]);
            while (current.isValid()) {
                ChessPiece occupant = board.getPiece(current);
                if (occupant == null) {
                    moves.add(NormalMove.standard(owner, position, current, getPieceType()));
                    current = current.offset(dir[0], dir[1]);
                    continue;
                }
                if (occupant.getOwner() != owner && !occupant.isProtectedFromCapture()) {
                    moves.add(NormalMove.standard(owner, position, current, getPieceType()));
                }
                break;
            }
        }
        return moves;
    }

    protected boolean attacksAlongDirections(ChessBoard board, Position target, int[][] directions) {
        for (int[] dir : directions) {
            Position current = position.offset(dir[0], dir[1]);
            while (current.isValid()) {
                if (current.equals(target)) {
                    return true;
                }
                if (board.getPiece(current) != null) {
                    break;
                }
                current = current.offset(dir[0], dir[1]);
            }
        }
        return false;
    }

    protected void copyBaseStateTo(ChessPiece targetCopy) {
        targetCopy.hasMoved = this.hasMoved;
        targetCopy.signatureSkill = this.signatureSkill.deepCopy();
        for (StatusEffect effect : this.statuses) {
            targetCopy.statuses.add(effect.deepCopy());
        }
    }
}
