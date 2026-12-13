package chesslegends.ui;

import chesslegends.controller.MatchConfig;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.Timer;

// Pure Graphics2D MLBB-inspired VICTORY / DEFEAT / DRAW match-end GlassPane overlay.
@SuppressWarnings("serial")
public final class MatchResultOverlay extends JComponent {

    public enum BannerVariant {
        VICTORY,
        DEFEAT,
        DRAW
    }

    private static final long ENTRANCE_DURATION_MS = 280L;

    private BannerVariant variant = BannerVariant.VICTORY;
    private String headline = "VICTORY";
    private String subtitle = "";
    private String scoreSummary = "";
    private MatchConfig rematchBaseConfig;
    private boolean storedResult;
    private boolean confirmingRematch;
    private boolean rematchSwapSides;
    private java.util.function.Consumer<MatchConfig> onRematch;
    private Runnable onLeaderboard;
    private Runnable onHome;
    private Runnable onReview;

    private final Image crestImage;
    private final Timer entranceTimer;
    private long shownAtNs;
    private double progress = 1.0;

    private RoundRectangle2D.Double[] actionBounds = new RoundRectangle2D.Double[0];
    private int hoveredAction = -1;
    private int focusedAction = 0;

    public MatchResultOverlay() {
        setOpaque(false);
        setFocusable(true);
        this.crestImage = ChessTheme.loadAppIcon();

        this.entranceTimer = new Timer(16, e -> {
            long elapsedMs = (System.nanoTime() - shownAtNs) / 1_000_000L;
            progress = Math.min(1.0, (double) elapsedMs / ENTRANCE_DURATION_MS);
            repaint();
            if (progress >= 1.0) {
                ((Timer) e.getSource()).stop();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHoverState(e.getX(), e.getY());
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredAction = -1;
                setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                activateAction(actionAt(e.getX(), e.getY()));
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                int count = confirmingRematch ? 3 : 4;
                if (code == KeyEvent.VK_TAB || code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_DOWN) {
                    focusedAction = (focusedAction + (e.isShiftDown() ? count - 1 : 1)) % count;
                    repaint();
                } else if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_UP) {
                    focusedAction = (focusedAction + (e.isShiftDown() ? 1 : count - 1)) % count;
                    repaint();
                } else if (code == KeyEvent.VK_ESCAPE) {
                    if (confirmingRematch) {
                        confirmingRematch = false;
                        focusedAction = 0;
                        hoveredAction = -1;
                        repaint();
                    } else {
                        activateAction(1);
                    }
                } else if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                    activateAction(focusedAction);
                }
            }
        });
    }

    public void showResult(
            BannerVariant variant,
            String headline,
            String subtitle,
            String scoreSummary,
            MatchConfig rematchBaseConfig,
            java.util.function.Consumer<MatchConfig> onRematch,
            Runnable onLeaderboard,
            Runnable onHome,
            Runnable onReview) {
        this.variant = variant == null ? BannerVariant.VICTORY : variant;
        this.headline = (headline == null || headline.isBlank()) ? this.variant.name() : headline;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.scoreSummary = scoreSummary == null ? "" : scoreSummary;
        this.rematchBaseConfig = rematchBaseConfig;
        this.onRematch = onRematch;
        this.onLeaderboard = onLeaderboard;
        this.onHome = onHome;
        this.onReview = onReview;
        this.storedResult = true;
        this.confirmingRematch = false;
        this.rematchSwapSides = false;
        this.hoveredAction = -1;
        this.focusedAction = 0;
        this.shownAtNs = System.nanoTime();
        this.progress = 0.0;
        setVisible(true);
        requestFocusInWindow();
        entranceTimer.restart();
        repaint();
    }

    public boolean hasStoredResult() {
        return storedResult;
    }

    public void clearStoredResult() {
        storedResult = false;
        hideOverlay();
    }

    public void reopenOverlay() {
        if (!storedResult) {
            return;
        }
        entranceTimer.stop();
        confirmingRematch = false;
        rematchSwapSides = false;
        hoveredAction = -1;
        focusedAction = 0;
        progress = 1.0;
        setVisible(true);
        requestFocusInWindow();
        repaint();
    }

    public void hideOverlay() {
        entranceTimer.stop();
        setVisible(false);
        confirmingRematch = false;
        rematchSwapSides = false;
        hoveredAction = -1;
    }

    private void updateHoverState(int x, int y) {
        int nextAction = actionAt(x, y);
        setCursor(Cursor.getPredefinedCursor(
                nextAction >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (nextAction != hoveredAction) {
            hoveredAction = nextAction;
            repaint();
        }
    }

    private int actionAt(int x, int y) {
        for (int i = 0; i < actionBounds.length; i++) {
            if (actionBounds[i] != null && actionBounds[i].contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private void activateAction(int actionIndex) {
        if (actionIndex < 0) {
            return;
        }
        if (confirmingRematch) {
            if (actionIndex == 0) {
                if (rematchBaseConfig != null && onRematch != null) {
                    MatchConfig chosen = rematchSwapSides
                            ? rematchBaseConfig.withSwappedSides()
                            : rematchBaseConfig;
                    hideOverlay();
                    onRematch.accept(chosen);
                }
            } else if (actionIndex == 1) {
                rematchSwapSides = !rematchSwapSides;
                repaint();
            } else if (actionIndex == 2) {
                confirmingRematch = false;
                focusedAction = 0;
                hoveredAction = -1;
                repaint();
            }
            return;
        }

        if (actionIndex == 0) {
            if (rematchBaseConfig != null && onRematch != null) {
                confirmingRematch = true;
                rematchSwapSides = false;
                focusedAction = 0;
                hoveredAction = -1;
                repaint();
            }
            return;
        }
        Runnable action = switch (actionIndex) {
            case 1 -> onReview;
            case 2 -> onLeaderboard;
            case 3 -> onHome;
            default -> null;
        };
        if (action == null) {
            return;
        }
        hideOverlay();
        action.run();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();
            double ease = 1.0 - Math.pow(1.0 - progress, 3.0);
            float alpha = (float) Math.max(0.0, Math.min(1.0, ease));

            // Dimmed battlefield backdrop
            g2.setColor(new Color(6, 10, 20, Math.round(188 * alpha)));
            g2.fillRect(0, 0, w, h);

            double cx = w * 0.5;
            double cy = h * 0.45;
            double scale = 0.78 + 0.22 * ease;

            AffineTransform baseTransform = g2.getTransform();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.translate(cx, cy);
            g2.scale(scale, scale);

            Palette pal = Palette.forVariant(variant);
            double bannerHalfW = Math.min(345.0, w * 0.41);

            drawAmbientHalo(g2, pal);
            drawSweptWings(g2, pal);
            drawBannerRibbon(g2, bannerHalfW, pal);
            drawTopMedallion(g2, pal);
            drawBottomFacetedGem(g2, pal);
            drawHeadlineText(g2, pal);

            g2.setTransform(baseTransform);
            drawFooterControls(g2, cx, cy + 128, alpha);
        } finally {
            g2.dispose();
        }
    }

    private void drawAmbientHalo(Graphics2D g2, Palette pal) {
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(0, -10),
                210f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{pal.glowCore, pal.glowMid, new Color(0, 0, 0, 0)}));
        g2.fillOval(-210, -220, 420, 420);
    }

    private void drawSweptWings(Graphics2D g2, Palette pal) {
        // Upper royal crescent arch behind the medallion
        Path2D arch = new Path2D.Double();
        arch.moveTo(-125, -44);
        arch.curveTo(-140, -118, -56, -138, 0, -138);
        arch.curveTo(56, -138, 140, -118, 125, -44);
        arch.curveTo(88, -66, 48, -76, 0, -76);
        arch.curveTo(-48, -76, -88, -66, -125, -44);
        arch.closePath();

        g2.setPaint(new LinearGradientPaint(
                0f, -140f, 0f, -35f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{pal.wingLight, pal.wingDark, pal.bannerDark}));
        g2.fill(arch);
        g2.setColor(pal.rimPrimary);
        g2.setStroke(new BasicStroke(2.2f));
        g2.draw(arch);

        // Side curved flares echoing MLBB victory/defeat crest flourishes
        Path2D lowerFlare = new Path2D.Double();
        lowerFlare.moveTo(-210, 18);
        lowerFlare.curveTo(-165, 62, -96, 56, -42, 74);
        lowerFlare.lineTo(0, 102);
        lowerFlare.lineTo(42, 74);
        lowerFlare.curveTo(96, 56, 165, 62, 210, 18);
        lowerFlare.lineTo(148, 16);
        lowerFlare.lineTo(0, 46);
        lowerFlare.lineTo(-148, 16);
        lowerFlare.closePath();

        g2.setPaint(new LinearGradientPaint(
                0f, 16f, 0f, 102f,
                new float[]{0f, 1f},
                new Color[]{pal.wingLight, pal.wingDark}));
        g2.fill(lowerFlare);
        g2.setColor(pal.rimMuted);
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(lowerFlare);
    }

    private void drawBannerRibbon(Graphics2D g2, double halfW, Palette pal) {
        Path2D ribbon = new Path2D.Double();
        ribbon.moveTo(-halfW, 0);
        ribbon.lineTo(-halfW * 0.72, -16);
        ribbon.curveTo(-halfW * 0.45, -20, -148, -32, -88, -50);
        ribbon.lineTo(0, -64);
        ribbon.lineTo(88, -50);
        ribbon.curveTo(148, -32, halfW * 0.45, -20, halfW * 0.72, -16);
        ribbon.lineTo(halfW, 0);
        ribbon.lineTo(halfW * 0.72, 16);
        ribbon.curveTo(halfW * 0.45, 22, 148, 34, 88, 50);
        ribbon.lineTo(0, 82);
        ribbon.lineTo(-88, 50);
        ribbon.curveTo(-148, 34, -halfW * 0.45, 22, -halfW * 0.72, 16);
        ribbon.closePath();

        g2.setPaint(new LinearGradientPaint(
                (float) -halfW, 0f, (float) halfW, 0f,
                new float[]{0f, 0.22f, 0.5f, 0.78f, 1f},
                new Color[]{pal.bannerEdge, pal.bannerMid, pal.bannerCenter, pal.bannerMid, pal.bannerEdge}));
        g2.fill(ribbon);

        // Outer metallic cyan or silver-steel trim
        g2.setPaint(new LinearGradientPaint(
                0f, -64f, 0f, 82f,
                new float[]{0f, 0.5f, 1f},
                new Color[]{pal.rimHighlight, pal.rimPrimary, pal.rimMuted}));
        g2.setStroke(new BasicStroke(3.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(ribbon);

        // Inner pinstripe detail
        g2.setColor(new Color(255, 255, 255, 58));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine((int) (-halfW * 0.78), -2, -128, -2);
        g2.drawLine(128, -2, (int) (halfW * 0.78), -2);
    }

    private void drawTopMedallion(Graphics2D g2, Palette pal) {
        double cy = -98;
        double r = 34;

        Path2D diamond = new Path2D.Double();
        diamond.moveTo(0, cy - r - 6);
        diamond.lineTo(r + 6, cy);
        diamond.lineTo(0, cy + r + 6);
        diamond.lineTo(-r - 6, cy);
        diamond.closePath();

        g2.setColor(pal.bannerDark);
        g2.fill(diamond);

        if (crestImage != null) {
            Shape oldClip = g2.getClip();
            Path2D innerDiamond = new Path2D.Double();
            innerDiamond.moveTo(0, cy - r + 2);
            innerDiamond.lineTo(r - 2, cy);
            innerDiamond.lineTo(0, cy + r - 2);
            innerDiamond.lineTo(-r + 2, cy);
            innerDiamond.closePath();
            g2.clip(innerDiamond);
            int imgSize = (int) (r * 1.85);
            g2.drawImage(crestImage, -imgSize / 2, (int) cy - imgSize / 2, imgSize, imgSize, null);
            g2.setClip(oldClip);
        }

        g2.setPaint(new LinearGradientPaint(
                0f, (float) (cy - r - 6), 0f, (float) (cy + r + 6),
                new float[]{0f, 0.5f, 1f},
                new Color[]{pal.rimHighlight, pal.rimPrimary, pal.rimMuted}));
        g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
        g2.draw(diamond);

        // Connecting spike spear below medallion
        Path2D spear = new Path2D.Double();
        spear.moveTo(0, -68);
        spear.lineTo(9, -47);
        spear.lineTo(0, -34);
        spear.lineTo(-9, -47);
        spear.closePath();
        g2.fill(spear);
    }

    private void drawBottomFacetedGem(Graphics2D g2, Palette pal) {
        double cy = 53;
        Path2D socket = new Path2D.Double();
        socket.moveTo(0, cy - 22);
        socket.lineTo(22, cy);
        socket.lineTo(0, cy + 25);
        socket.lineTo(-22, cy);
        socket.closePath();

        g2.setColor(pal.bannerDark);
        g2.fill(socket);
        g2.setColor(pal.rimPrimary);
        g2.setStroke(new BasicStroke(2.6f));
        g2.draw(socket);

        Path2D gem = new Path2D.Double();
        gem.moveTo(0, cy - 15);
        gem.lineTo(14, cy);
        gem.lineTo(0, cy + 16);
        gem.lineTo(-14, cy);
        gem.closePath();

        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(-3, cy - 5),
                18f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{Color.WHITE, pal.gemBright, pal.gemDeep}));
        g2.fill(gem);
        g2.setColor(pal.rimHighlight);
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(gem);
    }

    private void drawHeadlineText(Graphics2D g2, Palette pal) {
        Font font = new Font("Segoe UI", Font.BOLD, headline.length() > 9 ? 34 : 44);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(headline);
        int tx = -textW / 2;
        int ty = 13;

        g2.setColor(new Color(0, 0, 0, 165));
        g2.drawString(headline, tx + 2, ty + 3);

        g2.setPaint(new LinearGradientPaint(
                0f, ty - 34f, 0f, ty + 6f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{Color.WHITE, pal.textMid, pal.textBottom}));
        g2.drawString(headline, tx, ty);
    }

    private void drawFooterControls(Graphics2D g2, double cx, double y, float alpha) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        FontMetrics fmSub = g2.getFontMetrics();
        g2.setColor(ChessTheme.TEXT_PRIMARY);
        g2.drawString(subtitle, (int) (cx - fmSub.stringWidth(subtitle) / 2.0), (int) y);

        if (confirmingRematch && rematchBaseConfig != null) {
            MatchConfig preview = rematchSwapSides ? rematchBaseConfig.withSwappedSides() : rematchBaseConfig;
            String matchup = "White: " + preview.whiteSeat().getDisplayName()
                    + "   vs   Black: " + preview.blackSeat().getDisplayName()
                    + (rematchSwapSides ? "  (Swapped)" : "");
            g2.setFont(ChessTheme.FONT_SUBTITLE);
            FontMetrics fmMatch = g2.getFontMetrics();
            g2.setColor(ChessTheme.MLBB_CYAN);
            g2.drawString(matchup, (int) (cx - fmMatch.stringWidth(matchup) / 2.0), (int) y + 24);

            int btnW = 164;
            int btnH = 38;
            int gap = 12;
            double btnY = y + 38;
            double startX = cx - (btnW * 3.0 + gap * 2.0) / 2.0;
            actionBounds = new RoundRectangle2D.Double[]{
                new RoundRectangle2D.Double(startX, btnY, btnW, btnH, 10, 10),
                new RoundRectangle2D.Double(startX + btnW + gap, btnY, btnW, btnH, 10, 10),
                new RoundRectangle2D.Double(startX + (btnW + gap) * 2, btnY, btnW, btnH, 10, 10)
            };
            drawPillButton(g2, actionBounds[0], "Start Rematch", 0, true, hoveredAction == 0);
            drawPillButton(g2, actionBounds[1], "Swap Sides", 1, false, hoveredAction == 1);
            drawPillButton(g2, actionBounds[2], "Back", 2, false, hoveredAction == 2);

            String confirmHint = "Choose sides for rematch  |  Enter to confirm  |  Esc to go back";
            g2.setFont(ChessTheme.FONT_SMALL);
            FontMetrics fmHint = g2.getFontMetrics();
            g2.setColor(ChessTheme.TEXT_SECONDARY);
            g2.drawString(confirmHint, (int) (cx - fmHint.stringWidth(confirmHint) / 2.0), (int) (btnY + btnH + 26));
            return;
        }

        g2.setFont(ChessTheme.FONT_BODY);
        FontMetrics fmScore = g2.getFontMetrics();
        g2.setColor(ChessTheme.GOLD_HOVER);
        g2.drawString(scoreSummary, (int) (cx - fmScore.stringWidth(scoreSummary) / 2.0), (int) y + 23);

        int btnW = 144;
        int btnH = 38;
        int gap = 10;
        double btnY = y + 37;
        double startX = cx - (btnW * 4.0 + gap * 3.0) / 2.0;
        actionBounds = new RoundRectangle2D.Double[]{
            new RoundRectangle2D.Double(startX, btnY, btnW, btnH, 10, 10),
            new RoundRectangle2D.Double(startX + btnW + gap, btnY, btnW, btnH, 10, 10),
            new RoundRectangle2D.Double(startX + (btnW + gap) * 2, btnY, btnW, btnH, 10, 10),
            new RoundRectangle2D.Double(startX + (btnW + gap) * 3, btnY, btnW, btnH, 10, 10)
        };

        drawPillButton(g2, actionBounds[0], "Rematch", 0, true, hoveredAction == 0);
        drawPillButton(g2, actionBounds[1], "Review Board", 1, false, hoveredAction == 1);
        drawPillButton(g2, actionBounds[2], "Leaderboard", 2, false, hoveredAction == 2);
        drawPillButton(g2, actionBounds[3], "Main Menu", 3, false, hoveredAction == 3);

        String tapHint = "Tab / Arrows to select  |  Enter to confirm  |  Esc to review board";
        g2.setFont(ChessTheme.FONT_SMALL);
        FontMetrics fmHint = g2.getFontMetrics();
        g2.setColor(ChessTheme.TEXT_SECONDARY);
        g2.drawString(tapHint, (int) (cx - fmHint.stringWidth(tapHint) / 2.0), (int) (btnY + btnH + 26));
    }

    private void drawPillButton(
            Graphics2D g2,
            RoundRectangle2D.Double rect,
            String label,
            int actionIndex,
            boolean primary,
            boolean hovered) {
        boolean focused = focusedAction == actionIndex;
        Color fill = primary
                ? (hovered ? ChessTheme.GOLD_HOVER : ChessTheme.GOLD_PRIMARY)
                : (hovered ? new Color(41, 67, 108) : ChessTheme.BG_ELEVATED);
        Color border = primary
                ? (hovered ? Color.WHITE : ChessTheme.GOLD_MUTED)
                : (hovered ? ChessTheme.GOLD_PRIMARY : ChessTheme.BORDER_SUBTLE);
        Color text = primary ? ChessTheme.TEXT_ON_GOLD : ChessTheme.TEXT_PRIMARY;

        g2.setColor(fill);
        g2.fill(rect);
        g2.setColor(border);
        g2.setStroke(new BasicStroke(hovered ? 2.2f : 1.5f));
        g2.draw(rect);

        if (focused) {
            g2.setColor(ChessTheme.MLBB_CYAN);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
                    new float[]{4f, 3f}, 0f));
            g2.draw(new RoundRectangle2D.Double(rect.x - 4, rect.y - 4,
                    rect.width + 8, rect.height + 8, 12, 12));
        }

        g2.setFont(ChessTheme.FONT_SUBTITLE);
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(text);
        int tx = (int) (rect.x + (rect.width - fm.stringWidth(label)) / 2.0);
        int ty = (int) (rect.y + (rect.height + fm.getAscent()) / 2.0 - 2);
        g2.drawString(label, tx, ty);
    }

    private record Palette(
            Color bannerEdge,
            Color bannerMid,
            Color bannerCenter,
            Color bannerDark,
            Color wingLight,
            Color wingDark,
            Color rimHighlight,
            Color rimPrimary,
            Color rimMuted,
            Color gemBright,
            Color gemDeep,
            Color glowCore,
            Color glowMid,
            Color textMid,
            Color textBottom) {

        static Palette forVariant(BannerVariant v) {
            return switch (v) {
                case VICTORY -> new Palette(
                        new Color(8, 28, 66, 200),
                        new Color(16, 72, 156, 245),
                        new Color(28, 109, 224, 250),
                        new Color(10, 22, 46),
                        new Color(44, 105, 186, 225),
                        new Color(17, 36, 72, 235),
                        new Color(255, 244, 194),
                        ChessTheme.GOLD_PRIMARY,
                        new Color(148, 102, 16),
                        new Color(56, 189, 248),
                        new Color(2, 132, 199),
                        new Color(56, 189, 248, 115),
                        new Color(245, 184, 0, 50),
                        new Color(242, 248, 255),
                        new Color(186, 224, 255));
                case DEFEAT -> new Palette(
                        new Color(56, 10, 18, 205),
                        new Color(134, 20, 32, 245),
                        new Color(185, 28, 44, 250),
                        new Color(32, 12, 18),
                        new Color(98, 114, 142, 220),
                        new Color(34, 44, 62, 235),
                        new Color(241, 245, 249),
                        new Color(176, 190, 212),
                        new Color(92, 104, 124),
                        new Color(251, 146, 60),
                        new Color(220, 38, 38),
                        new Color(239, 68, 68, 105),
                        new Color(148, 163, 184, 40),
                        new Color(255, 244, 244),
                        new Color(254, 202, 202));
                case DRAW -> new Palette(
                        new Color(28, 36, 52, 205),
                        new Color(55, 69, 94, 245),
                        new Color(79, 98, 130, 250),
                        new Color(18, 24, 36),
                        new Color(100, 116, 139, 220),
                        new Color(30, 41, 59, 235),
                        new Color(254, 243, 199),
                        ChessTheme.GOLD_MUTED,
                        new Color(113, 84, 24),
                        new Color(250, 204, 21),
                        new Color(217, 119, 6),
                        new Color(245, 184, 0, 95),
                        new Color(148, 163, 184, 40),
                        new Color(254, 249, 195),
                        new Color(253, 224, 71));
            };
        }
    }
}
