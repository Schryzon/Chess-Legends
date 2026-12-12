package chesslegends.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import javax.swing.JPanel;

// Atmospheric cyber-obsidian arena backdrop inspired by tactical arcade chess stages.
@SuppressWarnings("serial")
public final class ArenaBackdropPanel extends JPanel {

    public ArenaBackdropPanel(LayoutManager layout) {
        super(layout);
        setOpaque(true);
        setBackground(ChessTheme.BG_WINDOW);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            // Deep plum-to-obsidian wash frames the cyan and magenta accents.
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(18, 10, 29),
                    0, h, new Color(10, 9, 22)));
            g2.fillRect(0, 0, w, h);

            // Magenta and cyan light give the arena its split-faction atmosphere.
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(w * 0.16, h * 0.24),
                    (float) Math.max(220, w * 0.42),
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(227, 54, 190, 50), new Color(115, 35, 125, 22), new Color(0, 0, 0, 0)}));
            g2.fillRect(0, 0, w, h);

            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(w * 0.85, h * 0.26),
                    (float) Math.max(240, w * 0.44),
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(66, 226, 246, 48), new Color(76, 67, 197, 24), new Color(0, 0, 0, 0)}));
            g2.fillRect(0, 0, w, h);

            // Center board-stage floor glow
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(w * 0.5, h * 0.54),
                    (float) Math.max(260, w * 0.36),
                    new float[]{0f, 0.7f, 1f},
                    new Color[]{new Color(66, 226, 246, 32), new Color(25, 18, 44, 12), new Color(0, 0, 0, 0)}));
            g2.fillRect(0, 0, w, h);

            drawStylizedArenaArchitecture(g2, w, h);
        } finally {
            g2.dispose();
        }
    }

    private static void drawStylizedArenaArchitecture(Graphics2D g2, int w, int h) {
        int horizonY = (int) (h * 0.62);

        // Distant citadel blocks flanking left and right edges
        g2.setColor(new Color(17, 12, 31, 178));
        int[] leftHeights = {190, 260, 145, 220, 115};
        int lx = 0;
        for (int bh : leftHeights) {
            int bw = Math.max(36, w / 24);
            g2.fillRect(lx, horizonY - bh, bw - 3, bh + (h - horizonY));
            g2.setColor(new Color(230, 83, 201, 30));
            g2.fillRect(lx + 6, horizonY - bh + 18, Math.max(8, bw / 3), 3);
            g2.fillRect(lx + 6, horizonY - bh + 32, Math.max(10, bw / 2), 2);
            g2.setColor(new Color(17, 12, 31, 178));
            lx += bw;
        }

        int rx = w;
        int[] rightHeights = {205, 270, 155, 210, 120};
        for (int bh : rightHeights) {
            int bw = Math.max(36, w / 24);
            rx -= bw;
            g2.fillRect(rx + 3, horizonY - bh, bw - 3, bh + (h - horizonY));
            g2.setColor(new Color(66, 226, 246, 32));
            g2.fillRect(rx + 8, horizonY - bh + 20, Math.max(8, bw / 3), 3);
            g2.fillRect(rx + 8, horizonY - bh + 36, Math.max(10, bw / 2), 2);
            g2.setColor(new Color(17, 12, 31, 178));
        }

        // Subtle cyber perspective floor grid along lower third
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(133, 109, 214, 30));
        for (int i = -6; i <= 6; i++) {
            int topX = w / 2 + i * (w / 18);
            int botX = w / 2 + i * (w / 7);
            g2.drawLine(topX, horizonY, botX, h);
        }
        for (int row = 1; row <= 4; row++) {
            double t = row / 4.0;
            int y = (int) (horizonY + (h - horizonY) * t * t);
            g2.drawLine(0, y, w, y);
        }

        // Bottom tactical rail accent line
        Path2D bottomTrim = new Path2D.Double();
        bottomTrim.moveTo(0, h - 4);
        bottomTrim.lineTo(w * 0.28, h - 4);
        bottomTrim.lineTo(w * 0.31, h - 9);
        bottomTrim.lineTo(w * 0.69, h - 9);
        bottomTrim.lineTo(w * 0.72, h - 4);
        bottomTrim.lineTo(w, h - 4);
        g2.setColor(new Color(66, 226, 246, 135));
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(bottomTrim);
    }
}
