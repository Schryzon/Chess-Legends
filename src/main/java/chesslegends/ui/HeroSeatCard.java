package chesslegends.ui;

import chesslegends.controller.PlayerSeat;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

// Symmetric MLBB-inspired hero medallion card + chamfered polygonal clock readout.
@SuppressWarnings("serial")
public final class HeroSeatCard extends JPanel {

    private final PlayerColor color;
    private final AvatarMedallion avatar;
    private final JLabel nameLabel;
    private final JLabel tierLabel;
    private final JLabel warmupOrbLabel;
    private final CapturedPiecesStrip capturedStrip;
    private boolean activeTurn;
    private boolean aiSeat;
    private MatchStatus matchStatus = MatchStatus.IN_PROGRESS;

    public HeroSeatCard(PlayerColor color) {
        this.color = color;
        setOpaque(false);
        setLayout(new BorderLayout(8, 4));
        setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        avatar = new AvatarMedallion(color);

        JPanel infoCol = new JPanel();
        infoCol.setOpaque(false);
        infoCol.setLayout(new BoxLayout(infoCol, BoxLayout.Y_AXIS));

        nameLabel = new JLabel(color == PlayerColor.WHITE ? "White" : "Black");
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        nameLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        nameLabel.setAlignmentX(LEFT_ALIGNMENT);
        nameLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        tierLabel = new JLabel("Unranked Guest");
        tierLabel.setFont(ChessTheme.FONT_SMALL);
        tierLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        tierLabel.setAlignmentX(LEFT_ALIGNMENT);
        tierLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        warmupOrbLabel = new JLabel("Standby");
        warmupOrbLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        warmupOrbLabel.setForeground(ChessTheme.MLBB_CYAN);
        warmupOrbLabel.setAlignmentX(LEFT_ALIGNMENT);
        warmupOrbLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        infoCol.add(Box.createVerticalStrut(2));
        infoCol.add(nameLabel);
        infoCol.add(Box.createVerticalStrut(2));
        infoCol.add(tierLabel);
        infoCol.add(Box.createVerticalStrut(3));
        infoCol.add(warmupOrbLabel);

        capturedStrip = new CapturedPiecesStrip(color.opponent());

        JPanel topRow = new JPanel(new BorderLayout(10, 0));
        topRow.setOpaque(false);
        topRow.add(avatar, BorderLayout.WEST);
        topRow.add(infoCol, BorderLayout.CENTER);

        add(topRow, BorderLayout.CENTER);
        add(capturedStrip, BorderLayout.SOUTH);
    }

    public void setSeatInfo(PlayerSeat seat) {
        if (seat == null) {
            return;
        }
        nameLabel.setText(seat.getDisplayName());
        tierLabel.setText(seat.getRankBadgeText() + "  |  " + seat.color().name());
        this.aiSeat = seat.ai();
        avatar.setAiSeat(seat.ai());
        repaint();
    }

    public void updateProgress(long currentPly, boolean isActiveTurn, boolean aiThinking) {
        updateProgress(currentPly, MatchStatus.IN_PROGRESS, isActiveTurn, aiThinking);
    }

    public void updateProgress(long currentPly, MatchStatus status, boolean isActiveTurn, boolean aiThinking) {
        this.matchStatus = status == null ? MatchStatus.IN_PROGRESS : status;
        this.activeTurn = isActiveTurn && this.matchStatus == MatchStatus.IN_PROGRESS;
        avatar.setActiveTurn(this.activeTurn);

        if (this.matchStatus == MatchStatus.WHITE_WIN || this.matchStatus == MatchStatus.BLACK_WIN) {
            boolean winner = (this.matchStatus == MatchStatus.WHITE_WIN && color == PlayerColor.WHITE)
                    || (this.matchStatus == MatchStatus.BLACK_WIN && color == PlayerColor.BLACK);
            warmupOrbLabel.setText(winner ? "VICTORY" : "DEFEAT");
            warmupOrbLabel.setForeground(winner ? ChessTheme.GOLD_PRIMARY : ChessTheme.DANGER);
            repaint();
            return;
        }
        if (this.matchStatus == MatchStatus.DRAW) {
            warmupOrbLabel.setText("DRAW");
            warmupOrbLabel.setForeground(ChessTheme.GOLD_HOVER);
            repaint();
            return;
        }
        if (this.matchStatus == MatchStatus.PAUSED) {
            warmupOrbLabel.setText("Paused");
            warmupOrbLabel.setForeground(ChessTheme.WARNING);
            repaint();
            return;
        }
        if (aiThinking && aiSeat) {
            warmupOrbLabel.setText("AI Thinking...");
            warmupOrbLabel.setForeground(ChessTheme.GOLD_HOVER);
        } else if (this.activeTurn) {
            warmupOrbLabel.setText("Active Turn");
            warmupOrbLabel.setForeground(ChessTheme.MLBB_CYAN);
        } else {
            warmupOrbLabel.setText("Waiting");
            warmupOrbLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        }
        repaint();
    }

    public void updateCaptured(List<PieceType> capturedEnemyPieces, int materialLead) {
        capturedStrip.updateMaterial(capturedEnemyPieces, materialLead);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(ChessTheme.BG_GLASS);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);

            boolean isWinner = (matchStatus == MatchStatus.WHITE_WIN && color == PlayerColor.WHITE)
                    || (matchStatus == MatchStatus.BLACK_WIN && color == PlayerColor.BLACK);
            boolean isLoser = (matchStatus == MatchStatus.WHITE_WIN && color == PlayerColor.BLACK)
                    || (matchStatus == MatchStatus.BLACK_WIN && color == PlayerColor.WHITE);
            Color borderColor;
            float strokeWidth;
            if (isWinner) {
                borderColor = ChessTheme.GOLD_PRIMARY;
                strokeWidth = 2.2f;
            } else if (isLoser) {
                borderColor = ChessTheme.DANGER;
                strokeWidth = 1.8f;
            } else if (activeTurn) {
                borderColor = ChessTheme.GOLD_PRIMARY;
                strokeWidth = 2.0f;
            } else {
                borderColor = color == PlayerColor.WHITE
                        ? new Color(56, 189, 248, 125)
                        : new Color(182, 133, 22, 130);
                strokeWidth = 1.2f;
            }
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(strokeWidth));
            g2.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    // Circular portrait medallion drawing a stylized Knight (Human) or Lord/Core (AI).
    @SuppressWarnings("serial")
    private static final class AvatarMedallion extends JPanel {
        private final PlayerColor color;
        private boolean aiSeat;
        private boolean activeTurn;

        AvatarMedallion(PlayerColor color) {
            this.color = color;
            setOpaque(false);
            setPreferredSize(new Dimension(62, 62));
            setMinimumSize(new Dimension(62, 62));
        }

        void setAiSeat(boolean aiSeat) {
            this.aiSeat = aiSeat;
            repaint();
        }

        void setActiveTurn(boolean activeTurn) {
            this.activeTurn = activeTurn;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int size = Math.min(getWidth(), getHeight()) - 6;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                double cx = x + size * 0.5;
                double cy = y + size * 0.5;

                if (activeTurn) {
                    g2.setPaint(new RadialGradientPaint(
                            new Point2D.Double(cx, cy),
                            (float) (size * 0.58),
                            new float[]{0.6f, 1f},
                            new Color[]{new Color(245, 184, 0, 115), new Color(245, 184, 0, 0)}));
                    g2.fill(new Ellipse2D.Double(x - 4, y - 4, size + 8, size + 8));
                }

                Color coreTop = color == PlayerColor.WHITE ? new Color(26, 48, 86) : new Color(30, 38, 56);
                Color coreBot = new Color(11, 16, 30);
                g2.setPaint(new GradientPaint(x, y, coreTop, x, y + size, coreBot));
                g2.fill(new Ellipse2D.Double(x, y, size, size));

                PieceType emblemType = aiSeat
                        ? PieceType.KING
                        : (color == PlayerColor.WHITE ? PieceType.KNIGHT : PieceType.QUEEN);
                Color glyphColor = color == PlayerColor.WHITE ? ChessTheme.TEXT_PRIMARY : ChessTheme.GOLD_HOVER;
                MythicalPieceRenderer.drawSkillGlyph(g2, emblemType, cx, cy, size * 0.34, glyphColor);

                Color ring = activeTurn
                        ? ChessTheme.GOLD_PRIMARY
                        : (color == PlayerColor.WHITE ? ChessTheme.MLBB_CYAN : ChessTheme.GOLD_MUTED);
                g2.setColor(ring);
                g2.setStroke(new BasicStroke(activeTurn ? 3.0f : 2.2f));
                g2.draw(new Ellipse2D.Double(x, y, size, size));
            } finally {
                g2.dispose();
            }
        }
    }

    // Angled HUD clock plate matching the bottom-left / bottom-right corner timers.
    @SuppressWarnings("serial")
    public static final class PolygonalClockBadge extends JPanel {
        private final PlayerColor color;
        private String timeText = "10:00";
        private boolean isTurn;
        private boolean critical;

        public PolygonalClockBadge(PlayerColor color) {
            this.color = color;
            setOpaque(false);
            setPreferredSize(new Dimension(186, 42));
        }

        public void updateClock(long remainingMs, TimeControl timeControl, boolean isTurn) {
            this.timeText = ChessTheme.formatClock(remainingMs, timeControl);
            this.isTurn = isTurn;
            this.critical = remainingMs <= 10_000L && remainingMs > 0L;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int cut = 14;

                Path2D poly = new Path2D.Double();
                poly.moveTo(cut, 2);
                poly.lineTo(w - cut, 2);
                poly.lineTo(w - 2, h / 2.0);
                poly.lineTo(w - cut, h - 2);
                poly.lineTo(cut, h - 2);
                poly.lineTo(2, h / 2.0);
                poly.closePath();

                g2.setPaint(new GradientPaint(
                        0, 0, new Color(18, 28, 48, 235),
                        0, h, new Color(10, 15, 28, 240)));
                g2.fill(poly);

                Color rim = critical
                        ? ChessTheme.DANGER
                        : (isTurn ? ChessTheme.GOLD_PRIMARY : ChessTheme.BORDER_SUBTLE);
                g2.setColor(rim);
                g2.setStroke(new BasicStroke(isTurn || critical ? 2.2f : 1.4f));
                g2.draw(poly);

                String sideTag = color == PlayerColor.WHITE ? "WHITE" : "BLACK";
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.setColor(ChessTheme.TEXT_SECONDARY);
                g2.drawString(sideTag, 22, h / 2 + 4);

                g2.setFont(ChessTheme.FONT_MONO_CLOCK);
                FontMetrics fm = g2.getFontMetrics();
                Color clockColor = critical
                        ? ChessTheme.DANGER
                        : (isTurn ? ChessTheme.GOLD_HOVER : ChessTheme.TEXT_PRIMARY);
                g2.setColor(clockColor);
                g2.drawString(timeText, w - fm.stringWidth(timeText) - 24, (h + fm.getAscent()) / 2 - 3);
            } finally {
                g2.dispose();
            }
        }
    }
}
