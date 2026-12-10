package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.Skill;
import java.awt.BasicStroke;
import java.awt.Color;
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public final class BoardPanel extends JPanel {

    private static final int COORD_MARGIN = 26;

    private GameSnapshot snapshot;
    private Position selectedSquare;
    private Position focusedSquare = new Position(6, 4);
    private boolean skillTargetingMode;
    private Map<Position, GameAction> normalTargets = Collections.emptyMap();
    private Map<Position, GameAction> skillTargets = Collections.emptyMap();
    private Consumer<Position> squareClickListener;
    private Runnable skillOrbTriggerListener;
    private Runnable escapeListener;

    // Hit region for the floating MLBB circular skill orb anchored beside the selected piece.
    private Ellipse2D.Double floatingSkillOrbBounds;

    public BoardPanel() {
        setBackground(ChessTheme.BG_WINDOW);
        setFocusable(true);
        setPreferredSize(new Dimension(600, 600));
        setMinimumSize(new Dimension(440, 440));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (SwingUtilities.isRightMouseButton(e)) {
                    handleRightClick(e);
                    return;
                }
                if (floatingSkillOrbBounds != null && floatingSkillOrbBounds.contains(e.getX(), e.getY())) {
                    if (skillOrbTriggerListener != null) {
                        skillOrbTriggerListener.run();
                    }
                    return;
                }
                Position clicked = pixelToBoardPosition(e.getX(), e.getY());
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

    public void setEscapeListener(Runnable escapeListener) {
        this.escapeListener = escapeListener;
    }

    public void updateState(
            GameSnapshot snapshot,
            Position selectedSquare,
            List<GameAction> legalActionsForSelected,
            boolean skillTargetingMode) {
        this.snapshot = snapshot;
        this.selectedSquare = selectedSquare;
        this.skillTargetingMode = skillTargetingMode;

        Map<Position, GameAction> normal = new HashMap<>();
        Map<Position, GameAction> skill = new HashMap<>();
        if (legalActionsForSelected != null) {
            for (GameAction action : legalActionsForSelected) {
                if (action.isSkillAction()) {
                    skill.put(action.getTo(), action);
                } else {
                    normal.put(action.getTo(), action);
                }
            }
        }
        this.normalTargets = normal;
        this.skillTargets = skill;
        repaint();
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
        int col = relX / geom.tileSize;
        int row = relY / geom.tileSize;
        Position pos = new Position(row, col);
        return pos.isValid() ? pos : null;
    }

    private void handleRightClick(MouseEvent e) {
        Position clicked = pixelToBoardPosition(e.getX(), e.getY());
        if (clicked != null && !clicked.equals(selectedSquare) && snapshot != null) {
            ChessPiece p = snapshot.getPieceAt(clicked);
            if (p != null && p.getOwner() == snapshot.getActiveColor() && squareClickListener != null) {
                focusedSquare = clicked;
                squareClickListener.accept(clicked);
            }
        }
        if (skillOrbTriggerListener != null) {
            skillOrbTriggerListener.run();
        }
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
                drawFloatingSkillOrb(g2, geom);
            } else {
                floatingSkillOrbBounds = null;
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawBoardFrame(Graphics2D g2, BoardGeometry geom) {
        LinearGradientPaint frameGrad = new LinearGradientPaint(
                geom.originX - COORD_MARGIN,
                geom.originY - COORD_MARGIN,
                geom.originX + geom.boardPx + COORD_MARGIN,
                geom.originY + geom.boardPx + COORD_MARGIN,
                new float[]{0f, 0.5f, 1f},
                new Color[]{ChessTheme.BG_SURFACE, ChessTheme.BG_ELEVATED, ChessTheme.BG_SURFACE});
        g2.setPaint(frameGrad);
        g2.fillRoundRect(
                geom.originX - COORD_MARGIN,
                geom.originY - COORD_MARGIN,
                geom.boardPx + COORD_MARGIN * 2,
                geom.boardPx + COORD_MARGIN * 2,
                16,
                16);

        g2.setColor(ChessTheme.GOLD_MUTED);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(
                geom.originX - COORD_MARGIN,
                geom.originY - COORD_MARGIN,
                geom.boardPx + COORD_MARGIN * 2,
                geom.boardPx + COORD_MARGIN * 2,
                16,
                16);

        g2.setColor(ChessTheme.GOLD_PRIMARY);
        g2.setStroke(new BasicStroke(1.6f));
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
                int sx = geom.originX + col * geom.tileSize;
                int sy = geom.originY + row * geom.tileSize;
                boolean light = (row + col) % 2 == 0;

                g2.setColor(light ? ChessTheme.LIGHT_SQUARE : ChessTheme.DARK_SQUARE);
                g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);

                if (pos.equals(lastFrom) || pos.equals(lastTo)) {
                    g2.setColor(ChessTheme.LAST_MOVE_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                }

                if (pos.equals(selectedSquare)) {
                    g2.setColor(ChessTheme.SELECTED_TINT);
                    g2.fillRect(sx, sy, geom.tileSize, geom.tileSize);
                    g2.setColor(ChessTheme.GOLD_PRIMARY);
                    g2.setStroke(new BasicStroke(2.5f));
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
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = snapshot.getPieceAt(new Position(row, col));
                if (piece == null) {
                    continue;
                }
                int sx = geom.originX + col * geom.tileSize;
                int sy = geom.originY + row * geom.tileSize;
                boolean showReadyGlow = unlocked && piece.getOwner() == snapshot.getActiveColor();
                MythicalPieceRenderer.drawPiece(g2, piece, sx, sy, geom.tileSize, showReadyGlow);
            }
        }
    }

    // Floating MLBB-style circular gold-rimmed skill orb anchored directly to the selected piece.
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
        double orbDiameter = Math.max(30.0, geom.tileSize * 0.56);
        double radius = orbDiameter * 0.5;
        int sx = geom.originX + selectedSquare.col() * geom.tileSize;
        int sy = geom.originY + selectedSquare.row() * geom.tileSize;

        double orbCenterX = (selectedSquare.col() >= 6) ? (sx - radius * 0.45) : (sx + geom.tileSize + radius * 0.45);
        double orbCenterY = (selectedSquare.row() == 0) ? (sy + geom.tileSize - radius * 0.6) : (sy + radius * 0.55);

        // Clamp within the visible board frame so the orb never clips.
        orbCenterX = Math.max(geom.originX - COORD_MARGIN + radius + 2,
                Math.min(geom.originX + geom.boardPx + COORD_MARGIN - radius - 2, orbCenterX));
        orbCenterY = Math.max(geom.originY - COORD_MARGIN + radius + 2,
                Math.min(geom.originY + geom.boardPx + COORD_MARGIN - radius - 2, orbCenterY));

        Ellipse2D.Double orb = new Ellipse2D.Double(orbCenterX - radius, orbCenterY - radius, orbDiameter, orbDiameter);
        if (castable) {
            floatingSkillOrbBounds = orb;
        }

        // Drop shadow behind orb
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fill(new Ellipse2D.Double(orb.x + 2, orb.y + 3, orb.width, orb.height));

        Color centerColor;
        Color edgeColor;
        Color rimColor;
        if (skillTargetingMode && castable) {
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
        g2.setStroke(new BasicStroke(skillTargetingMode ? 3.0f : 2.2f));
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

    private void drawSkillTargetIndicator(Graphics2D g2, int sx, int sy, int tile) {
        g2.setColor(new Color(56, 189, 248, 95));
        g2.fillRect(sx, sy, tile, tile);
        g2.setColor(ChessTheme.STATUS_SHIELDED);
        g2.setStroke(new BasicStroke(2.6f));
        int pad = Math.max(5, tile / 8);
        g2.drawOval(sx + pad, sy + pad, tile - pad * 2, tile - pad * 2);
    }

    private void drawCoordinates(Graphics2D g2, BoardGeometry geom) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(ChessTheme.GOLD_HOVER);
        FontMetrics fm = g2.getFontMetrics();

        for (int col = 0; col < Position.BOARD_SIZE; col++) {
            String file = String.valueOf((char) ('a' + col));
            int tx = geom.originX + col * geom.tileSize + (geom.tileSize - fm.stringWidth(file)) / 2;
            int ty = geom.originY + geom.boardPx + 17;
            g2.drawString(file, tx, ty);
        }
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            String rank = String.valueOf(Position.BOARD_SIZE - row);
            int tx = geom.originX - 16;
            int ty = geom.originY + row * geom.tileSize + (geom.tileSize + fm.getAscent()) / 2 - 2;
            g2.drawString(rank, tx, ty);
        }
    }

    private void handleKeyNavigation(KeyEvent e) {
        int row = focusedSquare.row();
        int col = focusedSquare.col();
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> focusedSquare = new Position(Math.max(0, row - 1), col);
            case KeyEvent.VK_DOWN -> focusedSquare = new Position(Math.min(7, row + 1), col);
            case KeyEvent.VK_LEFT -> focusedSquare = new Position(row, Math.max(0, col - 1));
            case KeyEvent.VK_RIGHT -> focusedSquare = new Position(row, Math.min(7, col + 1));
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
}
