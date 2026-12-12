package chesslegends.ui;

import chesslegends.controller.MatchConfig;
import chesslegends.domain.model.enums.TimeControl;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

@SuppressWarnings("serial")
public final class TimeControlPanel extends JPanel {

    private final JLabel matchSummaryLabel;
    private final JLabel selectedSummaryLabel;
    private final JToggleButton normalButton;
    private final JToggleButton blitzButton;
    private final JToggleButton flashButton;

    private MatchConfig matchConfig;
    private TimeControl selectedTimeControl = TimeControl.NORMAL;
    private Runnable onBack;
    private Consumer<MatchConfig> onStartMatch;

    public TimeControlPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 22));
        setBorder(BorderFactory.createEmptyBorder(24, 32, 28, 32));

        JPanel header = new JPanel(new BorderLayout(0, 9));
        header.setOpaque(false);
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        titleRow.setOpaque(false);

        JButton backButton = ChessTheme.createSecondaryButton("<- Kembali ke Pengaturan");
        backButton.addActionListener(e -> {
            if (onBack != null) {
                onBack.run();
            }
        });
        JLabel step = stepBadge("STEP 3 OF 4  |  TIME CONTROL", ChessTheme.MLBB_CYAN);
        titleRow.add(backButton);
        titleRow.add(step);

        matchSummaryLabel = new JLabel("Atur durasi pertandingan");
        matchSummaryLabel.setFont(ChessTheme.FONT_SUBTITLE);
        matchSummaryLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        header.add(titleRow, BorderLayout.NORTH);
        header.add(matchSummaryLabel, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setOpaque(false);
        JLabel heading = new JLabel("PILIH WAKTU PER PEMAIN", JLabel.CENTER);
        heading.setFont(ChessTheme.FONT_HERO);
        heading.setForeground(ChessTheme.ACCENT_MAGENTA);

        JPanel options = new JPanel(new GridLayout(1, 3, 18, 0));
        options.setOpaque(false);
        options.setPreferredSize(new Dimension(900, 225));
        normalButton = createOption("NORMAL", "10:00", "AI berpikir hingga 2 detik per giliran");
        blitzButton = createOption("BLITZ", "03:00", "AI berpikir hingga 0,9 detik per giliran");
        flashButton = createOption("FLASH", "01:00", "AI berpikir hingga 0,25 detik per giliran");
        ButtonGroup group = new ButtonGroup();
        group.add(normalButton);
        group.add(blitzButton);
        group.add(flashButton);
        normalButton.addActionListener(e -> selectTimeControl(TimeControl.NORMAL));
        blitzButton.addActionListener(e -> selectTimeControl(TimeControl.BLITZ));
        flashButton.addActionListener(e -> selectTimeControl(TimeControl.FLASH));
        options.add(normalButton);
        options.add(blitzButton);
        options.add(flashButton);

        selectedSummaryLabel = new JLabel("NORMAL  |  10 menit untuk setiap pemain", JLabel.CENTER);
        selectedSummaryLabel.setFont(ChessTheme.FONT_SUBTITLE);
        selectedSummaryLabel.setForeground(ChessTheme.MLBB_CYAN);
        selectTimeControl(TimeControl.NORMAL);
        center.add(heading, BorderLayout.NORTH);
        center.add(options, BorderLayout.CENTER);
        center.add(selectedSummaryLabel, BorderLayout.SOUTH);

        JButton startButton = ChessTheme.createPrimaryButton("MULAI PERTANDINGAN  ->");
        startButton.setPreferredSize(new Dimension(300, 48));
        startButton.addActionListener(e -> {
            if (matchConfig != null && onStartMatch != null) {
                onStartMatch.accept(new MatchConfig(
                        selectedTimeControl,
                        matchConfig.aiDifficulty(),
                        matchConfig.whiteSeat(),
                        matchConfig.blackSeat()));
            }
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(startButton);

        add(header, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setOnStartMatch(Consumer<MatchConfig> onStartMatch) {
        this.onStartMatch = onStartMatch;
    }

    public void enterTimeControl(MatchConfig matchConfig) {
        this.matchConfig = matchConfig;
        if (matchConfig != null) {
            matchSummaryLabel.setText(matchConfig.isVsAi()
                    ? "Vs AI · " + matchConfig.aiDifficulty().name() + " · Putih melawan AI"
                    : "Local PvP · dua pemain pada satu perangkat");
        }
    }

    private void selectTimeControl(TimeControl timeControl) {
        selectedTimeControl = timeControl;
        normalButton.setSelected(timeControl == TimeControl.NORMAL);
        blitzButton.setSelected(timeControl == TimeControl.BLITZ);
        flashButton.setSelected(timeControl == TimeControl.FLASH);
        styleOption(normalButton);
        styleOption(blitzButton);
        styleOption(flashButton);
        String duration = switch (timeControl) {
            case NORMAL -> "10 menit";
            case BLITZ -> "3 menit";
            case FLASH -> "1 menit";
        };
        selectedSummaryLabel.setText(timeControl.name() + "  |  " + duration + " untuk setiap pemain");
    }

    private static JToggleButton createOption(String title, String duration, String detail) {
        JToggleButton button = new JToggleButton("<html><div style='text-align:center'>"
                + "<b>" + title + "</b><br><span style='font-size:20px'>" + duration + "</span><br>"
                + "<span style='font-size:10px'>" + detail + "</span></div></html>");
        button.setFont(ChessTheme.FONT_SUBTITLE);
        button.setForeground(ChessTheme.TEXT_PRIMARY);
        button.setBackground(ChessTheme.BG_ELEVATED);
        button.setFocusPainted(true);
        button.setOpaque(true);
        button.getAccessibleContext().setAccessibleName(title + ", " + duration + " per pemain");
        button.getAccessibleContext().setAccessibleDescription(detail);
        styleOption(button);
        return button;
    }

    private static void styleOption(JToggleButton button) {
        Color accent = button.isSelected() ? ChessTheme.MLBB_CYAN : ChessTheme.BORDER_SUBTLE;
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, button.isSelected() ? 2 : 1),
                BorderFactory.createEmptyBorder(20, 14, 20, 14)));
        if (button.isSelected()) {
            button.setBackground(new Color(52, 33, 79));
            button.setForeground(ChessTheme.ACCENT_MAGENTA_HOVER);
        } else {
            button.setBackground(ChessTheme.BG_ELEVATED);
            button.setForeground(ChessTheme.TEXT_PRIMARY);
        }
    }

    private static JLabel stepBadge(String text, Color accent) {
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
}
