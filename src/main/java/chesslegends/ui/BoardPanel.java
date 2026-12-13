package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.Skill;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

@SuppressWarnings("serial")
public final class BoardPanel extends JPanel {

    private static final int COORD_MARGIN = 26;
    private static final long PIECE_GLIDE_NS = 175_000_000L;
    private static final long PULSE_EFFECT_NS = 240_000_000L;

    private GameSnapshot snapshot;
    private Position selectedSquare;
    private Position focusedSquare = new Position(6, 4);
    private Position hoveredSquare;
    private boolean hoveringSkillOrb;
    private boolean skillTargetingMode;
    private boolean humanTurn = true;
    private boolean premoveAllowed;
    private boolean flipped;
    private PlayerColor humanPremoveColor = PlayerColor.WHITE;
    private Map<Position, GameAction> normalTargets = Collections.emptyMap();
    private Map<Position, GameAction> castlingRookTargets = Collections.emptyMap();
    private Map<Position, GameAction> skillTargets = Collections.emptyMap();

    private Position premoveSelected;
    private Set<Position> premoveTargets = Collections.emptySet();
    private Position queuedPremoveFrom;
    private Position queuedPremoveTo;

    private Consumer<Position> squareClickListener;
    private Runnable skillOrbTriggerListener;
    private Runnable premoveCancelListener;
    private Runnable escapeListener;

    // Hit region for the floating MLBB circular skill orb anchored beside the selected piece.
    private Ellipse2D.Double floatingSkillOrbBounds;

    // Visual-only non-blocking animation state driven on the Swing EDT.
    private long lastAnimatedPly = -1L;
    private final List<PieceGlide> activeGlides = new ArrayList<>();
    private final List<BoardPulse> activePulses = new ArrayList<>();
    private final Timer animationTimer;

    public BoardPanel() {
        setOpaque(false);
        setBackground(ChessTheme.BG_WINDOW);
        setFocusable(true);
        setPreferredSize(new Dimension(520, 520));
        setMinimumSize(new Dimension(380, 380));
        getAccessibleContext().setAccessibleName("Chess board");
        getAccessibleContext().setAccessibleDescription(
                "Eight by eight board. Use arrow keys to move focus, Enter or Space to select, Q to cast skill, and Escape to cancel.");

        this.animationTimer = new Timer(16, e -> tickAnimations());

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHoverAndCursor(e.getX(), e.getY());
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredSquare != null || hoveringSkillOrb) {
                    hoveredSquare = null;
                    hoveringSkillOrb = false;
                    setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (SwingUtilities.isRightMouseButton(e)) {
                    handleRightClick(e);
                    return;
                }
                Position clicked = pixelToBoardPosition(e.getX(), e.getY());
                boolean orbHit = floatingSkillOrbBounds != null && floatingSkillOrbBounds.contains(e.getX(), e.getY());
                boolean clickedAdjacentSkillTarget = skillTargetingMode
                        && clicked != null
                        && !clicked.equals(selectedSquare)
                        && skillTargets.containsKey(clicked);
                if (orbHit && !clickedAdjacentSkillTarget) {
                    if (skillOrbTriggerListener != null) {
                        skillOrbTriggerListener.run();
                    }
                    return;
                }
                if (clicked != null && squareClickListener != null) {
                    focusedSquare = clicked;
                    squareClickListener.accept(clicked);
                    repaint();
                }
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyNavigation(e);
            }
        });
    }

    public void setSquareClickListener(Consumer<Position> listener) {
        this.squareClickListener = listener;
    }

    public void setSkillOrbTriggerListener(Runnable listener) {
        this.skillOrbTriggerListener = listener;
    }

    public void setPremoveCancelListener(Runnable listener) {
        this.premoveCancelListener = listener;
    }

    public void setEscapeListener(Runnable escapeListener) {
        this.escapeListener = escapeListener;
    }

    public void updateState(
            GameSnapshot snapshot,
            Position selectedSquare,
            List<GameAction> legalActionsForSelected,
            boolean skillTargetingMode) {
        updateState(snapshot, selectedSquare, legalActionsForSelected, skillTargetingMode,
                null, Collections.emptySet(), null, null, true, false);
    }

    public void updateState(
            GameSnapshot snapshot,
            Position selectedSquare,
            List<GameAction> legalActionsForSelected,
            boolean skillTargetingMode,
            Position premoveSelected,
            Set<Position> premoveTargets,
            Position queuedPremoveFrom,
            Position queuedPremoveTo,
            boolean humanTurn) {
        updateState(snapshot, selectedSquare, legalActionsForSelected, skillTargetingMode,
                premoveSelected, premoveTargets, queuedPremoveFrom, queuedPremoveTo,
                humanTurn, !humanTurn && snapshot != null && snapshot.getStatus() == MatchStatus.IN_PROGRESS);
    }

    public void updateState(
            GameSnapshot snapshot,
            Position selectedSquare,
            List<GameAction> legalActionsForSelected,
            boolean skillTargetingMode,
            Position premoveSelected,
            Set<Position> premoveTargets,
            Position queuedPremoveFrom,
            Position queuedPremoveTo,
            boolean humanTurn,
            boolean premoveAllowed) {
        triggerMoveAnimationIfAdvanced(snapshot);

        this.snapshot = snapshot;
        this.selectedSquare = selectedSquare;
        this.skillTargetingMode = skillTargetingMode;
        this.humanTurn = humanTurn;
        this.premoveAllowed = premoveAllowed;
        if (premoveAllowed) {
            this.premoveSelected = premoveSelected;
            this.premoveTargets = premoveTargets == null ? Collections.emptySet() : premoveTargets;
            this.queuedPremoveFrom = queuedPremoveFrom;
            this.queuedPremoveTo = queuedPremoveTo;
        } else {
            this.premoveSelected = null;
            this.premoveTargets = Collections.emptySet();
            this.queuedPremoveFrom = null;
            this.queuedPremoveTo = null;
        }

        Map<Position, GameAction> normal = new HashMap<>();
        Map<Position, GameAction> castleRooks = new HashMap<>();
        Map<Position, GameAction> skill = new HashMap<>();
        if (legalActionsForSelected != null) {
            for (GameAction action : legalActionsForSelected) {
                if (action.isSkillAction()) {
                    skill.put(action.getTo(), action);
                } else {
                    normal.put(action.getTo(), action);
                    if (action instanceof NormalMove move && move.castling()) {
                        int rookCol = move.to().col() == 6 ? 7 : 0;
                        castleRooks.put(new Position(move.from().row(), rookCol), action);
                    }
                }
            }
        }
        this.normalTargets = normal;
        this.castlingRookTargets = castleRooks;
        this.skillTargets = skill;
        if (this.skillTargets.isEmpty()) {
            this.hoveringSkillOrb = false;
        }
        refreshCursorForCurrentHover();
        repaint();
    }

    public void setBoardPerspective(boolean flipped, PlayerColor humanPremoveColor) {
        this.flipped = flipped;
        this.humanPremoveColor = humanPremoveColor == null ? PlayerColor.WHITE : humanPremoveColor;
        repaint();
    }

    private int displayRow(int boardRow) {
        return flipped ? (Position.BOARD_SIZE - 1 - boardRow) : boardRow;
    }

    private int displayCol(int boardCol) {
        return flipped ? (Position.BOARD_SIZE - 1 - boardCol) : boardCol;
    }

    public Position pixelToBoardPosition(int x, int y) {
        BoardGeometry geom = computeGeometry();
        if (geom.tileSize <= 0) {
            return null;
        }
        int relX = x - geom.originX;
        int relY = y - geom.originY;
        if (relX < 0 || relY < 0 || relX >= geom.boardPx || relY >= geom.boardPx) {
            return null;
        }
        int col = displayCol(relX / geom.tileSize);
        int row = displayRow(relY / geom.tileSize);
        Position pos = new Position(row, col);
        return pos.isValid() ? pos : null;
    }

    private void handleRightClick(MouseEvent e) {
        if (!humanTurn) {
            if (premoveAllowed && premoveCancelListener != null) {
                premoveCancelListener.run();
            }
            return;
        }
        Position clicked = pixelToBoardPosition(e.getX(), e.getY());
        if (clicked == null || snapshot == null) {
            if (escapeListener != null) {
                escapeListener.run();
            }
            return;
        }
        ChessPiece p = snapshot.getPieceAt(clicked);
        if (p == null || p.getOwner() != snapshot.getActiveColor()) {
            if (escapeListener != null) {
                escapeListener.run();
            }
            return;
        }
        if (!clicked.equals(selectedSquare) && squareClickListener != null) {
            focusedSquare = clicked;
            squareClickListener.accept(clicked);
        }
        if (skillOrbTriggerListener != null) {
            skillOrbTriggerListener.run();
        }
    }

    private void updateHoverAndCursor(int x, int y) {
        boolean nextOrbHover = floatingSkillOrbBounds != null && floatingSkillOrbBounds.contains(x, y);
        Position nextSquare = nextOrbHover ? null : pixelToBoardPosition(x, y);
        boolean changed = nextOrbHover != hoveringSkillOrb
                || (nextSquare == null ? hoveredSquare != null : !nextSquare.equals(hoveredSquare));
        hoveringSkillOrb = nextOrbHover;
        hoveredSquare = nextSquare;
        refreshCursorForCurrentHover();
        if (changed) {
            repaint();
        }
    }

    private void refreshCursorForCurrentHover() {
        boolean clickable = hoveringSkillOrb || (hoveredSquare != null && isSquareInteractive(hoveredSquare));
        setCursor(Cursor.getPredefinedCursor(clickable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private boolean isSquareInteractive(Position pos) {
        if (snapshot == null) {
            return false;
        }
        if (snapshot.getStatus().isTerminal()) {
            return true;
        }
        if (snapshot.getStatus() != MatchStatus.IN_PROGRESS) {
            return false;
        }
        if (humanTurn) {
            if (skillTargetingMode && skillTargets.containsKey(pos)) {
                return true;
            }
            if (!skillTargetingMode && (normalTargets.containsKey(pos) || castlingRookTargets.containsKey(pos))) {
                return true;
            }
            ChessPiece p = snapshot.getPieceAt(pos);
            return p != null;
        }
        if (!premoveAllowed) {
            return false;
        }
        if (premoveTargets.contains(pos) || pos.equals(queuedPremoveFrom) || pos.equals(queuedPremoveTo)) {
            return true;
        }
        ChessPiece p = snapshot.getPieceAt(pos);
        return p != null && p.getOwner() == humanPremoveColor;
    }

    private void triggerMoveAnimationIfAdvanced(GameSnapshot next) {
        if (next == null) {
            lastAnimatedPly = -1L;
            activeGlides.clear();
            activePulses.clear();
            animationTimer.stop();
            return;
        }
        long nextPly = next.getCurrentPly();
        if (nextPly == 0L || nextPly < lastAnimatedPly) {
            lastAnimatedPly = nextPly;
            activeGlides.clear();
            activePulses.clear();
            animationTimer.stop();
            return;
        }
        if (nextPly == lastAnimatedPly || next.getMoveHistory().isEmpty()) {
            return;
        }

        lastAnimatedPly = nextPly;
        long nowNs = System.nanoTime();
        RecordedMove move = next.getMoveHistory().get(next.getMoveHistory().size() - 1);
        Position from = Position.fromAlgebraic(move.fromSquare());
        Position to = Position.fromAlgebraic(move.toSquare());
        ChessPiece landed = next.getPieceAt(to);

        // Replace only colliding glides so instant premoves animate simultaneously without blocking flow.
        activeGlides.removeIf(g -> g.to.equals(from) || g.to.equals(to));

        if (!move.skillAction()) {
            if (landed != null && !from.equals(to)) {
                activeGlides.add(new PieceGlide(landed, from, to, nowNs, PIECE_GLIDE_NS));
            }
            if (move.pieceType() == PieceType.KING && Math.abs(to.col() - from.col()) == 2) {
                int rookFromCol = to.col() > from.col() ? 7 : 0;
                int rookToCol = to.col() > from.col() ? 5 : 3;
                Position rookFrom = new Position(from.row(), rookFromCol);
                Position rookTo = new Position(from.row(), rookToCol);
                ChessPiece rook = next.getPieceAt(rookTo);
                if (rook != null) {
                    activeGlides.add(new PieceGlide(rook, rookFrom, rookTo, nowNs, PIECE_GLIDE_NS));
                }
            }
            if (move.capturedPiece() != null) {
                activePulses.add(new BoardPulse(to, to, ChessTheme.GOLD_HOVER, false, nowNs, PULSE_EFFECT_NS));
            }
        } else {
            Color fxColor = colorForSkillEffect(move.pieceType());
            if (!from.equals(to) && landed != null
                    && (move.pieceType() == PieceType.PAWN || move.pieceType() == PieceType.QUEEN)) {
                activeGlides.add(new PieceGlide(landed, from, to, nowNs, 150_000_000L));
            }
            activePulses.add(new BoardPulse(from, to, fxColor, !from.equals(to), nowNs, PULSE_EFFECT_NS));
        }

        if (!activeGlides.isEmpty() || !activePulses.isEmpty()) {
            if (!animationTimer.isRunning()) {
                animationTimer.start();
            }
        }
    }

    private void tickAnimations() {
        long nowNs = System.nanoTime();
        activeGlides.removeIf(g -> nowNs - g.startNs >= g.durationNs);
        activePulses.removeIf(p -> nowNs - p.startNs >= p.durationNs);
        repaint();
        if (activeGlides.isEmpty() && activePulses.isEmpty()) {
            animationTimer.stop();
        }
    }

    private static Color colorForSkillEffect(PieceType type) {
        return switch (type) {
            case PAWN -> ChessTheme.GOLD_HOVER;
            case KNIGHT -> ChessTheme.STATUS_ROOTED;
            case BISHOP, KING -> ChessTheme.STATUS_IMMUNE;
            case ROOK -> ChessTheme.STATUS_SHIELDED;
            case QUEEN -> ChessTheme.STATUS_SILENCED;
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            BoardGeometry geom = computeGeometry();
            drawBoardFrame(g2, geom);
            drawSquaresAndHighlights(g2, geom);
            drawCoordinates(g2, geom);
            if (snapshot != null) {
                drawPieces(g2, geom);
                drawBoardPulses(g2, geom);
                drawFloatingSkillOrb(g2, geom);
            } else {
                floatingSkillOrbBounds = null;
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawBoardFrame(Graphics2D g2, BoardGeometry geom) {
        int fx = geom.originX - COORD_MARGIN;
        int fy = geom.originY - COORD_MARGIN;
        int fw = geom.boardPx + COORD_MARGIN * 2;
        int fh = geom.boardPx + COORD_MARGIN * 2;

        LinearGradientPaint frameGrad = new LinearGradientPaint(
                fx, fy, fx + fw, fy + fh,
                new float[]{0f, 0.5f, 1f},
                new Color[]{ChessTheme.BG_SURFACE, ChessTheme.BG_ELEVATED, ChessTheme.BG_SURFACE});
        g2.setPaint(frameGrad);
        g2.fillRect(fx, fy, fw, fh);

        g2.setColor(ChessTheme.GOLD_MUTED);
        g2.setStroke(new BasicStroke(2.4f));
        g2.drawRect(fx, fy, fw, fh);

        g2.setColor(ChessTheme.BORDER_SUBTLE);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRect(geom.originX - 1, geom.originY - 1, geom.boardPx + 2, geom.boardPx + 2);
    }

    private void drawSquaresAndHighlights(Graphics2D g2, BoardGeometry geom) {
        Position lastFrom = null;
        Position lastTo = null;
        if (snapshot != null && !snapshot.getMoveHistory().isEmpty()) {
            RecordedMove last = snapshot.getMoveHistory().get(snapshot.getMoveHistory().size() - 1);
            lastFrom = Position.fromAlgebraic(last.fromSquare());
            lastTo = Position.fromAlgebraic(last.toSquare());
        }

        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                Position pos = new Position(row, col);
                int sx = geom.originX + displayCol(col) * geom.tileSize;
                int sy = geom.originY + displayRow(row) * geom.tileSize;
                boolean light = (row + col) % 2 == 0;

                g2.setColor(light ? ChessTheme.LIGHT_SQUARE : ChessTheme.DARK_SQUARE);
                g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);

                if (pos.equals(lastFrom) || pos.equals(lastTo)) {
                    g2.setColor(ChessTheme.LAST_MOVE_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                }

                if (premoveAllowed && (pos.equals(queuedPremoveFrom) || pos.equals(queuedPremoveTo))) {
                    g2.setColor(ChessTheme.PREMOVE_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                    g2.setColor(ChessTheme.DANGER);
                    g2.setStroke(new BasicStroke(2.4f));
                    g2.drawRect(sx + 2, sy + 2, geom.tileSize - 4, geom.tileSize - 4);
                } else if (premoveAllowed && pos.equals(premoveSelected)) {
                    g2.setColor(ChessTheme.PREMOVE_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                    g2.setColor(ChessTheme.GOLD_HOVER);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.drawRect(sx + 2, sy + 2, geom.tileSize - 4, geom.tileSize - 4);
                }

                if (pos.equals(selectedSquare)) {
                    g2.setColor(ChessTheme.SELECTED_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                    g2.setColor(ChessTheme.GOLD_PRIMARY);
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawRect(sx + 2, sy + 2, geom.tileSize - 4, geom.tileSize - 4);
                }

                if (pos.equals(hoveredSquare)
                        && snapshot != null
                        && snapshot.getStatus() == MatchStatus.IN_PROGRESS
                        && isSquareInteractive(pos)) {
                    g2.setColor(ChessTheme.HOVER_SQUARE_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                    g2.setColor(humanTurn ? ChessTheme.GOLD_HOVER : ChessTheme.PREMOVE_TARGET_TINT);
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawRect(sx + 2, sy + 2, geom.tileSize - 4, geom.tileSize - 4);
                }

                if (snapshot != null && snapshot.isActiveKingInCheck()) {
                    ChessPiece occupant = snapshot.getPieceAt(pos);
                    if (occupant != null
                            && occupant.getPieceType() == PieceType.KING
                            && occupant.getOwner() == snapshot.getActiveColor()) {
                        g2.setColor(new Color(239, 68, 68, 125));
                        g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                        g2.setColor(ChessTheme.DANGER);
                        g2.setStroke(new BasicStroke(3f));
                        g2.drawRect(sx + 2, sy + 2, geom.tileSize - 4, geom.tileSize - 4);
                    }
                }

                if (skillTargetingMode && skillTargets.containsKey(pos)) {
                    drawSkillTargetIndicator(g2, sx, sy, geom.tileSize);
                } else if (!skillTargetingMode && normalTargets.containsKey(pos)) {
                    boolean hasEnemy = snapshot != null && snapshot.getPieceAt(pos) != null;
                    drawNormalTargetIndicator(g2, sx, sy, geom.tileSize, hasEnemy);
                } else if (!skillTargetingMode && castlingRookTargets.containsKey(pos)) {
                    drawCastlingRookIndicator(g2, sx, sy, geom.tileSize);
                } else if (premoveAllowed && premoveTargets.contains(pos)) {
                    drawPremoveTargetIndicator(g2, sx, sy, geom.tileSize);
                }

                if (isFocusOwner() && pos.equals(focusedSquare)) {
                    g2.setColor(ChessTheme.TEXT_PRIMARY);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                            10f, new float[]{4f, 4f}, 0f));
                    g2.drawRect(sx + 4, sy + 4, geom.tileSize - 8, geom.tileSize - 8);
                }
            }
        }
    }

    private void drawPieces(Graphics2D g2, BoardGeometry geom) {
        boolean unlocked = snapshot.isSkillsUnlocked();
        long nowNs = System.nanoTime();

        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                Position pos = new Position(row, col);
                if (isActivelyGlidingInto(pos, nowNs)) {
                    continue;
                }
                ChessPiece piece = snapshot.getPieceAt(pos);
                if (piece == null) {
                    continue;
                }
                int sx = geom.originX + displayCol(col) * geom.tileSize;
                int sy = geom.originY + displayRow(row) * geom.tileSize;
                boolean showReadyGlow = unlocked && piece.getOwner() == snapshot.getActiveColor();
                MythicalPieceRenderer.drawPiece(g2, piece, sx, sy, geom.tileSize, showReadyGlow);
            }
        }

        for (PieceGlide glide : activeGlides) {
            double rawT = Math.min(1.0, Math.max(0.0, (double) (nowNs - glide.startNs) / glide.durationNs));
            double ease = 1.0 - Math.pow(1.0 - rawT, 3.0);
            double fromX = geom.originX + displayCol(glide.from.col()) * geom.tileSize;
            double fromY = geom.originY + displayRow(glide.from.row()) * geom.tileSize;
            double toX = geom.originX + displayCol(glide.to.col()) * geom.tileSize;
            double toY = geom.originY + displayRow(glide.to.row()) * geom.tileSize;
            double lift = Math.sin(rawT * Math.PI) * Math.max(4.0, geom.tileSize * 0.08);
            int sx = (int) Math.round(fromX + (toX - fromX) * ease);
            int sy = (int) Math.round(fromY + (toY - fromY) * ease - lift);
            boolean showReadyGlow = unlocked && glide.piece.getOwner() == snapshot.getActiveColor();
            MythicalPieceRenderer.drawPiece(g2, glide.piece, sx, sy, geom.tileSize, showReadyGlow);
        }
    }

    private boolean isActivelyGlidingInto(Position pos, long nowNs) {
        for (PieceGlide glide : activeGlides) {
            if (glide.to.equals(pos) && nowNs - glide.startNs < glide.durationNs) {
                return true;
            }
        }
        return false;
    }

    private void drawBoardPulses(Graphics2D g2, BoardGeometry geom) {
        if (activePulses.isEmpty()) {
            return;
        }
        long nowNs = System.nanoTime();
        Iterator<BoardPulse> it = activePulses.iterator();
        while (it.hasNext()) {
            BoardPulse pulse = it.next();
            double t = (double) (nowNs - pulse.startNs) / pulse.durationNs;
            if (t >= 1.0) {
                continue;
            }
            float alpha = (float) Math.max(0.0, 1.0 - t);
            double tx = geom.originX + (displayCol(pulse.to.col()) + 0.5) * geom.tileSize;
            double ty = geom.originY + (displayRow(pulse.to.row()) + 0.5) * geom.tileSize;

            Graphics2D fx = (Graphics2D) g2.create();
            try {
                fx.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                if (pulse.drawBeam) {
                    double fxX = geom.originX + (displayCol(pulse.from.col()) + 0.5) * geom.tileSize;
                    double fxY = geom.originY + (displayRow(pulse.from.row()) + 0.5) * geom.tileSize;
                    fx.setColor(pulse.color);
                    fx.setStroke(new BasicStroke((float) (4.5 * (1.0 - t) + 1.2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    fx.drawLine((int) fxX, (int) fxY, (int) tx, (int) ty);
                }
                double radius = geom.tileSize * (0.22 + 0.52 * t);
                fx.setColor(pulse.color);
                fx.setStroke(new BasicStroke((float) (3.2 * (1.0 - t) + 1.0)));
                fx.draw(new Ellipse2D.Double(tx - radius, ty - radius, radius * 2.0, radius * 2.0));
            } finally {
                fx.dispose();
            }
        }
    }

    // Floating circular gold-rimmed skill orb anchored to the selected piece.
    private void drawFloatingSkillOrb(Graphics2D g2, BoardGeometry geom) {
        floatingSkillOrbBounds = null;
        if (selectedSquare == null || snapshot == null) {
            return;
        }
        ChessPiece selected = snapshot.getPieceAt(selectedSquare);
        if (selected == null || selected.getOwner() != snapshot.getActiveColor()) {
            return;
        }
        Skill skill = selected.getSignatureSkill();
        if (skill == null) {
            return;
        }

        boolean castable = !skillTargets.isEmpty();
        double orbDiameter = Math.max(26.0, Math.min(36.0, geom.tileSize * 0.48));
        double radius = orbDiameter * 0.5;
        int dCol = displayCol(selectedSquare.col());
        int dRow = displayRow(selectedSquare.row());
        int sx = geom.originX + dCol * geom.tileSize;
        int sy = geom.originY + dRow * geom.tileSize;

        // Anchor tightly on the caster square corner so adjacent target squares stay unobstructed.
        double orbCenterX = (dCol >= 7) ? (sx + radius * 0.35) : (sx + geom.tileSize - radius * 0.35);
        double orbCenterY = (dRow == 0) ? (sy + geom.tileSize - radius * 0.45) : (sy + radius * 0.35);

        // Clamp within the visible board frame so the orb never clips.
        orbCenterX = Math.max(geom.originX - COORD_MARGIN + radius + 2,
                Math.min(geom.originX + geom.boardPx + COORD_MARGIN - radius - 2, orbCenterX));
        orbCenterY = Math.max(geom.originY - COORD_MARGIN + radius + 2,
                Math.min(geom.originY + geom.boardPx + COORD_MARGIN - radius - 2, orbCenterY));

        Ellipse2D.Double orb = new Ellipse2D.Double(orbCenterX - radius, orbCenterY - radius, orbDiameter, orbDiameter);
        if (castable) {
            floatingSkillOrbBounds = orb;
        }

        // Hover halo around castable skill orb
        if (castable && (hoveringSkillOrb || skillTargetingMode)) {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(orbCenterX, orbCenterY),
                    (float) (radius + 7),
                    new float[]{0.55f, 1.0f},
                    new Color[]{new Color(56, 189, 248, 135), new Color(56, 189, 248, 0)}));
            g2.fill(new Ellipse2D.Double(orb.x - 6, orb.y - 6, orb.width + 12, orb.height + 12));
        }

        // Drop shadow behind orb
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fill(new Ellipse2D.Double(orb.x + 2, orb.y + 3, orb.width, orb.height));

        Color centerColor;
        Color edgeColor;
        Color rimColor;
        if ((skillTargetingMode || hoveringSkillOrb) && castable) {
            centerColor = new Color(56, 189, 248);
            edgeColor = new Color(29, 78, 216);
            rimColor = ChessTheme.GOLD_HOVER;
        } else if (castable) {
            centerColor = new Color(37, 99, 235);
            edgeColor = new Color(15, 23, 42);
            rimColor = ChessTheme.GOLD_PRIMARY;
        } else {
            centerColor = new Color(38, 48, 66);
            edgeColor = new Color(18, 24, 36);
            rimColor = ChessTheme.BORDER_SUBTLE;
        }

        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(orbCenterX, orbCenterY - radius * 0.2),
                (float) radius,
                new float[]{0f, 1f},
                new Color[]{centerColor, edgeColor}));
        g2.fill(orb);

        g2.setColor(rimColor);
        g2.setStroke(new BasicStroke((skillTargetingMode || hoveringSkillOrb) ? 3.2f : 2.2f));
        g2.draw(orb);

        if (castable) {
            MythicalPieceRenderer.drawSkillGlyph(
                    g2, selected.getPieceType(), orbCenterX, orbCenterY, radius * 0.72, ChessTheme.TEXT_PRIMARY);
            drawOrbBadge(g2, orbCenterX, orb.y + orb.height + 3, skillTargetingMode ? "CAST" : "Q",
                    skillTargetingMode ? ChessTheme.STATUS_SHIELDED : ChessTheme.GOLD_PRIMARY);
            return;
        }

        String statusTag;
        if (!snapshot.isSkillsUnlocked()) {
            statusTag = "P" + snapshot.getCurrentPly() + "/6";
        } else if (selected.isSilenced() && !skill.isUnstoppable()) {
            statusTag = "SIL";
        } else if (!skill.isReady()) {
            statusTag = skill.getCooldownTurns() == 0 ? "USED" : "CD " + skill.getRemainingCooldown();
        } else {
            statusTag = "--";
        }
        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(ChessTheme.TEXT_SECONDARY);
        g2.drawString(statusTag,
                (int) (orbCenterX - fm.stringWidth(statusTag) / 2.0),
                (int) (orbCenterY + fm.getAscent() / 2.0 - 1));
    }

    private void drawOrbBadge(Graphics2D g2, double cx, double y, String label, Color accent) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(label) + 8;
        int h = 13;
        int x = (int) (cx - w / 2.0);
        int top = (int) (y - h * 0.55);
        g2.setColor(ChessTheme.BG_WINDOW);
        g2.fillRoundRect(x, top, w, h, 6, 6);
        g2.setColor(accent);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(x, top, w, h, 6, 6);
        g2.drawString(label, x + 4, top + 10);
    }

    private void drawNormalTargetIndicator(Graphics2D g2, int sx, int sy, int tile, boolean capture) {
        if (capture) {
            g2.setColor(new Color(34, 197, 94, 215));
            g2.setStroke(new BasicStroke(Math.max(3f, tile * 0.07f)));
            int pad = Math.max(4, tile / 10);
            g2.drawOval(sx + pad, sy + pad, tile - pad * 2, tile - pad * 2);
            return;
        }
        int dotSize = Math.max(10, tile / 4);
        int cx = sx + (tile - dotSize) / 2;
        int cy = sy + (tile - dotSize) / 2;
        g2.setColor(new Color(34, 197, 94, 190));
        g2.fill(new Ellipse2D.Double(cx, cy, dotSize, dotSize));
    }

    private void drawCastlingRookIndicator(Graphics2D g2, int sx, int sy, int tile) {
        g2.setColor(new Color(34, 197, 94, 55));
        g2.fillRect(sx, sy, tile, tile);
        g2.setColor(new Color(34, 197, 94, 210));
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{5f, 4f}, 0f));
        int pad = Math.max(4, tile / 10);
        g2.drawRoundRect(sx + pad, sy + pad, tile - pad * 2, tile - pad * 2, 8, 8);
    }

    private void drawSkillTargetIndicator(Graphics2D g2, int sx, int sy, int tile) {
        g2.setColor(new Color(56, 189, 248, 95));
        g2.fillRect(sx, sy, tile, tile);
        g2.setColor(ChessTheme.STATUS_SHIELDED);
        g2.setStroke(new BasicStroke(2.6f));
        int pad = Math.max(5, tile / 8);
        g2.drawOval(sx + pad, sy + pad, tile - pad * 2, tile - pad * 2);
    }

    private void drawPremoveTargetIndicator(Graphics2D g2, int sx, int sy, int tile) {
        int dotSize = Math.max(9, tile / 4);
        int cx = sx + (tile - dotSize) / 2;
        int cy = sy + (tile - dotSize) / 2;
        g2.setColor(ChessTheme.PREMOVE_TARGET_TINT);
        g2.fill(new Ellipse2D.Double(cx, cy, dotSize, dotSize));
    }

    private void drawCoordinates(Graphics2D g2, BoardGeometry geom) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(ChessTheme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();

        for (int dCol = 0; dCol < Position.BOARD_SIZE; dCol++) {
            String file = String.valueOf((char) ('a' + displayCol(dCol)));
            int tx = geom.originX + dCol * geom.tileSize + (geom.tileSize - fm.stringWidth(file)) / 2;
            g2.drawString(file, tx, geom.originY - 8);
            int ty = geom.originY + geom.boardPx + 17;
            g2.drawString(file, tx, ty);
        }
        for (int dRow = 0; dRow < Position.BOARD_SIZE; dRow++) {
            String rank = String.valueOf(Position.BOARD_SIZE - displayRow(dRow));
            int tx = geom.originX - 16;
            int ty = geom.originY + dRow * geom.tileSize + (geom.tileSize + fm.getAscent()) / 2 - 2;
            g2.drawString(rank, tx, ty);
            int rightX = geom.originX + geom.boardPx + 7;
            g2.drawString(rank, rightX, ty);
        }
    }

    private void handleKeyNavigation(KeyEvent e) {
        int row = focusedSquare.row();
        int col = focusedSquare.col();
        int dir = flipped ? -1 : 1;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> focusedSquare = new Position(Math.max(0, Math.min(7, row - dir)), col);
            case KeyEvent.VK_DOWN -> focusedSquare = new Position(Math.max(0, Math.min(7, row + dir)), col);
            case KeyEvent.VK_LEFT -> focusedSquare = new Position(row, Math.max(0, Math.min(7, col - dir)));
            case KeyEvent.VK_RIGHT -> focusedSquare = new Position(row, Math.max(0, Math.min(7, col + dir)));
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (squareClickListener != null) {
                    squareClickListener.accept(focusedSquare);
                }
            }
            case KeyEvent.VK_Q -> {
                if (skillOrbTriggerListener != null) {
                    skillOrbTriggerListener.run();
                }
            }
            case KeyEvent.VK_ESCAPE -> {
                if (escapeListener != null) {
                    escapeListener.run();
                }
            }
            default -> {
                return;
            }
        }
        repaint();
    }

    private BoardGeometry computeGeometry() {
        int available = Math.min(getWidth(), getHeight()) - COORD_MARGIN * 2;
        int tileSize = Math.max(24, available / Position.BOARD_SIZE);
        int boardPx = tileSize * Position.BOARD_SIZE;
        int originX = (getWidth() - boardPx) / 2;
        int originY = (getHeight() - boardPx) / 2;
        return new BoardGeometry(originX, originY, tileSize, boardPx);
    }

    private record BoardGeometry(int originX, int originY, int tileSize, int boardPx) {
    }

    private record PieceGlide(ChessPiece piece, Position from, Position to, long startNs, long durationNs) {
    }

    private record BoardPulse(Position from, Position to, Color color, boolean drawBeam, long startNs, long durationNs) {
    }
}
