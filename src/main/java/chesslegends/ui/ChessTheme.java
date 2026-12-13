package chesslegends.ui;

import chesslegends.domain.model.enums.TimeControl;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicScrollBarUI;

public final class ChessTheme {

    public static final Color BG_WINDOW = new Color(11, 18, 32);
    public static final Color BG_SURFACE = new Color(19, 32, 54);
    public static final Color BG_GLASS = new Color(16, 26, 46, 232);
    public static final Color BG_ELEVATED = new Color(28, 46, 74);
    public static final Color BG_DISABLED = new Color(20, 31, 50);
    public static final Color BORDER_SUBTLE = new Color(46, 70, 108);
    public static final Color BORDER_DISABLED = new Color(42, 56, 80);

    public static final Color GOLD_PRIMARY = new Color(245, 184, 0);
    public static final Color GOLD_HOVER = new Color(255, 212, 77);
    public static final Color GOLD_MUTED = new Color(182, 133, 22);
    public static final Color GOLD_BORDER = new Color(245, 184, 0, 180);

    public static final Color MLBB_AZURE = new Color(37, 99, 235);
    public static final Color MLBB_CYAN = new Color(56, 189, 248);
    public static final Color CYAN_BORDER = new Color(56, 189, 248, 170);

    public static final Color TEXT_PRIMARY = new Color(243, 246, 251);
    public static final Color TEXT_SECONDARY = new Color(197, 208, 226);
    public static final Color TEXT_ON_GOLD = new Color(11, 18, 32);

    public static final Color LIGHT_SQUARE = new Color(223, 210, 184);
    public static final Color DARK_SQUARE = new Color(78, 94, 118);
    public static final Color LAST_MOVE_TINT = new Color(245, 184, 0, 74);
    public static final Color SELECTED_TINT = new Color(255, 212, 77, 110);
    public static final Color HOVER_SQUARE_TINT = new Color(255, 232, 148, 56);
    public static final Color PREMOVE_TINT = new Color(225, 55, 82, 118);
    public static final Color PREMOVE_TARGET_TINT = new Color(244, 114, 130, 190);

    public static final Color SUCCESS = new Color(34, 197, 94);
    public static final Color WARNING = new Color(245, 158, 11);
    public static final Color DANGER = new Color(239, 68, 68);

    public static final Color STATUS_SHIELDED = new Color(56, 189, 248);
    public static final Color STATUS_IMMUNE = new Color(250, 204, 21);
    public static final Color STATUS_ROOTED = new Color(248, 113, 113);
    public static final Color STATUS_SILENCED = new Color(192, 132, 252);

    public static final Font FONT_HERO = new Font("Segoe UI", Font.BOLD, 24);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_MONO_CLOCK = new Font("Consolas", Font.BOLD, 22);
    public static final Font FONT_MONO_LOG = new Font("Consolas", Font.PLAIN, 12);

    private static final Color TOGGLE_SELECTED_BG = new Color(28, 53, 90);
    private static final Color TOGGLE_HOVER_BG = new Color(38, 63, 102);
    private static final Color TOGGLE_SELECTED_HOVER_BG = new Color(36, 67, 112);

    private ChessTheme() {
    }

    public static String formatClock(long remainingMs, TimeControl timeControl) {
        long clampedMs = Math.max(0L, remainingMs);
        boolean tenthsMode = timeControl != null
                && timeControl.showsTenthsUnderTenSeconds()
                && clampedMs < 10_000L;
        if (tenthsMode) {
            long totalTenths = (clampedMs + 99L) / 100L;
            if (clampedMs == 0L) {
                totalTenths = 0L;
            }
            long seconds = totalTenths / 10L;
            long tenths = totalTenths % 10L;
            return String.format("%d.%ds", seconds, tenths);
        }
        long totalSeconds = (clampedMs + 999L) / 1000L;
        if (clampedMs == 0L) {
            totalSeconds = 0L;
        }
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format("%02d:%02d", minutes, seconds);
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    public static Border accentBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD_MUTED, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    public static Border cyanGlowBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CYAN_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    public static JButton createPrimaryButton(String text) {
        JButton btn = new ThemedButton(text);
        btn.setFont(FONT_SUBTITLE);
        btn.setForeground(TEXT_ON_GOLD);
        Border normalBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD_MUTED, 1),
                BorderFactory.createEmptyBorder(7, 15, 7, 15));
        Border hoverBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TEXT_PRIMARY, 1),
                BorderFactory.createEmptyBorder(7, 15, 7, 15));
        Border disabledBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_DISABLED, 1),
                BorderFactory.createEmptyBorder(7, 15, 7, 15));
        installButtonHover(btn, GOLD_PRIMARY, GOLD_HOVER, new Color(212, 155, 0),
                normalBorder, hoverBorder, disabledBorder);
        return btn;
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = new ThemedButton(text);
        btn.setFont(FONT_BODY);
        btn.setForeground(TEXT_PRIMARY);
        Border normalBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        Border hoverBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD_PRIMARY, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        Border disabledBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_DISABLED, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        installButtonHover(btn, BG_ELEVATED, new Color(41, 67, 108), new Color(22, 37, 60),
                normalBorder, hoverBorder, disabledBorder);
        return btn;
    }

    public static JButton createDangerButton(String text) {
        JButton btn = new ThemedButton(text);
        btn.setFont(FONT_BODY);
        btn.setForeground(TEXT_PRIMARY);
        Border normalBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DANGER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        Border hoverBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(252, 165, 165), 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        Border disabledBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_DISABLED, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        installButtonHover(btn, new Color(127, 29, 29), new Color(165, 36, 36), new Color(96, 20, 20),
                normalBorder, hoverBorder, disabledBorder);
        return btn;
    }

    public static JButton createIconButton(Icon icon, String tooltip, boolean danger) {
        JButton btn = new ThemedButton("");
        btn.setIcon(icon);
        btn.setToolTipText(tooltip);
        btn.getAccessibleContext().setAccessibleName(tooltip);
        btn.setPreferredSize(new Dimension(36, 36));
        btn.setMinimumSize(new Dimension(36, 36));
        btn.setMaximumSize(new Dimension(36, 36));

        Border normalBorder = BorderFactory.createLineBorder(danger ? DANGER : BORDER_SUBTLE, 1);
        Border hoverBorder = BorderFactory.createLineBorder(
                danger ? new Color(252, 165, 165) : GOLD_PRIMARY, 1);
        Border disabledBorder = BorderFactory.createLineBorder(BORDER_DISABLED, 1);

        if (danger) {
            installButtonHover(btn, new Color(115, 26, 30), new Color(158, 34, 38), new Color(88, 20, 22),
                    normalBorder, hoverBorder, disabledBorder);
        } else {
            installButtonHover(btn, BG_ELEVATED, new Color(41, 67, 108), new Color(22, 37, 60),
                    normalBorder, hoverBorder, disabledBorder);
        }
        return btn;
    }

    public static JLabel createConnectionBadge() {
        JLabel badge = new JLabel("Checking...", UiIcons.of(UiIcons.Kind.STATUS_DOT, 10, TEXT_SECONDARY), JLabel.LEFT);
        badge.setIconTextGap(6);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(TEXT_SECONDARY);
        badge.setOpaque(true);
        badge.setBackground(new Color(18, 30, 52));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        return badge;
    }

    public static void updateConnectionBadge(JLabel badge, boolean online) {
        Color tone = online ? SUCCESS : WARNING;
        badge.setText(online ? "Online" : "Offline");
        badge.setIcon(UiIcons.of(UiIcons.Kind.STATUS_DOT, 10, tone));
        badge.setForeground(tone);
        badge.setToolTipText(online
                ? "Database connected. Ranked ELO updates are active."
                : "Database offline. Playing in Guest (Unranked) mode.");
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 125), 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
    }

    public static void styleDarkScrollPane(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_SUBTLE, 1));
        scroll.getViewport().setBackground(BG_WINDOW);
        scroll.setBackground(BG_WINDOW);
        JScrollBar vbar = scroll.getVerticalScrollBar();
        if (vbar != null) {
            vbar.setUnitIncrement(18);
            vbar.setPreferredSize(new Dimension(10, 0));
            vbar.setOpaque(true);
            vbar.setBackground(BG_WINDOW);
            vbar.setUI(new SlimDarkScrollBarUI());
        }
    }

    // Custom-painted toggle card so Metal L&F never paints pale blue over selected state.
    public static JToggleButton createOptionToggle(String htmlText) {
        return new ThemedOptionToggle(htmlText);
    }

    public static void applyOptionToggleStyle(JToggleButton button, int padV, int padH) {
        if (!button.isEnabled()) {
            button.setBackground(BG_DISABLED);
            button.setForeground(new Color(140, 152, 174));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_DISABLED, 1),
                    BorderFactory.createEmptyBorder(padV, padH, padV, padH)));
            return;
        }
        boolean selected = button.isSelected();
        boolean hovered = Boolean.TRUE.equals(button.getClientProperty("hovered"));
        if (selected) {
            button.setBackground(hovered ? TOGGLE_SELECTED_HOVER_BG : TOGGLE_SELECTED_BG);
            button.setForeground(TEXT_PRIMARY);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GOLD_PRIMARY, 2),
                    BorderFactory.createEmptyBorder(Math.max(0, padV - 1), Math.max(0, padH - 1),
                            Math.max(0, padV - 1), Math.max(0, padH - 1))));
        } else {
            button.setBackground(hovered ? TOGGLE_HOVER_BG : BG_ELEVATED);
            button.setForeground(TEXT_PRIMARY);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(hovered ? MLBB_CYAN : BORDER_SUBTLE, 1),
                    BorderFactory.createEmptyBorder(padV, padH, padV, padH)));
        }
    }

    public static void styleInteractiveCombo(JComboBox<?> combo) {
        combo.setBackground(BG_ELEVATED);
        combo.setForeground(TEXT_PRIMARY);
        combo.setFont(FONT_SMALL);
        Border normalBorder = BorderFactory.createLineBorder(BORDER_SUBTLE, 1);
        Border hoverBorder = BorderFactory.createLineBorder(GOLD_PRIMARY, 1);
        combo.setBorder(normalBorder);
        combo.setCursor(Cursor.getPredefinedCursor(combo.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        combo.addPropertyChangeListener("enabled", evt -> combo.setCursor(
                Cursor.getPredefinedCursor(combo.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)));
        combo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (combo.isEnabled()) {
                    combo.setBorder(hoverBorder);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                combo.setBorder(normalBorder);
            }
        });
    }

    private static void installButtonHover(
            JButton btn,
            Color normalBg,
            Color hoverBg,
            Color pressBg,
            Border normalBorder,
            Border hoverBorder,
            Border disabledBorder) {
        applyButtonState(btn, false, normalBg, hoverBg, normalBorder, hoverBorder, disabledBorder);

        btn.addPropertyChangeListener("enabled", evt -> applyButtonState(
                btn, false, normalBg, hoverBg, normalBorder, hoverBorder, disabledBorder));

        btn.addMouseListener(new MouseAdapter() {
            private boolean hovered;

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                applyButtonState(btn, true, normalBg, hoverBg, normalBorder, hoverBorder, disabledBorder);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                applyButtonState(btn, false, normalBg, hoverBg, normalBorder, hoverBorder, disabledBorder);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(pressBg);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                applyButtonState(btn, hovered, normalBg, hoverBg, normalBorder, hoverBorder, disabledBorder);
            }
        });
    }

    private static void applyButtonState(
            JButton btn,
            boolean hovered,
            Color normalBg,
            Color hoverBg,
            Border normalBorder,
            Border hoverBorder,
            Border disabledBorder) {
        boolean enabled = btn.isEnabled();
        btn.setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (!enabled) {
            btn.setBackground(BG_DISABLED);
            btn.setBorder(disabledBorder);
            return;
        }
        btn.setBackground(hovered ? hoverBg : normalBg);
        btn.setBorder(hovered ? hoverBorder : normalBorder);
    }

    public static Image loadAppIcon() {
        return readImage("assets/App-Icon.png");
    }

    public static ImageIcon loadScaledImage(String relativePath, int maxWidth, int maxHeight) {
        BufferedImage img = readImage(relativePath);
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
            return null;
        }
        double scale = Math.min((double) maxWidth / img.getWidth(), (double) maxHeight / img.getHeight());
        int targetW = Math.max(1, (int) Math.round(img.getWidth() * scale));
        int targetH = Math.max(1, (int) Math.round(img.getHeight() * scale));
        Image scaled = img.getScaledInstance(targetW, targetH, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    private static BufferedImage readImage(String relativePath) {
        File file = resolveExternalAsset(relativePath);
        if (file != null) {
            try {
                return ImageIO.read(file);
            } catch (IOException ex) {
                return null;
            }
        }
        try (InputStream stream = ChessTheme.class.getClassLoader().getResourceAsStream(relativePath)) {
            if (stream != null) {
                return ImageIO.read(stream);
            }
        } catch (IOException ex) {
            return null;
        }
        return null;
    }

    private static File resolveExternalAsset(String relativePath) {
        File direct = new File(relativePath);
        if (direct.isFile()) {
            return direct;
        }
        String appPath = System.getProperty("jpackage.app-path");
        if (appPath != null && !appPath.isBlank()) {
            Path appDir = Path.of(appPath).toAbsolutePath().getParent();
            if (appDir != null) {
                Path candidate = appDir.resolve(relativePath);
                if (Files.isRegularFile(candidate)) {
                    return candidate.toFile();
                }
            }
        }
        return null;
    }

    @SuppressWarnings("serial")
    private static final class ThemedButton extends JButton {
        ThemedButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight());
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    @SuppressWarnings("serial")
    private static final class ThemedOptionToggle extends JToggleButton {
        ThemedOptionToggle(String htmlText) {
            super(htmlText);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(true);
            setFont(FONT_BODY);
            setForeground(TEXT_PRIMARY);
            setBackground(BG_ELEVATED);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addPropertyChangeListener("enabled", evt -> setCursor(
                    Cursor.getPredefinedCursor(isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    putClientProperty("hovered", Boolean.TRUE);
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    putClientProperty("hovered", Boolean.FALSE);
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = getBackground();
                if (isEnabled() && Boolean.TRUE.equals(getClientProperty("hovered"))) {
                    fill = isSelected() ? TOGGLE_SELECTED_HOVER_BG : TOGGLE_HOVER_BG;
                }
                g2.setColor(fill);
                g2.fillRect(0, 0, getWidth(), getHeight());
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    private static final class SlimDarkScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            this.trackColor = BG_WINDOW;
            this.thumbColor = BORDER_SUBTLE;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private static JButton zeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(BG_WINDOW);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isDragging || isThumbRollover() ? GOLD_MUTED : BORDER_SUBTLE);
                g2.fillRoundRect(
                        thumbBounds.x + 2,
                        thumbBounds.y + 2,
                        Math.max(4, thumbBounds.width - 4),
                        Math.max(18, thumbBounds.height - 4),
                        6,
                        6);
            } finally {
                g2.dispose();
            }
        }
    }
}
