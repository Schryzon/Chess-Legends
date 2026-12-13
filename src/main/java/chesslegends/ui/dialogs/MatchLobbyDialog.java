package chesslegends.ui.dialogs;

import chesslegends.controller.GameController;
import chesslegends.controller.MatchConfig;
import chesslegends.controller.PlayerSeat;
import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import chesslegends.ui.ChessTheme;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

@SuppressWarnings("serial")
public final class MatchLobbyDialog extends JDialog {

    private final GameController controller;
    private final JRadioButton localPvpRadio;
    private final JRadioButton vsAiRadio;
    private final JComboBox<AiDifficulty> aiDifficultyCombo;
    private final JComboBox<TimeControl> timeControlCombo;
    private final JLabel dbBannerLabel;
    private final JLabel rankedSummaryLabel;

    private final SeatAuthCard whiteSeatCard;
    private final SeatAuthCard blackSeatCard;

    private MatchConfig selectedConfig;

    public MatchLobbyDialog(Window owner, GameController controller, MatchConfig initialConfig) {
        super(owner, "Match Lobby Setup", ModalityType.APPLICATION_MODAL);
        this.controller = controller;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(new Dimension(760, 580));
        setMinimumSize(new Dimension(660, 520));

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ChessTheme.BG_WINDOW);
        root.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setOpaque(false);

        ImageIcon logo = ChessTheme.loadScaledImage("assets/Logo-Wide-Spectrum.png", 340, 90);
        if (logo != null) {
            JLabel logoLabel = new JLabel(logo);
            logoLabel.setHorizontalAlignment(JLabel.CENTER);
            header.add(logoLabel, BorderLayout.NORTH);
        } else {
            JLabel fallbackTitle = new JLabel("Chess Legends: Beng Beng", JLabel.CENTER);
            fallbackTitle.setFont(ChessTheme.FONT_TITLE);
            fallbackTitle.setForeground(ChessTheme.ACCENT_MAGENTA);
            header.add(fallbackTitle, BorderLayout.NORTH);
        }

        dbBannerLabel = new JLabel("", JLabel.CENTER);
        dbBannerLabel.setFont(ChessTheme.FONT_SMALL);
        dbBannerLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        dbBannerLabel.setText("Checking MariaDB; Guest matches remain available.");
        header.add(dbBannerLabel, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);

        JPanel modeCard = new JPanel(new GridBagLayout());
        modeCard.setBackground(ChessTheme.BG_SURFACE);
        modeCard.setBorder(ChessTheme.cardBorder());
        GridBagConstraints mg = new GridBagConstraints();
        mg.insets = new Insets(4, 6, 4, 6);
        mg.anchor = GridBagConstraints.WEST;

        localPvpRadio = new JRadioButton("Local PvP (2 Players)");
        vsAiRadio = new JRadioButton("Vs AI");
        styleRadio(localPvpRadio);
        styleRadio(vsAiRadio);

        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(localPvpRadio);
        modeGroup.add(vsAiRadio);

        aiDifficultyCombo = new JComboBox<>(AiDifficulty.values());
        timeControlCombo = new JComboBox<>(TimeControl.values());
        styleCombo(aiDifficultyCombo);
        styleCombo(timeControlCombo);
        localPvpRadio.getAccessibleContext().setAccessibleDescription(
                "Play against another person at this computer.");
        vsAiRadio.getAccessibleContext().setAccessibleDescription(
                "Play as White against the computer as Black.");
        aiDifficultyCombo.getAccessibleContext().setAccessibleName("AI difficulty");
        timeControlCombo.getAccessibleContext().setAccessibleName("Match clock control");

        if (initialConfig != null && initialConfig.isVsAi()) {
            vsAiRadio.setSelected(true);
            aiDifficultyCombo.setSelectedItem(initialConfig.aiDifficulty());
        } else {
            localPvpRadio.setSelected(true);
        }
        if (initialConfig != null) {
            timeControlCombo.setSelectedItem(initialConfig.timeControl());
        }

        mg.gridx = 0;
        mg.gridy = 0;
        modeCard.add(localPvpRadio, mg);
        mg.gridx = 1;
        modeCard.add(vsAiRadio, mg);
        mg.gridx = 2;
        JLabel diffLabel = new JLabel("AI Difficulty:");
        diffLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        diffLabel.setFont(ChessTheme.FONT_BODY);
        modeCard.add(diffLabel, mg);
        mg.gridx = 3;
        modeCard.add(aiDifficultyCombo, mg);

        mg.gridx = 4;
        JLabel tcLabel = new JLabel("Clock:");
        tcLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        tcLabel.setFont(ChessTheme.FONT_BODY);
        modeCard.add(tcLabel, mg);
        mg.gridx = 5;
        modeCard.add(timeControlCombo, mg);

        JPanel seatsPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        seatsPanel.setOpaque(false);

        PlayerSeat initWhite = initialConfig != null
                ? initialConfig.whiteSeat()
                : PlayerSeat.guest(PlayerColor.WHITE);
        PlayerSeat initBlack = initialConfig != null && !initialConfig.isVsAi()
                ? initialConfig.blackSeat()
                : PlayerSeat.guest(PlayerColor.BLACK);

        whiteSeatCard = new SeatAuthCard(PlayerColor.WHITE, initWhite);
        blackSeatCard = new SeatAuthCard(PlayerColor.BLACK, initBlack);
        seatsPanel.add(whiteSeatCard);
        seatsPanel.add(blackSeatCard);

        rankedSummaryLabel = new JLabel(" ", JLabel.CENTER);
        rankedSummaryLabel.setFont(ChessTheme.FONT_BODY);

        body.add(modeCard, BorderLayout.NORTH);
        body.add(seatsPanel, BorderLayout.CENTER);
        body.add(rankedSummaryLabel, BorderLayout.SOUTH);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        JButton cancelButton = ChessTheme.createSecondaryButton("Cancel");
        JButton startButton = ChessTheme.createPrimaryButton("Start Match");

        cancelButton.addActionListener(e -> dispose());
        startButton.addActionListener(e -> confirmAndStart());

        localPvpRadio.addActionListener(e -> refreshModeUi());
        vsAiRadio.addActionListener(e -> refreshModeUi());
        aiDifficultyCombo.addActionListener(e -> refreshModeUi());

        footer.add(cancelButton);
        footer.add(startButton);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(startButton);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        refreshModeUi();
        setLocationRelativeTo(owner);
        controller.checkDatabaseAvailabilityAsync(available -> {
            updateDbBanner();
            whiteSeatCard.refreshDatabaseAvailability();
            blackSeatCard.refreshDatabaseAvailability();
            refreshModeUi();
        });
    }

    public MatchConfig getSelectedConfig() {
        return selectedConfig;
    }

    private void updateDbBanner() {
        if (controller.isDatabaseOnline()) {
            dbBannerLabel.setForeground(ChessTheme.SUCCESS);
            dbBannerLabel.setText("MariaDB Online: Log in with Username + 4-Digit PIN for Ranked ELO matches.");
        } else {
            dbBannerLabel.setForeground(ChessTheme.WARNING);
            dbBannerLabel.setText("MariaDB Offline: Matches run in Guest (Unranked) mode.");
        }
    }

    private void refreshModeUi() {
        boolean vsAi = vsAiRadio.isSelected();
        aiDifficultyCombo.setEnabled(vsAi);
        AiDifficulty diff = (AiDifficulty) aiDifficultyCombo.getSelectedItem();
        blackSeatCard.setAiMode(vsAi, diff);

        MatchConfig preview = buildCandidateConfig();
        if (preview.isRankedMatch(controller.isDatabaseOnline())) {
            rankedSummaryLabel.setForeground(ChessTheme.SUCCESS);
            rankedSummaryLabel.setText("Match Mode: RANKED (ELO updates active)");
        } else if (!vsAi
                && whiteSeatCard.seat.isRegisteredHuman()
                && blackSeatCard.seat.isRegisteredHuman()
                && whiteSeatCard.seat.registeredPlayer().getPlayerId()
                        == blackSeatCard.seat.registeredPlayer().getPlayerId()) {
            rankedSummaryLabel.setForeground(ChessTheme.WARNING);
            rankedSummaryLabel.setText("Same account on both seats: treated as Unranked.");
        } else {
            rankedSummaryLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            rankedSummaryLabel.setText("Match Mode: UNRANKED (Guest or offline session)");
        }
    }

    private MatchConfig buildCandidateConfig() {
        TimeControl tc = (TimeControl) timeControlCombo.getSelectedItem();
        if (tc == null) {
            tc = TimeControl.NORMAL;
        }
        boolean vsAi = vsAiRadio.isSelected();
        AiDifficulty diff = vsAi ? (AiDifficulty) aiDifficultyCombo.getSelectedItem() : null;
        PlayerSeat black = vsAi ? PlayerSeat.ai(PlayerColor.BLACK, diff) : blackSeatCard.seat;
        return new MatchConfig(tc, diff, whiteSeatCard.seat, black);
    }

    private void confirmAndStart() {
        selectedConfig = buildCandidateConfig();
        dispose();
    }

    private static void styleRadio(JRadioButton radio) {
        radio.setOpaque(false);
        radio.setForeground(ChessTheme.TEXT_PRIMARY);
        radio.setFont(ChessTheme.FONT_BODY);
    }

    private static void styleCombo(JComboBox<?> combo) {
        combo.setBackground(ChessTheme.BG_ELEVATED);
        combo.setForeground(ChessTheme.TEXT_PRIMARY);
        combo.setFont(ChessTheme.FONT_BODY);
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

            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(ChessTheme.BG_SURFACE);
            setBorder(ChessTheme.accentBorder());

            JLabel titleLabel = new JLabel(color == PlayerColor.WHITE ? "WHITE SEAT" : "BLACK SEAT");
            titleLabel.setFont(ChessTheme.FONT_SUBTITLE);
            titleLabel.setForeground(ChessTheme.ACCENT_MAGENTA);
            titleLabel.setAlignmentX(LEFT_ALIGNMENT);

            seatStatusLabel = new JLabel();
            seatStatusLabel.setFont(ChessTheme.FONT_BODY);
            seatStatusLabel.setForeground(ChessTheme.TEXT_PRIMARY);
            seatStatusLabel.setAlignmentX(LEFT_ALIGNMENT);

            usernameField = createField();
            pinField = createPinField();
            usernameField.getAccessibleContext().setAccessibleName(color.name() + " username");
            pinField.getAccessibleContext().setAccessibleName(color.name() + " four digit PIN");

            JPanel inputGrid = new JPanel(new GridBagLayout());
            inputGrid.setOpaque(false);
            inputGrid.setAlignmentX(LEFT_ALIGNMENT);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(4, 2, 4, 4);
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
            inputGrid.add(usernameField, gbc);

            JLabel pinLbl = new JLabel("4-Digit PIN:");
            pinLbl.setForeground(ChessTheme.TEXT_SECONDARY);
            pinLbl.setFont(ChessTheme.FONT_SMALL);
            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.weightx = 0.0;
            inputGrid.add(pinLbl, gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            inputGrid.add(pinField, gbc);

            JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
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

            add(titleLabel);
            add(Box.createVerticalStrut(4));
            add(seatStatusLabel);
            add(Box.createVerticalStrut(8));
            add(inputGrid);
            add(Box.createVerticalStrut(8));
            add(btnRow);
            add(Box.createVerticalStrut(6));
            add(feedbackLabel);

            updateSeatLabel();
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
                seatStatusLabel.setText("Bot (" + d.name() + ") - Virtual ELO " + d.getVirtualElo());
                feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
                feedbackLabel.setText("Controlled by AI engine.");
                return;
            }
            updateSeatLabel();
            if (!controller.isDatabaseOnline()) {
                feedbackLabel.setForeground(ChessTheme.WARNING);
                feedbackLabel.setText("MariaDB offline; Guest mode active.");
            } else if ("Controlled by AI engine.".equals(feedbackLabel.getText())) {
                feedbackLabel.setText(" ");
            }
        }

        void refreshDatabaseAvailability() {
            setAiMode(aiMode, (AiDifficulty) aiDifficultyCombo.getSelectedItem());
        }

        private void signIn() {
            String username = usernameField.getText().trim();
            String pin = new String(pinField.getPassword()).trim();
            loginButton.setEnabled(false);
            feedbackLabel.setForeground(ChessTheme.ACCENT_MAGENTA_HOVER);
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
                        feedbackLabel.setText("Signed in as " + player.getUsername());
                        updateDbBanner();
                        refreshModeUi();
                    },
                    err -> {
                        loginButton.setEnabled(controller.isDatabaseOnline() && !aiMode);
                        feedbackLabel.setForeground(ChessTheme.DANGER);
                        feedbackLabel.setText(err);
                        updateDbBanner();
                    });
        }

        private void openQuickRegister() {
            QuickRegisterDialog dlg = new QuickRegisterDialog(MatchLobbyDialog.this, controller);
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
                refreshModeUi();
            }
        }

        private void useGuest() {
            seat = PlayerSeat.guest(color);
            updateSeatLabel();
            feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
            feedbackLabel.setText("Switched to Guest (Unranked).");
            refreshModeUi();
        }

        private void updateSeatLabel() {
            seatStatusLabel.setText(seat.getDisplayName() + " (" + seat.getRankBadgeText() + ")");
        }

        private JTextField createField() {
            JTextField f = new JTextField(14);
            f.setFont(ChessTheme.FONT_BODY);
            f.setBackground(ChessTheme.BG_WINDOW);
            f.setForeground(ChessTheme.TEXT_PRIMARY);
            f.setCaretColor(ChessTheme.ACCENT_MAGENTA);
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                    BorderFactory.createEmptyBorder(4, 6, 4, 6)));
            return f;
        }

        private JPasswordField createPinField() {
            JPasswordField f = new JPasswordField(8);
            f.setFont(ChessTheme.FONT_BODY);
            f.setBackground(ChessTheme.BG_WINDOW);
            f.setForeground(ChessTheme.TEXT_PRIMARY);
            f.setCaretColor(ChessTheme.ACCENT_MAGENTA);
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                    BorderFactory.createEmptyBorder(4, 6, 4, 6)));
            return f;
        }
    }
}
