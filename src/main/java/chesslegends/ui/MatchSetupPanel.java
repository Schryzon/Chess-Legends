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

// Step 2 of 4: Configures AI difficulty (when Vs AI) and both player seats before time control.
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

    private final SeatAuthCard whiteSeatCard;
    private final SeatAuthCard blackSeatCard;

    private AiDifficulty selectedDifficulty = AiDifficulty.MEDIUM;

    private Runnable onBackToMode;
    private Consumer<MatchConfig> onContinueToTime;

    public MatchSetupPanel(GameController controller, Runnable onOpenLeaderboard, boolean vsAiMode) {
        this.controller = controller;
        this.vsAiMode = vsAiMode;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 28, 22, 28));

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        JPanel leftNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftNav.setOpaque(false);
        JButton backBtn = ChessTheme.createSecondaryButton("<- Change Mode");
        backBtn.addActionListener(e -> {
            if (onBackToMode != null) {
                onBackToMode.run();
            }
        });
        JLabel stepBadge = createStepBadge(
                "STEP 2 OF 4  |  " + (vsAiMode ? "AI MATCH" : "LOCAL PVP"),
                ChessTheme.GOLD_PRIMARY);
        modeSummaryLabel = new JLabel(vsAiMode ? "Configure AI opponent & player seat" : "Configure both player seats");
        modeSummaryLabel.setFont(ChessTheme.FONT_SUBTITLE);
        modeSummaryLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        leftNav.add(backBtn);
        leftNav.add(stepBadge);
        leftNav.add(modeSummaryLabel);

        JPanel rightNav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightNav.setOpaque(false);
        dbBannerLabel = new JLabel("Checking MariaDB...");
        dbBannerLabel.setFont(ChessTheme.FONT_SMALL);
        JButton leaderboardBtn = ChessTheme.createSecondaryButton("Leaderboard");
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

        JPanel difficultySection = createGlassSection("AI Difficulty");
        JPanel diffGrid = new JPanel(new GridLayout(1, 3, 14, 0));
        diffGrid.setOpaque(false);
        easyBtn = createOptionToggle("EASY", "Depth 1  |  900 ELO");
        mediumBtn = createOptionToggle("MEDIUM", "Depth 3  |  1200 ELO");
        hardBtn = createOptionToggle("HARD", "Depth 4  |  1500 ELO");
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
        difficultySection.setAlignmentX(LEFT_ALIGNMENT);
        difficultySection.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));

        if (vsAiMode) {
            contentStack.add(difficultySection);
            contentStack.add(Box.createVerticalStrut(18));
        } else {
            JLabel pvpIntro = new JLabel("Sign in with a registered account for Ranked ELO (K=32), or play as Guest.");
            pvpIntro.setFont(ChessTheme.FONT_SUBTITLE);
            pvpIntro.setForeground(ChessTheme.TEXT_SECONDARY);
            pvpIntro.setAlignmentX(LEFT_ALIGNMENT);
            pvpIntro.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            contentStack.add(pvpIntro);
            contentStack.add(Box.createVerticalStrut(14));
        }

        JPanel seatsRow = new JPanel(new GridLayout(1, 2, 18, 0));
        seatsRow.setOpaque(false);
        seatsRow.setAlignmentX(LEFT_ALIGNMENT);
        seatsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 265));
        whiteSeatCard = new SeatAuthCard(PlayerColor.WHITE, PlayerSeat.guest(PlayerColor.WHITE));
        blackSeatCard = new SeatAuthCard(PlayerColor.BLACK, PlayerSeat.guest(PlayerColor.BLACK));
        seatsRow.add(whiteSeatCard);
        seatsRow.add(blackSeatCard);

        contentStack.add(seatsRow);
        contentStack.add(Box.createVerticalGlue());

        JPanel footer = new JPanel(new BorderLayout(16, 0));
        footer.setOpaque(false);
        rankedSummaryLabel = new JLabel("Match Mode: UNRANKED (Guest or offline session)", JLabel.LEFT);
        rankedSummaryLabel.setFont(ChessTheme.FONT_BODY);
        rankedSummaryLabel.setForeground(ChessTheme.TEXT_SECONDARY);

        JButton continueButton = ChessTheme.createPrimaryButton("Continue to Time Control  ->");
        continueButton.setPreferredSize(new Dimension(260, 44));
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
        if (currentConfig != null && currentConfig.aiDifficulty() != null) {
            this.selectedDifficulty = currentConfig.aiDifficulty();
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
        PlayerSeat blackSeat = vsAiMode
                ? PlayerSeat.ai(PlayerColor.BLACK, selectedDifficulty)
                : blackSeatCard.seat;
        return new MatchConfig(
                timeControl,
                vsAiMode ? selectedDifficulty : null,
                whiteSeatCard.seat,
                blackSeat);
    }

    private void selectDifficulty(AiDifficulty difficulty) {
        this.selectedDifficulty = difficulty;
        syncToggleStates();
        refreshAllState();
    }

    private void syncToggleStates() {
        easyBtn.setSelected(selectedDifficulty == AiDifficulty.EASY);
        mediumBtn.setSelected(selectedDifficulty == AiDifficulty.MEDIUM);
        hardBtn.setSelected(selectedDifficulty == AiDifficulty.HARD);
        ChessTheme.applyOptionToggleStyle(easyBtn, 12, 14);
        ChessTheme.applyOptionToggleStyle(mediumBtn, 12, 14);
        ChessTheme.applyOptionToggleStyle(hardBtn, 12, 14);
    }

    private void refreshAllState() {
        modeSummaryLabel.setText(vsAiMode ? "Configure AI opponent & player seat" : "Configure both player seats");
        easyBtn.setEnabled(vsAiMode);
        mediumBtn.setEnabled(vsAiMode);
        hardBtn.setEnabled(vsAiMode);
        ChessTheme.applyOptionToggleStyle(easyBtn, 12, 14);
        ChessTheme.applyOptionToggleStyle(mediumBtn, 12, 14);
        ChessTheme.applyOptionToggleStyle(hardBtn, 12, 14);

        whiteSeatCard.setAiMode(false, selectedDifficulty);
        blackSeatCard.setAiMode(vsAiMode, selectedDifficulty);
        updateDbBanner();
        refreshRankedSummary();
    }

    private void updateDbBanner() {
        if (controller.isDatabaseOnline()) {
            dbBannerLabel.setForeground(ChessTheme.SUCCESS);
            dbBannerLabel.setText("MariaDB Online (Ranked Ready)");
        } else {
            dbBannerLabel.setForeground(ChessTheme.WARNING);
            dbBannerLabel.setText("MariaDB Offline (Guest Mode)");
        }
    }

    private void refreshRankedSummary() {
        MatchConfig preview = buildConfig(TimeControl.NORMAL);
        if (preview.isRankedMatch(controller.isDatabaseOnline())) {
            rankedSummaryLabel.setForeground(ChessTheme.SUCCESS);
            rankedSummaryLabel.setText(vsAiMode
                    ? "Match Mode: RANKED VS AI (K=16 ELO updates active)"
                    : "Match Mode: RANKED PVP (K=32 ELO updates active)");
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
        JPanel card = new JPanel(new BorderLayout(0, 10)) {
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
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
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
        btn.setPreferredSize(new Dimension(220, 62));
        ChessTheme.applyOptionToggleStyle(btn, 12, 14);
        return btn;
    }

    private static JLabel createStepBadge(String text, Color accent) {
        JLabel badge = new JLabel(text);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(accent);
        badge.setOpaque(true);
        badge.setBackground(new Color(18, 30, 52));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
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
            setLayout(new BorderLayout(0, 12));
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

            JPanel headerStack = new JPanel();
            headerStack.setOpaque(false);
            headerStack.setLayout(new BoxLayout(headerStack, BoxLayout.Y_AXIS));

            JLabel titleLabel = new JLabel(color == PlayerColor.WHITE ? "WHITE SEAT" : "BLACK SEAT");
            titleLabel.setFont(ChessTheme.FONT_SUBTITLE);
            titleLabel.setForeground(color == PlayerColor.WHITE ? ChessTheme.MLBB_CYAN : ChessTheme.GOLD_PRIMARY);
            titleLabel.setAlignmentX(LEFT_ALIGNMENT);
            titleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

            seatStatusLabel = new JLabel();
            seatStatusLabel.setFont(ChessTheme.FONT_BODY);
            seatStatusLabel.setForeground(ChessTheme.TEXT_PRIMARY);
            seatStatusLabel.setAlignmentX(LEFT_ALIGNMENT);
            seatStatusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

            headerStack.add(titleLabel);
            headerStack.add(Box.createVerticalStrut(4));
            headerStack.add(seatStatusLabel);

            usernameField = createField();
            pinField = createPinField();
            usernameField.getAccessibleContext().setAccessibleName(color.name() + " username");
            pinField.getAccessibleContext().setAccessibleName(color.name() + " four digit PIN");

            JPanel inputGrid = new JPanel(new GridBagLayout());
            inputGrid.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(6, 0, 6, 8);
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
            gbc.insets = new Insets(6, 0, 6, 0);
            inputGrid.add(usernameField, gbc);

            JLabel pinLbl = new JLabel("4-Digit PIN:");
            pinLbl.setForeground(ChessTheme.TEXT_SECONDARY);
            pinLbl.setFont(ChessTheme.FONT_SMALL);
            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.weightx = 0.0;
            gbc.insets = new Insets(6, 0, 6, 8);
            inputGrid.add(pinLbl, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(6, 0, 6, 0);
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
            feedbackLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

            bottomStack.add(btnRow);
            bottomStack.add(Box.createVerticalStrut(8));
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
                feedbackLabel.setText("MariaDB offline; Guest mode active.");
            } else if (feedbackLabel.getText().startsWith("Controlled by")
                    || feedbackLabel.getText().startsWith("MariaDB offline")) {
                feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
                feedbackLabel.setText("Enter username & 4-digit PIN to sign in, or click Register.");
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
            JTextField f = new JTextField(14);
            f.setFont(ChessTheme.FONT_BODY);
            f.setBackground(ChessTheme.BG_WINDOW);
            f.setForeground(ChessTheme.TEXT_PRIMARY);
            f.setCaretColor(ChessTheme.GOLD_PRIMARY);
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));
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
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));
            return f;
        }
    }
}
