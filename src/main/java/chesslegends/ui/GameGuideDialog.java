package chesslegends.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
        super(owner, "Panduan Chess Legends", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(620, 560));
        setSize(new Dimension(720, 680));
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(ChessTheme.BG_WINDOW);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

        JLabel heading = new JLabel("PANDUAN PERTANDINGAN");
        heading.setFont(ChessTheme.FONT_TITLE);
        heading.setForeground(ChessTheme.ACCENT_MAGENTA);
        JLabel intro = new JLabel("Catur taktis dengan enam skill, efek status, dan jam sudden-death.");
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
        sections.add(section("ALUR MEMULAI", "Pilih Local PvP atau Vs AI. Atur kursi pemain pada panel mode. Panel AI juga menyediakan pilihan level. Pilih kontrol waktu pada panel berikutnya, lalu mulai pertandingan."));
        sections.add(section("CARA BERMAIN", "Pemain bergantian melakukan satu aksi: gerakan catur biasa atau satu skill. Pilih bidak, lalu pilih petak tujuan. Skill terbuka setelah enam ply pertama. Raja tetap harus aman dari serangan setelah setiap aksi."));
        sections.add(section("ENAM SKILL", "Pawn: Double March, maju dua petak kosong. Knight: Shadow Pin, memberi Rooted pada lawan. Bishop: Purify, menghapus Rooted atau Silenced lalu memberi Immune. Rook: Aegis Fortify, memberi Shielded pada diri sendiri. Queen: Flicker Nova, berpindah dekat lalu membungkam lawan sekitar. King: Royal Sanctuary, melindungi dirinya dan sekutu terdekat sekali per laga."));
        sections.add(section("EFEK STATUS", "Shielded mencegah tangkapan normal dan beberapa skill lawan. Immune menahan skill musuh. Rooted menghentikan gerak bidak. Silenced menghentikan skill, kecuali Royal Sanctuary."));
        sections.add(section("JAM DAN HASIL", "NORMAL memberi 10 menit per pemain, BLITZ 3 menit, dan FLASH 1 menit. Tanpa increment. Laga berakhir melalui skakmat, remis, atau waktu habis. Akun terdaftar dapat memperoleh pembaruan ELO jika syarat Ranked terpenuhi; Guest bermain tanpa peringkat."));
        JScrollPane scroll = new JScrollPane(sections);
        scroll.setBorder(BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE));
        scroll.getViewport().setBackground(ChessTheme.BG_WINDOW);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        content.add(scroll, BorderLayout.CENTER);

        JButton closeButton = ChessTheme.createPrimaryButton("Kembali ke Menu");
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
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(new Color(22, 29, 43));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 1, 1, ChessTheme.ACCENT_MAGENTA),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(ChessTheme.FONT_SUBTITLE);
        titleLabel.setForeground(ChessTheme.MLBB_CYAN);
        JLabel bodyLabel = new JLabel("<html><div style='width:590px'>" + description + "</div></html>");
        bodyLabel.setFont(ChessTheme.FONT_BODY);
        bodyLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(bodyLabel, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        return card;
    }
}
