package chesslegends.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;

// Crisp pure-Graphics2D vector icons modeled on a 24x24 Material Symbols grid.
public final class UiIcons {

    public enum Kind {
        ARROW_BACK,
        HELP,
        LEADERBOARD,
        VOLUME_ON,
        VOLUME_OFF,
        PAUSE,
        PLAY,
        FLAG,
        REFRESH,
        SWAP,
        STATUS_DOT,
        BOARD,
        SHIELD,
        CLOCK,
        DOCUMENT
    }

    private UiIcons() {
    }

    public static Icon of(Kind kind, int size, Color color) {
        return new VectorIcon(kind, size, color);
    }

    private static final class VectorIcon implements Icon {
        private final Kind kind;
        private final int size;
        private final Color color;

        VectorIcon(Kind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                double s = size / 24.0;
                Color drawColor = (c != null && !c.isEnabled())
                        ? new Color(130, 142, 164)
                        : color;
                g2.setColor(drawColor);

                switch (kind) {
                    case ARROW_BACK -> paintArrowBack(g2, s);
                    case HELP -> paintHelp(g2, s);
                    case LEADERBOARD -> paintLeaderboardBars(g2, s);
                    case VOLUME_ON -> paintVolumeOn(g2, s);
                    case VOLUME_OFF -> paintVolumeOff(g2, s);
                    case PAUSE -> paintPause(g2, s);
                    case PLAY -> paintPlay(g2, s);
                    case FLAG -> paintFlag(g2, s);
                    case REFRESH -> paintRefresh(g2, s);
                    case SWAP -> paintSwap(g2, s);
                    case STATUS_DOT -> paintStatusDot(g2, s);
                    case BOARD -> paintBoard(g2, s);
                    case SHIELD -> paintShield(g2, s);
                    case CLOCK -> paintClock(g2, s);
                    case DOCUMENT -> paintDocument(g2, s);
                }
            } finally {
                g2.dispose();
            }
        }

        private static void paintArrowBack(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (2.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D chevron = new Path2D.Double();
            chevron.moveTo(11.5 * s, 5.5 * s);
            chevron.lineTo(5.0 * s, 12.0 * s);
            chevron.lineTo(11.5 * s, 18.5 * s);
            g2.draw(chevron);
            g2.draw(new Line2D.Double(5.5 * s, 12.0 * s, 19.0 * s, 12.0 * s));
        }

        private static void paintHelp(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (1.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Double(3.0 * s, 3.0 * s, 18.0 * s, 18.0 * s));

            Path2D q = new Path2D.Double();
            q.moveTo(9.3 * s, 9.4 * s);
            q.curveTo(9.3 * s, 7.2 * s, 14.8 * s, 7.0 * s, 14.8 * s, 9.6 * s);
            q.curveTo(14.8 * s, 11.4 * s, 12.0 * s, 11.7 * s, 12.0 * s, 13.7 * s);
            g2.draw(q);
            g2.fill(new Ellipse2D.Double(11.0 * s, 15.8 * s, 2.0 * s, 2.0 * s));
        }

        // Material leaderboard statistic bars: 3 vertical bars (left medium, center tallest, right short).
        private static void paintLeaderboardBars(Graphics2D g2, double s) {
            double r = 1.6 * s;
            g2.fill(new RoundRectangle2D.Double(3.0 * s, 10.5 * s, 4.8 * s, 10.0 * s, r, r));
            g2.fill(new RoundRectangle2D.Double(9.6 * s, 4.0 * s, 4.8 * s, 16.5 * s, r, r));
            g2.fill(new RoundRectangle2D.Double(16.2 * s, 13.5 * s, 4.8 * s, 7.0 * s, r, r));
        }

        private static void paintVolumeOn(Graphics2D g2, double s) {
            Path2D speaker = new Path2D.Double();
            speaker.moveTo(3.5 * s, 9.2 * s);
            speaker.lineTo(7.4 * s, 9.2 * s);
            speaker.lineTo(12.2 * s, 5.0 * s);
            speaker.lineTo(12.2 * s, 19.0 * s);
            speaker.lineTo(7.4 * s, 14.8 * s);
            speaker.lineTo(3.5 * s, 14.8 * s);
            speaker.closePath();
            g2.fill(speaker);

            g2.setStroke(new BasicStroke((float) (1.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Double(10.0 * s, 8.2 * s, 6.2 * s, 7.6 * s, -48, 96, Arc2D.OPEN));
            g2.draw(new Arc2D.Double(10.0 * s, 5.2 * s, 10.2 * s, 13.6 * s, -52, 104, Arc2D.OPEN));
        }

        private static void paintVolumeOff(Graphics2D g2, double s) {
            Path2D speaker = new Path2D.Double();
            speaker.moveTo(3.5 * s, 9.2 * s);
            speaker.lineTo(7.4 * s, 9.2 * s);
            speaker.lineTo(12.2 * s, 5.0 * s);
            speaker.lineTo(12.2 * s, 19.0 * s);
            speaker.lineTo(7.4 * s, 14.8 * s);
            speaker.lineTo(3.5 * s, 14.8 * s);
            speaker.closePath();
            g2.fill(speaker);

            g2.setStroke(new BasicStroke((float) (2.1 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(15.2 * s, 9.0 * s, 20.6 * s, 14.4 * s));
            g2.draw(new Line2D.Double(20.6 * s, 9.0 * s, 15.2 * s, 14.4 * s));
        }

        private static void paintPause(Graphics2D g2, double s) {
            double r = 1.6 * s;
            g2.fill(new RoundRectangle2D.Double(6.2 * s, 5.0 * s, 4.2 * s, 14.0 * s, r, r));
            g2.fill(new RoundRectangle2D.Double(13.6 * s, 5.0 * s, 4.2 * s, 14.0 * s, r, r));
        }

        private static void paintPlay(Graphics2D g2, double s) {
            Path2D tri = new Path2D.Double();
            tri.moveTo(7.2 * s, 5.2 * s);
            tri.lineTo(19.0 * s, 12.0 * s);
            tri.lineTo(7.2 * s, 18.8 * s);
            tri.closePath();
            g2.fill(tri);
        }

        private static void paintFlag(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (2.1 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(6.2 * s, 4.5 * s, 6.2 * s, 19.8 * s));

            Path2D banner = new Path2D.Double();
            banner.moveTo(6.8 * s, 5.2 * s);
            banner.lineTo(14.0 * s, 5.2 * s);
            banner.lineTo(14.8 * s, 7.0 * s);
            banner.lineTo(19.0 * s, 7.0 * s);
            banner.lineTo(19.0 * s, 14.5 * s);
            banner.lineTo(13.2 * s, 14.5 * s);
            banner.lineTo(12.4 * s, 12.7 * s);
            banner.lineTo(6.8 * s, 12.7 * s);
            banner.closePath();
            g2.fill(banner);
        }

        private static void paintRefresh(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (2.1 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Double(4.6 * s, 4.6 * s, 14.8 * s, 14.8 * s, 40, 290, Arc2D.OPEN));
            Path2D tip = new Path2D.Double();
            tip.moveTo(15.2 * s, 4.4 * s);
            tip.lineTo(19.4 * s, 4.4 * s);
            tip.lineTo(19.4 * s, 8.6 * s);
            g2.draw(tip);
        }

        private static void paintSwap(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (2.1 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Top right-pointing arrow
            g2.draw(new Line2D.Double(4.5 * s, 8.2 * s, 18.8 * s, 8.2 * s));
            Path2D rightTip = new Path2D.Double();
            rightTip.moveTo(15.0 * s, 4.6 * s);
            rightTip.lineTo(19.2 * s, 8.2 * s);
            rightTip.lineTo(15.0 * s, 11.8 * s);
            g2.draw(rightTip);
            // Bottom left-pointing arrow
            g2.draw(new Line2D.Double(5.2 * s, 15.8 * s, 19.5 * s, 15.8 * s));
            Path2D leftTip = new Path2D.Double();
            leftTip.moveTo(9.0 * s, 12.2 * s);
            leftTip.lineTo(4.8 * s, 15.8 * s);
            leftTip.lineTo(9.0 * s, 19.4 * s);
            g2.draw(leftTip);
        }

        private static void paintStatusDot(Graphics2D g2, double s) {
            g2.fill(new Ellipse2D.Double(5.0 * s, 5.0 * s, 14.0 * s, 14.0 * s));
        }

        private static void paintBoard(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (1.8 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect((int) (3.5 * s), (int) (3.5 * s), (int) (17 * s), (int) (17 * s),
                    (int) (2 * s), (int) (2 * s));
            g2.draw(new Line2D.Double(9.0 * s, 4.0 * s, 9.0 * s, 20.0 * s));
            g2.draw(new Line2D.Double(15.0 * s, 4.0 * s, 15.0 * s, 20.0 * s));
            g2.draw(new Line2D.Double(4.0 * s, 9.0 * s, 20.0 * s, 9.0 * s));
            g2.draw(new Line2D.Double(4.0 * s, 15.0 * s, 20.0 * s, 15.0 * s));
        }

        private static void paintShield(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (1.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D shield = new Path2D.Double();
            shield.moveTo(12.0 * s, 3.0 * s);
            shield.lineTo(20.0 * s, 6.0 * s);
            shield.lineTo(19.0 * s, 13.0 * s);
            shield.curveTo(18.0 * s, 17.0 * s, 14.5 * s, 19.5 * s, 12.0 * s, 21.0 * s);
            shield.curveTo(9.5 * s, 19.5 * s, 6.0 * s, 17.0 * s, 5.0 * s, 13.0 * s);
            shield.lineTo(4.0 * s, 6.0 * s);
            shield.closePath();
            g2.draw(shield);
        }

        private static void paintClock(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (1.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Double(3.5 * s, 3.5 * s, 17.0 * s, 17.0 * s));
            g2.draw(new Line2D.Double(12.0 * s, 6.5 * s, 12.0 * s, 12.0 * s));
            g2.draw(new Line2D.Double(12.0 * s, 12.0 * s, 16.0 * s, 14.5 * s));
        }

        private static void paintDocument(Graphics2D g2, double s) {
            g2.setStroke(new BasicStroke((float) (1.8 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect((int) (5.0 * s), (int) (3.0 * s), (int) (14.0 * s), (int) (18.0 * s),
                    (int) (2 * s), (int) (2 * s));
            g2.draw(new Line2D.Double(8.0 * s, 8.0 * s, 16.0 * s, 8.0 * s));
            g2.draw(new Line2D.Double(8.0 * s, 12.0 * s, 16.0 * s, 12.0 * s));
            g2.draw(new Line2D.Double(8.0 * s, 16.0 * s, 14.0 * s, 16.0 * s));
        }
    }
}
