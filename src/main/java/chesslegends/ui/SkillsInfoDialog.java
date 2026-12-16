package chesslegends.ui;

import chesslegends.domain.model.enums.PieceType;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

@SuppressWarnings("serial")
public final class SkillsInfoDialog extends JDialog {

    public SkillsInfoDialog(Window owner) {
        super(owner, "Signature Skills", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(480, 460));
        setSize(new Dimension(620, 600));
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(ChessTheme.BG_WINDOW);
        content.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        JLabel heading = new JLabel("SIX SIGNATURE SKILLS");
        heading.setFont(ChessTheme.FONT_TITLE);
        heading.setForeground(ChessTheme.GOLD_PRIMARY);
        JLabel intro = new JLabel("Skills unlock after both sides complete three moves.");
        intro.setFont(ChessTheme.FONT_BODY);
        intro.setForeground(ChessTheme.TEXT_SECONDARY);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        header.add(intro);
        content.add(header, BorderLayout.NORTH);

        JPanel skills = new JPanel();
        skills.setOpaque(false);
        skills.setLayout(new BoxLayout(skills, BoxLayout.Y_AXIS));
        addSkill(skills, PieceType.PAWN, "Pawn · Double March · Cooldown 4",
                "Move two empty squares forward from your half. Cannot capture or move directly to promotion.");
        addSkill(skills, PieceType.KNIGHT, "Knight · Shadow Pin · Cooldown 5",
                "Root one nearby enemy non-King piece for four plies. The Knight stays in place.");
        addSkill(skills, PieceType.BISHOP, "Bishop · Purify · Cooldown 4",
                "Remove Rooted and Silenced from a nearby ally, then grant Immunity for four plies.");
        addSkill(skills, PieceType.ROOK, "Rook · Aegis Fortify · Cooldown 5",
                "Shield this Rook for two plies. A Shielded piece cannot be captured by normal moves.");
        addSkill(skills, PieceType.QUEEN, "Queen · Flicker Nova · Cooldown 6",
                "Blink to an empty nearby square, then Silence adjacent enemies for four plies.");
        addSkill(skills, PieceType.KING, "King · Royal Sanctuary · Once per match",
                "Cleanse and grant Immunity to the King and nearby allies for four plies. Cannot be used in check.");

        JScrollPane scroll = new JScrollPane(skills);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        ChessTheme.styleDarkScrollPane(scroll);
        content.add(scroll, BorderLayout.CENTER);

        JButton closeButton = ChessTheme.createPrimaryButton("Close");
        closeButton.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(closeButton);
        content.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(closeButton);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "close-skills");
        getRootPane().getActionMap().put("close-skills", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });
        setContentPane(content);
    }

    private static void addSkill(JPanel list, PieceType pieceType, String title, String description) {
        JPanel card = new JPanel();
        card.setOpaque(true);
        card.setBackground(ChessTheme.BG_SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title, new ChessPieceIcon(pieceType, 30), JLabel.LEFT);
        titleLabel.setFont(ChessTheme.FONT_SUBTITLE.deriveFont(java.awt.Font.BOLD, 15f));
        titleLabel.setForeground(ChessTheme.GOLD_PRIMARY);
        titleLabel.setIconTextGap(10);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        JTextArea descriptionLabel = new JTextArea(description);
        descriptionLabel.setEditable(false);
        descriptionLabel.setFocusable(false);
        descriptionLabel.setLineWrap(true);
        descriptionLabel.setWrapStyleWord(true);
        descriptionLabel.setColumns(56);
        descriptionLabel.setRows(2);
        descriptionLabel.setOpaque(false);
        descriptionLabel.setFont(ChessTheme.FONT_BODY);
        descriptionLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        descriptionLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(descriptionLabel);
        card.setAlignmentX(LEFT_ALIGNMENT);
        list.add(card);
        list.add(Box.createVerticalStrut(8));
    }
}
