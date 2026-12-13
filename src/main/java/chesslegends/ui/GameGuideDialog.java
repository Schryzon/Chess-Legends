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
        this(owner, true);
    }

    public GameGuideDialog(Window owner, boolean modal) {
        super(owner, "Chess Legends Guide", modal ? ModalityType.APPLICATION_MODAL : ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        int targetW = owner != null ? Math.min(720, Math.max(540, owner.getWidth() - 80)) : 680;
        int targetH = owner != null ? Math.min(620, Math.max(460, owner.getHeight() - 60)) : 600;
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
                + ".body { color:#E8EEF8; font-size:10.5pt; line-height:1.38; }"
                + ".k { color:#38BDF8; font-weight:bold; }"
                + ".code { font-family:'Consolas',monospace; color:#FFD44D; font-weight:bold; }"
                + "</style></head><body>"
                + card("BATTLE CONTROLS",
                        "<span class='k'>Move &amp; Capture</span>: Left-click a friendly piece, then click a green destination square.<br>"
                                + "<span class='k'>Castling (O-O / O-O-O)</span>: Select your King, then click the target square (g1/c1 or g8/c8) OR click your unmoved Rook directly.<br>"
                                + "<span class='k'>Signature Skills</span>: Select a friendly piece, then click its floating Skill Orb, click the Skill Panel cast button, Right-Click the piece, or press <b>[Q]</b>.<br>"
                                + "<span class='k'>Premoving (Vs AI)</span>: While the AI thinks, click your piece and destination square to queue a move. Right-click or press <b>[Esc]</b> to cancel.<br>"
                                + "<span class='k'>Keyboard &amp; Review</span>: Arrow keys move board focus, <b>[Enter]</b>/<b>[Space]</b> selects, <b>[Esc]</b> cancels selection. After match end, clicking the board, the top banner, or <b>Show Results</b> reopens the result overlay.")
                + card("TURN RULES &amp; SPECIAL CHESS MOVES",
                        "Each turn executes either one standard chess move or one Signature Skill. Skills unlock after ply 6 (White and Black's first 3 moves). "
                                + "Every action must leave your King safe from attack. Standard Castling, En Passant, Auto-Promotion to Queen, Stalemate, Insufficient Material, and 50-Move Rule are enforced.")
                + card("SIX SIGNATURE SKILLS",
                        "<span class='k'>Pawn &bull; Double March</span> (CD 4): Advance 2 empty squares forward from own half (ranks 2-4 White, 7-5 Black). No capture or direct promotion.<br>"
                                + "<span class='k'>Knight &bull; Shadow Pin</span> (CD 5): Apply <b>ROOTED</b> (4 plies) to 1 enemy non-King in L-jump range without moving. Usable while ROOTED.<br>"
                                + "<span class='k'>Bishop &bull; Purify</span> (CD 4): Cleanse <b>ROOTED</b>/<b>SILENCED</b> and grant <b>IMMUNE</b> (4 plies) to self or ally within radius 2.<br>"
                                + "<span class='k'>Rook &bull; Aegis Fortify</span> (CD 5): Grant <b>SHIELDED</b> (2 plies) to self without moving.<br>"
                                + "<span class='k'>Queen &bull; Flicker Nova</span> (CD 6): Blink to an empty square within radius 2 (no direct Check) and <b>SILENCE</b> adjacent enemies (4 plies).<br>"
                                + "<span class='k'>King &bull; Royal Sanctuary</span> (1x/match): Unstoppable cleanse + <b>IMMUNE</b> (4 plies) for King and allies within radius 1 (illegal in Check).")
                + card("STATUS EFFECTS",
                        "<span class='k'>SHIELDED</span> (2 plies): Blocks normal captures and enemy skills while still threatening lines.<br>"
                                + "<span class='k'>IMMUNE</span> (4 plies): Blocks enemy skills while remaining capturable normally.<br>"
                                + "<span class='k'>ROOTED</span> (4 plies): Blocks normal moves and movement skills (Double March, Flicker Nova).<br>"
                                + "<span class='k'>SILENCED</span> (4 plies): Blocks skills except King's unstoppable Royal Sanctuary.")
                + card("BATTLE LOG NOTATION (SAN &amp; SKILLS)",
                        "<b>Standard Chess (FIDE SAN)</b>: Piece letters <span class='code'>K Q R B N</span> (pawns omit letter), capture <span class='code'>x</span> (<span class='code'>exd5</span>, <span class='code'>Nxf3</span>), "
                                + "castling <span class='code'>O-O</span> / <span class='code'>O-O-O</span>, promotion <span class='code'>e8=Q</span>, disambiguation (<span class='code'>Nbd2</span>, <span class='code'>R1e2</span>), "
                                + "check <span class='code'>+</span>, checkmate <span class='code'>#</span>, result <span class='code'>1-0</span> / <span class='code'>0-1</span> / <span class='code'>1/2-1/2</span>.<br>"
                                + "<b>Signature Skills</b> use <span class='code'>&lt;Code&gt;@&lt;square&gt;</span>:<br>"
                                + "<span class='code'>DM@e4</span> Double March &nbsp;|&nbsp; <span class='code'>SP@c6</span> Shadow Pin &nbsp;|&nbsp; <span class='code'>PF@d2</span> Purify<br>"
                                + "<span class='code'>AF@a1</span> Aegis Fortify &nbsp;|&nbsp; <span class='code'>FN@f6</span> Flicker Nova &nbsp;|&nbsp; <span class='code'>RS@e1</span> Royal Sanctuary")
                + card("CLOCKS &amp; RANKED ELO",
                        "<b>NORMAL</b> gives 10:00 per side, <b>BLITZ</b> 03:00, and <b>FLASH</b> 01:00. New registered accounts start at <b>400 ELO (Warrior)</b> and climb through Elite (600), Master (800), Grandmaster (1100), Epic (1400), Legend (1700), and Mythical Beng Beng (2000+). "
                                + "Distinct accounts earn Ranked ELO (K=32 PvP, K=16 Vs AI); Guests play Unranked.")
                + "</body></html>";
    }

    private static String card(String title, String bodyHtml) {
        return "<div class='card'><div class='title'>" + title + "</div><div class='body'>" + bodyHtml + "</div></div>";
    }
}
