package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.StatusEffect;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

public final class SkillPanel extends JPanel {

    private final JLabel warmupBadgeLabel;
    private final JLabel pieceHeaderLabel;
    private final JLabel skillTitleLabel;
    private final JLabel skillMetaLabel;
    private final JLabel statusEffectsLabel;
    private final JTextArea skillDescriptionArea;
    private final JLabel availabilityHintLabel;
    private final JButton activateSkillButton;

    private Runnable toggleSkillTargetListener;

    public SkillPanel() {
        setLayout(new BorderLayout(0, 8));
        setBackground(ChessTheme.BG_SURFACE);
        setBorder(ChessTheme.goldBorder());
        setPreferredSize(new Dimension(310, 250));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        JLabel sectionTitle = new JLabel("Signature Skill");
        sectionTitle.setFont(ChessTheme.FONT_SUBTITLE);
        sectionTitle.setForeground(ChessTheme.GOLD_PRIMARY);

        warmupBadgeLabel = new JLabel("Warmup 0/6");
        warmupBadgeLabel.setFont(ChessTheme.FONT_SMALL);
        warmupBadgeLabel.setForeground(ChessTheme.WARNING);

        topRow.add(sectionTitle, BorderLayout.WEST);
        topRow.add(warmupBadgeLabel, BorderLayout.EAST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        pieceHeaderLabel = new JLabel("No piece selected");
        pieceHeaderLabel.setFont(ChessTheme.FONT_SUBTITLE);
        pieceHeaderLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        pieceHeaderLabel.setAlignmentX(LEFT_ALIGNMENT);

        skillTitleLabel = new JLabel("Select an active piece on the board");
        skillTitleLabel.setFont(ChessTheme.FONT_BODY);
        skillTitleLabel.setForeground(ChessTheme.GOLD_HOVER);
        skillTitleLabel.setAlignmentX(LEFT_ALIGNMENT);

        skillMetaLabel = new JLabel("Cooldown: - | Target: -");
        skillMetaLabel.setFont(ChessTheme.FONT_SMALL);
        skillMetaLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        skillMetaLabel.setAlignmentX(LEFT_ALIGNMENT);

        statusEffectsLabel = new JLabel("Statuses: None");
        statusEffectsLabel.setFont(ChessTheme.FONT_SMALL);
        statusEffectsLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        statusEffectsLabel.setAlignmentX(LEFT_ALIGNMENT);

        skillDescriptionArea = new JTextArea(
                "All active skills unlock at ply 6 (Turn 4) after opening development.");
        skillDescriptionArea.setEditable(false);
        skillDescriptionArea.setLineWrap(true);
        skillDescriptionArea.setWrapStyleWord(true);
        skillDescriptionArea.setFont(ChessTheme.FONT_SMALL);
        skillDescriptionArea.setForeground(ChessTheme.TEXT_SECONDARY);
        skillDescriptionArea.setBackground(ChessTheme.BG_ELEVATED);
        skillDescriptionArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        skillDescriptionArea.setAlignmentX(LEFT_ALIGNMENT);

        availabilityHintLabel = new JLabel(" ");
        availabilityHintLabel.setFont(ChessTheme.FONT_SMALL);
        availabilityHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        availabilityHintLabel.setAlignmentX(LEFT_ALIGNMENT);

        center.add(pieceHeaderLabel);
        center.add(Box.createVerticalStrut(4));
        center.add(skillTitleLabel);
        center.add(Box.createVerticalStrut(2));
        center.add(skillMetaLabel);
        center.add(Box.createVerticalStrut(4));
        center.add(statusEffectsLabel);
        center.add(Box.createVerticalStrut(8));
        center.add(skillDescriptionArea);
        center.add(Box.createVerticalStrut(6));
        center.add(availabilityHintLabel);

        JPanel footer = new JPanel(new GridLayout(1, 1));
        footer.setOpaque(false);
        activateSkillButton = ChessTheme.createPrimaryButton("Activate Skill");
        activateSkillButton.setEnabled(false);
        activateSkillButton.addActionListener(e -> {
            if (toggleSkillTargetListener != null) {
                toggleSkillTargetListener.run();
            }
        });
        footer.add(activateSkillButton);

        add(topRow, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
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
            warmupBadgeLabel.setText("Warmup 0/6");
            activateSkillButton.setEnabled(false);
            return;
        }

        if (snapshot.isSkillsUnlocked()) {
            warmupBadgeLabel.setText("Skills Unlocked");
            warmupBadgeLabel.setForeground(ChessTheme.SUCCESS);
        } else {
            warmupBadgeLabel.setText("Warmup " + snapshot.getCurrentPly() + "/" + GameState.MIN_SKILL_PLY);
            warmupBadgeLabel.setForeground(ChessTheme.WARNING);
        }

        if (selectedPiece == null) {
            pieceHeaderLabel.setText("No piece selected");
            skillTitleLabel.setText("Click your piece to inspect its skill");
            skillMetaLabel.setText("Cooldown: - | Target: -");
            statusEffectsLabel.setText("Statuses: None");
            skillDescriptionArea.setText(
                    "Each role holds 1 signature skill. Opening warmup locks all skills until ply 6.");
            availabilityHintLabel.setText(" ");
            activateSkillButton.setText("Activate Skill");
            activateSkillButton.setEnabled(false);
            return;
        }

        SkillSpec spec = SkillSpec.forType(selectedPiece.getPieceType());
        pieceHeaderLabel.setText(selectedPiece.getOwner().name() + " "
                + selectedPiece.getPieceType().name()
                + " (" + selectedPiece.getRoleName() + ") at "
                + selectedPiece.getPosition().toAlgebraic());
        skillTitleLabel.setText(spec.name);
        skillMetaLabel.setText("Cooldown: " + spec.cooldownLabel + " | Target: " + spec.targetLabel);
        statusEffectsLabel.setText("Statuses: " + formatStatuses(selectedPiece.getStatuses(), snapshot.getCurrentPly()));
        skillDescriptionArea.setText(spec.description);

        long skillTargetCount = legalActions == null ? 0L : legalActions.stream()
                .filter(GameAction::isSkillAction)
                .count();

        boolean ownPiece = selectedPiece.getOwner() == snapshot.getActiveColor();
        if (!ownPiece) {
            availabilityHintLabel.setText("Enemy piece inspection only.");
            availabilityHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            activateSkillButton.setText("Activate Skill");
            activateSkillButton.setEnabled(false);
            return;
        }

        if (!snapshot.isSkillsUnlocked()) {
            long remaining = GameState.MIN_SKILL_PLY - snapshot.getCurrentPly();
            availabilityHintLabel.setText("Locked during opening warmup (" + remaining + " plies left).");
            availabilityHintLabel.setForeground(ChessTheme.WARNING);
            activateSkillButton.setText("Skill Locked (Warmup)");
            activateSkillButton.setEnabled(false);
            return;
        }

        if (selectedPiece.isSilenced() && selectedPiece.getPieceType() != PieceType.KING) {
            availabilityHintLabel.setText("Piece is SILENCED and cannot activate its skill.");
            availabilityHintLabel.setForeground(ChessTheme.STATUS_SILENCED);
            activateSkillButton.setText("Silenced");
            activateSkillButton.setEnabled(false);
            return;
        }

        if (skillTargetCount > 0) {
            availabilityHintLabel.setText(skillTargetingMode
                    ? "Click a highlighted cyan square on the board to cast."
                    : skillTargetCount + " legal skill target(s) available.");
            availabilityHintLabel.setForeground(ChessTheme.STATUS_SHIELDED);
            activateSkillButton.setText(skillTargetingMode ? "Cancel Targeting" : "Activate Skill");
            activateSkillButton.setEnabled(true);
            return;
        }

        availabilityHintLabel.setText("No legal skill targets available right now.");
        availabilityHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        activateSkillButton.setText("Activate Skill");
        activateSkillButton.setEnabled(false);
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

    private record SkillSpec(String name, String cooldownLabel, String targetLabel, String description) {
        static SkillSpec forType(PieceType type) {
            return switch (type) {
                case PAWN -> new SkillSpec(
                        "Double March",
                        "4 turns",
                        "2 squares ahead",
                        "Moves 2 empty squares forward from your own half (no capture, blocked if ROOTED).");
                case KNIGHT -> new SkillSpec(
                        "Shadow Pin",
                        "5 turns",
                        "Enemy non-King (L-jump)",
                        "Applies ROOTED (4 plies) to an enemy non-King in L-jump range without moving.");
                case BISHOP -> new SkillSpec(
                        "Purify",
                        "4 turns",
                        "Self or ally (dist <= 2)",
                        "Cleanses ROOTED and SILENCED, then grants IMMUNE (4 plies) to self or an ally.");
                case ROOK -> new SkillSpec(
                        "Aegis Fortify",
                        "5 turns",
                        "Self",
                        "Grants SHIELDED (2 plies) to self without moving. Immune to captures and enemy skills.");
                case QUEEN -> new SkillSpec(
                        "Flicker Nova",
                        "6 turns",
                        "Empty square (dist <= 2)",
                        "Teleports to an empty square (no direct Check), then applies SILENCED (4 plies) to nearby foes.");
                case KING -> new SkillSpec(
                        "Royal Sanctuary",
                        "1x per match",
                        "Self + allies (dist <= 1)",
                        "Unstoppable even while SILENCED. Cleanses debuffs and grants IMMUNE (4 plies) around King.");
            };
        }
    }
}
