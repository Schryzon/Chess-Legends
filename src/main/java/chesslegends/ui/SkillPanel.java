package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.StatusEffect;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.Skill;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

@SuppressWarnings("serial")
public final class SkillPanel extends JPanel {

    private final JLabel warmupBadgeLabel;
    private final JLabel pieceHeaderLabel;
    private final JLabel skillTitleLabel;
    private final JLabel skillMetaLabel;
    private final JLabel statusEffectsLabel;
    private final JTextArea skillDescriptionArea;
    private final JLabel availabilityHintLabel;
    private final CircularSkillButton circularSkillButton;

    private Runnable toggleSkillTargetListener;

    public SkillPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        setPreferredSize(new Dimension(256, 240));
        setMinimumSize(new Dimension(220, 180));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        JLabel sectionTitle = new JLabel("Signature Skill");
        sectionTitle.setFont(ChessTheme.FONT_SUBTITLE);
        sectionTitle.setForeground(ChessTheme.GOLD_PRIMARY);

        warmupBadgeLabel = new JLabel("0/6");
        warmupBadgeLabel.setFont(ChessTheme.FONT_SMALL);
        warmupBadgeLabel.setForeground(ChessTheme.WARNING);

        topRow.add(sectionTitle, BorderLayout.WEST);
        topRow.add(warmupBadgeLabel, BorderLayout.EAST);

        pieceHeaderLabel = new JLabel("No piece selected");
        pieceHeaderLabel.setFont(ChessTheme.FONT_SUBTITLE);
        pieceHeaderLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        pieceHeaderLabel.setAlignmentX(LEFT_ALIGNMENT);
        pieceHeaderLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        // Hero skill readout paired with a circular gold-rimmed cast button.
        JPanel heroRow = new JPanel(new BorderLayout(8, 0));
        heroRow.setOpaque(false);

        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));

        skillTitleLabel = new JLabel("Select a piece");
        skillTitleLabel.setFont(ChessTheme.FONT_BODY);
        skillTitleLabel.setForeground(ChessTheme.GOLD_HOVER);
        skillTitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        skillTitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        skillMetaLabel = new JLabel("CD: - | Target: -");
        skillMetaLabel.setFont(ChessTheme.FONT_SMALL);
        skillMetaLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        skillMetaLabel.setAlignmentX(LEFT_ALIGNMENT);
        skillMetaLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        statusEffectsLabel = new JLabel("Statuses: None");
        statusEffectsLabel.setFont(ChessTheme.FONT_SMALL);
        statusEffectsLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        statusEffectsLabel.setAlignmentX(LEFT_ALIGNMENT);
        statusEffectsLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        textCol.add(Box.createVerticalStrut(4));
        textCol.add(skillTitleLabel);
        textCol.add(Box.createVerticalStrut(3));
        textCol.add(skillMetaLabel);
        textCol.add(Box.createVerticalStrut(4));
        textCol.add(statusEffectsLabel);

        circularSkillButton = new CircularSkillButton();
        circularSkillButton.addActionListener(e -> {
            if (toggleSkillTargetListener != null) {
                toggleSkillTargetListener.run();
            }
        });

        heroRow.add(textCol, BorderLayout.CENTER);
        heroRow.add(circularSkillButton, BorderLayout.EAST);

        JPanel heroBlock = new JPanel(new BorderLayout(0, 4));
        heroBlock.setOpaque(false);
        heroBlock.add(pieceHeaderLabel, BorderLayout.NORTH);
        heroBlock.add(heroRow, BorderLayout.CENTER);

        skillDescriptionArea = new JTextArea(
                "Select any piece on the board to inspect its Signature Skill, cooldown, and active status effects.");
        skillDescriptionArea.setEditable(false);
        skillDescriptionArea.setLineWrap(true);
        skillDescriptionArea.setWrapStyleWord(true);
        skillDescriptionArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        skillDescriptionArea.setForeground(ChessTheme.TEXT_PRIMARY);
        skillDescriptionArea.setBackground(ChessTheme.BG_ELEVATED);
        skillDescriptionArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JScrollPane descScroll = new JScrollPane(skillDescriptionArea);
        descScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        ChessTheme.styleDarkScrollPane(descScroll);
        descScroll.getViewport().setBackground(ChessTheme.BG_ELEVATED);
        descScroll.setBackground(ChessTheme.BG_ELEVATED);

        availabilityHintLabel = new JLabel("Skills unlock at ply 6");
        availabilityHintLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        availabilityHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(heroBlock, BorderLayout.NORTH);
        center.add(descScroll, BorderLayout.CENTER);
        center.add(availabilityHintLabel, BorderLayout.SOUTH);

        add(topRow, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    @Override
    protected void paintComponent(java.awt.Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ChessTheme.BG_GLASS);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(ChessTheme.GOLD_BORDER);
            g2.setStroke(new BasicStroke(1.3f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    public void setToggleSkillTargetListener(Runnable listener) {
        this.toggleSkillTargetListener = listener;
    }

    public void updateState(
            GameSnapshot snapshot,
            ChessPiece selectedPiece,
            List<GameAction> legalActions,
            boolean skillTargetingMode) {
        if (snapshot == null) {
            warmupBadgeLabel.setText("0/6");
            circularSkillButton.configure(null, false, false, "--");
            return;
        }

        if (snapshot.isSkillsUnlocked()) {
            warmupBadgeLabel.setText("Ready");
            warmupBadgeLabel.setForeground(ChessTheme.SUCCESS);
        } else {
            warmupBadgeLabel.setText("Ply " + snapshot.getCurrentPly() + "/" + GameState.MIN_SKILL_PLY);
            warmupBadgeLabel.setForeground(ChessTheme.WARNING);
        }

        if (selectedPiece == null) {
            pieceHeaderLabel.setText("No piece selected");
            skillTitleLabel.setText("Select a piece");
            skillMetaLabel.setText("CD: - | Target: -");
            statusEffectsLabel.setText("Statuses: None");
            skillDescriptionArea.setText(
                    "Select any piece on the board to view its Signature Skill, cooldown timer, and active status effects.\n\n"
                            + "Open the (?) Match Guide in the top bar for controls and notation.");
            skillDescriptionArea.setCaretPosition(0);
            availabilityHintLabel.setText(snapshot.isSkillsUnlocked()
                    ? "Signature Skills active"
                    : "Skills unlock in " + (GameState.MIN_SKILL_PLY - snapshot.getCurrentPly()) + " plies");
            availabilityHintLabel.setForeground(snapshot.isSkillsUnlocked()
                    ? ChessTheme.SUCCESS
                    : ChessTheme.WARNING);
            circularSkillButton.configure(null, false, false, "--");
            return;
        }

        SkillSpec spec = SkillSpec.forType(selectedPiece.getPieceType());
        Skill skill = selectedPiece.getSignatureSkill();
        String liveCdText = formatLiveCooldown(skill, snapshot);

        pieceHeaderLabel.setText(selectedPiece.getOwner().name() + " "
                + selectedPiece.getPieceType().name()
                + " (" + selectedPiece.getRoleName() + ") at "
                + selectedPiece.getPosition().toAlgebraic());
        skillTitleLabel.setText(spec.name);
        skillMetaLabel.setText(liveCdText + " | " + spec.targetLabel);
        statusEffectsLabel.setText("Statuses: " + formatStatuses(selectedPiece.getStatuses(), snapshot.getCurrentPly()));
        skillDescriptionArea.setText(spec.description);
        skillDescriptionArea.setCaretPosition(0);

        long skillTargetCount = legalActions == null ? 0L : legalActions.stream()
                .filter(GameAction::isSkillAction)
                .count();

        boolean ownPiece = selectedPiece.getOwner() == snapshot.getActiveColor();
        if (!ownPiece) {
            availabilityHintLabel.setText("Inspecting enemy piece");
            availabilityHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            circularSkillButton.configure(selectedPiece.getPieceType(), false, false, liveCdText);
            return;
        }

        if (!snapshot.isSkillsUnlocked()) {
            long remaining = GameState.MIN_SKILL_PLY - snapshot.getCurrentPly();
            availabilityHintLabel.setText("Unlocks in " + remaining + " plies");
            availabilityHintLabel.setForeground(ChessTheme.WARNING);
            circularSkillButton.configure(selectedPiece.getPieceType(), false, false, "P" + snapshot.getCurrentPly() + "/6");
            return;
        }

        if (selectedPiece.isSilenced() && (skill == null || !skill.isUnstoppable())) {
            availabilityHintLabel.setText("SILENCED: cannot cast skill");
            availabilityHintLabel.setForeground(ChessTheme.STATUS_SILENCED);
            circularSkillButton.configure(selectedPiece.getPieceType(), false, false, "SIL");
            return;
        }

        if (skill != null && !skill.isReady()) {
            String badge = skill.getCooldownTurns() == 0 ? "USED" : "CD " + skill.getRemainingCooldown();
            availabilityHintLabel.setText(skill.getCooldownTurns() == 0
                    ? "Ultimate already used (1x/match)"
                    : "Cooldown: " + skill.getRemainingCooldown() + " turn(s) left");
            availabilityHintLabel.setForeground(ChessTheme.WARNING);
            circularSkillButton.configure(selectedPiece.getPieceType(), false, false, badge);
            return;
        }

        if (skillTargetCount > 0) {
            availabilityHintLabel.setText(skillTargetingMode
                    ? "Select a cyan target square on the board"
                    : "READY (" + skillTargetCount + " legal target" + (skillTargetCount == 1 ? "" : "s") + ")");
            availabilityHintLabel.setForeground(ChessTheme.STATUS_SHIELDED);
            circularSkillButton.configure(selectedPiece.getPieceType(), true, skillTargetingMode,
                    skillTargetingMode ? "CAST" : "READY");
            return;
        }

        String reason = diagnoseUnavailableReason(snapshot, selectedPiece);
        availabilityHintLabel.setText(reason);
        availabilityHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        circularSkillButton.configure(selectedPiece.getPieceType(), false, false, "NONE");
    }

    private static String diagnoseUnavailableReason(GameSnapshot snapshot, ChessPiece piece) {
        if (snapshot.isActiveKingInCheck()) {
            return "Blocked: resolve Check first";
        }
        if (piece.isImmobilized()
                && (piece.getPieceType() == PieceType.PAWN || piece.getPieceType() == PieceType.QUEEN)) {
            return "ROOTED: movement skill blocked";
        }
        return switch (piece.getPieceType()) {
            case PAWN -> {
                if (!piece.getOwner().isOnOwnHalf(piece.getPosition().row())) {
                    yield "Own half only (ranks 2-4 / 7-5)";
                }
                int dir = piece.getOwner().getPawnDirection();
                Position one = piece.getPosition().offset(dir, 0);
                Position two = piece.getPosition().offset(dir * 2, 0);
                if (!one.isValid() || !two.isValid()
                        || snapshot.getPieceAt(one) != null || snapshot.getPieceAt(two) != null) {
                    yield "Forward 2 squares must be empty";
                }
                yield "Blocked by King pin";
            }
            case KNIGHT -> "No valid enemy in L-jump range";
            case QUEEN -> "No non-check empty square in range";
            case BISHOP, ROOK, KING -> "Blocked by King safety";
        };
    }

    private static String formatLiveCooldown(Skill skill, GameSnapshot snapshot) {
        if (skill == null) {
            return "-";
        }
        if (!snapshot.isSkillsUnlocked()) {
            return "Ply " + snapshot.getCurrentPly() + "/6";
        }
        if (!skill.isReady()) {
            return skill.getCooldownTurns() == 0 ? "Used" : "CD " + skill.getRemainingCooldown();
        }
        return skill.getCooldownTurns() == 0 ? "1x ULT Ready" : "READY (CD " + skill.getCooldownTurns() + ")";
    }

    private static String formatStatuses(List<StatusEffect> statuses, long currentPly) {
        if (statuses.isEmpty()) {
            return "None";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < statuses.size(); i++) {
            StatusEffect effect = statuses.get(i);
            long left = Math.max(0L, effect.getExpiresAtPly() - currentPly);
            if (i > 0) {
                sb.append(", ");
            }
            StatusType type = effect.getType();
            sb.append(type.name()).append(" (").append(left).append("p)");
        }
        return sb.toString();
    }

    @SuppressWarnings("serial")
    private static final class CircularSkillButton extends JButton {
        private PieceType pieceType;
        private boolean targeting;
        private boolean hovered;
        private boolean pressed;
        private String badgeText = "--";

        CircularSkillButton() {
            setPreferredSize(new Dimension(64, 64));
            setMinimumSize(new Dimension(64, 64));
            setMaximumSize(new Dimension(64, 64));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(true);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            setEnabled(false);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (isEnabled()) {
                        pressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        void configure(PieceType type, boolean enabled, boolean targeting, String badgeText) {
            this.pieceType = type;
            this.targeting = targeting;
            this.badgeText = badgeText == null ? "--" : badgeText;
            setEnabled(enabled);
            setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            setToolTipText(enabled ? "Click or press [Q] to cast skill" : "Skill unavailable (" + this.badgeText + ")");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int d = Math.min(getWidth(), getHeight()) - (pressed ? 11 : 8);
                int x = (getWidth() - d) / 2;
                int y = (getHeight() - d) / 2 - 2;
                double cx = x + d * 0.5;
                double cy = y + d * 0.5;
                double r = d * 0.5;

                if (isEnabled() && (hovered || targeting)) {
                    g2.setPaint(new RadialGradientPaint(
                            new Point2D.Double(cx, cy),
                            (float) (r + 5),
                            new float[]{0.6f, 1.0f},
                            new Color[]{new Color(56, 189, 248, 120), new Color(56, 189, 248, 0)}));
                    g2.fill(new Ellipse2D.Double(cx - r - 4, cy - r - 4, (r + 4) * 2, (r + 4) * 2));
                }

                Ellipse2D.Double circle = new Ellipse2D.Double(x, y, d, d);
                Color inner = isEnabled()
                        ? ((targeting || hovered) ? ChessTheme.MLBB_CYAN : ChessTheme.MLBB_AZURE)
                        : ChessTheme.BG_ELEVATED;
                Color outer = isEnabled()
                        ? (targeting ? new Color(29, 78, 216) : new Color(15, 28, 52))
                        : ChessTheme.BG_WINDOW;
                g2.setPaint(new RadialGradientPaint(
                        new Point2D.Double(cx, cy - r * 0.2),
                        (float) r,
                        new float[]{0f, 1f},
                        new Color[]{inner, outer}));
                g2.fill(circle);

                g2.setColor(isEnabled()
                        ? ((targeting || hovered) ? ChessTheme.GOLD_HOVER : ChessTheme.GOLD_PRIMARY)
                        : ChessTheme.BORDER_SUBTLE);
                g2.setStroke(new BasicStroke((targeting || hovered) ? 3.2f : 2.4f));
                g2.draw(circle);

                if (pieceType != null) {
                    Color glyphColor = isEnabled() ? ChessTheme.TEXT_PRIMARY : ChessTheme.TEXT_SECONDARY;
                    MythicalPieceRenderer.drawSkillGlyph(g2, pieceType, cx, cy - 3, r * 0.62, glyphColor);
                }

                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                int bw = Math.min(getWidth() - 4, fm.stringWidth(badgeText) + 10);
                int bx = (getWidth() - bw) / 2;
                int by = y + d - 10;
                g2.setColor(ChessTheme.BG_WINDOW);
                g2.fillRoundRect(bx, by, bw, 14, 6, 6);
                g2.setColor(isEnabled() ? ChessTheme.GOLD_PRIMARY : ChessTheme.BORDER_SUBTLE);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(bx, by, bw, 14, 6, 6);
                g2.setColor(isEnabled() ? ChessTheme.GOLD_HOVER : ChessTheme.TEXT_SECONDARY);
                g2.drawString(badgeText, (int) (cx - fm.stringWidth(badgeText) / 2.0), by + 11);
            } finally {
                g2.dispose();
            }
        }
    }

    private record SkillSpec(String name, String targetLabel, String description) {
        static SkillSpec forType(PieceType type) {
            return switch (type) {
                case PAWN -> new SkillSpec(
                        "Double March",
                        "2 Empty Fwd",
                        "Advance 2 empty squares straight forward from your own half (ranks 2-4 White, 7-5 Black).\n\n"
                                + "No capture, no jumping, and no direct promotion. Code: DM@sq");
                case KNIGHT -> new SkillSpec(
                        "Shadow Pin",
                        "Enemy L-Range",
                        "Apply ROOTED (4 plies) to 1 enemy non-King at Knight L-jump range without moving.\n\n"
                                + "Usable even while ROOTED. Blocked by SHIELDED or IMMUNE. Code: SP@sq");
                case BISHOP -> new SkillSpec(
                        "Purify",
                        "Ally <= 2",
                        "Cleanse ROOTED and SILENCED on self or any ally (including King) within radius 2.\n\n"
                                + "Also grants IMMUNE (4 plies) against enemy skills. Code: PF@sq");
                case ROOK -> new SkillSpec(
                        "Aegis Fortify",
                        "Self Instant",
                        "Grant SHIELDED (2 plies) to self without moving.\n\n"
                                + "Blocks normal captures and enemy skills while still threatening lines. Code: AF@sq");
                case QUEEN -> new SkillSpec(
                        "Flicker Nova",
                        "Empty <= 2",
                        "Blink to any empty square within radius 2 that does not put the enemy King in Check.\n\n"
                                + "Applies SILENCED (4 plies) to all adjacent enemies on landing. Code: FN@sq");
                case KING -> new SkillSpec(
                        "Royal Sanctuary",
                        "Self+Ally <= 1",
                        "Unstoppable 1x match ultimate usable even while SILENCED (illegal in Check).\n\n"
                                + "Cleanses debuffs and grants IMMUNE (4 plies) to King and adjacent allies. Code: RS@sq");
            };
        }
    }
}
