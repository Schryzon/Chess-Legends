package chesslegends.ui;

import chesslegends.domain.model.enums.TimeControl;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.border.Border;

public final class ChessTheme {

    public static final Color BG_WINDOW = new Color(11, 18, 32);
    public static final Color BG_SURFACE = new Color(19, 32, 54);
    public static final Color BG_ELEVATED = new Color(28, 46, 74);
    public static final Color BORDER_SUBTLE = new Color(46, 70, 108);

    public static final Color GOLD_PRIMARY = new Color(245, 184, 0);
    public static final Color GOLD_HOVER = new Color(255, 212, 77);
    public static final Color GOLD_MUTED = new Color(182, 133, 22);

    public static final Color MLBB_AZURE = new Color(37, 99, 235);
    public static final Color MLBB_CYAN = new Color(56, 189, 248);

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

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_MONO_CLOCK = new Font("Consolas", Font.BOLD, 22);
    public static final Font FONT_MONO_LOG = new Font("Consolas", Font.PLAIN, 12);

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

    public static Border goldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD_MUTED, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    public static JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_SUBTITLE);
        btn.setForeground(TEXT_ON_GOLD);
        btn.setFocusPainted(true);
        btn.setOpaque(true);
        Border normalBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD_MUTED, 1),
                BorderFactory.createEmptyBorder(7, 15, 7, 15));
        Border hoverBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TEXT_PRIMARY, 1),
                BorderFactory.createEmptyBorder(7, 15, 7, 15));
        installButtonHover(btn, GOLD_PRIMARY, GOLD_HOVER, new Color(214, 158, 0), normalBorder, hoverBorder);
        return btn;
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY);
        btn.setForeground(TEXT_PRIMARY);
        btn.setFocusPainted(true);
        btn.setOpaque(true);
        Border normalBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        Border hoverBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GOLD_PRIMARY, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        installButtonHover(btn, BG_ELEVATED, new Color(41, 67, 108), new Color(22, 37, 62), normalBorder, hoverBorder);
        return btn;
    }

    public static JButton createDangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY);
        btn.setForeground(TEXT_PRIMARY);
        btn.setFocusPainted(true);
        btn.setOpaque(true);
        Border normalBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DANGER, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        Border hoverBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(252, 165, 165), 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14));
        installButtonHover(btn, new Color(127, 29, 29), new Color(165, 36, 36), new Color(96, 20, 20),
                normalBorder, hoverBorder);
        return btn;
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
            Border hoverBorder) {
        btn.setBackground(normalBg);
        btn.setBorder(normalBorder);
        btn.setCursor(Cursor.getPredefinedCursor(btn.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

        btn.addPropertyChangeListener("enabled", evt -> {
            boolean enabled = btn.isEnabled();
            btn.setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            if (!enabled) {
                btn.setBackground(normalBg);
                btn.setBorder(normalBorder);
            }
        });

        btn.addMouseListener(new MouseAdapter() {
            private boolean hovered;

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                    btn.setBorder(hoverBorder);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                btn.setBackground(normalBg);
                btn.setBorder(normalBorder);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(pressBg);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!btn.isEnabled()) {
                    btn.setBackground(normalBg);
                    btn.setBorder(normalBorder);
                    return;
                }
                btn.setBackground(hovered ? hoverBg : normalBg);
                btn.setBorder(hovered ? hoverBorder : normalBorder);
            }
        });
    }

    public static Image loadAppIcon() {
        BufferedImage img = readImage("assets/App-Icon.png");
        return img;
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
        File file = new File(relativePath);
        if (!file.isFile()) {
            return null;
        }
        try {
            return ImageIO.read(file);
        } catch (IOException ex) {
            return null;
        }
    }
}
