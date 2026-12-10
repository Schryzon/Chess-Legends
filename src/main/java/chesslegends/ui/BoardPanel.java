package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.StatusEffect;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JPanel;

public final class BoardPanel extends JPanel {

    private static final int COORD_MARGIN = 24;

    private GameSnapshot snapshot;
    private Position selectedSquare;
    private Position focusedSquare = new Position(6, 4);
    private boolean skillTargetingMode;
    private Map<Position, GameAction> normalTargets = Collections.emptyMap();
    private Map<Position, GameAction> skillTargets = Collections.emptyMap();
    private Consumer<Position> squareClickListener;
    private Runnable escapeListener;

    public BoardPanel() {
        setBackground(ChessTheme.BG_WINDOW);
        setFocusable(true);
        setPreferredSize(new Dimension(580, 580));
        setMinimumSize(new Dimension(420, 420));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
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

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            BoardGeometry geom = computeGeometry();
            drawBoardFrame(g2, geom);
            drawSquaresAndHighlights(g2, geom);
            drawCoordinates(g2, geom);
            if (snapshot != null) {
                drawPieces(g2, geom);
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawBoardFrame(Graphics2D g2, BoardGeometry geom) {
        g2.setColor(ChessTheme.BG_SURFACE);
        g2.fillRoundRect(
                geom.originX - COORD_MARGIN,
                geom.originY - COORD_MARGIN,
                geom.boardPx + COORD_MARGIN * 2,
                geom.boardPx + COORD_MARGIN * 2,
                14,
                14);
        g2.setColor(ChessTheme.GOLD_MUTED);
        g2.setStroke(new BasicStroke(2f));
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

    private void drawNormalTargetIndicator(Graphics2D g2, int sx, int sy, int tile, boolean capture) {
        if (capture) {
            g2.setColor(new Color(34, 197, 94, 210));
            g2.setStroke(new BasicStroke(Math.max(3f, tile * 0.07f)));
            int pad = Math.max(4, tile / 10);
            g2.drawOval(sx + pad, sy + pad, tile - pad * 2, tile - pad * 2);
            return;
        }
        int dotSize = Math.max(10, tile / 4);
        int cx = sx + (tile - dotSize) / 2;
        int cy = sy + (tile - dotSize) / 2;
        g2.setColor(new Color(34, 197, 94, 185));
        g2.fill(new Ellipse2D.Double(cx, cy, dotSize, dotSize));
    }

    private void drawSkillTargetIndicator(Graphics2D g2, int sx, int sy, int tile) {
        g2.setColor(new Color(56, 189, 248, 85));
        g2.fillRect(sx, sy, tile, tile);
        g2.setColor(ChessTheme.STATUS_SHIELDED);
        g2.setStroke(new BasicStroke(2.5f));
        int pad = Math.max(5, tile / 8);
        g2.drawOval(sx + pad, sy + pad, tile - pad * 2, tile - pad * 2);
    }

    private void drawCoordinates(Graphics2D g2, BoardGeometry geom) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(ChessTheme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();

        for (int col = 0; col < Position.BOARD_SIZE; col++) {
            String file = String.valueOf((char) ('a' + col));
            int tx = geom.originX + col * geom.tileSize + (geom.tileSize - fm.stringWidth(file)) / 2;
            int ty = geom.originY + geom.boardPx + 16;
            g2.drawString(file, tx, ty);
        }
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            String rank = String.valueOf(Position.BOARD_SIZE - row);
            int tx = geom.originX - 15;
            int ty = geom.originY + row * geom.tileSize + (geom.tileSize + fm.getAscent()) / 2 - 2;
            g2.drawString(rank, tx, ty);
        }
    }

    private void drawPieces(Graphics2D g2, BoardGeometry geom) {
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = snapshot.getPieceAt(new Position(row, col));
                if (piece == null) {
                    continue;
                }
                int sx = geom.originX + col * geom.tileSize;
                int sy = geom.originY + row * geom.tileSize;
                drawVectorPiece(g2, piece, sx, sy, geom.tileSize);
                drawStatusBadges(g2, piece, sx, sy, geom.tileSize);
            }
        }
    }

    private void drawVectorPiece(Graphics2D g2, ChessPiece piece, int sx, int sy, int tile) {
        boolean isWhite = piece.getOwner() == PlayerColor.WHITE;
        Color fill = isWhite ? new Color(250, 246, 236) : new Color(24, 28, 36);
        Color stroke = isWhite ? new Color(30, 34, 43) : new Color(235, 189, 52);

        double cx = sx + tile * 0.5;
        double baseBottom = sy + tile * 0.84;
        double s = tile / 64.0;

        g2.setStroke(new BasicStroke((float) Math.max(1.6, 2.0 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Base pedestal shared across piece silhouettes.
        RoundRectangle2D base = new RoundRectangle2D.Double(
                cx - 17 * s, baseBottom - 6 * s, 34 * s, 6 * s, 4 * s, 4 * s);

        switch (piece.getPieceType()) {
            case PAWN -> {
                Path2D body = new Path2D.Double();
                body.moveTo(cx - 11 * s, baseBottom - 6 * s);
                body.lineTo(cx - 6 * s, sy + 28 * s);
                body.lineTo(cx + 6 * s, sy + 28 * s);
                body.lineTo(cx + 11 * s, baseBottom - 6 * s);
                body.closePath();
                Ellipse2D head = new Ellipse2D.Double(cx - 9 * s, sy + 13 * s, 18 * s, 18 * s);
                fillAndStroke(g2, fill, stroke, body, head, base);
            }
            case ROOK -> {
                Path2D tower = new Path2D.Double();
                tower.moveTo(cx - 13 * s, baseBottom - 6 * s);
                tower.lineTo(cx - 11 * s, sy + 22 * s);
                tower.lineTo(cx - 15 * s, sy + 22 * s);
                tower.lineTo(cx - 15 * s, sy + 12 * s);
                tower.lineTo(cx - 9 * s, sy + 12 * s);
                tower.lineTo(cx - 9 * s, sy + 17 * s);
                tower.lineTo(cx - 3 * s, sy + 17 * s);
                tower.lineTo(cx - 3 * s, sy + 12 * s);
                tower.lineTo(cx + 3 * s, sy + 12 * s);
                tower.lineTo(cx + 3 * s, sy + 17 * s);
                tower.lineTo(cx + 9 * s, sy + 17 * s);
                tower.lineTo(cx + 9 * s, sy + 12 * s);
                tower.lineTo(cx + 15 * s, sy + 12 * s);
                tower.lineTo(cx + 15 * s, sy + 22 * s);
                tower.lineTo(cx + 11 * s, sy + 22 * s);
                tower.lineTo(cx + 13 * s, baseBottom - 6 * s);
                tower.closePath();
                fillAndStroke(g2, fill, stroke, tower, base);
            }
            case KNIGHT -> {
                Path2D horse = new Path2D.Double();
                horse.moveTo(cx - 13 * s, baseBottom - 6 * s);
                horse.lineTo(cx - 11 * s, sy + 30 * s);
                horse.lineTo(cx - 15 * s, sy + 25 * s);
                horse.lineTo(cx - 5 * s, sy + 14 * s);
                horse.lineTo(cx - 2 * s, sy + 9 * s);
                horse.lineTo(cx + 3 * s, sy + 14 * s);
                horse.lineTo(cx + 14 * s, sy + 20 * s);
                horse.lineTo(cx + 12 * s, sy + 27 * s);
                horse.lineTo(cx + 4 * s, sy + 26 * s);
                horse.lineTo(cx + 11 * s, sy + 37 * s);
                horse.lineTo(cx + 13 * s, baseBottom - 6 * s);
                horse.closePath();
                fillAndStroke(g2, fill, stroke, horse, base);
            }
            case BISHOP -> {
                Path2D miter = new Path2D.Double();
                miter.moveTo(cx - 12 * s, baseBottom - 6 * s);
                miter.curveTo(cx - 13 * s, sy + 28 * s, cx - 8 * s, sy + 17 * s, cx, sy + 13 * s);
                miter.curveTo(cx + 8 * s, sy + 17 * s, cx + 13 * s, sy + 28 * s, cx + 12 * s, baseBottom - 6 * s);
                miter.closePath();
                Ellipse2D finial = new Ellipse2D.Double(cx - 3.5 * s, sy + 7 * s, 7 * s, 7 * s);
                fillAndStroke(g2, fill, stroke, miter, finial, base);
                g2.setColor(stroke);
                g2.drawLine((int) (cx - 4 * s), (int) (sy + 26 * s), (int) (cx + 4 * s), (int) (sy + 34 * s));
                g2.drawLine((int) (cx + 4 * s), (int) (sy + 26 * s), (int) (cx - 4 * s), (int) (sy + 34 * s));
            }
            case QUEEN -> {
                Path2D crown = new Path2D.Double();
                crown.moveTo(cx - 14 * s, baseBottom - 6 * s);
                crown.lineTo(cx - 18 * s, sy + 18 * s);
                crown.lineTo(cx - 9 * s, sy + 29 * s);
                crown.lineTo(cx - 6 * s, sy + 13 * s);
                crown.lineTo(cx, sy + 28 * s);
                crown.lineTo(cx + 6 * s, sy + 13 * s);
                crown.lineTo(cx + 9 * s, sy + 29 * s);
                crown.lineTo(cx + 18 * s, sy + 18 * s);
                crown.lineTo(cx + 14 * s, baseBottom - 6 * s);
                crown.closePath();
                fillAndStroke(g2, fill, stroke, crown, base);
                g2.setColor(ChessTheme.GOLD_PRIMARY);
                g2.fill(new Ellipse2D.Double(cx - 2.5 * s, sy + 8 * s, 5 * s, 5 * s));
            }
            case KING -> {
                Path2D body = new Path2D.Double();
                body.moveTo(cx - 14 * s, baseBottom - 6 * s);
                body.lineTo(cx - 16 * s, sy + 23 * s);
                body.lineTo(cx - 6 * s, sy + 20 * s);
                body.lineTo(cx, sy + 16 * s);
                body.lineTo(cx + 6 * s, sy + 20 * s);
                body.lineTo(cx + 16 * s, sy + 23 * s);
                body.lineTo(cx + 14 * s, baseBottom - 6 * s);
                body.closePath();
                fillAndStroke(g2, fill, stroke, body, base);
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke((float) Math.max(2.2, 2.8 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine((int) cx, (int) (sy + 7 * s), (int) cx, (int) (sy + 16 * s));
                g2.drawLine((int) (cx - 5 * s), (int) (sy + 11 * s), (int) (cx + 5 * s), (int) (sy + 11 * s));
            }
        }
    }

    private void fillAndStroke(Graphics2D g2, Color fill, Color stroke, java.awt.Shape... shapes) {
        for (java.awt.Shape shape : shapes) {
            g2.setColor(fill);
            g2.fill(shape);
            g2.setColor(stroke);
            g2.draw(shape);
        }
    }

    private void drawStatusBadges(Graphics2D g2, ChessPiece piece, int sx, int sy, int tile) {
        List<StatusEffect> statuses = piece.getStatuses();
        if (statuses.isEmpty()) {
            return;
        }
        int offset = 0;
        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
        for (StatusEffect effect : statuses) {
            StatusType type = effect.getType();
            Color badgeColor = switch (type) {
                case SHIELDED -> ChessTheme.STATUS_SHIELDED;
                case IMMUNE -> ChessTheme.STATUS_IMMUNE;
                case ROOTED -> ChessTheme.STATUS_ROOTED;
                case SILENCED -> ChessTheme.STATUS_SILENCED;
            };
            String tag = switch (type) {
                case SHIELDED -> "SH";
                case IMMUNE -> "IM";
                case ROOTED -> "RT";
                case SILENCED -> "SL";
            };
            int bx = sx + 3 + offset * 18;
            int by = sy + 3;
            g2.setColor(ChessTheme.BG_WINDOW);
            g2.fillRoundRect(bx, by, 17, 13, 4, 4);
            g2.setColor(badgeColor);
            g2.drawRoundRect(bx, by, 17, 13, 4, 4);
            g2.drawString(tag, bx + 2, by + 10);
            offset++;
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
