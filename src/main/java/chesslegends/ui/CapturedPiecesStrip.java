package chesslegends.ui;

import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import javax.swing.JPanel;

// Renders Chess.com-style grouped captured piece icons and positive material difference (+N).
@SuppressWarnings("serial")
public final class CapturedPiecesStrip extends JPanel {

    private static final PieceType[] DISPLAY_ORDER = {
        PieceType.PAWN,
        PieceType.KNIGHT,
        PieceType.BISHOP,
        PieceType.ROOK,
        PieceType.QUEEN
    };

    private static final int DEFAULT_ICON_SIZE = 22;
    private static final int MIN_ICON_SIZE = 14;
    private static final int DEFAULT_SAME_STRIDE = 10;
    private static final int MIN_SAME_STRIDE = 4;
    private static final int DEFAULT_GROUP_GAP = 6;
    private static final int MIN_GROUP_GAP = 1;
    private static final Font BADGE_FONT = new Font("Segoe UI", Font.BOLD, 11);
    private static final Color BADGE_BG = new Color(36, 48, 70);
    private static final Color BADGE_BORDER = ChessTheme.GOLD_MUTED;

    private final PlayerColor capturedColor;
    private final int[] counts = new int[DISPLAY_ORDER.length];
    private int materialLead;

    public CapturedPiecesStrip(PlayerColor capturedColor) {
        this.capturedColor = capturedColor;
        setOpaque(false);
        setPreferredSize(new Dimension(210, 32));
        setMinimumSize(new Dimension(90, 28));
        getAccessibleContext().setAccessibleName("Captured pieces and material advantage");
        updateAccessibleSummary();
    }

    public void updateMaterial(List<PieceType> capturedPieces, int materialLead) {
        for (int i = 0; i < counts.length; i++) {
            counts[i] = 0;
        }
        if (capturedPieces != null) {
            for (PieceType type : capturedPieces) {
                int idx = indexOf(type);
                if (idx >= 0) {
                    counts[idx]++;
                }
            }
        }
        this.materialLead = Math.max(0, materialLead);
        updateAccessibleSummary();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int totalIcons = 0;
        int activeGroups = 0;
        for (int count : counts) {
            if (count > 0) {
                totalIcons += count;
                activeGroups++;
            }
        }
        if (totalIcons == 0 && materialLead <= 0) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            String leadText = materialLead > 0 ? "+" + materialLead : null;
            g2.setFont(BADGE_FONT);
            FontMetrics fm = g2.getFontMetrics();
            int badgeWidth = leadText == null ? 0 : fm.stringWidth(leadText) + 12;
            int badgeGap = (leadText != null && totalIcons > 0) ? 5 : 0;

            int leftMargin = 2;
            int rightMargin = 2;
            int availableWidth = Math.max(32, getWidth() - leftMargin - rightMargin - badgeWidth - badgeGap);

            int iconSize = DEFAULT_ICON_SIZE;
            int sameStride = DEFAULT_SAME_STRIDE;
            int groupGap = DEFAULT_GROUP_GAP;
            int iconsWidth = computeIconsWidth(activeGroups, totalIcons, iconSize, sameStride, groupGap);

            // Tighten intra-group overlap and group gaps first, then shrink icon size if needed.
            while (iconsWidth > availableWidth
                    && (sameStride > MIN_SAME_STRIDE || groupGap > MIN_GROUP_GAP || iconSize > MIN_ICON_SIZE)) {
                if (sameStride > Math.max(MIN_SAME_STRIDE, iconSize / 3)) {
                    sameStride--;
                } else if (groupGap > MIN_GROUP_GAP) {
                    groupGap--;
                } else if (iconSize > MIN_ICON_SIZE) {
                    iconSize--;
                    sameStride = Math.min(sameStride, Math.max(MIN_SAME_STRIDE, iconSize / 2));
                } else if (sameStride > MIN_SAME_STRIDE) {
                    sameStride--;
                } else {
                    break;
                }
                iconsWidth = computeIconsWidth(activeGroups, totalIcons, iconSize, sameStride, groupGap);
            }

            int x = leftMargin;
            int y = (getHeight() - iconSize) / 2;
            int maxIconRight = leftMargin + availableWidth;
            boolean drewGroup = false;
            for (int i = 0; i < DISPLAY_ORDER.length; i++) {
                int count = counts[i];
                if (count <= 0) {
                    continue;
                }
                if (drewGroup) {
                    x += groupGap;
                }
                for (int k = 0; k < count; k++) {
                    if (x + iconSize > maxIconRight && k > 0) {
                        x = Math.max(leftMargin, maxIconRight - iconSize);
                    }
                    MythicalPieceRenderer.drawMiniPiece(g2, DISPLAY_ORDER[i], capturedColor, x, y, iconSize);
                    if (k < count - 1) {
                        x += sameStride;
                    }
                }
                x += iconSize;
                drewGroup = true;
            }

            if (leadText != null) {
                int desiredBadgeX = drewGroup ? x + badgeGap : leftMargin;
                int maxBadgeX = Math.max(leftMargin, getWidth() - badgeWidth - rightMargin);
                int badgeX = Math.min(desiredBadgeX, maxBadgeX);
                int badgeH = 19;
                int badgeY = (getHeight() - badgeH) / 2;
                g2.setColor(BADGE_BG);
                g2.fillRoundRect(badgeX, badgeY, badgeWidth, badgeH, 9, 9);
                g2.setColor(BADGE_BORDER);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(badgeX, badgeY, badgeWidth, badgeH, 9, 9);

                g2.setColor(ChessTheme.GOLD_HOVER);
                int textX = badgeX + (badgeWidth - fm.stringWidth(leadText)) / 2;
                int textY = badgeY + ((badgeH - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(leadText, textX, textY);
            }
        } finally {
            g2.dispose();
        }
    }

    private static int computeIconsWidth(
            int activeGroups,
            int totalIcons,
            int iconSize,
            int sameStride,
            int groupGap) {
        if (activeGroups <= 0) {
            return 0;
        }
        int overlapExtras = Math.max(0, totalIcons - activeGroups);
        return activeGroups * iconSize + overlapExtras * sameStride + (activeGroups - 1) * groupGap;
    }

    private static int indexOf(PieceType type) {
        if (type == null) {
            return -1;
        }
        for (int i = 0; i < DISPLAY_ORDER.length; i++) {
            if (DISPLAY_ORDER[i] == type) {
                return i;
            }
        }
        return -1;
    }

    private void updateAccessibleSummary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < DISPLAY_ORDER.length; i++) {
            if (counts[i] > 0) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(counts[i]).append(' ').append(DISPLAY_ORDER[i].name());
                if (counts[i] > 1) {
                    sb.append('S');
                }
            }
        }
        String pieceSummary = sb.length() == 0
                ? "No captured " + capturedColor.name().toLowerCase() + " pieces"
                : "Captured " + capturedColor.name().toLowerCase() + " pieces: " + sb;
        String full = materialLead > 0 ? pieceSummary + " (+" + materialLead + " material)" : pieceSummary;
        getAccessibleContext().setAccessibleDescription(full);
        setToolTipText(sb.length() == 0 && materialLead <= 0 ? null : full);
    }
}
