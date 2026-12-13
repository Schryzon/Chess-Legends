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
import chesslegends.domain.rules.EloOutcome;
import chesslegends.ui.dialogs.LeaderboardDialog;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.Rectangle;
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

    private static final String CARD_MODE = "MODE";
    private static final String CARD_AI_SETUP = "AI_SETUP";
    private static final String CARD_PVP_SETUP = "PVP_SETUP";
    private static final String CARD_TIME = "TIME";
    private static final String CARD_ARENA = "ARENA";

    private static final String DEFAULT_CONTROL_HINT = "Click: Move / Premove  |  Orb / Right-Click / [Q]: Skill  |  [Esc]: Cancel";

    private final GameController controller;
    private final CardLayout stageLayout;
    private final ArenaBackdropPanel rootBackdrop;

    private final ModeSelectionPanel modePanel;
    private final MatchSetupPanel aiSetupPanel;
    private final MatchSetupPanel pvpSetupPanel;
    private final TimeControlPanel timeControlPanel;

    private final BoardPanel boardPanel;
    private final SkillPanel skillPanel;
    private final BattleLogPanel battleLogPanel;
    private final CombatAnnouncerBar announcerBar;
    private final MatchResultOverlay resultOverlay;
    private final SoundEffects soundEffects;

    private final JLabel dbStatusBadge;
    private final JLabel controlHintLabel;
    private final JLabel arenaDifficultyLabel;
    private final JComboBox<AiDifficulty> liveDifficultyCombo;
    private final HeroSeatCard whiteHeroCard;
    private final HeroSeatCard blackHeroCard;
    private final HeroSeatCard.PolygonalClockBadge whiteClockBadge;
    private final HeroSeatCard.PolygonalClockBadge blackClockBadge;
    private final JButton sfxButton;
    private final JButton pauseButton;
    private final JButton resignButton;

    private GameSnapshot latestSnapshot;
    private Position selectedSquare;
    private List<GameAction> selectedLegalActions = Collections.emptyList();
    private boolean skillTargetingMode;
    private boolean updatingHudControls;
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

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int initialW = Math.min(1260, Math.max(960, screen.width - 24));
        int initialH = Math.min(760, Math.max(640, screen.height - 24));
        setMinimumSize(new Dimension(960, 640));
        setSize(new Dimension(initialW, initialH));
        setLocationRelativeTo(null);

        stageLayout = new CardLayout();
        rootBackdrop = new ArenaBackdropPanel(stageLayout);

        modePanel = new ModeSelectionPanel(this::openLeaderboard, this::toggleSoundEffects, null);
        aiSetupPanel = new MatchSetupPanel(controller, this::openLeaderboard, true);
        pvpSetupPanel = new MatchSetupPanel(controller, this::openLeaderboard, false);
        timeControlPanel = new TimeControlPanel();

        modePanel.setOnContinueToSetup(vsAi -> {
            MatchSetupPanel selectedPanel = vsAi ? aiSetupPanel : pvpSetupPanel;
            stageLayout.show(rootBackdrop, vsAi ? CARD_AI_SETUP : CARD_PVP_SETUP);
            selectedPanel.enterSetup(controller.getCurrentConfig());
        });
        aiSetupPanel.setOnBackToMode(() -> stageLayout.show(rootBackdrop, CARD_MODE));
        pvpSetupPanel.setOnBackToMode(() -> stageLayout.show(rootBackdrop, CARD_MODE));
        aiSetupPanel.setOnContinueToTime(config -> showTimeControl(config, CARD_AI_SETUP));
        pvpSetupPanel.setOnContinueToTime(config -> showTimeControl(config, CARD_PVP_SETUP));
        timeControlPanel.setOnStartMatch(controller::startMatch);

        // Initialize Arena components
        dbStatusBadge = ChessTheme.createConnectionBadge();

        arenaDifficultyLabel = hudLabel("AI:");
        liveDifficultyCombo = new JComboBox<>(AiDifficulty.values());
        liveDifficultyCombo.setSelectedItem(AiDifficulty.MEDIUM);
        ChessTheme.styleInteractiveCombo(liveDifficultyCombo);
        liveDifficultyCombo.addActionListener(e -> handleLiveDifficultyChanged());

        sfxButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.VOLUME_ON, 18, ChessTheme.TEXT_PRIMARY),
                "Sound Effects: ON",
                false);
        pauseButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.PAUSE, 18, ChessTheme.TEXT_PRIMARY),
                "Pause Match",
                false);
        resignButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.FLAG, 18, ChessTheme.TEXT_PRIMARY),
                "Resign Match",
                true);

        JButton menuButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.ARROW_BACK, 18, ChessTheme.TEXT_PRIMARY),
                "Change Mode",
                false);
        JButton leaderboardButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.LEADERBOARD, 18, ChessTheme.GOLD_PRIMARY),
                "Leaderboard",
                false);

        menuButton.addActionListener(e -> returnToModeSelection());
        leaderboardButton.addActionListener(e -> openLeaderboard());
        sfxButton.addActionListener(e -> toggleSoundEffects());
        pauseButton.addActionListener(e -> controller.togglePause());
        resignButton.addActionListener(e -> controller.resignCurrentMatch());

        announcerBar = new CombatAnnouncerBar();

        whiteHeroCard = new HeroSeatCard(PlayerColor.WHITE);
        blackHeroCard = new HeroSeatCard(PlayerColor.BLACK);
        whiteClockBadge = new HeroSeatCard.PolygonalClockBadge(PlayerColor.WHITE);
        blackClockBadge = new HeroSeatCard.PolygonalClockBadge(PlayerColor.BLACK);

        boardPanel = new BoardPanel();
        boardPanel.setSquareClickListener(this::handleBoardSquareClick);
        boardPanel.setSkillOrbTriggerListener(this::handleBoardSkillOrbTrigger);
        boardPanel.setPremoveCancelListener(this::clearPremoveState);
        boardPanel.setEscapeListener(this::clearAllSelections);

        skillPanel = new SkillPanel();
        skillPanel.setToggleSkillTargetListener(this::handleBoardSkillOrbTrigger);
        battleLogPanel = new BattleLogPanel();

        controlHintLabel = new JLabel(DEFAULT_CONTROL_HINT, JLabel.CENTER);
        controlHintLabel.setFont(ChessTheme.FONT_SMALL);
        controlHintLabel.setForeground(ChessTheme.TEXT_SECONDARY);

        JPanel arenaPanel = buildArenaPanel(menuButton, leaderboardButton);

        rootBackdrop.add(modePanel, CARD_MODE);
        rootBackdrop.add(aiSetupPanel, CARD_AI_SETUP);
        rootBackdrop.add(pvpSetupPanel, CARD_PVP_SETUP);
        rootBackdrop.add(timeControlPanel, CARD_TIME);
        rootBackdrop.add(arenaPanel, CARD_ARENA);

        setContentPane(rootBackdrop);

        resultOverlay = new MatchResultOverlay();
        resultOverlay.setVisible(false);
        setGlassPane(resultOverlay);

        stageLayout.show(rootBackdrop, CARD_MODE);
    }

    private void showTimeControl(MatchConfig config, String returnCard) {
        timeControlPanel.enterTimeControl(config);
        timeControlPanel.setOnBack(() -> stageLayout.show(rootBackdrop, returnCard));
        stageLayout.show(rootBackdrop, CARD_TIME);
    }

    private JPanel buildArenaPanel(JButton menuButton, JButton leaderboardButton) {
        JPanel arena = new JPanel(new BorderLayout(10, 8));
        arena.setOpaque(false);
        arena.setBorder(BorderFactory.createEmptyBorder(8, 12, 10, 12));

        // Top HUD bar + combat announcer strip
        JPanel topBar = new JPanel(new BorderLayout(8, 0));
        topBar.setOpaque(false);

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brandBox.setOpaque(false);
        ImageIcon miniLogo = ChessTheme.loadScaledImage("assets/App-Icon.png", 28, 28);
        if (miniLogo != null) {
            brandBox.add(new JLabel(miniLogo));
        }
        JLabel titleLabel = new JLabel("CHESS LEGENDS");
        titleLabel.setFont(ChessTheme.FONT_TITLE);
        titleLabel.setForeground(ChessTheme.GOLD_PRIMARY);
        brandBox.add(titleLabel);
        JLabel battleTitleLabel = new JLabel("BATTLE ARENA");
        battleTitleLabel.setFont(ChessTheme.FONT_SMALL);
        battleTitleLabel.setForeground(ChessTheme.GOLD_HOVER);
        battleTitleLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChessTheme.GOLD_MUTED),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        battleTitleLabel.getAccessibleContext().setAccessibleName("Battle Arena");
        brandBox.add(battleTitleLabel);
        brandBox.add(dbStatusBadge);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        toolbar.setOpaque(false);
        toolbar.add(arenaDifficultyLabel);
        toolbar.add(liveDifficultyCombo);
        toolbar.add(menuButton);
        toolbar.add(leaderboardButton);
        toolbar.add(sfxButton);
        toolbar.add(pauseButton);
        toolbar.add(resignButton);

        topBar.add(brandBox, BorderLayout.WEST);
        topBar.add(toolbar, BorderLayout.EAST);

        JPanel headerStack = new JPanel(new BorderLayout(0, 6));
        headerStack.setOpaque(false);
        headerStack.add(topBar, BorderLayout.NORTH);
        headerStack.add(announcerBar, BorderLayout.SOUTH);

        JPanel leftWing = new JPanel(new BorderLayout(0, 8));
        leftWing.setOpaque(false);
        leftWing.setPreferredSize(new Dimension(256, 520));
        leftWing.setMinimumSize(new Dimension(224, 420));

        JPanel leftClockWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftClockWrap.setOpaque(false);
        leftClockWrap.add(whiteClockBadge);

        leftWing.add(whiteHeroCard, BorderLayout.NORTH);
        leftWing.add(skillPanel, BorderLayout.CENTER);
        leftWing.add(leftClockWrap, BorderLayout.SOUTH);

        JPanel centerStage = new JPanel(new BorderLayout(0, 4));
        centerStage.setOpaque(false);
        centerStage.add(boardPanel, BorderLayout.CENTER);
        centerStage.add(controlHintLabel, BorderLayout.SOUTH);

        JPanel rightWing = new JPanel(new BorderLayout(0, 8));
        rightWing.setOpaque(false);
        rightWing.setPreferredSize(new Dimension(256, 520));
        rightWing.setMinimumSize(new Dimension(224, 420));

        JPanel rightClockWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightClockWrap.setOpaque(false);
        rightClockWrap.add(blackClockBadge);

        rightWing.add(blackHeroCard, BorderLayout.NORTH);
        rightWing.add(battleLogPanel, BorderLayout.CENTER);
        rightWing.add(rightClockWrap, BorderLayout.SOUTH);

        arena.add(headerStack, BorderLayout.NORTH);
        arena.add(leftWing, BorderLayout.WEST);
        arena.add(centerStage, BorderLayout.CENTER);
        arena.add(rightWing, BorderLayout.EAST);

        return arena;
    }

    public void initializeAndStartDefaultMatch() {
        controller.checkDatabaseAvailabilityAsync();
        stageLayout.show(rootBackdrop, CARD_MODE);
    }

    private void returnToModeSelection() {
        resultOverlay.hideOverlay();
        controller.shutdown();
        clearAllSelections();
        controller.checkDatabaseAvailabilityAsync();
        stageLayout.show(rootBackdrop, CARD_MODE);
    }

    private void handleLiveDifficultyChanged() {
        if (updatingHudControls) {
            return;
        }
        AiDifficulty chosen = (AiDifficulty) liveDifficultyCombo.getSelectedItem();
        if (chosen == null) {
            return;
        }
        if (controller.getCurrentConfig() != null && controller.getCurrentConfig().isVsAi()) {
            controller.setLiveAiDifficulty(chosen);
            MatchConfig updatedCfg = controller.getCurrentConfig();
            if (updatedCfg.whiteSeat().ai()) {
                whiteHeroCard.setSeatInfo(updatedCfg.whiteSeat());
            } else {
                blackHeroCard.setSeatInfo(updatedCfg.blackSeat());
            }
            announcerBar.setHeadline(
                    "AI DIFFICULTY: " + chosen.name() + " (DEPTH " + chosen.getMaxDepth() + ")",
                    ChessTheme.GOLD_PRIMARY);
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

    // Casts self-only skills immediately on 1 click, or toggles cyan target squares
    // on-board.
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
        PlayerColor humanColor = cfg.getHumanColorInVsAi();
        ChessPiece clickedPiece = latestSnapshot.getPieceAt(clicked);

        if (premoveSelected != null
                && premoveTargets.contains(clicked)
                && (clickedPiece == null || clickedPiece.getOwner() != humanColor)) {
            queuedPremoveFrom = premoveSelected;
            queuedPremoveTo = clicked;
            premoveSelected = null;
            premoveTargets = Collections.emptySet();
            syncSelectionViews();
            return;
        }

        if (clicked.equals(premoveSelected)) {
            clearPremoveState();
            return;
        }

        if (clickedPiece != null && clickedPiece.getOwner() == humanColor) {
            queuedPremoveFrom = null;
            queuedPremoveTo = null;
            premoveSelected = clicked;
            premoveTargets = computePremoveTargets(latestSnapshot, clickedPiece, humanColor);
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

    private static Set<Position> computePremoveTargets(GameSnapshot snapshot, ChessPiece piece, PlayerColor owner) {
        Set<Position> targets = new HashSet<>();
        int r = piece.getPosition().row();
        int c = piece.getPosition().col();
        int pawnDir = owner == PlayerColor.WHITE ? -1 : 1;
        int pawnStartRow = owner == PlayerColor.WHITE ? 6 : 1;
        int homeRank = owner == PlayerColor.WHITE ? 7 : 0;
        switch (piece.getPieceType()) {
            case PAWN -> {
                addIfValidPremoveTarget(snapshot, targets, r + pawnDir, c, owner);
                addIfValidPremoveTarget(snapshot, targets, r + pawnDir, c - 1, owner);
                addIfValidPremoveTarget(snapshot, targets, r + pawnDir, c + 1, owner);
                if (r == pawnStartRow) {
                    addIfValidPremoveTarget(snapshot, targets, r + pawnDir * 2, c, owner);
                }
            }
            case KNIGHT -> {
                int[][] jumps = { { -2, -1 }, { -2, 1 }, { -1, -2 }, { -1, 2 }, { 1, -2 }, { 1, 2 }, { 2, -1 },
                        { 2, 1 } };
                for (int[] d : jumps) {
                    addIfValidPremoveTarget(snapshot, targets, r + d[0], c + d[1], owner);
                }
            }
            case BISHOP -> addSlidingPremoveRays(snapshot, targets, r, c,
                    new int[][] { { -1, -1 }, { -1, 1 }, { 1, -1 }, { 1, 1 } }, owner);
            case ROOK -> addSlidingPremoveRays(snapshot, targets, r, c,
                    new int[][] { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } }, owner);
            case QUEEN -> addSlidingPremoveRays(snapshot, targets, r, c,
                    new int[][] { { -1, -1 }, { -1, 0 }, { -1, 1 }, { 0, -1 }, { 0, 1 }, { 1, -1 }, { 1, 0 },
                            { 1, 1 } }, owner);
            case KING -> {
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr != 0 || dc != 0) {
                            addIfValidPremoveTarget(snapshot, targets, r + dr, c + dc, owner);
                        }
                    }
                }
                if (!piece.hasMoved() && r == homeRank && c == 4) {
                    addIfValidPremoveTarget(snapshot, targets, homeRank, 6, owner);
                    addIfValidPremoveTarget(snapshot, targets, homeRank, 2, owner);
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
            int[][] dirs,
            PlayerColor owner) {
        for (int[] d : dirs) {
            int nr = r + d[0];
            int nc = c + d[1];
            while (nr >= 0 && nr < Position.BOARD_SIZE && nc >= 0 && nc < Position.BOARD_SIZE) {
                addIfValidPremoveTarget(snapshot, targets, nr, nc, owner);
                nr += d[0];
                nc += d[1];
            }
        }
    }

    private static void addIfValidPremoveTarget(
            GameSnapshot snapshot,
            Set<Position> targets,
            int row,
            int col,
            PlayerColor owner) {
        if (row < 0 || row >= Position.BOARD_SIZE || col < 0 || col >= Position.BOARD_SIZE) {
            return;
        }
        Position pos = new Position(row, col);
        ChessPiece occupant = snapshot.getPieceAt(pos);
        if (occupant != null && occupant.getOwner() == owner) {
            return;
        }
        targets.add(pos);
    }

    private void syncQuickHudControls(MatchConfig config) {
        updatingHudControls = true;
        try {
            boolean vsAi = config.isVsAi();
            arenaDifficultyLabel.setVisible(vsAi);
            liveDifficultyCombo.setVisible(vsAi);
            if (vsAi) {
                liveDifficultyCombo.setSelectedItem(config.aiDifficulty());
            }
        } finally {
            updatingHudControls = false;
        }
    }

    @Override
    public void onMatchStarted(MatchConfig config, GameSnapshot initialSnapshot) {
        resultOverlay.hideOverlay();
        stageLayout.show(rootBackdrop, CARD_ARENA);

        this.latestSnapshot = initialSnapshot;
        this.lastSoundedPly = initialSnapshot.getCurrentPly();
        this.selectedSquare = null;
        this.selectedLegalActions = Collections.emptyList();
        this.skillTargetingMode = false;
        this.premoveSelected = null;
        this.premoveTargets = Collections.emptySet();
        this.queuedPremoveFrom = null;
        this.queuedPremoveTo = null;

        boolean flipBoard = config.isVsAi() && config.getHumanColorInVsAi() == PlayerColor.BLACK;
        PlayerColor premoveColor = config.isVsAi() ? config.getHumanColorInVsAi() : PlayerColor.WHITE;
        boardPanel.setBoardPerspective(flipBoard, premoveColor);

        syncQuickHudControls(config);
        battleLogPanel.clearLog();
        whiteHeroCard.setSeatInfo(config.whiteSeat());
        blackHeroCard.setSeatInfo(config.blackSeat());
        updateMaterialAndSeats(initialSnapshot, false);

        announcerBar.updateScoreboard(0, 0, 0);
        announcerBar.setHeadline("WHITE TO MOVE", ChessTheme.GOLD_PRIMARY);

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
        updateMaterialAndSeats(snapshot, false);
        updateAnnouncerFromSnapshot(snapshot);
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
        whiteClockBadge.updateClock(whiteTimeMs, timeControl, running && activeColor == PlayerColor.WHITE);
        blackClockBadge.updateClock(blackTimeMs, timeControl, running && activeColor == PlayerColor.BLACK);
    }

    @Override
    public void onBattleLog(String message) {
        battleLogPanel.appendEntry(message);
    }

    @Override
    public void onAiThinkingChanged(boolean thinking) {
        battleLogPanel.setAiThinking(thinking);
        if (latestSnapshot != null) {
            updateMaterialAndSeats(latestSnapshot, thinking);
        }
    }

    @Override
    public void onDatabaseStatusChanged(boolean online, String statusMessage) {
        ChessTheme.updateConnectionBadge(dbStatusBadge, online);
        modePanel.setDatabaseStatus(online, statusMessage);
        aiSetupPanel.setDatabaseStatus(online, statusMessage);
        pvpSetupPanel.setDatabaseStatus(online, statusMessage);
    }

    @Override
    public void onMatchEnded(GameSnapshot finalSnapshot, String summaryMessage) {
        this.latestSnapshot = finalSnapshot;
        clearAllSelections();
        updateMaterialAndSeats(finalSnapshot, false);
        updateControlsForStatus(finalSnapshot);
        battleLogPanel.updateStatus(finalSnapshot);
        announcerBar.setHeadline("MATCH ENDED: " + summaryMessage.toUpperCase(), ChessTheme.GOLD_HOVER);

        MatchConfig cfg = controller.getCurrentConfig();
        boolean vsAi = cfg != null && cfg.isVsAi();
        PlayerColor humanColor = vsAi ? cfg.getHumanColorInVsAi() : null;
        MatchResultOverlay.BannerVariant variant;
        String bannerTitle;
        if (finalSnapshot.getStatus() == MatchStatus.WHITE_WIN) {
            boolean humanWon = !vsAi || humanColor == PlayerColor.WHITE;
            variant = humanWon ? MatchResultOverlay.BannerVariant.VICTORY : MatchResultOverlay.BannerVariant.DEFEAT;
            bannerTitle = vsAi ? (humanWon ? "VICTORY" : "DEFEAT") : "WHITE VICTORY";
        } else if (finalSnapshot.getStatus() == MatchStatus.BLACK_WIN) {
            boolean humanWon = !vsAi || humanColor == PlayerColor.BLACK;
            variant = humanWon ? MatchResultOverlay.BannerVariant.VICTORY : MatchResultOverlay.BannerVariant.DEFEAT;
            bannerTitle = vsAi ? (humanWon ? "VICTORY" : "DEFEAT") : "BLACK VICTORY";
        } else {
            variant = MatchResultOverlay.BannerVariant.DRAW;
            bannerTitle = "DRAW";
        }
        EloOutcome eloOutcome = controller.getRankedEloOutcome(finalSnapshot);
        resultOverlay.showResult(
                variant,
                bannerTitle,
                summaryMessage,
                describeScoreReward(cfg, finalSnapshot, eloOutcome),
                cfg,
                controller::startMatch,
                this::openLeaderboard,
                this::returnToModeSelection,
                () -> announcerBar.setHeadline("REVIEW FINAL POSITION", ChessTheme.MLBB_CYAN));
        SoundEffects.Cue endCue = switch (variant) {
            case VICTORY -> SoundEffects.Cue.VICTORY;
            case DEFEAT -> SoundEffects.Cue.DEFEAT;
            case DRAW -> SoundEffects.Cue.NOTIFY;
        };
        soundEffects.play(endCue);
    }

    private String describeScoreReward(MatchConfig config, GameSnapshot snapshot, EloOutcome outcome) {
        if (config == null || snapshot == null || outcome == null) {
            return "Unranked match  |  No ELO change";
        }
        if (snapshot.getStatus() == MatchStatus.DRAW) {
            return "Draw  |  White " + signedElo(outcome.whiteDelta())
                    + " ELO  |  Black " + signedElo(outcome.blackDelta()) + " ELO";
        }

        PlayerColor winnerColor = snapshot.getStatus() == MatchStatus.WHITE_WIN
                ? PlayerColor.WHITE
                : PlayerColor.BLACK;
        PlayerSeat winner = winnerColor == PlayerColor.WHITE ? config.whiteSeat() : config.blackSeat();
        int winnerDelta = winnerColor == PlayerColor.WHITE ? outcome.whiteDelta() : outcome.blackDelta();
        int winnerNewElo = winnerColor == PlayerColor.WHITE ? outcome.whiteNewElo() : outcome.blackNewElo();
        if (winner.isRegisteredHuman()) {
            int previousElo = winner.registeredPlayer().getEloRating();
            return "Winner ELO: " + signedElo(winnerDelta)
                    + " (" + previousElo + " -> " + winnerNewElo + ")";
        }

        int humanDelta = config.whiteSeat().isRegisteredHuman()
                ? outcome.whiteDelta()
                : outcome.blackDelta();
        return "AI victory  |  Player ELO: " + signedElo(humanDelta);
    }

    private static String signedElo(int delta) {
        return delta > 0 ? "+" + delta : Integer.toString(delta);
    }

    @Override
    public void onSeatsUpdated(MatchConfig config) {
        if (config != null) {
            whiteHeroCard.setSeatInfo(config.whiteSeat());
            blackHeroCard.setSeatInfo(config.blackSeat());
        }
    }

    private void updateMaterialAndSeats(GameSnapshot snapshot, boolean aiThinking) {
        if (snapshot == null) {
            return;
        }
        boolean running = snapshot.getStatus() == MatchStatus.IN_PROGRESS;
        MatchConfig cfg = controller.getCurrentConfig();
        boolean whiteIsAi = cfg != null && cfg.whiteSeat().ai();
        boolean blackIsAi = cfg != null && cfg.blackSeat().ai();
        whiteHeroCard.updateProgress(
                snapshot.getCurrentPly(),
                running && snapshot.getActiveColor() == PlayerColor.WHITE,
                aiThinking && whiteIsAi);
        blackHeroCard.updateProgress(
                snapshot.getCurrentPly(),
                running && snapshot.getActiveColor() == PlayerColor.BLACK,
                aiThinking && blackIsAi);

        List<PieceType> capturedByWhite = new ArrayList<>();
        List<PieceType> capturedByBlack = new ArrayList<>();
        for (RecordedMove move : snapshot.getMoveHistory()) {
            if (move.capturedPiece() == null) {
                continue;
            }
            if (move.getActorColor() == PlayerColor.WHITE) {
                capturedByWhite.add(move.capturedPiece());
            } else {
                capturedByBlack.add(move.capturedPiece());
            }
        }
        int whiteMaterial = sumNonKingMaterial(snapshot.getPieces(PlayerColor.WHITE));
        int blackMaterial = sumNonKingMaterial(snapshot.getPieces(PlayerColor.BLACK));
        whiteHeroCard.updateCaptured(capturedByWhite, Math.max(0, whiteMaterial - blackMaterial));
        blackHeroCard.updateCaptured(capturedByBlack, Math.max(0, blackMaterial - whiteMaterial));
    }

    private static int sumNonKingMaterial(List<ChessPiece> pieces) {
        int sum = 0;
        for (ChessPiece piece : pieces) {
            if (piece.getPieceType() != PieceType.KING) {
                sum += piece.getMaterialValue() / 100;
            }
        }
        return sum;
    }

    private void toggleSoundEffects() {
        boolean nextMuted = !soundEffects.isMuted();
        soundEffects.setMuted(nextMuted);
        sfxButton.setIcon(UiIcons.of(
                nextMuted ? UiIcons.Kind.VOLUME_OFF : UiIcons.Kind.VOLUME_ON,
                18,
                nextMuted ? ChessTheme.TEXT_SECONDARY : ChessTheme.TEXT_PRIMARY));
        String tip = nextMuted ? "Sound Effects: OFF" : "Sound Effects: ON";
        sfxButton.setToolTipText(tip);
        sfxButton.getAccessibleContext().setAccessibleName(tip);
        modePanel.setSfxMuted(nextMuted);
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
        announcerBar.setHeadline(snapshot.getActiveColor().name() + " TO MOVE", ChessTheme.TEXT_PRIMARY);
    }

    private void updateControlsForStatus(GameSnapshot snapshot) {
        boolean terminal = snapshot.getStatus().isTerminal();
        boolean paused = snapshot.getStatus() == MatchStatus.PAUSED;
        pauseButton.setEnabled(!terminal);
        resignButton.setEnabled(!terminal);
        pauseButton.setIcon(UiIcons.of(
                paused ? UiIcons.Kind.PLAY : UiIcons.Kind.PAUSE,
                18,
                paused ? ChessTheme.GOLD_PRIMARY : ChessTheme.TEXT_PRIMARY));
        String pauseTip = paused ? "Resume Match" : "Pause Match";
        pauseButton.setToolTipText(pauseTip);
        pauseButton.getAccessibleContext().setAccessibleName(pauseTip);
    }

    private static JLabel hudLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ChessTheme.FONT_SMALL);
        lbl.setForeground(ChessTheme.TEXT_SECONDARY);
        return lbl;
    }

    // Top combat scoreboard with a royal navy and gold announcer banner.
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
                            new Color(18, 38, 72, 236),
                            ChessTheme.BG_GLASS,
                            new Color(24, 42, 74, 240),
                            ChessTheme.BG_GLASS,
                            new Color(42, 32, 22, 236)
                        }));
                g2.fill(banner);

                g2.setColor(ChessTheme.GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(banner);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
                g2.setColor(ChessTheme.MLBB_CYAN);
                g2.drawString("WHITE SLAIN: " + whiteKills, 30, 26);

                String rightScore = "BLACK SLAIN: " + blackKills + "   |   PLY " + plyCount;
                FontMetrics fmRight = g2.getFontMetrics();
                g2.setColor(ChessTheme.GOLD_HOVER);
                g2.drawString(rightScore, w - fmRight.stringWidth(rightScore) - 30, 26);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(headlineAccent);
                g2.drawString(headline, (w - fm.stringWidth(headline)) / 2, 26);
            } finally {
                g2.dispose();
            }
        }
    }
}
