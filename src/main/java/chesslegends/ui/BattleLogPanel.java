package chesslegends.ui;

import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.rules.AlgebraicNotationFormatter;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
    private List<String> moveNotations = Collections.emptyList();
    private final List<String> systemNotes = new ArrayList<>();
    private GameSnapshot latestSnapshot;

    public BattleLogPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        setPreferredSize(new Dimension(256, 260));
        setMinimumSize(new Dimension(220, 180));

        JPanel header = new JPanel(new BorderLayout(6, 2));
        header.setOpaque(false);

        JLabel title = new JLabel("Battle Log");
        title.setFont(ChessTheme.FONT_SUBTITLE);
        title.setForeground(ChessTheme.GOLD_PRIMARY);

        turnStatusLabel = new JLabel("WHITE");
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
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        ChessTheme.styleDarkScrollPane(scroll);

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
        moveNotations = Collections.emptyList();
        systemNotes.clear();
        latestSnapshot = null;
        logArea.setForeground(ChessTheme.TEXT_SECONDARY);
        logArea.setText("No moves played yet.\nSelect a piece to begin.");
    }

    public void appendEntry(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        systemNotes.add(message);
        rebuildLogDisplay();
    }

    public void syncFromSnapshot(GameSnapshot snapshot) {
        this.latestSnapshot = snapshot;
        this.moveNotations = snapshot == null ? Collections.emptyList() : snapshot.getMoveNotations();
        updateStatus(snapshot);
        rebuildLogDisplay();
    }

    public void updateStatus(GameSnapshot snapshot) {
        if (snapshot == null) {
            turnStatusLabel.setText("No active match");
            return;
        }
        MatchStatus status = snapshot.getStatus();
        if (status == MatchStatus.PAUSED) {
            turnStatusLabel.setText("PAUSED");
            turnStatusLabel.setForeground(ChessTheme.WARNING);
            return;
        }
        if (status.isTerminal()) {
            String resultLabel = switch (status) {
                case WHITE_WIN -> "1-0 WHITE";
                case BLACK_WIN -> "0-1 BLACK";
                case DRAW -> "1/2 DRAW";
                default -> status.name();
            };
            turnStatusLabel.setText(resultLabel);
            turnStatusLabel.setForeground(ChessTheme.GOLD_PRIMARY);
            return;
        }
        String checkSuffix = snapshot.isActiveKingInCheck() ? " [CHECK]" : "";
        turnStatusLabel.setText(snapshot.getActiveColor().name() + checkSuffix);
        turnStatusLabel.setForeground(snapshot.isActiveKingInCheck() ? ChessTheme.DANGER : ChessTheme.TEXT_PRIMARY);
    }

    private void rebuildLogDisplay() {
        boolean hasMoves = moveNotations != null && !moveNotations.isEmpty();
        boolean hasNotes = !systemNotes.isEmpty();
        if (!hasMoves && !hasNotes) {
            logArea.setForeground(ChessTheme.TEXT_SECONDARY);
            logArea.setText("No moves played yet.\nSelect a piece to begin.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        if (hasMoves) {
            for (int i = 0; i < moveNotations.size(); i += 2) {
                int moveNumber = (i / 2) + 1;
                String whiteMove = moveNotations.get(i);
                String blackMove = (i + 1 < moveNotations.size()) ? moveNotations.get(i + 1) : "";
                if (blackMove.isEmpty()) {
                    sb.append(String.format("%2d. %s%n", moveNumber, whiteMove));
                } else {
                    sb.append(String.format("%2d. %-9s %s%n", moveNumber, whiteMove, blackMove));
                }
            }
            if (latestSnapshot != null && latestSnapshot.getStatus().isTerminal()) {
                String result = AlgebraicNotationFormatter.resultToken(latestSnapshot.getStatus());
                String reason = latestSnapshot.getEndReason() == null
                        ? ""
                        : " (" + latestSnapshot.getEndReason().name().replace('_', ' ') + ")";
                sb.append("------------------------\n");
                sb.append(result).append(reason).append('\n');
            }
        }

        if (hasNotes) {
            if (hasMoves) {
                sb.append('\n');
            }
            for (String note : systemNotes) {
                sb.append("- ").append(note).append('\n');
            }
        }

        logArea.setForeground(ChessTheme.TEXT_PRIMARY);
        logArea.setText(sb.toString());
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public void setAiThinking(boolean thinking) {
        aiIndicatorLabel.setText(thinking ? "AI is thinking..." : " ");
    }
}
