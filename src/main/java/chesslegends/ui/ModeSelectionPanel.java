package chesslegends.ui;

import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

// Mode selection landing screen: Local PvP or Vs AI.
@SuppressWarnings("serial")
public final class ModeSelectionPanel extends JPanel {

    private final ModeCard pvpCard;
    private final ModeCard aiCard;
    private final JLabel dbStatusLabel;
    private final JButton nextButton;
    private final JButton sfxButton;

    private boolean vsAiSelected = true;
    private Consumer<Boolean> onContinueToSetup;

    public ModeSelectionPanel(Runnable onOpenLeaderboard, Runnable onToggleSfx, JButton sfxMirrorButton) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        JPanel leftStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftStatus.setOpaque(false);
        JLabel titlePill = createPageBadge("CHOOSE MODE", ChessTheme.GOLD_PRIMARY);
        dbStatusLabel = ChessTheme.createConnectionBadge();
        leftStatus.add(titlePill);
        leftStatus.add(dbStatusLabel);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        JButton guideButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.HELP, 18, ChessTheme.TEXT_PRIMARY),
                "Match Guide",
                false);
        guideButton.addActionListener(e -> new GameGuideDialog(
                SwingUtilities.getWindowAncestor(this)).setVisible(true));
        rightActions.add(guideButton);

        JButton leaderboardBtn = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.LEADERBOARD, 18, ChessTheme.GOLD_PRIMARY),
                "Leaderboard",
                false);
        leaderboardBtn.addActionListener(e -> {
            if (onOpenLeaderboard != null) {
                onOpenLeaderboard.run();
            }
        });
        rightActions.add(leaderboardBtn);

        if (sfxMirrorButton != null) {
            sfxButton = sfxMirrorButton;
            rightActions.add(sfxButton);
        } else {
            sfxButton = ChessTheme.createIconButton(
                    UiIcons.of(UiIcons.Kind.VOLUME_ON, 18, ChessTheme.TEXT_PRIMARY),
                    "Sound Effects: ON",
                    false);
            sfxButton.addActionListener(e -> {
                if (onToggleSfx != null) {
                    onToggleSfx.run();
                }
            });
            rightActions.add(sfxButton);
        }

        topBar.add(leftStatus, BorderLayout.WEST);
        topBar.add(rightActions, BorderLayout.EAST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        center.add(Box.createVerticalGlue());

        ImageIcon logo = ChessTheme.loadScaledImage("assets/Logo-Wide.png", 360, 122);
        if (logo != null) {
            JLabel logoLabel = new JLabel(logo, JLabel.CENTER);
            logoLabel.setAlignmentX(CENTER_ALIGNMENT);
            center.add(logoLabel);
        } else {
            JLabel title = new JLabel("CHESS LEGENDS: BENG BENG", JLabel.CENTER);
            title.setFont(ChessTheme.FONT_HERO);
            title.setForeground(ChessTheme.GOLD_PRIMARY);
            title.setAlignmentX(CENTER_ALIGNMENT);
            title.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            center.add(title);
        }

        center.add(Box.createVerticalStrut(8));
        JLabel subtitle = new JLabel(
                "Tactical 8x8 Chess with 6 Signature Skills & Timed Modes",
                JLabel.CENTER);
        subtitle.setFont(ChessTheme.FONT_BODY);
        subtitle.setForeground(ChessTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        subtitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        center.add(subtitle);

        center.add(Box.createVerticalStrut(20));

        JPanel cardsWrap = new JPanel(new GridLayout(1, 2, 20, 0));
        cardsWrap.setOpaque(false);
        cardsWrap.setPreferredSize(new Dimension(780, 232));
        cardsWrap.setMaximumSize(new Dimension(840, 250));

        pvpCard = new ModeCard(
                "LOCAL PVP",
                "Two Players on One Device",
                "Pass-and-play tactical duel with timed clocks and K=32 Ranked ELO for distinct accounts.",
                PieceType.KNIGHT,
                PlayerColor.WHITE,
                ChessTheme.GOLD_PRIMARY,
                () -> setSelectedMode(false));

        aiCard = new ModeCard(
                "VS AI",
                "Challenge Tactical Alpha-Beta AI",
                "Play as White or Black against Easy, Medium, or Hard AI engines with K=16 Ranked ELO.",
                PieceType.KING,
                PlayerColor.BLACK,
                ChessTheme.MLBB_CYAN,
                () -> setSelectedMode(true));

        cardsWrap.add(pvpCard);
        cardsWrap.add(aiCard);

        JPanel cardsHolder = new JPanel(new GridBagLayout());
        cardsHolder.setOpaque(false);
        cardsHolder.setAlignmentX(CENTER_ALIGNMENT);
        cardsHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 248));
        GridBagConstraints cgc = new GridBagConstraints();
        cgc.weightx = 1.0;
        cgc.fill = GridBagConstraints.NONE;
        cardsHolder.add(cardsWrap, cgc);
        center.add(cardsHolder);

        center.add(Box.createVerticalStrut(14));

        JButton skillsButton = ChessTheme.createSecondaryButton("Learn the Signature Skills");
        skillsButton.setPreferredSize(new Dimension(260, 40));
        skillsButton.setToolTipText("Read the six signature skill rules");
        skillsButton.addActionListener(e -> new SkillsInfoDialog(
                SwingUtilities.getWindowAncestor(this)).setVisible(true));
        JPanel actionWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actionWrap.setOpaque(false);
        actionWrap.setAlignmentX(CENTER_ALIGNMENT);
        actionWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        nextButton = ChessTheme.createPrimaryButton("Continue with VS AI  ->");
        nextButton.setPreferredSize(new Dimension(250, 44));
        nextButton.addActionListener(e -> {
            if (onContinueToSetup != null) {
                onContinueToSetup.accept(vsAiSelected);
            }
        });
        actionWrap.add(skillsButton);
        actionWrap.add(nextButton);
        center.add(actionWrap);

        center.add(Box.createVerticalGlue());

        add(topBar, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        setSelectedMode(true);
    }

    public void setOnContinueToSetup(Consumer<Boolean> onContinueToSetup) {
        this.onContinueToSetup = onContinueToSetup;
    }

    public void setDatabaseStatus(boolean online, String message) {
        ChessTheme.updateConnectionBadge(dbStatusLabel, online);
    }

    public void setSfxMuted(boolean muted) {
        sfxButton.setIcon(UiIcons.of(
                muted ? UiIcons.Kind.VOLUME_OFF : UiIcons.Kind.VOLUME_ON,
                18,
                muted ? ChessTheme.TEXT_SECONDARY : ChessTheme.TEXT_PRIMARY));
        String tip = muted ? "Sound Effects: OFF" : "Sound Effects: ON";
        sfxButton.setToolTipText(tip);
        sfxButton.getAccessibleContext().setAccessibleName(tip);
    }

    public void setSelectedMode(boolean vsAi) {
        this.vsAiSelected = vsAi;
        pvpCard.setSelected(!vsAi);
        aiCard.setSelected(vsAi);
        nextButton.setText(vsAi ? "Continue with VS AI  ->" : "Continue with Local PvP  ->");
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
    private static final class ModeCard extends JPanel {
        private final Color accent;
        private boolean selected;
        private boolean hovered;

        ModeCard(
                String title,
                String subtitle,
                String description,
                PieceType emblem,
                PlayerColor emblemColor,
                Color accent,
                Runnable onActivate) {
            this.accent = accent;
            setOpaque(false);
            setLayout(new BorderLayout(0, 8));
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            getAccessibleContext().setAccessibleName(title + ", " + subtitle);
            getAccessibleContext().setAccessibleDescription(description + " Press Enter to select.");
            getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "activate");
            getActionMap().put("activate", new AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (onActivate != null) {
                        onActivate.run();
                    }
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });

            JPanel emblemCanvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    try {
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int size = 68;
                        int x = (getWidth() - size) / 2;
                        int y = (getHeight() - size) / 2;
                        MythicalPieceRenderer.drawMiniPiece(g2, emblem, emblemColor, x, y, size);
                    } finally {
                        g2.dispose();
                    }
                }
            };
            emblemCanvas.setOpaque(false);
            emblemCanvas.setPreferredSize(new Dimension(84, 74));

            JPanel textStack = new JPanel();
            textStack.setOpaque(false);
            textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));

            JLabel titleLbl = new JLabel(title, JLabel.CENTER);
            titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
            titleLbl.setForeground(accent);
            titleLbl.setAlignmentX(CENTER_ALIGNMENT);
            titleLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

            JLabel subLbl = new JLabel(subtitle, JLabel.CENTER);
            subLbl.setFont(ChessTheme.FONT_SUBTITLE);
            subLbl.setForeground(ChessTheme.TEXT_PRIMARY);
            subLbl.setAlignmentX(CENTER_ALIGNMENT);
            subLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

            JLabel descLbl = new JLabel("<html><div style='text-align:center; width:250px;'>"
                    + description + "</div></html>", JLabel.CENTER);
            descLbl.setFont(ChessTheme.FONT_BODY);
            descLbl.setForeground(ChessTheme.TEXT_SECONDARY);
            descLbl.setAlignmentX(CENTER_ALIGNMENT);
            descLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

            textStack.add(titleLbl);
            textStack.add(Box.createVerticalStrut(4));
            textStack.add(subLbl);
            textStack.add(Box.createVerticalStrut(8));
            textStack.add(descLbl);

            add(emblemCanvas, BorderLayout.NORTH);
            add(textStack, BorderLayout.CENTER);

            MouseAdapter interactionListener = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    if (onActivate != null) {
                        onActivate.run();
                    }
                }
            };
            addMouseListener(interactionListener);
            emblemCanvas.addMouseListener(interactionListener);
            textStack.addMouseListener(interactionListener);
            titleLbl.addMouseListener(interactionListener);
            subLbl.addMouseListener(interactionListener);
            descLbl.addMouseListener(interactionListener);
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                g2.setPaint(new GradientPaint(
                        0, 0, new Color(21, 36, 62, 238),
                        0, h, new Color(11, 19, 35, 244)));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);

                boolean focused = isFocusOwner();
                if (selected || hovered || focused) {
                    g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), selected ? 30 : 16));
                    g2.fillRoundRect(2, 2, w - 5, h - 5, 16, 16);
                }

                Color rim = (selected || hovered || focused) ? accent : ChessTheme.BORDER_SUBTLE;
                g2.setColor(rim);
                g2.setStroke(new BasicStroke(selected || focused ? 2.4f : (hovered ? 1.8f : 1.2f)));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 18, 18);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
