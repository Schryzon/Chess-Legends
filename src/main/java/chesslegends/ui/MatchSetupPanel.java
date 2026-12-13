package chesslegends.ui;

import chesslegends.controller.GameController;
import chesslegends.controller.MatchConfig;
import chesslegends.controller.PlayerSeat;
import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import chesslegends.ui.dialogs.QuickRegisterDialog;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

// Configures AI difficulty, side selection, and both player seats before clock selection.
@SuppressWarnings("serial")
public final class MatchSetupPanel extends JPanel {

    private final GameController controller;
    private final boolean vsAiMode;
    private final JLabel modeSummaryLabel;
    private final JLabel dbBannerLabel;
    private final JLabel rankedSummaryLabel;

    private final JToggleButton easyBtn;
    private final JToggleButton mediumBtn;
    private final JToggleButton hardBtn;

    private final JToggleButton playWhiteBtn;
    private final JToggleButton playBlackBtn;

    private final SeatAuthCard whiteSeatCard;
    private final SeatAuthCard blackSeatCard;

    private AiDifficulty selectedDifficulty = AiDifficulty.MEDIUM;
    private PlayerColor humanAiSide = PlayerColor.WHITE;

    private Runnable onBackToMode;
    private Consumer<MatchConfig> onContinueToTime;

    public MatchSetupPanel(GameController controller, Runnable onOpenLeaderboard, boolean vsAiMode) {
        this.controller = controller;
        this.vsAiMode = vsAiMode;
        setOpaque(false);
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 24, 18, 24));

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        JPanel leftNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftNav.setOpaque(false);
        JButton backBtn = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.ARROW_BACK, 18, ChessTheme.TEXT_PRIMARY),
                "Change Mode",
                false);
        backBtn.addActionListener(e -> {
            if (onBackToMode != null) {
                onBackToMode.run();
            }
        });
        JLabel pageBadge = createPageBadge(vsAiMode ? "AI MATCH" : "LOCAL PVP", ChessTheme.GOLD_PRIMARY);
        modeSummaryLabel = new JLabel(vsAiMode ? "Choose AI level, side & account" : "Assign seats or swap sides");
        modeSummaryLabel.setFont(ChessTheme.FONT_SUBTITLE);
        modeSummaryLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        leftNav.add(backBtn);
        leftNav.add(pageBadge);
        leftNav.add(modeSummaryLabel);

        JPanel rightNav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightNav.setOpaque(false);
        dbBannerLabel = ChessTheme.createConnectionBadge();
        JButton leaderboardBtn = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.LEADERBOARD, 18, ChessTheme.GOLD_PRIMARY),
                "Leaderboard",
                false);
        leaderboardBtn.addActionListener(e -> {
            if (onOpenLeaderboard != null) {
                onOpenLeaderboard.run();
            }
        });
        rightNav.add(dbBannerLabel);
        rightNav.add(leaderboardBtn);

        topBar.add(leftNav, BorderLayout.WEST);
        topBar.add(rightNav, BorderLayout.EAST);

        JPanel contentStack = new JPanel();
        contentStack.setOpaque(false);
        contentStack.setLayout(new BoxLayout(contentStack, BoxLayout.Y_AXIS));
        contentStack.add(Box.createVerticalGlue());

        // AI Difficulty + Play As Side row (Vs AI mode)
        JPanel difficultySection = createGlassSection("AI Difficulty");
        JPanel diffGrid = new JPanel(new GridLayout(1, 3, 10, 0));
        diffGrid.setOpaque(false);
        easyBtn = createOptionToggle("EASY", "Depth 1 | 500 ELO");
        mediumBtn = createOptionToggle("MEDIUM", "Depth 3 | 1000 ELO");
        hardBtn = createOptionToggle("HARD", "Depth 4 | 1500 ELO");
        ButtonGroup diffGroup = new ButtonGroup();
        diffGroup.add(easyBtn);
        diffGroup.add(mediumBtn);
        diffGroup.add(hardBtn);
        mediumBtn.setSelected(true);
        easyBtn.addActionListener(e -> selectDifficulty(AiDifficulty.EASY));
        mediumBtn.addActionListener(e -> selectDifficulty(AiDifficulty.MEDIUM));
        hardBtn.addActionListener(e -> selectDifficulty(AiDifficulty.HARD));
        diffGrid.add(easyBtn);
        diffGrid.add(mediumBtn);
        diffGrid.add(hardBtn);
        difficultySection.add(diffGrid, BorderLayout.CENTER);

        JPanel sideSection = createGlassSection("Play As");
        JPanel sideGrid = new JPanel(new GridLayout(1, 2, 10, 0));
        sideGrid.setOpaque(false);
        playWhiteBtn = createOptionToggle("WHITE", "Move First");
        playBlackBtn = createOptionToggle("BLACK", "AI Moves First");
        ButtonGroup sideGroup = new ButtonGroup();
        sideGroup.add(playWhiteBtn);
        sideGroup.add(playBlackBtn);
        playWhiteBtn.setSelected(true);
        playWhiteBtn.addActionListener(e -> selectHumanSide(PlayerColor.WHITE));
        playBlackBtn.addActionListener(e -> selectHumanSide(PlayerColor.BLACK));
        sideGrid.add(playWhiteBtn);
        sideGrid.add(playBlackBtn);
        sideSection.add(sideGrid, BorderLayout.CENTER);

        if (vsAiMode) {
            JPanel aiConfigRow = new JPanel(new GridBagLayout());
            aiConfigRow.setOpaque(false);
            aiConfigRow.setAlignmentX(LEFT_ALIGNMENT);
            aiConfigRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
            GridBagConstraints ac = new GridBagConstraints();
            ac.gridy = 0;
            ac.fill = GridBagConstraints.BOTH;
            ac.weighty = 1.0;

            ac.gridx = 0;
            ac.weightx = 0.62;
            ac.insets = new Insets(0, 0, 0, 12);
            aiConfigRow.add(difficultySection, ac);

            ac.gridx = 1;
            ac.weightx = 0.38;
            ac.insets = new Insets(0, 0, 0, 0);
            aiConfigRow.add(sideSection, ac);

            contentStack.add(aiConfigRow);
            contentStack.add(Box.createVerticalStrut(14));
        } else {
            JPanel pvpHeaderRow = new JPanel(new BorderLayout(12, 0));
            pvpHeaderRow.setOpaque(false);
            pvpHeaderRow.setAlignmentX(LEFT_ALIGNMENT);
            pvpHeaderRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

            JLabel pvpIntro = new JLabel("Sign in with registered accounts for Ranked ELO (K=32), or play as Guest.");
            pvpIntro.setFont(ChessTheme.FONT_SUBTITLE);
            pvpIntro.setForeground(ChessTheme.TEXT_SECONDARY);

            JButton swapButton = ChessTheme.createSecondaryButton("Swap Sides");
            swapButton.setIcon(UiIcons.of(UiIcons.Kind.SWAP, 16, ChessTheme.GOLD_PRIMARY));
            swapButton.setIconTextGap(8);
            swapButton.setToolTipText("Swap White and Black player seats");
            swapButton.addActionListener(e -> swapPvpSeats());

            pvpHeaderRow.add(pvpIntro, BorderLayout.CENTER);
            pvpHeaderRow.add(swapButton, BorderLayout.EAST);

            contentStack.add(pvpHeaderRow);
            contentStack.add(Box.createVerticalStrut(12));
        }

        JPanel seatsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        seatsRow.setOpaque(false);
        seatsRow.setAlignmentX(LEFT_ALIGNMENT);
        seatsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 248));
        whiteSeatCard = new SeatAuthCard(PlayerColor.WHITE, PlayerSeat.guest(PlayerColor.WHITE));
        blackSeatCard = new SeatAuthCard(PlayerColor.BLACK, PlayerSeat.guest(PlayerColor.BLACK));
        seatsRow.add(whiteSeatCard);
        seatsRow.add(blackSeatCard);

        contentStack.add(seatsRow);
        contentStack.add(Box.createVerticalGlue());

        JPanel footer = new JPanel(new BorderLayout(16, 0));
        footer.setOpaque(false);
        rankedSummaryLabel = new JLabel("Match Mode: UNRANKED (Sign in for Ranked ELO, or continue as Guest)", JLabel.LEFT);
        rankedSummaryLabel.setFont(ChessTheme.FONT_BODY);
        rankedSummaryLabel.setForeground(ChessTheme.TEXT_SECONDARY);

        JButton continueButton = ChessTheme.createPrimaryButton("Continue to Time Control  ->");
        continueButton.setPreferredSize(new Dimension(250, 42));
        continueButton.addActionListener(e -> {
            if (onContinueToTime != null) {
                onContinueToTime.accept(buildConfig(TimeControl.NORMAL));
            }
        });

        footer.add(rankedSummaryLabel, BorderLayout.CENTER);
        footer.add(continueButton, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);
        add(contentStack, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        syncToggleStates();
    }

    public void setOnBackToMode(Runnable onBackToMode) {
        this.onBackToMode = onBackToMode;
    }

    public void setOnContinueToTime(Consumer<MatchConfig> onContinueToTime) {
        this.onContinueToTime = onContinueToTime;
    }

    public void enterSetup(MatchConfig currentConfig) {
        if (currentConfig != null) {
            if (currentConfig.aiDifficulty() != null) {
                this.selectedDifficulty = currentConfig.aiDifficulty();
            }
            if (vsAiMode && currentConfig.isVsAi()) {
                this.humanAiSide = currentConfig.getHumanColorInVsAi();
            }
        }
        syncToggleStates();
        refreshAllState();

        controller.checkDatabaseAvailabilityAsync(online -> {
            updateDbBanner();
            whiteSeatCard.refreshAvailability();
            blackSeatCard.refreshAvailability();
            refreshRankedSummary();
        });
    }

    public void setDatabaseStatus(boolean online, String message) {
        updateDbBanner();
        whiteSeatCard.refreshAvailability();
        blackSeatCard.refreshAvailability();
        refreshRankedSummary();
    }

    public MatchConfig buildConfig(TimeControl timeControl) {
        if (vsAiMode) {
            if (humanAiSide == PlayerColor.BLACK) {
                return new MatchConfig(
                        timeControl,
                        selectedDifficulty,
                        PlayerSeat.ai(PlayerColor.WHITE, selectedDifficulty),
                        blackSeatCard.seat.withColor(PlayerColor.BLACK));
            }
            return new MatchConfig(
                    timeControl,
                    selectedDifficulty,
                    whiteSeatCard.seat.withColor(PlayerColor.WHITE),
                    PlayerSeat.ai(PlayerColor.BLACK, selectedDifficulty));
        }
        return new MatchConfig(
                timeControl,
                null,
                whiteSeatCard.seat.withColor(PlayerColor.WHITE),
                blackSeatCard.seat.withColor(PlayerColor.BLACK));
    }

    private void selectDifficulty(AiDifficulty difficulty) {
        this.selectedDifficulty = difficulty;
        syncToggleStates();
        refreshAllState();
    }

    private void selectHumanSide(PlayerColor nextSide) {
        if (nextSide == null || nextSide == this.humanAiSide) {
            return;
        }
        SeatAuthCard fromCard = this.humanAiSide == PlayerColor.WHITE ? whiteSeatCard : blackSeatCard;
        SeatAuthCard toCard = nextSide == PlayerColor.WHITE ? whiteSeatCard : blackSeatCard;
        toCard.adoptHumanStateFrom(fromCard);
        fromCard.resetToGuestSilent();
        this.humanAiSide = nextSide;
        syncToggleStates();
        refreshAllState();
    }

    private void swapPvpSeats() {
        PlayerSeat prevWhite = whiteSeatCard.seat;
        String prevWhiteUser = whiteSeatCard.usernameField.getText();
        PlayerSeat prevBlack = blackSeatCard.seat;
        String prevBlackUser = blackSeatCard.usernameField.getText();

        whiteSeatCard.applySeatState(prevBlack.withColor(PlayerColor.WHITE), prevBlackUser);
        blackSeatCard.applySeatState(prevWhite.withColor(PlayerColor.BLACK), prevWhiteUser);
        refreshRankedSummary();
    }

    private void syncToggleStates() {
        easyBtn.setSelected(selectedDifficulty == AiDifficulty.EASY);
        mediumBtn.setSelected(selectedDifficulty == AiDifficulty.MEDIUM);
        hardBtn.setSelected(selectedDifficulty == AiDifficulty.HARD);
        playWhiteBtn.setSelected(humanAiSide == PlayerColor.WHITE);
        playBlackBtn.setSelected(humanAiSide == PlayerColor.BLACK);
        ChessTheme.applyOptionToggleStyle(easyBtn, 10, 10);
        ChessTheme.applyOptionToggleStyle(mediumBtn, 10, 10);
        ChessTheme.applyOptionToggleStyle(hardBtn, 10, 10);
        ChessTheme.applyOptionToggleStyle(playWhiteBtn, 10, 10);
        ChessTheme.applyOptionToggleStyle(playBlackBtn, 10, 10);
    }

    private void refreshAllState() {
        modeSummaryLabel.setText(vsAiMode ? "Choose AI level, side & account" : "Assign seats or swap sides");
        easyBtn.setEnabled(vsAiMode);
        mediumBtn.setEnabled(vsAiMode);
        hardBtn.setEnabled(vsAiMode);
        playWhiteBtn.setEnabled(vsAiMode);
        playBlackBtn.setEnabled(vsAiMode);
        syncToggleStates();

        boolean whiteIsAi = vsAiMode && humanAiSide == PlayerColor.BLACK;
        boolean blackIsAi = vsAiMode && humanAiSide == PlayerColor.WHITE;
        whiteSeatCard.setAiMode(whiteIsAi, selectedDifficulty);
        blackSeatCard.setAiMode(blackIsAi, selectedDifficulty);
        updateDbBanner();
        refreshRankedSummary();
    }

    private void updateDbBanner() {
        ChessTheme.updateConnectionBadge(dbBannerLabel, controller.isDatabaseOnline());
    }

    private void refreshRankedSummary() {
        MatchConfig preview = buildConfig(TimeControl.NORMAL);
        if (preview.isRankedMatch(controller.isDatabaseOnline())) {
            rankedSummaryLabel.setForeground(ChessTheme.SUCCESS);
            rankedSummaryLabel.setText(vsAiMode
                    ? "Match Mode: RANKED VS AI (K=16 ELO)"
                    : "Match Mode: RANKED PVP (K=32 ELO)");
            return;
        }
        if (!vsAiMode
                && whiteSeatCard.seat.isRegisteredHuman()
                && blackSeatCard.seat.isRegisteredHuman()
                && whiteSeatCard.seat.registeredPlayer().getPlayerId()
                        == blackSeatCard.seat.registeredPlayer().getPlayerId()) {
            rankedSummaryLabel.setForeground(ChessTheme.WARNING);
            rankedSummaryLabel.setText("Same account on both seats: match will run as Unranked.");
            return;
        }
        rankedSummaryLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        rankedSummaryLabel.setText("Match Mode: UNRANKED (Sign in for Ranked ELO, or continue as Guest)");
    }

    private static JPanel createGlassSection(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 8)) {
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
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ChessTheme.FONT_SUBTITLE);
        titleLbl.setForeground(ChessTheme.GOLD_PRIMARY);
        card.add(titleLbl, BorderLayout.NORTH);
        return card;
    }

    private static JToggleButton createOptionToggle(String title, String detail) {
        JToggleButton btn = ChessTheme.createOptionToggle(
                "<html><div style='text-align:center;'>"
                        + "<span style='font-size:13px;'><b>" + title + "</b></span><br>"
                        + "<span style='font-size:10px; color:#C5D0E2;'>" + detail + "</span></div></html>");
        btn.setPreferredSize(new Dimension(140, 54));
        ChessTheme.applyOptionToggleStyle(btn, 10, 10);
        return btn;
    }

    private static JLabel createPageBadge(String text, Color accent) {
        JLabel badge = new JLabel(text);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(accent);
        badge.setOpaque(true);
        badge.setBackground(new Color(18, 30, 52));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 1),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));
        return badge;
    }

    @SuppressWarnings("serial")
    private final class SeatAuthCard extends JPanel {
        private final PlayerColor color;
        private PlayerSeat seat;
        private boolean aiMode;

        private final JLabel seatStatusLabel;
        private final JTextField usernameField;
        private final JPasswordField pinField;
        private final JButton loginButton;
        private final JButton registerButton;
        private final JButton guestButton;
        private final JLabel feedbackLabel;

        SeatAuthCard(PlayerColor color, PlayerSeat initialSeat) {
            this.color = color;
            this.seat = initialSeat;

            setOpaque(false);
            setLayout(new BorderLayout(0, 10));
            setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

            JPanel headerStack = new JPanel();
            headerStack.setOpaque(false);
            headerStack.setLayout(new BoxLayout(headerStack, BoxLayout.Y_AXIS));

            JLabel titleLabel = new JLabel(color == PlayerColor.WHITE ? "WHITE SEAT" : "BLACK SEAT");
            titleLabel.setFont(ChessTheme.FONT_SUBTITLE);
            titleLabel.setForeground(color == PlayerColor.WHITE ? ChessTheme.MLBB_CYAN : ChessTheme.GOLD_PRIMARY);
            titleLabel.setAlignmentX(LEFT_ALIGNMENT);
            titleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

            seatStatusLabel = new JLabel();
            seatStatusLabel.setFont(ChessTheme.FONT_BODY);
            seatStatusLabel.setForeground(ChessTheme.TEXT_PRIMARY);
            seatStatusLabel.setAlignmentX(LEFT_ALIGNMENT);
            seatStatusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

            headerStack.add(titleLabel);
            headerStack.add(Box.createVerticalStrut(3));
            headerStack.add(seatStatusLabel);

            usernameField = createField();
            pinField = createPinField();
            usernameField.getAccessibleContext().setAccessibleName(color.name() + " username");
            pinField.getAccessibleContext().setAccessibleName(color.name() + " four digit PIN");

            JPanel inputGrid = new JPanel(new GridBagLayout());
            inputGrid.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 0, 5, 8);
            gbc.fill = GridBagConstraints.HORIZONTAL;

            JLabel userLbl = new JLabel("Username:");
            userLbl.setForeground(ChessTheme.TEXT_SECONDARY);
            userLbl.setFont(ChessTheme.FONT_SMALL);
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.0;
            inputGrid.add(userLbl, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(5, 0, 5, 0);
            inputGrid.add(usernameField, gbc);

            JLabel pinLbl = new JLabel("4-Digit PIN:");
            pinLbl.setForeground(ChessTheme.TEXT_SECONDARY);
            pinLbl.setFont(ChessTheme.FONT_SMALL);
            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.weightx = 0.0;
            gbc.insets = new Insets(5, 0, 5, 8);
            inputGrid.add(pinLbl, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(5, 0, 5, 0);
            inputGrid.add(pinField, gbc);

            JPanel bottomStack = new JPanel();
            bottomStack.setOpaque(false);
            bottomStack.setLayout(new BoxLayout(bottomStack, BoxLayout.Y_AXIS));

            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btnRow.setOpaque(false);
            btnRow.setAlignmentX(LEFT_ALIGNMENT);

            loginButton = ChessTheme.createPrimaryButton("Sign In");
            registerButton = ChessTheme.createSecondaryButton("Register");
            guestButton = ChessTheme.createSecondaryButton("Use Guest");

            loginButton.addActionListener(e -> signIn());
            registerButton.addActionListener(e -> openQuickRegister());
            guestButton.addActionListener(e -> useGuest());

            btnRow.add(loginButton);
            btnRow.add(registerButton);
            btnRow.add(guestButton);

            feedbackLabel = new JLabel(" ");
            feedbackLabel.setFont(ChessTheme.FONT_SMALL);
            feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            feedbackLabel.setAlignmentX(LEFT_ALIGNMENT);
            feedbackLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

            bottomStack.add(btnRow);
            bottomStack.add(Box.createVerticalStrut(6));
            bottomStack.add(feedbackLabel);

            add(headerStack, BorderLayout.NORTH);
            add(inputGrid, BorderLayout.CENTER);
            add(bottomStack, BorderLayout.SOUTH);

            updateSeatLabel();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(
                        0, 0, new Color(21, 35, 60, 234),
                        0, getHeight(), new Color(11, 19, 35, 242)));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(color == PlayerColor.WHITE ? ChessTheme.CYAN_BORDER : ChessTheme.GOLD_MUTED);
                g2.setStroke(new BasicStroke(1.3f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        void adoptHumanStateFrom(SeatAuthCard other) {
            this.seat = other.seat.ai() ? PlayerSeat.guest(color) : other.seat.withColor(color);
            this.usernameField.setText(other.usernameField.getText());
            this.pinField.setText("");
            updateSeatLabel();
        }

        void resetToGuestSilent() {
            this.seat = PlayerSeat.guest(color);
            this.usernameField.setText("");
            this.pinField.setText("");
            updateSeatLabel();
        }

        void applySeatState(PlayerSeat nextSeat, String usernameInput) {
            this.seat = nextSeat;
            this.usernameField.setText(usernameInput == null ? "" : usernameInput);
            this.pinField.setText("");
            updateSeatLabel();
            if (seat.isRegisteredHuman()) {
                feedbackLabel.setForeground(ChessTheme.SUCCESS);
                feedbackLabel.setText("Signed in as " + seat.registeredPlayer().getUsername() + ".");
            } else {
                feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
                feedbackLabel.setText("Guest seat (" + color.name() + ").");
            }
        }

        void refreshAvailability() {
            setAiMode(aiMode, selectedDifficulty);
        }

        void setAiMode(boolean aiMode, AiDifficulty difficulty) {
            this.aiMode = aiMode;
            boolean controlsEnabled = !aiMode && controller.isDatabaseOnline();
            usernameField.setEnabled(controlsEnabled);
            pinField.setEnabled(controlsEnabled);
            loginButton.setEnabled(controlsEnabled);
            registerButton.setEnabled(controlsEnabled);
            guestButton.setEnabled(!aiMode);

            if (aiMode) {
                AiDifficulty d = difficulty == null ? AiDifficulty.MEDIUM : difficulty;
                seatStatusLabel.setText("Bot (" + d.name() + ")  |  Virtual ELO " + d.getVirtualElo());
                feedbackLabel.setForeground(ChessTheme.MLBB_CYAN);
                feedbackLabel.setText("Controlled by Alpha-Beta AI (Depth " + d.getMaxDepth() + ").");
                return;
            }
            updateSeatLabel();
            if (!controller.isDatabaseOnline()) {
                feedbackLabel.setForeground(ChessTheme.WARNING);
                feedbackLabel.setText("Offline — Guest mode active.");
            } else if (feedbackLabel.getText().startsWith("Controlled by")
                    || feedbackLabel.getText().startsWith("Offline")) {
                feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
                feedbackLabel.setText("Sign in with username & 4-digit PIN, or register.");
            }
        }

        private void signIn() {
            String username = usernameField.getText().trim();
            String pin = new String(pinField.getPassword()).trim();
            loginButton.setEnabled(false);
            feedbackLabel.setForeground(ChessTheme.GOLD_HOVER);
            feedbackLabel.setText("Checking credentials...");

            controller.authenticatePlayerAsync(
                    username,
                    pin,
                    player -> {
                        seat = PlayerSeat.registered(color, player);
                        pinField.setText("");
                        loginButton.setEnabled(true);
                        updateSeatLabel();
                        feedbackLabel.setForeground(ChessTheme.SUCCESS);
                        feedbackLabel.setText("Signed in as " + player.getUsername() + ".");
                        updateDbBanner();
                        refreshRankedSummary();
                    },
                    err -> {
                        loginButton.setEnabled(controller.isDatabaseOnline() && !aiMode);
                        feedbackLabel.setForeground(ChessTheme.DANGER);
                        feedbackLabel.setText(err);
                        updateDbBanner();
                    });
        }

        private void openQuickRegister() {
            Window owner = SwingUtilities.getWindowAncestor(MatchSetupPanel.this);
            QuickRegisterDialog dlg = new QuickRegisterDialog(owner, controller);
            dlg.setVisible(true);
            PlayerEntity created = dlg.getCreatedPlayer();
            if (created != null) {
                seat = PlayerSeat.registered(color, created);
                usernameField.setText(created.getUsername());
                pinField.setText("");
                updateSeatLabel();
                feedbackLabel.setForeground(ChessTheme.SUCCESS);
                feedbackLabel.setText("Registered and signed in.");
                updateDbBanner();
                refreshRankedSummary();
            }
        }

        private void useGuest() {
            seat = PlayerSeat.guest(color);
            updateSeatLabel();
            feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            feedbackLabel.setText("Switched to Guest (Unranked).");
            refreshRankedSummary();
        }

        private void updateSeatLabel() {
            if (!seat.isRegisteredHuman() && !seat.ai()) {
                seatStatusLabel.setText("Guest (" + color.name() + ")  |  Unranked");
                return;
            }
            seatStatusLabel.setText(seat.getDisplayName() + "  |  " + seat.getRankBadgeText());
        }

        private JTextField createField() {
            JTextField f = new JTextField(12);
            f.setFont(ChessTheme.FONT_BODY);
            f.setBackground(ChessTheme.BG_WINDOW);
            f.setForeground(ChessTheme.TEXT_PRIMARY);
            f.setCaretColor(ChessTheme.GOLD_PRIMARY);
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)));
            return f;
        }

        private JPasswordField createPinField() {
            JPasswordField f = new JPasswordField(8);
            f.setFont(ChessTheme.FONT_BODY);
            f.setBackground(ChessTheme.BG_WINDOW);
            f.setForeground(ChessTheme.TEXT_PRIMARY);
            f.setCaretColor(ChessTheme.GOLD_PRIMARY);
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)));
            return f;
        }
    }
}
