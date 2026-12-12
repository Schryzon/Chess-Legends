package chesslegends.ui;

import chesslegends.controller.GameController;
import chesslegends.controller.GameSessionListener;
import chesslegends.controller.MatchConfig;
import chesslegends.controller.PlayerSeat;
import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.ui.dialogs.LeaderboardDialog;
import chesslegends.ui.dialogs.MatchLobbyDialog;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

@SuppressWarnings("serial")
public final class MainFrame extends JFrame implements GameSessionListener {

    private final GameController controller;
    private final BoardPanel boardPanel;
    private final SkillPanel skillPanel;
    private final BattleLogPanel battleLogPanel;
    private final CombatAnnouncerBar announcerBar;
    private final MatchResultOverlay resultOverlay;
    private final SoundEffects soundEffects;

    private final JLabel dbStatusBadge;
    private final JLabel controlHintLabel;
    private final JComboBox<String> quickModeCombo;
    private final JComboBox<AiDifficulty> quickDifficultyCombo;
    private final JComboBox<TimeControl> quickClockCombo;
    private final PlayerClockCard blackClockCard;
    private final PlayerClockCard whiteClockCard;
    private final JButton sfxButton;
    private final JButton pauseButton;
    private final JButton resignButton;

    private GameSnapshot latestSnapshot;
    private Position selectedSquare;
    private List<GameAction> selectedLegalActions = Collections.emptyList();
    private boolean skillTargetingMode;
    private boolean updatingQuickControls;
    private long lastSoundedPly = -1L;

    private Position premoveSelected;
    private Set<Position> premoveTargets = Collections.emptySet();
    private Position queuedPremoveFrom;
    private Position queuedPremoveTo;

    public MainFrame(GameController controller) {
        super("Chess Legends: Beng Beng");
        this.controller = controller;
        this.controller.setListener(this);
        this.soundEffects = new SoundEffects();

        Image appIcon = ChessTheme.loadAppIcon();
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                soundEffects.shutdown();
                controller.shutdown();
                dispose();
                System.exit(0);
            }
        });

        setMinimumSize(new Dimension(1180, 780));
        setSize(new Dimension(1280, 840));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12, 8));
        root.setBackground(ChessTheme.BG_WINDOW);
        root.setBorder(BorderFactory.createEmptyBorder(8, 14, 10, 14));

        // Top HUD: brand + quick Vs AI / difficulty / clock controls + ranked lobby actions.
        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setBackground(ChessTheme.BG_SURFACE);
        topBar.setBorder(ChessTheme.goldBorder());

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brandBox.setOpaque(false);
        ImageIcon miniLogo = ChessTheme.loadScaledImage("assets/App-Icon.png", 30, 30);
        if (miniLogo != null) {
            brandBox.add(new JLabel(miniLogo));
        }
        JLabel titleLabel = new JLabel("Chess Legends");
        titleLabel.setFont(ChessTheme.FONT_TITLE);
        titleLabel.setForeground(ChessTheme.GOLD_PRIMARY);
        brandBox.add(titleLabel);

        dbStatusBadge = new JLabel("Checking MariaDB...");
        dbStatusBadge.setFont(ChessTheme.FONT_SMALL);
        dbStatusBadge.setForeground(ChessTheme.TEXT_SECONDARY);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        toolbar.setOpaque(false);

        quickModeCombo = new JComboBox<>(new String[]{"Vs AI", "Local PvP"});
        quickDifficultyCombo = new JComboBox<>(AiDifficulty.values());
        quickDifficultyCombo.setSelectedItem(AiDifficulty.MEDIUM);
        quickClockCombo = new JComboBox<>(TimeControl.values());
        quickClockCombo.setSelectedItem(TimeControl.NORMAL);
        ChessTheme.styleInteractiveCombo(quickModeCombo);
        ChessTheme.styleInteractiveCombo(quickDifficultyCombo);
        ChessTheme.styleInteractiveCombo(quickClockCombo);

        quickModeCombo.addActionListener(e -> {
            if (updatingQuickControls) {
                return;
            }
            boolean vsAi = "Vs AI".equals(quickModeCombo.getSelectedItem());
            quickDifficultyCombo.setEnabled(vsAi);
            controller.startQuickMatch(
                    vsAi,
                    (AiDifficulty) quickDifficultyCombo.getSelectedItem(),
                    (TimeControl) quickClockCombo.getSelectedItem());
        });

        quickDifficultyCombo.addActionListener(e -> handleQuickDifficultyChanged());

        quickClockCombo.addActionListener(e -> {
            if (updatingQuickControls) {
                return;
            }
            boolean vsAi = "Vs AI".equals(quickModeCombo.getSelectedItem());
            controller.startQuickMatch(
                    vsAi,
                    (AiDifficulty) quickDifficultyCombo.getSelectedItem(),
                    (TimeControl) quickClockCombo.getSelectedItem());
        });

        JButton lobbyButton = ChessTheme.createPrimaryButton("Ranked Lobby");
        JButton leaderboardButton = ChessTheme.createSecondaryButton("Leaderboard");
        sfxButton = ChessTheme.createSecondaryButton("SFX: ON");
        pauseButton = ChessTheme.createSecondaryButton("Pause");
        resignButton = ChessTheme.createDangerButton("Resign");

        lobbyButton.setToolTipText("Configure ranked seats, opponent mode, and clock control.");
        leaderboardButton.setToolTipText("View registered players and ELO standings.");
        sfxButton.setToolTipText("Toggle sound effects.");
        pauseButton.setToolTipText("Pause or resume the active match clock.");
        resignButton.setToolTipText("Resign the current match.");

        lobbyButton.addActionListener(e -> openMatchLobby());
        leaderboardButton.addActionListener(e -> openLeaderboard());
        sfxButton.addActionListener(e -> toggleSoundEffects());
        pauseButton.addActionListener(e -> controller.togglePause());
        resignButton.addActionListener(e -> controller.resignCurrentMatch());

        toolbar.add(hudLabel("Mode:"));
        toolbar.add(quickModeCombo);
        toolbar.add(hudLabel("AI:"));
        toolbar.add(quickDifficultyCombo);
        toolbar.add(hudLabel("Clock:"));
        toolbar.add(quickClockCombo);
        toolbar.add(lobbyButton);
        toolbar.add(leaderboardButton);
        toolbar.add(sfxButton);
        toolbar.add(pauseButton);
        toolbar.add(resignButton);

        topBar.add(brandBox, BorderLayout.WEST);
        topBar.add(dbStatusBadge, BorderLayout.EAST);

        // MLBB-inspired top combat announcer & capture scoreboard bar.
        announcerBar = new CombatAnnouncerBar();

        JPanel headerStack = new JPanel(new BorderLayout(0, 6));
        headerStack.setOpaque(false);
        headerStack.add(topBar, BorderLayout.NORTH);
        JPanel toolbarStack = new JPanel(new BorderLayout(0, 6));
        toolbarStack.setOpaque(false);
        toolbarStack.add(toolbar, BorderLayout.NORTH);
        toolbarStack.add(announcerBar, BorderLayout.SOUTH);
        headerStack.add(toolbarStack, BorderLayout.SOUTH);

        // Center column: Black card + Mythical Board + White card + on-board shortcut hint.
        JPanel centerColumn = new JPanel(new BorderLayout(0, 6));
        centerColumn.setOpaque(false);

        blackClockCard = new PlayerClockCard("Bot (MEDIUM)", PlayerColor.BLACK);
        whiteClockCard = new PlayerClockCard("White", PlayerColor.WHITE);

        boardPanel = new BoardPanel();
        boardPanel.setSquareClickListener(this::handleBoardSquareClick);
        boardPanel.setSkillOrbTriggerListener(this::handleBoardSkillOrbTrigger);
        boardPanel.setPremoveCancelListener(this::clearPremoveState);
        boardPanel.setEscapeListener(this::clearAllSelections);

        controlHintLabel = new JLabel(DEFAULT_CONTROL_HINT, JLabel.CENTER);
        controlHintLabel.setFont(ChessTheme.FONT_SMALL);
        controlHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);

        JPanel southCenter = new JPanel(new BorderLayout(0, 4));
        southCenter.setOpaque(false);
        southCenter.add(whiteClockCard, BorderLayout.NORTH);
        southCenter.add(controlHintLabel, BorderLayout.SOUTH);

        centerColumn.add(blackClockCard, BorderLayout.NORTH);
        centerColumn.add(boardPanel, BorderLayout.CENTER);
        centerColumn.add(southCenter, BorderLayout.SOUTH);

        // Right sidebar: Circular MLBB SkillPanel + BattleLogPanel.
        JPanel rightSidebar = new JPanel(new BorderLayout(0, 10));
        rightSidebar.setOpaque(false);
        skillPanel = new SkillPanel();
        skillPanel.setToggleSkillTargetListener(this::handleBoardSkillOrbTrigger);
        battleLogPanel = new BattleLogPanel();

        rightSidebar.add(skillPanel, BorderLayout.NORTH);
        rightSidebar.add(battleLogPanel, BorderLayout.CENTER);

        root.add(headerStack, BorderLayout.NORTH);
        root.add(centerColumn, BorderLayout.CENTER);
        root.add(rightSidebar, BorderLayout.EAST);

        setContentPane(root);

        resultOverlay = new MatchResultOverlay();
        resultOverlay.setVisible(false);
        setGlassPane(resultOverlay);
    }

    private static final String DEFAULT_CONTROL_HINT =
            "Left-click: Move / Premove on AI turn  |  Skill Orb / Right-click / [Q]: Cast Skill  |  [Esc]: Cancel";

    public void initializeAndStartDefaultMatch() {
        controller.checkDatabaseAvailabilityAsync();
        controller.startQuickMatch(true, AiDifficulty.MEDIUM, TimeControl.NORMAL);
    }

    private void handleQuickDifficultyChanged() {
        if (updatingQuickControls) {
            return;
        }
        AiDifficulty chosen = (AiDifficulty) quickDifficultyCombo.getSelectedItem();
        if (chosen == null) {
            return;
        }
        if (controller.getCurrentConfig() != null && controller.getCurrentConfig().isVsAi()) {
            controller.setLiveAiDifficulty(chosen);
            blackClockCard.setSeatInfo(PlayerSeat.ai(PlayerColor.BLACK, chosen));
            announcerBar.setHeadline("AI DIFFICULTY: " + chosen.name() + " (DEPTH " + chosen.getMaxDepth() + ")",
                    ChessTheme.GOLD_PRIMARY);
        } else {
            controller.startQuickMatch(true, chosen, (TimeControl) quickClockCombo.getSelectedItem());
        }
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
            battleLogPanel.appendEntry("Match is " + latestSnapshot.getStatus().name() + "; start a new match.");
            return;
        }
        if (!controller.isHumanTurn()) {
            handlePremoveBoardClick(clicked);
            return;
        }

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

    // Casts self-only skills immediately on 1 click, or toggles cyan target squares on-board.
    private void handleBoardSkillOrbTrigger() {
        if (selectedSquare == null || latestSnapshot == null || !controller.isHumanTurn()) {
            return;
        }
        List<GameAction> skillActions = selectedLegalActions.stream()
                .filter(GameAction::isSkillAction)
                .toList();
        if (skillActions.isEmpty()) {
            skillTargetingMode = false;
            syncSelectionViews();
            return;
        }
        if (skillActions.size() == 1 && skillActions.get(0).getTo().equals(selectedSquare)) {
            GameAction instantSelfSkill = skillActions.get(0);
            clearSelection();
            controller.submitHumanAction(instantSelfSkill);
            return;
        }
        skillTargetingMode = !skillTargetingMode;
        syncSelectionViews();
    }

    private void handlePremoveBoardClick(Position clicked) {
        MatchConfig cfg = controller.getCurrentConfig();
        if (cfg == null || !cfg.isVsAi() || latestSnapshot == null) {
            return;
        }
        ChessPiece clickedPiece = latestSnapshot.getPieceAt(clicked);

        // Clicking a valid premove destination queues the premove immediately.
        if (premoveSelected != null
                && premoveTargets.contains(clicked)
                && (clickedPiece == null || clickedPiece.getOwner() != PlayerColor.WHITE)) {
            queuedPremoveFrom = premoveSelected;
            queuedPremoveTo = clicked;
            premoveSelected = null;
            premoveTargets = Collections.emptySet();
            syncSelectionViews();
            return;
        }

        // Clicking the same selected premove piece toggles selection off.
        if (clicked.equals(premoveSelected)) {
            clearPremoveState();
            return;
        }

        // Clicking any White piece selects it to queue a premove while AI thinks.
        if (clickedPiece != null && clickedPiece.getOwner() == PlayerColor.WHITE) {
            queuedPremoveFrom = null;
            queuedPremoveTo = null;
            premoveSelected = clicked;
            premoveTargets = computePremoveTargets(latestSnapshot, clickedPiece);
            syncSelectionViews();
            return;
        }

        clearPremoveState();
    }

    private void clearPremoveState() {
        premoveSelected = null;
        premoveTargets = Collections.emptySet();
        queuedPremoveFrom = null;
        queuedPremoveTo = null;
        syncSelectionViews();
    }

    private void clearAllSelections() {
        selectedSquare = null;
        selectedLegalActions = Collections.emptyList();
        skillTargetingMode = false;
        premoveSelected = null;
        premoveTargets = Collections.emptySet();
        queuedPremoveFrom = null;
        queuedPremoveTo = null;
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
        boolean humanTurn = controller.isHumanTurn();
        boardPanel.updateState(
                latestSnapshot,
                selectedSquare,
                selectedLegalActions,
                skillTargetingMode,
                premoveSelected,
                premoveTargets,
                queuedPremoveFrom,
                queuedPremoveTo,
                humanTurn);
        skillPanel.updateState(latestSnapshot, selectedPiece, selectedLegalActions, skillTargetingMode);

        if (queuedPremoveFrom != null && queuedPremoveTo != null) {
            controlHintLabel.setText("Premove queued: " + queuedPremoveFrom.toAlgebraic()
                    + " -> " + queuedPremoveTo.toAlgebraic() + "  |  Right-click or [Esc] to cancel");
            controlHintLabel.setForeground(ChessTheme.PREMOVE_TARGET_TINT);
        } else {
            controlHintLabel.setText(DEFAULT_CONTROL_HINT);
            controlHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        }
    }

    // Standard chess premove geometry for White (allows pre-queuing potential captures while AI thinks).
    private static Set<Position> computePremoveTargets(GameSnapshot snapshot, ChessPiece piece) {
        Set<Position> targets = new HashSet<>();
        int r = piece.getPosition().row();
        int c = piece.getPosition().col();
        switch (piece.getPieceType()) {
            case PAWN -> {
                addIfValidPremoveTarget(snapshot, targets, r - 1, c);
                addIfValidPremoveTarget(snapshot, targets, r - 1, c - 1);
                addIfValidPremoveTarget(snapshot, targets, r - 1, c + 1);
                if (r == 6) {
                    addIfValidPremoveTarget(snapshot, targets, r - 2, c);
                }
            }
            case KNIGHT -> {
                int[][] jumps = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
                for (int[] d : jumps) {
                    addIfValidPremoveTarget(snapshot, targets, r + d[0], c + d[1]);
                }
            }
            case BISHOP -> addSlidingPremoveRays(snapshot, targets, r, c,
                    new int[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}});
            case ROOK -> addSlidingPremoveRays(snapshot, targets, r, c,
                    new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}});
            case QUEEN -> addSlidingPremoveRays(snapshot, targets, r, c,
                    new int[][]{{-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}});
            case KING -> {
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr != 0 || dc != 0) {
                            addIfValidPremoveTarget(snapshot, targets, r + dr, c + dc);
                        }
                    }
                }
                if (!piece.hasMoved() && r == 7 && c == 4) {
                    addIfValidPremoveTarget(snapshot, targets, 7, 6);
                    addIfValidPremoveTarget(snapshot, targets, 7, 2);
                }
            }
        }
        return targets;
    }

    private static void addSlidingPremoveRays(
            GameSnapshot snapshot,
            Set<Position> targets,
            int r,
            int c,
            int[][] dirs) {
        for (int[] d : dirs) {
            int nr = r + d[0];
            int nc = c + d[1];
            while (nr >= 0 && nr < Position.BOARD_SIZE && nc >= 0 && nc < Position.BOARD_SIZE) {
                addIfValidPremoveTarget(snapshot, targets, nr, nc);
                nr += d[0];
                nc += d[1];
            }
        }
    }

    private static void addIfValidPremoveTarget(GameSnapshot snapshot, Set<Position> targets, int row, int col) {
        if (row < 0 || row >= Position.BOARD_SIZE || col < 0 || col >= Position.BOARD_SIZE) {
            return;
        }
        Position pos = new Position(row, col);
        ChessPiece occupant = snapshot.getPieceAt(pos);
        if (occupant != null && occupant.getOwner() == PlayerColor.WHITE) {
            return;
        }
        targets.add(pos);
    }

    private void syncQuickHudControls(MatchConfig config) {
        updatingQuickControls = true;
        try {
            quickModeCombo.setSelectedItem(config.isVsAi() ? "Vs AI" : "Local PvP");
            quickDifficultyCombo.setEnabled(config.isVsAi());
            if (config.isVsAi()) {
                quickDifficultyCombo.setSelectedItem(config.aiDifficulty());
            }
            quickClockCombo.setSelectedItem(config.timeControl());
        } finally {
            updatingQuickControls = false;
        }
    }

    @Override
    public void onMatchStarted(MatchConfig config, GameSnapshot initialSnapshot) {
        resultOverlay.hideOverlay();
        this.latestSnapshot = initialSnapshot;
        this.lastSoundedPly = initialSnapshot.getCurrentPly();
        this.selectedSquare = null;
        this.selectedLegalActions = Collections.emptyList();
        this.skillTargetingMode = false;
        this.premoveSelected = null;
        this.premoveTargets = Collections.emptySet();
        this.queuedPremoveFrom = null;
        this.queuedPremoveTo = null;

        syncQuickHudControls(config);
        battleLogPanel.clearLog();
        whiteClockCard.setSeatInfo(config.whiteSeat());
        blackClockCard.setSeatInfo(config.blackSeat());

        String banner = config.isVsAi()
                ? "VS AI (" + config.aiDifficulty().name() + ")  |  OPENING WARMUP 0/6"
                : "LOCAL PVP  |  OPENING WARMUP 0/6";
        announcerBar.updateScoreboard(0, 0, 0);
        announcerBar.setHeadline(banner, ChessTheme.GOLD_PRIMARY);
        updateCapturedMaterialFromSnapshot(initialSnapshot);

        updateControlsForStatus(initialSnapshot);
        battleLogPanel.updateStatus(initialSnapshot);
        syncSelectionViews();
        soundEffects.play(SoundEffects.Cue.NOTIFY);
    }

    @Override
    public void onSnapshotUpdated(GameSnapshot snapshot) {
        this.latestSnapshot = snapshot;
        playSoundIfPlyAdvanced(snapshot);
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
        updateAnnouncerFromSnapshot(snapshot);
        updateCapturedMaterialFromSnapshot(snapshot);
        updateControlsForStatus(snapshot);
        battleLogPanel.updateStatus(snapshot);
        syncSelectionViews();

        if (queuedPremoveFrom != null && queuedPremoveTo != null) {
            if (snapshot.getStatus() != MatchStatus.IN_PROGRESS) {
                clearPremoveState();
            } else if (controller.isHumanTurn()) {
                Position from = queuedPremoveFrom;
                Position to = queuedPremoveTo;
                clearPremoveState();
                SwingUtilities.invokeLater(() -> tryExecuteQueuedPremove(from, to));
            }
        }
    }

    private void tryExecuteQueuedPremove(Position from, Position to) {
        if (!controller.isHumanTurn()) {
            return;
        }
        List<GameAction> legal = controller.getLegalActionsForPiece(from);
        for (GameAction action : legal) {
            if (!action.isSkillAction() && action.getTo().equals(to)) {
                clearSelection();
                controller.submitHumanAction(action);
                return;
            }
        }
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
        clearAllSelections();
        updateCapturedMaterialFromSnapshot(finalSnapshot);
        updateControlsForStatus(finalSnapshot);
        battleLogPanel.updateStatus(finalSnapshot);
        announcerBar.setHeadline("MATCH ENDED: " + summaryMessage.toUpperCase(), ChessTheme.GOLD_HOVER);

        MatchConfig cfg = controller.getCurrentConfig();
        boolean vsAi = cfg != null && cfg.isVsAi();
        MatchResultOverlay.BannerVariant variant;
        String bannerTitle;
        if (finalSnapshot.getStatus() == MatchStatus.WHITE_WIN) {
            variant = MatchResultOverlay.BannerVariant.VICTORY;
            bannerTitle = vsAi ? "VICTORY" : "WHITE VICTORY";
        } else if (finalSnapshot.getStatus() == MatchStatus.BLACK_WIN) {
            variant = vsAi ? MatchResultOverlay.BannerVariant.DEFEAT : MatchResultOverlay.BannerVariant.VICTORY;
            bannerTitle = vsAi ? "DEFEAT" : "BLACK VICTORY";
        } else {
            variant = MatchResultOverlay.BannerVariant.DRAW;
            bannerTitle = "DRAW";
        }
        resultOverlay.showResult(variant, bannerTitle, summaryMessage, this::startRematch, null);
        soundEffects.play(SoundEffects.Cue.NOTIFY);
    }

    @Override
    public void onSeatsUpdated(MatchConfig config) {
        if (config != null) {
            whiteClockCard.setSeatInfo(config.whiteSeat());
            blackClockCard.setSeatInfo(config.blackSeat());
        }
    }

    private void toggleSoundEffects() {
        boolean nextMuted = !soundEffects.isMuted();
        soundEffects.setMuted(nextMuted);
        sfxButton.setText(nextMuted ? "SFX: OFF" : "SFX: ON");
        if (!nextMuted) {
            soundEffects.play(SoundEffects.Cue.NOTIFY);
        }
    }

    private void playSoundIfPlyAdvanced(GameSnapshot snapshot) {
        long ply = snapshot.getCurrentPly();
        if (ply <= lastSoundedPly || snapshot.getMoveHistory().isEmpty()) {
            return;
        }
        lastSoundedPly = ply;
        RecordedMove last = snapshot.getMoveHistory().get(snapshot.getMoveHistory().size() - 1);
        if (last.skillAction()) {
            boolean movementSkill = last.pieceType() == PieceType.PAWN || last.pieceType() == PieceType.QUEEN;
            soundEffects.play(movementSkill ? SoundEffects.Cue.MOVE : SoundEffects.Cue.NOTIFY);
        } else if (last.capturedPiece() != null) {
            soundEffects.play(SoundEffects.Cue.CAPTURE);
        } else {
            soundEffects.play(SoundEffects.Cue.MOVE);
        }
        if (snapshot.getStatus() == MatchStatus.IN_PROGRESS && snapshot.isActiveKingInCheck()) {
            soundEffects.play(SoundEffects.Cue.NOTIFY);
        }
    }

    private void startRematch() {
        MatchConfig cfg = controller.getCurrentConfig();
        if (cfg != null) {
            controller.startMatch(cfg);
            return;
        }
        controller.startQuickMatch(true, AiDifficulty.MEDIUM, TimeControl.NORMAL);
    }

    private void updateAnnouncerFromSnapshot(GameSnapshot snapshot) {
        int whiteKills = 0;
        int blackKills = 0;
        for (RecordedMove move : snapshot.getMoveHistory()) {
            if (move.capturedPiece() != null) {
                if (move.getActorColor() == PlayerColor.WHITE) {
                    whiteKills++;
                } else {
                    blackKills++;
                }
            }
        }
        announcerBar.updateScoreboard(whiteKills, blackKills, snapshot.getCurrentPly());

        if (snapshot.getStatus().isTerminal()) {
            return;
        }
        if (snapshot.isActiveKingInCheck()) {
            announcerBar.setHeadline("CHECK! " + snapshot.getActiveColor().name() + " KING UNDER ATTACK",
                    ChessTheme.DANGER);
            return;
        }
        List<RecordedMove> history = snapshot.getMoveHistory();
        if (!history.isEmpty()) {
            RecordedMove last = history.get(history.size() - 1);
            if (last.skillAction()) {
                announcerBar.setHeadline(snapshot.getLastEventSummary().toUpperCase(), ChessTheme.MLBB_CYAN);
                return;
            }
            if (last.capturedPiece() != null) {
                announcerBar.setHeadline(
                        last.getActorColor().name() + " " + last.pieceType().name()
                                + " HAS SLAIN " + last.capturedPiece().name() + "!",
                        ChessTheme.GOLD_HOVER);
                return;
            }
        }
        if (snapshot.getCurrentPly() == 6L) {
            announcerBar.setHeadline("ALL SIGNATURE SKILLS UNLOCKED!", ChessTheme.SUCCESS);
            return;
        }
        if (!snapshot.isSkillsUnlocked()) {
            announcerBar.setHeadline("OPENING WARMUP " + snapshot.getCurrentPly() + "/6  |  "
                    + snapshot.getActiveColor().name() + " TO MOVE", ChessTheme.WARNING);
            return;
        }
        announcerBar.setHeadline(snapshot.getActiveColor().name() + " TO MOVE  |  PLY " + snapshot.getCurrentPly(),
                ChessTheme.TEXT_PRIMARY);
    }

    private void updateCapturedMaterialFromSnapshot(GameSnapshot snapshot) {
        List<PieceType> capturedByWhite = new ArrayList<>();
        List<PieceType> capturedByBlack = new ArrayList<>();
        for (RecordedMove move : snapshot.getMoveHistory()) {
            PieceType captured = move.capturedPiece();
            if (captured == null) {
                continue;
            }
            if (move.getActorColor() == PlayerColor.WHITE) {
                capturedByWhite.add(captured);
            } else {
                capturedByBlack.add(captured);
            }
        }
        int whiteMaterial = sumBoardMaterialPoints(snapshot.getPieces(PlayerColor.WHITE));
        int blackMaterial = sumBoardMaterialPoints(snapshot.getPieces(PlayerColor.BLACK));
        int diff = whiteMaterial - blackMaterial;
        whiteClockCard.updateCapturedMaterial(capturedByWhite, Math.max(0, diff));
        blackClockCard.updateCapturedMaterial(capturedByBlack, Math.max(0, -diff));
    }

    private static int sumBoardMaterialPoints(List<ChessPiece> pieces) {
        int total = 0;
        for (ChessPiece piece : pieces) {
            total += switch (piece.getPieceType()) {
                case PAWN -> 1;
                case KNIGHT, BISHOP -> 3;
                case ROOK -> 5;
                case QUEEN -> 9;
                case KING -> 0;
            };
        }
        return total;
    }

    private void updateControlsForStatus(GameSnapshot snapshot) {
        boolean terminal = snapshot.getStatus().isTerminal();
        pauseButton.setEnabled(!terminal);
        resignButton.setEnabled(!terminal);
        pauseButton.setText(snapshot.getStatus() == MatchStatus.PAUSED ? "Resume" : "Pause");
    }

    private static JLabel hudLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ChessTheme.FONT_SMALL);
        lbl.setForeground(ChessTheme.TEXT_SECONDARY);
        return lbl;
    }

    // Top MLBB-inspired kill scoreboard + steel-and-gold announcer banner.
    @SuppressWarnings("serial")
    private static final class CombatAnnouncerBar extends JPanel {
        private int whiteKills;
        private int blackKills;
        private long plyCount;
        private String headline = "READY FOR BATTLE";
        private Color headlineAccent = ChessTheme.GOLD_PRIMARY;

        CombatAnnouncerBar() {
            setPreferredSize(new Dimension(700, 42));
            setOpaque(false);
        }

        void updateScoreboard(int whiteKills, int blackKills, long plyCount) {
            this.whiteKills = whiteKills;
            this.blackKills = blackKills;
            this.plyCount = plyCount;
            repaint();
        }

        void setHeadline(String headline, Color accent) {
            this.headline = headline == null ? "" : headline;
            this.headlineAccent = accent == null ? ChessTheme.GOLD_PRIMARY : accent;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // Center trapezoid steel banner flanked by gold trim
                int inset = 22;
                Path2D banner = new Path2D.Double();
                banner.moveTo(inset, 2);
                banner.lineTo(w - inset, 2);
                banner.lineTo(w - 6, h - 3);
                banner.lineTo(6, h - 3);
                banner.closePath();

                g2.setPaint(new LinearGradientPaint(
                        0, 0, w, 0,
                        new float[]{0f, 0.25f, 0.5f, 0.75f, 1f},
                        new Color[]{
                            new Color(18, 42, 76),
                            ChessTheme.BG_SURFACE,
                            new Color(26, 46, 78),
                            ChessTheme.BG_SURFACE,
                            new Color(62, 24, 34)
                        }));
                g2.fill(banner);

                g2.setColor(ChessTheme.GOLD_MUTED);
                g2.setStroke(new BasicStroke(1.8f));
                g2.draw(banner);

                // Score badges left (White) & right (Black)
                g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
                g2.setColor(ChessTheme.MLBB_CYAN);
                g2.drawString("WHITE SLAIN: " + whiteKills, 30, 26);

                String rightScore = "BLACK SLAIN: " + blackKills + "   |   PLY " + plyCount;
                FontMetrics fmRight = g2.getFontMetrics();
                g2.setColor(ChessTheme.WARNING);
                g2.drawString(rightScore, w - fmRight.stringWidth(rightScore) - 30, 26);

                // Center announcer text
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(headlineAccent);
                g2.drawString(headline, (w - fm.stringWidth(headline)) / 2, 26);
            } finally {
                g2.dispose();
            }
        }
    }

    @SuppressWarnings("serial")
    private static final class PlayerClockCard extends JPanel {
        private final JLabel nameLabel;
        private final JLabel rankLabel;
        private final CapturedPiecesStrip capturedStrip;
        private final JLabel clockLabel;

        PlayerClockCard(String defaultTitle, PlayerColor cardColor) {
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

            capturedStrip = new CapturedPiecesStrip(cardColor.opponent());

            clockLabel = new JLabel("10:00");
            clockLabel.setFont(ChessTheme.FONT_MONO_CLOCK);
            clockLabel.setForeground(ChessTheme.TEXT_PRIMARY);

            add(left, BorderLayout.WEST);
            add(capturedStrip, BorderLayout.CENTER);
            add(clockLabel, BorderLayout.EAST);
        }

        void setSeatInfo(PlayerSeat seat) {
            String display = seat.getDisplayName();
            String colorSuffix = "(" + seat.color().name() + ")";
            nameLabel.setText(display.endsWith(colorSuffix) ? display : display + " " + colorSuffix);
            rankLabel.setText(seat.getRankBadgeText());
        }

        void updateCapturedMaterial(List<PieceType> capturedPieces, int materialLead) {
            capturedStrip.updateMaterial(capturedPieces, materialLead);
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
