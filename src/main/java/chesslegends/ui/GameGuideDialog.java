package chesslegends.ui;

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
import javax.swing.KeyStroke;

@SuppressWarnings("serial")
public final class GameGuideDialog extends JDialog {

    public GameGuideDialog(Window owner) {
        super(owner, "Chess Legends Guide", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(620, 560));
        setSize(new Dimension(720, 660));
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(ChessTheme.BG_WINDOW);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

        JLabel heading = new JLabel("MATCH GUIDE");
        heading.setFont(ChessTheme.FONT_TITLE);
        heading.setForeground(ChessTheme.GOLD_PRIMARY);
        JLabel intro = new JLabel("Tactical 8x8 chess with 6 signature skills, 4 status effects, and sudden-death clocks.");
        intro.setFont(ChessTheme.FONT_BODY);
        intro.setForeground(ChessTheme.TEXT_SECONDARY);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(heading);
        header.add(Box.createVerticalStrut(5));
        header.add(intro);
        content.add(header, BorderLayout.NORTH);

        JPanel sections = new JPanel();
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        sections.add(section("GETTING STARTED",
                "Choose Local PvP or Vs AI. Configure AI difficulty (when Vs AI) and sign in or use Guest for each seat, then pick a sudden-death time control to enter the arena."));
        sections.add(Box.createVerticalStrut(8));
        sections.add(section("TURN RULES",
                "Each turn executes either one standard chess move or one Signature Skill. Skills unlock after the 6-ply opening warmup. Every action must leave your King safe from attack."));
        sections.add(Box.createVerticalStrut(8));
        sections.add(section("SIX SIGNATURE SKILLS",
                "Pawn (Double March): advance 2 empty squares from own half. Knight (Shadow Pin): apply Rooted (4 plies) to a non-King enemy in L-range. Bishop (Purify): cleanse Rooted/Silenced and grant Immune (4 plies) within radius 2. Rook (Aegis Fortify): grant Shielded (2 plies) to self. Queen (Flicker Nova): blink within radius 2 (no direct check) and Silence adjacent enemies. King (Royal Sanctuary): unstoppable 1x match cleanse + Immune aura within radius 1."));
        sections.add(Box.createVerticalStrut(8));
        sections.add(section("STATUS EFFECTS",
                "SHIELDED (2 plies): blocks normal captures and enemy skills. IMMUNE (4 plies): blocks enemy skills while remaining capturable normally. ROOTED (4 plies): blocks normal moves and movement skills. SILENCED (4 plies): blocks skills except King's Royal Sanctuary."));
        sections.add(Box.createVerticalStrut(8));
        sections.add(section("CLOCKS & RANKED ELO",
                "NORMAL gives 10:00 per side, BLITZ 03:00, and FLASH 01:00 with no increment. Matches end by Checkmate, Stalemate, Insufficient Material, 50-Move Rule, Resignation, or Timeout. Distinct registered accounts earn Ranked ELO (K=32 PvP, K=16 Vs AI); Guests play Unranked."));

        JScrollPane scroll = new JScrollPane(sections);
        scroll.setBorder(BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(ChessTheme.BG_WINDOW);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        content.add(scroll, BorderLayout.CENTER);

        JButton closeButton = ChessTheme.createPrimaryButton("Back to Menu");
        closeButton.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(closeButton);
        content.add(footer, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(closeButton);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "close-guide");
        getRootPane().getActionMap().put("close-guide", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });
        setContentPane(content);
    }

    private static JPanel section(String title, String description) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(ChessTheme.BG_SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 1, 1, ChessTheme.GOLD_PRIMARY),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(ChessTheme.FONT_SUBTITLE);
        titleLabel.setForeground(ChessTheme.GOLD_HOVER);
        JLabel bodyLabel = new JLabel("<html><div style='width:580px'>" + description + "</div></html>");
        bodyLabel.setFont(ChessTheme.FONT_BODY);
        bodyLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(bodyLabel, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        return card;
    }
}
