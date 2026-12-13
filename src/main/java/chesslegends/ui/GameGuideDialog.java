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
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;

@SuppressWarnings("serial")
public final class GameGuideDialog extends JDialog {

    public GameGuideDialog(Window owner) {
        super(owner, "Chess Legends Guide", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        int targetW = owner != null ? Math.min(680, Math.max(520, owner.getWidth() - 90)) : 660;
        int targetH = owner != null ? Math.min(600, Math.max(460, owner.getHeight() - 70)) : 580;
        setMinimumSize(new Dimension(500, 420));
        setSize(new Dimension(targetW, targetH));
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(ChessTheme.BG_WINDOW);
        content.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        JLabel heading = new JLabel("MATCH GUIDE");
        heading.setFont(ChessTheme.FONT_TITLE);
        heading.setForeground(ChessTheme.GOLD_PRIMARY);
        JLabel intro = new JLabel("Tactical 8x8 chess with 6 signature skills, 4 status effects, and timed modes.");
        intro.setFont(ChessTheme.FONT_BODY);
        intro.setForeground(ChessTheme.TEXT_SECONDARY);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        header.add(intro);
        content.add(header, BorderLayout.NORTH);

        JEditorPane guidePane = new JEditorPane("text/html", buildGuideHtml());
        guidePane.setEditable(false);
        guidePane.setOpaque(true);
        guidePane.setBackground(ChessTheme.BG_WINDOW);
        guidePane.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 10));
        guidePane.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(guidePane);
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
                .put(KeyStroke.getKeyStroke("ESCAPE"), "close-guide");
        getRootPane().getActionMap().put("close-guide", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });
        setContentPane(content);
    }

    private static String buildGuideHtml() {
        return "<html><head><style>"
                + "body { background-color:#0B1220; color:#F3F6FB; font-family:'Segoe UI',sans-serif; font-size:12pt; margin:4px 2px; }"
                + ".card { background-color:#132036; border-left:3px solid #F5B800; border-top:1px solid #2E466C; "
                + "border-right:1px solid #2E466C; border-bottom:1px solid #2E466C; padding:10px 12px; margin-bottom:10px; }"
                + ".title { color:#FFD44D; font-weight:bold; font-size:11.5pt; margin-bottom:5px; }"
                + ".body { color:#E8EEF8; font-size:10.5pt; line-height:1.35; }"
                + ".k { color:#38BDF8; font-weight:bold; }"
                + "</style></head><body>"
                + card("GETTING STARTED",
                        "Choose <b>Local PvP</b> or <b>Vs AI</b>. Pick AI difficulty (in Vs AI), sign in or play as Guest for each seat, then select a match clock to enter the arena.")
                + card("TURN RULES",
                        "Each turn executes either one standard chess move or one Signature Skill. Skills unlock after the first 6 plies. Every action must leave your King safe from attack.")
                + card("SIX SIGNATURE SKILLS",
                        "<span class='k'>Pawn &bull; Double March</span> (CD 4): Advance 2 empty squares from your own half.<br>"
                                + "<span class='k'>Knight &bull; Shadow Pin</span> (CD 5): Apply <b>ROOTED</b> (4 plies) to a non-King enemy in L-range.<br>"
                                + "<span class='k'>Bishop &bull; Purify</span> (CD 4): Cleanse <b>ROOTED</b>/<b>SILENCED</b> and grant <b>IMMUNE</b> (4 plies) within radius 2.<br>"
                                + "<span class='k'>Rook &bull; Aegis Fortify</span> (CD 5): Grant <b>SHIELDED</b> (2 plies) to self without moving.<br>"
                                + "<span class='k'>Queen &bull; Flicker Nova</span> (CD 6): Blink within radius 2 (no direct check) and <b>SILENCE</b> adjacent enemies.<br>"
                                + "<span class='k'>King &bull; Royal Sanctuary</span> (1x/match): Unstoppable cleanse + <b>IMMUNE</b> aura within radius 1.")
                + card("STATUS EFFECTS",
                        "<span class='k'>SHIELDED</span> (2 plies): Blocks normal captures and enemy skills.<br>"
                                + "<span class='k'>IMMUNE</span> (4 plies): Blocks enemy skills while remaining capturable normally.<br>"
                                + "<span class='k'>ROOTED</span> (4 plies): Blocks normal moves and movement skills.<br>"
                                + "<span class='k'>SILENCED</span> (4 plies): Blocks skills except King's Royal Sanctuary.")
                + card("CLOCKS & RANKED ELO",
                        "<b>NORMAL</b> gives 10:00 per side, <b>BLITZ</b> 03:00, and <b>FLASH</b> 01:00. Matches end by Checkmate, Stalemate, Insufficient Material, 50-Move Rule, Resignation, or Timeout. Distinct registered accounts earn Ranked ELO (K=32 PvP, K=16 Vs AI); Guests play Unranked.")
                + "</body></html>";
    }

    private static String card(String title, String bodyHtml) {
        return "<div class='card'><div class='title'>" + title + "</div><div class='body'>" + bodyHtml + "</div></div>";
    }
}
