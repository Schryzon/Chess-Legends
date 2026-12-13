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
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.AbstractAction;

// Step 1 of 3: Select Local PvP or Vs AI before configuring difficulty, clock, and seats.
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
        setLayout(new BorderLayout(0, 18));
        setBorder(BorderFactory.createEmptyBorder(18, 28, 24, 28));

        // Top navigation bar: step pill + DB badge + Leaderboard / SFX controls
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        JPanel leftStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftStatus.setOpaque(false);
        JLabel stepPill = createStepBadge("STEP 1 OF 4  |  CHOOSE MODE", ChessTheme.MLBB_CYAN);
        dbStatusLabel = new JLabel("Checking MariaDB...");
        dbStatusLabel.setFont(ChessTheme.FONT_SMALL);
        dbStatusLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        leftStatus.add(stepPill);
        leftStatus.add(dbStatusLabel);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        JButton guideButton = ChessTheme.createSecondaryButton("Cara Bermain & Info");
        guideButton.addActionListener(e -> new GameGuideDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this)).setVisible(true));
        rightActions.add(guideButton);
        JButton leaderboardBtn = ChessTheme.createSecondaryButton("Leaderboard");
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
            sfxButton = ChessTheme.createSecondaryButton("SFX: ON");
            sfxButton.addActionListener(e -> {
                if (onToggleSfx != null) {
                    onToggleSfx.run();
                }
            });
            rightActions.add(sfxButton);
        }

        topBar.add(leftStatus, BorderLayout.WEST);
        topBar.add(rightActions, BorderLayout.EAST);

        // Center showcase: Logo + Stepper + Two Artistic Mode Cards
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        ImageIcon logo = ChessTheme.loadScaledImage("assets/Logo-Wide-Spectrum.png", 400, 118);
        if (logo != null) {
            JLabel logoLabel = new JLabel(logo);
            logoLabel.setAlignmentX(CENTER_ALIGNMENT);
            center.add(logoLabel);
        } else {
            JLabel title = new JLabel("CHESS LEGENDS: BENG BENG");
            title.setFont(ChessTheme.FONT_HERO);
            title.setForeground(ChessTheme.ACCENT_MAGENTA);
            title.setAlignmentX(CENTER_ALIGNMENT);
            center.add(title);
        }

        center.add(Box.createVerticalStrut(10));
        JLabel subtitle = new JLabel("Tactical 8x8 Chess with 6 Signature Skills & Sudden-Death Clocks");
        subtitle.setFont(ChessTheme.FONT_BODY);
        subtitle.setForeground(ChessTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        center.add(subtitle);

        center.add(Box.createVerticalStrut(22));

        JPanel cardsWrap = new JPanel(new GridLayout(1, 2, 24, 0));
        cardsWrap.setOpaque(false);
        cardsWrap.setMaximumSize(new Dimension(860, 290));
        cardsWrap.setPreferredSize(new Dimension(820, 270));

        pvpCard = new ModeCard(
                "LOCAL PVP",
                "Two Players on One Device",
                "Pass-and-play tactical duel with sudden-death clocks and K=32 Ranked ELO for distinct accounts.",
                PieceType.KNIGHT,
                PlayerColor.WHITE,
                ChessTheme.ACCENT_MAGENTA,
                () -> selectAndAdvance(false));

        aiCard = new ModeCard(
                "VS AI",
                "Challenge Tactical Alpha-Beta AI",
                "Play as White against Easy, Medium, or Hard AI engines with K=16 Ranked ELO support.",
                PieceType.KING,
                PlayerColor.BLACK,
                ChessTheme.MLBB_CYAN,
                () -> selectAndAdvance(true));

        cardsWrap.add(pvpCard);
        cardsWrap.add(aiCard);
        center.add(cardsWrap);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        footer.setOpaque(false);
        nextButton = ChessTheme.createPrimaryButton("Continue to Match Setup  ->");
        nextButton.setPreferredSize(new Dimension(260, 44));
        nextButton.addActionListener(e -> {
            if (onContinueToSetup != null) {
                onContinueToSetup.accept(vsAiSelected);
            }
        });
        footer.add(nextButton);

        add(topBar, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        setSelectedMode(true);
    }

    public void setOnContinueToSetup(Consumer<Boolean> onContinueToSetup) {
        this.onContinueToSetup = onContinueToSetup;
    }

    public void setDatabaseStatus(boolean online, String message) {
        dbStatusLabel.setText(message);
        dbStatusLabel.setForeground(online ? ChessTheme.SUCCESS : ChessTheme.WARNING);
    }

    public void setSfxMuted(boolean muted) {
        sfxButton.setText(muted ? "SFX: OFF" : "SFX: ON");
    }

    public void setSelectedMode(boolean vsAi) {
        this.vsAiSelected = vsAi;
        pvpCard.setSelected(!vsAi);
        aiCard.setSelected(vsAi);
        nextButton.setText(vsAi ? "Continue with VS AI  ->" : "Continue with Local PvP  ->");
    }

    private void selectAndAdvance(boolean vsAi) {
        setSelectedMode(vsAi);
        if (onContinueToSetup != null) {
            onContinueToSetup.accept(vsAi);
        }
    }

    private static JLabel createStepBadge(String text, Color accent) {
        JLabel badge = new JLabel(text);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        badge.setForeground(accent);
        badge.setOpaque(true);
        badge.setBackground(new Color(28, 19, 45));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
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
            setLayout(new BorderLayout(0, 10));
            setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            getAccessibleContext().setAccessibleName(title + ", " + subtitle);
            getAccessibleContext().setAccessibleDescription(description + " Tekan Enter untuk memilih.");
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
                        int size = 76;
                        int x = (getWidth() - size) / 2;
                        int y = (getHeight() - size) / 2;
                        MythicalPieceRenderer.drawMiniPiece(g2, emblem, emblemColor, x, y, size);
                    } finally {
                        g2.dispose();
                    }
                }
            };
            emblemCanvas.setOpaque(false);
            emblemCanvas.setPreferredSize(new Dimension(96, 86));

            JPanel textStack = new JPanel();
            textStack.setOpaque(false);
            textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));

            JLabel titleLbl = new JLabel(title);
            titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
            titleLbl.setForeground(accent);
            titleLbl.setAlignmentX(CENTER_ALIGNMENT);

            JLabel subLbl = new JLabel(subtitle);
            subLbl.setFont(ChessTheme.FONT_SUBTITLE);
            subLbl.setForeground(ChessTheme.TEXT_PRIMARY);
            subLbl.setAlignmentX(CENTER_ALIGNMENT);

            JLabel descLbl = new JLabel("<html><div style='text-align:center;'>" + description + "</div></html>");
            descLbl.setFont(ChessTheme.FONT_BODY);
            descLbl.setForeground(ChessTheme.TEXT_SECONDARY);
            descLbl.setHorizontalAlignment(JLabel.CENTER);
            descLbl.setAlignmentX(CENTER_ALIGNMENT);

            textStack.add(titleLbl);
            textStack.add(Box.createVerticalStrut(4));
            textStack.add(subLbl);
            textStack.add(Box.createVerticalStrut(10));
            textStack.add(descLbl);

            JLabel cta = new JLabel("Click to Select & Continue  ->", JLabel.CENTER);
            cta.setFont(new Font("Segoe UI", Font.BOLD, 12));
            cta.setForeground(accent);

            add(emblemCanvas, BorderLayout.NORTH);
            add(textStack, BorderLayout.CENTER);
            add(cta, BorderLayout.SOUTH);

            addMouseListener(new MouseAdapter() {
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
                    if (onActivate != null) {
                        onActivate.run();
                    }
                }
            });
            MouseAdapter childClickListener = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    if (onActivate != null) {
                        onActivate.run();
                    }
                }
            };
            emblemCanvas.addMouseListener(childClickListener);
            textStack.addMouseListener(childClickListener);
            titleLbl.addMouseListener(childClickListener);
            subLbl.addMouseListener(childClickListener);
            descLbl.addMouseListener(childClickListener);
            cta.addMouseListener(childClickListener);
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
                        0, 0, new Color(25, 16, 46, 236),
                        0, h, new Color(13, 10, 26, 242)));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);

                boolean focused = isFocusOwner();
                if (selected || hovered || focused) {
                    g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), selected ? 34 : 18));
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
