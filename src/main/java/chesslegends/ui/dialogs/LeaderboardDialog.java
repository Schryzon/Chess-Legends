package chesslegends.ui.dialogs;

import chesslegends.controller.GameController;
import chesslegends.domain.model.enums.RankTier;
import chesslegends.infrastructure.dao.entity.LeaderboardEntry;
import chesslegends.ui.ChessTheme;
import chesslegends.ui.UiIcons;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.table.DefaultTableModel;

@SuppressWarnings("serial")
public final class LeaderboardDialog extends JDialog {

    private static final int DEFAULT_LIMIT = 50;

    private final GameController controller;
    private final JLabel statusLabel;
    private final DefaultTableModel tableModel;
    private final JButton refreshButton;

    public LeaderboardDialog(Window owner, GameController controller) {
        super(owner, "Leaderboard (v_leaderboard)", ModalityType.APPLICATION_MODAL);
        this.controller = controller;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(new Dimension(680, 440));
        setMinimumSize(new Dimension(540, 340));

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(ChessTheme.BG_SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new BorderLayout(8, 4));
        top.setOpaque(false);
        JLabel title = new JLabel("Global Player Standings");
        title.setFont(ChessTheme.FONT_TITLE);
        title.setForeground(ChessTheme.GOLD_PRIMARY);

        statusLabel = new JLabel("Loading standings from MariaDB...");
        statusLabel.setFont(ChessTheme.FONT_SMALL);
        statusLabel.setForeground(ChessTheme.TEXT_SECONDARY);

        top.add(title, BorderLayout.NORTH);
        top.add(statusLabel, BorderLayout.SOUTH);

        String[] columns = {"#", "Username", "Tier", "ELO", "Games", "W / L / D", "Win %"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.getAccessibleContext().setAccessibleName("Player leaderboard");
        table.getAccessibleContext().setAccessibleDescription(
                "Registered player standings with rank, tier, rating, match record, and win rate.");
        table.setBackground(ChessTheme.BG_WINDOW);
        table.setForeground(ChessTheme.TEXT_PRIMARY);
        table.setGridColor(ChessTheme.BORDER_SUBTLE);
        table.setRowHeight(26);
        table.setFont(ChessTheme.FONT_BODY);
        table.getTableHeader().setBackground(ChessTheme.BG_ELEVATED);
        table.getTableHeader().setForeground(ChessTheme.GOLD_PRIMARY);
        table.getTableHeader().setFont(ChessTheme.FONT_SUBTITLE);
        table.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(table);
        ChessTheme.styleDarkScrollPane(scroll);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        refreshButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.REFRESH, 18, ChessTheme.TEXT_PRIMARY),
                "Refresh Leaderboard",
                false);
        JButton closeButton = ChessTheme.createPrimaryButton("Close");

        refreshButton.addActionListener(e -> loadData());
        closeButton.addActionListener(e -> dispose());

        footer.add(refreshButton);
        footer.add(closeButton);

        root.add(top, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(closeButton);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setLocationRelativeTo(owner);
        loadData();
    }

    private void loadData() {
        refreshButton.setEnabled(false);
        statusLabel.setForeground(ChessTheme.GOLD_HOVER);
        statusLabel.setText("Loading standings from MariaDB...");
        tableModel.setRowCount(0);

        controller.loadLeaderboardAsync(
                DEFAULT_LIMIT,
                entries -> {
                    refreshButton.setEnabled(true);
                    populateRows(entries);
                },
                error -> {
                    refreshButton.setEnabled(true);
                    statusLabel.setForeground(ChessTheme.DANGER);
                    statusLabel.setText("Offline or unavailable: " + error);
                });
    }

    private void populateRows(List<LeaderboardEntry> entries) {
        tableModel.setRowCount(0);
        if (entries.isEmpty()) {
            statusLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            statusLabel.setText("No registered players found yet. Register an account in Match Lobby.");
            return;
        }
        statusLabel.setForeground(ChessTheme.SUCCESS);
        statusLabel.setText("Showing top " + entries.size() + " player(s).");

        int rank = 1;
        for (LeaderboardEntry entry : entries) {
            String tier = RankTier.fromElo(entry.getEloRating()).getDisplayName();
            String record = entry.getWins() + " / " + entry.getLosses() + " / " + entry.getDraws();
            String winPct = String.format("%.1f%%", entry.getWinRate() * 100.0);
            tableModel.addRow(new Object[]{
                rank++,
                entry.getUsername(),
                tier,
                entry.getEloRating(),
                entry.getGamesPlayed(),
                record,
                winPct
            });
        }
    }
}
