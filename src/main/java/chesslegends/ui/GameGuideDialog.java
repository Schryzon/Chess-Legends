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

        JPanel guideContent = new JPanel();
        guideContent.setOpaque(false);
        guideContent.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 10));
        guideContent.setLayout(new BoxLayout(guideContent, BoxLayout.Y_AXIS));
        addSection(guideContent, "BATTLE CONTROLS",
                "Move and capture: Left-click a friendly piece, then click a green destination square.\n"
                        + "Castling (O-O / O-O-O): Select your King, then click the target square (g1/c1 or g8/c8), or click your unmoved Rook directly.\n"
                        + "Signature skills: Select a friendly piece, then click its floating Skill Orb, click the Skill Panel cast button, right-click the piece, or press [Q].\n"
                        + "Premoving (Vs AI): While the AI thinks, click your piece and destination square to queue a move. Right-click or press [Esc] to cancel.\n"
                        + "Keyboard and review: Arrow keys move board focus, [Enter]/[Space] selects, [Esc] cancels selection. After match end, click the board, top banner, or Show Results to reopen the result overlay.");
        addSection(guideContent, "TURN RULES AND SPECIAL CHESS MOVES",
                "Each turn executes either one standard chess move or one Signature Skill. Skills unlock after ply 6, after White and Black complete their first three moves. Every action must leave your King safe from attack. Castling, En Passant, auto-promotion to Queen, Stalemate, Insufficient Material, and the 50-Move Rule are enforced.");
        addSection(guideContent, "SIX SIGNATURE SKILLS",
                "Pawn · Double March (CD 4): Advance two empty squares forward from own half (ranks 2-4 for White, 7-5 for Black). No capture or direct promotion.\n"
                        + "Knight · Shadow Pin (CD 5): Root one enemy non-King in Knight-jump range for 4 plies without moving. Usable while Rooted.\n"
                        + "Bishop · Purify (CD 4): Remove Rooted and Silenced, then grant Immune for 4 plies to self or an ally within radius 2.\n"
                        + "Rook · Aegis Fortify (CD 5): Grant Shielded for 2 plies to self without moving.\n"
                        + "Queen · Flicker Nova (CD 6): Blink to an empty square within radius 2 without giving direct check, then Silence adjacent enemies for 4 plies.\n"
                        + "King · Royal Sanctuary (once per match): Cleanse and grant Immune for 4 plies to the King and allies within radius 1. Cannot be used in check.");
        addSection(guideContent, "STATUS EFFECTS",
                "Shielded (2 plies): Blocks normal captures and enemy skills while still projecting attack lines.\n"
                        + "Immune (4 plies): Blocks enemy skills but does not prevent normal capture.\n"
                        + "Rooted (4 plies): Blocks normal moves and movement skills (Double March and Flicker Nova).\n"
                        + "Silenced (4 plies): Blocks skills except the King's Royal Sanctuary.");
        addSection(guideContent, "BATTLE LOG NOTATION (SAN AND SKILLS)",
                "Standard Chess (FIDE SAN): Piece letters K Q R B N (pawns omit the letter), capture x (exd5, Nxf3), castling O-O / O-O-O, promotion e8=Q, disambiguation Nbd2 or R1e2, check +, checkmate #, result 1-0 / 0-1 / 1/2-1/2.\n"
                        + "Signature skills use <Code>@<square>: DM@e4 Double March, SP@c6 Shadow Pin, PF@d2 Purify, AF@a1 Aegis Fortify, FN@f6 Flicker Nova, RS@e1 Royal Sanctuary.");
        addSection(guideContent, "CLOCKS AND RANKED ELO",
                "NORMAL gives 10:00 per side, BLITZ 03:00, and FLASH 01:00. New registered accounts start at 400 ELO (Warrior) and progress through Elite (600), Master (800), Grandmaster (1100), Epic (1400), Legend (1700), and Mythical Beng Beng (2000+). Distinct accounts earn Ranked ELO (K=32 PvP, K=16 Vs AI); Guests play Unranked.");

        JScrollPane scroll = new JScrollPane(guideContent);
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

    private static void addSection(JPanel guideContent, String title, String text) {
        JPanel section = new JPanel();
        section.setOpaque(true);
        section.setBackground(ChessTheme.BG_SURFACE);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));

        JLabel sectionTitle = new JLabel(title, sectionIcon(title), JLabel.LEFT);
        sectionTitle.setFont(ChessTheme.FONT_SUBTITLE);
        sectionTitle.setForeground(ChessTheme.GOLD_PRIMARY);
        sectionTitle.setAlignmentX(LEFT_ALIGNMENT);
        sectionTitle.setIconTextGap(8);

        section.add(sectionTitle);
        section.add(Box.createVerticalStrut(6));
        for (String line : text.split("\\n")) {
            addGuideRow(section, line);
            section.add(Box.createVerticalStrut(5));
        }
        section.setAlignmentX(LEFT_ALIGNMENT);
        guideContent.add(section);
        guideContent.add(Box.createVerticalStrut(8));
    }

    private static void addGuideRow(JPanel section, String text) {
        int separator = text.indexOf(':');
        String subheading = separator > 0 ? text.substring(0, separator + 1) : null;
        String explanation = separator > 0 ? text.substring(separator + 1).trim() : text;

        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        if (subheading != null) {
            JLabel label = new JLabel(subheading, rowIcon(subheading), JLabel.LEFT);
            label.setFont(ChessTheme.FONT_BODY.deriveFont(java.awt.Font.BOLD));
            label.setForeground(ChessTheme.MLBB_CYAN);
            label.setIconTextGap(6);
            row.add(label, BorderLayout.NORTH);
        }

        JTextArea body = new JTextArea(explanation);
        body.setEditable(false);
        body.setFocusable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setColumns(68);
        body.setRows(Math.max(1, (explanation.length() + 63) / 64));
        body.setOpaque(false);
        body.setFont(ChessTheme.FONT_BODY);
        body.setForeground(ChessTheme.TEXT_PRIMARY);
        row.add(body, BorderLayout.CENTER);
        section.add(row);
    }

    private static javax.swing.Icon sectionIcon(String title) {
        if (title.startsWith("BATTLE CONTROLS")) {
            return UiIcons.of(UiIcons.Kind.BOARD, 20, ChessTheme.MLBB_CYAN);
        }
        if (title.startsWith("TURN RULES")) {
            return new ChessPieceIcon(PieceType.KING, 24);
        }
        if (title.startsWith("SIX SIGNATURE")) {
            return new ChessPieceIcon(PieceType.QUEEN, 24);
        }
        if (title.startsWith("STATUS EFFECTS")) {
            return UiIcons.of(UiIcons.Kind.SHIELD, 20, ChessTheme.MLBB_CYAN);
        }
        if (title.startsWith("BATTLE LOG")) {
            return UiIcons.of(UiIcons.Kind.DOCUMENT, 20, ChessTheme.MLBB_CYAN);
        }
        return UiIcons.of(UiIcons.Kind.CLOCK, 20, ChessTheme.MLBB_CYAN);
    }

    private static javax.swing.Icon rowIcon(String title) {
        if (title.startsWith("Pawn")) {
            return new ChessPieceIcon(PieceType.PAWN, 22);
        }
        if (title.startsWith("Knight")) {
            return new ChessPieceIcon(PieceType.KNIGHT, 22);
        }
        if (title.startsWith("Bishop")) {
            return new ChessPieceIcon(PieceType.BISHOP, 22);
        }
        if (title.startsWith("Rook")) {
            return new ChessPieceIcon(PieceType.ROOK, 22);
        }
        if (title.startsWith("Queen")) {
            return new ChessPieceIcon(PieceType.QUEEN, 22);
        }
        if (title.startsWith("King")) {
            return new ChessPieceIcon(PieceType.KING, 22);
        }
        if (title.startsWith("Shielded") || title.startsWith("Immune")
                || title.startsWith("Rooted") || title.startsWith("Silenced")) {
            return UiIcons.of(UiIcons.Kind.SHIELD, 14, ChessTheme.MLBB_CYAN);
        }
        return null;
    }
}
