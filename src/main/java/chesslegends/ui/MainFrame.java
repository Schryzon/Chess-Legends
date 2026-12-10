package chesslegends.ui;

import chesslegends.controller.GameController;
import chesslegends.controller.GameSessionListener;
import chesslegends.controller.MatchConfig;
import chesslegends.controller.PlayerSeat;
import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.ui.dialogs.LeaderboardDialog;
import chesslegends.ui.dialogs.MatchLobbyDialog;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class MainFrame extends JFrame implements GameSessionListener {

    private final GameController controller;
    private final BoardPanel boardPanel;
    private final SkillPanel skillPanel;
    private final BattleLogPanel battleLogPanel;

    private final JLabel dbStatusBadge;
    private final JLabel matchSummaryBanner;
    private final PlayerClockCard blackClockCard;
    private final PlayerClockCard whiteClockCard;
    private final JButton pauseButton;
    private final JButton resignButton;

    private GameSnapshot latestSnapshot;
    private Position selectedSquare;
    private List<GameAction> selectedLegalActions = Collections.emptyList();
    private boolean skillTargetingMode;

    public MainFrame(GameController controller) {
        super("Chess Legends: Beng Beng");
        this.controller = controller;
        this.controller.setListener(this);

        Image appIcon = ChessTheme.loadAppIcon();
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.shutdown();
                dispose();
                System.exit(0);
            }
        });

        setMinimumSize(new Dimension(1060, 740));
        setSize(new Dimension(1180, 800));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12, 10));
        root.setBackground(ChessTheme.BG_WINDOW);
        root.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));

        // Header bar with brand title, DB status indicator, and working action buttons.
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(ChessTheme.BG_SURFACE);
        topBar.setBorder(ChessTheme.cardBorder());

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandBox.setOpaque(false);
        ImageIcon miniLogo = ChessTheme.loadScaledImage("assets/App-Icon.png", 32, 32);
        if (miniLogo != null) {
            brandBox.add(new JLabel(miniLogo));
        }
        JLabel titleLabel = new JLabel("Chess Legends: Beng Beng");
        titleLabel.setFont(ChessTheme.FONT_TITLE);
        titleLabel.setForeground(ChessTheme.GOLD_PRIMARY);
        brandBox.add(titleLabel);

        dbStatusBadge = new JLabel("Checking MariaDB...");
        dbStatusBadge.setFont(ChessTheme.FONT_SMALL);
        dbStatusBadge.setForeground(ChessTheme.TEXT_SECONDARY);
        brandBox.add(dbStatusBadge);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        JButton newMatchButton = ChessTheme.createPrimaryButton("New Match");
        JButton leaderboardButton = ChessTheme.createSecondaryButton("Leaderboard");
        pauseButton = ChessTheme.createSecondaryButton("Pause");
        resignButton = ChessTheme.createDangerButton("Resign");

        newMatchButton.addActionListener(e -> openMatchLobby());
        leaderboardButton.addActionListener(e -> openLeaderboard());
        pauseButton.addActionListener(e -> controller.togglePause());
        resignButton.addActionListener(e -> controller.resignCurrentMatch());

        toolbar.add(newMatchButton);
        toolbar.add(leaderboardButton);
        toolbar.add(pauseButton);
        toolbar.add(resignButton);

        topBar.add(brandBox, BorderLayout.WEST);
        topBar.add(toolbar, BorderLayout.EAST);

        // Center column: Black player card + Board + White player card + result banner.
        JPanel centerColumn = new JPanel(new BorderLayout(0, 8));
        centerColumn.setOpaque(false);

        blackClockCard = new PlayerClockCard("Black");
        whiteClockCard = new PlayerClockCard("White");

        boardPanel = new BoardPanel();
        boardPanel.setSquareClickListener(this::handleBoardSquareClick);
        boardPanel.setEscapeListener(this::clearSelection);

        matchSummaryBanner = new JLabel(" ", JLabel.CENTER);
        matchSummaryBanner.setFont(ChessTheme.FONT_SUBTITLE);
        matchSummaryBanner.setForeground(ChessTheme.GOLD_PRIMARY);

        JPanel southCenter = new JPanel(new BorderLayout(0, 4));
        southCenter.setOpaque(false);
        southCenter.add(whiteClockCard, BorderLayout.NORTH);
        southCenter.add(matchSummaryBanner, BorderLayout.SOUTH);

        centerColumn.add(blackClockCard, BorderLayout.NORTH);
        centerColumn.add(boardPanel, BorderLayout.CENTER);
        centerColumn.add(southCenter, BorderLayout.SOUTH);

        // Right sidebar: SkillPanel + BattleLogPanel.
        JPanel rightSidebar = new JPanel(new BorderLayout(0, 10));
        rightSidebar.setOpaque(false);
        skillPanel = new SkillPanel();
        skillPanel.setToggleSkillTargetListener(this::toggleSkillTargeting);
        battleLogPanel = new BattleLogPanel();

        rightSidebar.add(skillPanel, BorderLayout.NORTH);
        rightSidebar.add(battleLogPanel, BorderLayout.CENTER);

        root.add(topBar, BorderLayout.NORTH);
        root.add(centerColumn, BorderLayout.CENTER);
        root.add(rightSidebar, BorderLayout.EAST);

        setContentPane(root);
    }

    public void initializeAndStartDefaultMatch() {
        controller.checkDatabaseAvailabilityAsync();
        controller.startMatch(MatchConfig.defaultLocalGuest(TimeControl.NORMAL));
    }

    private void openMatchLobby() {
        MatchLobbyDialog dialog = new MatchLobbyDialog(this, controller, controller.getCurrentConfig());
        dialog.setVisible(true);
        MatchConfig chosen = dialog.getSelectedConfig();
        if (chosen != null) {
            controller.startMatch(chosen);
        }
    }

    private void openLeaderboard() {
        LeaderboardDialog dialog = new LeaderboardDialog(this, controller);
        dialog.setVisible(true);
    }

    private void handleBoardSquareClick(Position clicked) {
        if (latestSnapshot == null) {
            return;
        }
        if (latestSnapshot.getStatus() != MatchStatus.IN_PROGRESS) {
            battleLogPanel.appendEntry("Match is " + latestSnapshot.getStatus().name() + "; start a New Match to play.");
            return;
        }
        if (!controller.isHumanTurn()) {
            battleLogPanel.appendEntry("Wait for the AI turn to finish.");
            return;
        }

        // If a piece is already selected, check if the clicked square executes a legal action.
        if (selectedSquare != null) {
            GameAction matchingAction = findMatchingAction(clicked, skillTargetingMode);
            if (matchingAction != null) {
                clearSelection();
                controller.submitHumanAction(matchingAction);
                return;
            }
        }

        if (clicked.equals(selectedSquare)) {
            clearSelection();
            return;
        }

        ChessPiece clickedPiece = latestSnapshot.getPieceAt(clicked);
        if (clickedPiece == null) {
            clearSelection();
            return;
        }

        selectedSquare = clicked;
        skillTargetingMode = false;
        if (clickedPiece.getOwner() == latestSnapshot.getActiveColor()) {
            selectedLegalActions = controller.getLegalActionsForPiece(clicked);
        } else {
            selectedLegalActions = Collections.emptyList();
        }
        syncSelectionViews();
    }

    private void toggleSkillTargeting() {
        if (selectedSquare == null) {
            return;
        }
        boolean hasSkillActions = selectedLegalActions.stream().anyMatch(GameAction::isSkillAction);
        if (!hasSkillActions) {
            skillTargetingMode = false;
            syncSelectionViews();
            return;
        }
        skillTargetingMode = !skillTargetingMode;
        syncSelectionViews();
    }

    private void clearSelection() {
        selectedSquare = null;
        selectedLegalActions = Collections.emptyList();
        skillTargetingMode = false;
        syncSelectionViews();
    }

    private GameAction findMatchingAction(Position targetSquare, boolean preferSkill) {
        for (GameAction action : selectedLegalActions) {
            if (action.isSkillAction() == preferSkill && action.getTo().equals(targetSquare)) {
                return action;
            }
        }
        return null;
    }

    private void syncSelectionViews() {
        ChessPiece selectedPiece = (latestSnapshot == null || selectedSquare == null)
                ? null
                : latestSnapshot.getPieceAt(selectedSquare);
        boardPanel.updateState(latestSnapshot, selectedSquare, selectedLegalActions, skillTargetingMode);
        skillPanel.updateState(latestSnapshot, selectedPiece, selectedLegalActions, skillTargetingMode);
    }

    @Override
    public void onMatchStarted(MatchConfig config, GameSnapshot initialSnapshot) {
        this.latestSnapshot = initialSnapshot;
        this.selectedSquare = null;
        this.selectedLegalActions = Collections.emptyList();
        this.skillTargetingMode = false;

        battleLogPanel.clearLog();
        matchSummaryBanner.setText(" ");
        whiteClockCard.setSeatInfo(config.whiteSeat());
        blackClockCard.setSeatInfo(config.blackSeat());

        updateControlsForStatus(initialSnapshot);
        battleLogPanel.updateStatus(initialSnapshot);
        syncSelectionViews();
    }

    @Override
    public void onSnapshotUpdated(GameSnapshot snapshot) {
        this.latestSnapshot = snapshot;
        if (selectedSquare != null) {
            ChessPiece selected = snapshot.getPieceAt(selectedSquare);
            if (selected == null || selected.getOwner() != snapshot.getActiveColor()) {
                selectedSquare = null;
                selectedLegalActions = Collections.emptyList();
                skillTargetingMode = false;
            } else {
                selectedLegalActions = controller.getLegalActionsForPiece(selectedSquare);
            }
        }
        updateControlsForStatus(snapshot);
        battleLogPanel.updateStatus(snapshot);
        syncSelectionViews();
    }

    @Override
    public void onClockUpdated(
            long whiteTimeMs,
            long blackTimeMs,
            TimeControl timeControl,
            PlayerColor activeColor) {
        boolean running = latestSnapshot != null && latestSnapshot.getStatus() == MatchStatus.IN_PROGRESS;
        whiteClockCard.updateClock(whiteTimeMs, timeControl, running && activeColor == PlayerColor.WHITE);
        blackClockCard.updateClock(blackTimeMs, timeControl, running && activeColor == PlayerColor.BLACK);
    }

    @Override
    public void onBattleLog(String message) {
        battleLogPanel.appendEntry(message);
    }

    @Override
    public void onAiThinkingChanged(boolean thinking) {
        battleLogPanel.setAiThinking(thinking);
    }

    @Override
    public void onDatabaseStatusChanged(boolean online, String statusMessage) {
        dbStatusBadge.setText(statusMessage);
        dbStatusBadge.setForeground(online ? ChessTheme.SUCCESS : ChessTheme.WARNING);
    }

    @Override
    public void onMatchEnded(GameSnapshot finalSnapshot, String summaryMessage) {
        this.latestSnapshot = finalSnapshot;
        clearSelection();
        updateControlsForStatus(finalSnapshot);
        battleLogPanel.updateStatus(finalSnapshot);
        matchSummaryBanner.setText("Match Over: " + summaryMessage);
    }

    private void updateControlsForStatus(GameSnapshot snapshot) {
        boolean terminal = snapshot.getStatus().isTerminal();
        pauseButton.setEnabled(!terminal);
        resignButton.setEnabled(!terminal);
        pauseButton.setText(snapshot.getStatus() == MatchStatus.PAUSED ? "Resume" : "Pause");
    }

    private static final class PlayerClockCard extends JPanel {
        private final JLabel nameLabel;
        private final JLabel rankLabel;
        private final JLabel clockLabel;

        PlayerClockCard(String defaultTitle) {
            setLayout(new BorderLayout(10, 0));
            setBackground(ChessTheme.BG_SURFACE);
            setBorder(ChessTheme.cardBorder());

            JPanel left = new JPanel(new BorderLayout(0, 2));
            left.setOpaque(false);
            nameLabel = new JLabel(defaultTitle);
            nameLabel.setFont(ChessTheme.FONT_SUBTITLE);
            nameLabel.setForeground(ChessTheme.TEXT_PRIMARY);

            rankLabel = new JLabel("Unranked Guest");
            rankLabel.setFont(ChessTheme.FONT_SMALL);
            rankLabel.setForeground(ChessTheme.TEXT_SECONDARY);

            left.add(nameLabel, BorderLayout.NORTH);
            left.add(rankLabel, BorderLayout.SOUTH);

            clockLabel = new JLabel("10:00");
            clockLabel.setFont(ChessTheme.FONT_MONO_CLOCK);
            clockLabel.setForeground(ChessTheme.TEXT_PRIMARY);

            add(left, BorderLayout.WEST);
            add(clockLabel, BorderLayout.EAST);
        }

        void setSeatInfo(PlayerSeat seat) {
            nameLabel.setText(seat.getDisplayName() + " (" + seat.color().name() + ")");
            rankLabel.setText(seat.getRankBadgeText());
        }

        void updateClock(long remainingMs, TimeControl timeControl, boolean isTurn) {
            clockLabel.setText(ChessTheme.formatClock(remainingMs, timeControl));
            if (remainingMs <= 10_000L && remainingMs > 0L) {
                clockLabel.setForeground(ChessTheme.DANGER);
            } else if (isTurn) {
                clockLabel.setForeground(ChessTheme.GOLD_PRIMARY);
            } else {
                clockLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            }
            setBorder(isTurn ? ChessTheme.goldBorder() : ChessTheme.cardBorder());
        }
    }
}
