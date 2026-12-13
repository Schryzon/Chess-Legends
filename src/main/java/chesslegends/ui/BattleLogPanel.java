package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.enums.MatchStatus;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

@SuppressWarnings("serial")
public final class BattleLogPanel extends JPanel {

    private final JLabel turnStatusLabel;
    private final JLabel aiIndicatorLabel;
    private final JTextArea logArea;
    private boolean hasEntries;

    public BattleLogPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        setPreferredSize(new Dimension(300, 320));

        JPanel header = new JPanel(new BorderLayout(6, 2));
        header.setOpaque(false);

        JLabel title = new JLabel("Battle Log");
        title.setFont(ChessTheme.FONT_SUBTITLE);
        title.setForeground(ChessTheme.GOLD_PRIMARY);

        turnStatusLabel = new JLabel("Ply 0 | WHITE to move");
        turnStatusLabel.setFont(ChessTheme.FONT_SMALL);
        turnStatusLabel.setForeground(ChessTheme.TEXT_PRIMARY);

        aiIndicatorLabel = new JLabel(" ");
        aiIndicatorLabel.setFont(ChessTheme.FONT_SMALL);
        aiIndicatorLabel.setForeground(ChessTheme.STATUS_SHIELDED);

        JPanel topRight = new JPanel(new BorderLayout());
        topRight.setOpaque(false);
        topRight.add(turnStatusLabel, BorderLayout.NORTH);
        topRight.add(aiIndicatorLabel, BorderLayout.SOUTH);

        header.add(title, BorderLayout.WEST);
        header.add(topRight, BorderLayout.EAST);

        logArea = new JTextArea("No moves played yet. Select a piece to begin.");
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setFont(ChessTheme.FONT_MONO_LOG);
        logArea.setForeground(ChessTheme.TEXT_SECONDARY);
        logArea.setBackground(ChessTheme.BG_WINDOW);
        logArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 14));

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);

        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ChessTheme.BG_GLASS);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(ChessTheme.BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    public void clearLog() {
        hasEntries = false;
        logArea.setForeground(ChessTheme.TEXT_SECONDARY);
        logArea.setText("No moves played yet. Select a piece to begin.");
    }

    public void appendEntry(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        if (!hasEntries) {
            hasEntries = true;
            logArea.setText("");
            logArea.setForeground(ChessTheme.TEXT_PRIMARY);
        }
        logArea.append("> " + message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public void updateStatus(GameSnapshot snapshot) {
        if (snapshot == null) {
            turnStatusLabel.setText("No active match");
            return;
        }
        MatchStatus status = snapshot.getStatus();
        if (status == MatchStatus.PAUSED) {
            turnStatusLabel.setText("Ply " + snapshot.getCurrentPly() + " | PAUSED");
            turnStatusLabel.setForeground(ChessTheme.WARNING);
            return;
        }
        if (status.isTerminal()) {
            turnStatusLabel.setText("Ply " + snapshot.getCurrentPly() + " | " + status.name());
            turnStatusLabel.setForeground(ChessTheme.GOLD_PRIMARY);
            return;
        }
        String checkSuffix = snapshot.isActiveKingInCheck() ? " [CHECK]" : "";
        turnStatusLabel.setText("Ply " + snapshot.getCurrentPly() + " | "
                + snapshot.getActiveColor().name() + checkSuffix);
        turnStatusLabel.setForeground(snapshot.isActiveKingInCheck() ? ChessTheme.DANGER : ChessTheme.TEXT_PRIMARY);
    }

    public void setAiThinking(boolean thinking) {
        aiIndicatorLabel.setText(thinking ? "AI is thinking..." : " ");
    }
}
