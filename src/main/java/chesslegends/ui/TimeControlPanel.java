package chesslegends.ui;

import chesslegends.controller.MatchConfig;
import chesslegends.domain.model.enums.TimeControl;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

// Match clock selector (NORMAL, BLITZ, FLASH) before entering the arena.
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
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 28, 22, 28));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);

        JButton backButton = ChessTheme.createIconButton(
                UiIcons.of(UiIcons.Kind.ARROW_BACK, 18, ChessTheme.TEXT_PRIMARY),
                "Back to Setup",
                false);
        backButton.addActionListener(e -> {
            if (onBack != null) {
                onBack.run();
            }
        });
        JLabel titleBadge = pageBadge("TIME CONTROL", ChessTheme.GOLD_PRIMARY);
        matchSummaryLabel = new JLabel("Choose match duration");
        matchSummaryLabel.setFont(ChessTheme.FONT_SUBTITLE);
        matchSummaryLabel.setForeground(ChessTheme.TEXT_PRIMARY);
        titleRow.add(backButton);
        titleRow.add(titleBadge);
        titleRow.add(matchSummaryLabel);

        header.add(titleRow, BorderLayout.NORTH);

        JPanel centerStack = new JPanel();
        centerStack.setOpaque(false);
        centerStack.setLayout(new BoxLayout(centerStack, BoxLayout.Y_AXIS));
        centerStack.add(Box.createVerticalGlue());

        JLabel heading = new JLabel("SELECT MATCH CLOCK", JLabel.CENTER);
        heading.setFont(ChessTheme.FONT_HERO);
        heading.setForeground(ChessTheme.GOLD_PRIMARY);
        heading.setAlignmentX(CENTER_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        centerStack.add(heading);

        centerStack.add(Box.createVerticalStrut(6));
        JLabel subHeading = new JLabel("Choose how much time each player gets for the match.", JLabel.CENTER);
        subHeading.setFont(ChessTheme.FONT_BODY);
        subHeading.setForeground(ChessTheme.TEXT_SECONDARY);
        subHeading.setAlignmentX(CENTER_ALIGNMENT);
        subHeading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        centerStack.add(subHeading);

        centerStack.add(Box.createVerticalStrut(24));

        JPanel options = new JPanel(new GridLayout(1, 3, 18, 0));
        options.setOpaque(false);
        options.setPreferredSize(new Dimension(800, 198));
        options.setMaximumSize(new Dimension(880, 215));
        normalButton = createOption("NORMAL", "10:00", "Standard  |  10 min per player");
        blitzButton = createOption("BLITZ", "03:00", "Rapid  |  3 min per player");
        flashButton = createOption("FLASH", "01:00", "Bullet  |  1 min per player");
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

        JPanel optionsHolder = new JPanel(new GridBagLayout());
        optionsHolder.setOpaque(false);
        optionsHolder.setAlignmentX(CENTER_ALIGNMENT);
        optionsHolder.add(options);
        centerStack.add(optionsHolder);

        centerStack.add(Box.createVerticalStrut(20));

        selectedSummaryLabel = new JLabel("NORMAL  |  10 minutes per player", JLabel.CENTER);
        selectedSummaryLabel.setFont(ChessTheme.FONT_SUBTITLE);
        selectedSummaryLabel.setForeground(ChessTheme.MLBB_CYAN);
        selectedSummaryLabel.setAlignmentX(CENTER_ALIGNMENT);
        selectedSummaryLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        centerStack.add(selectedSummaryLabel);

        centerStack.add(Box.createVerticalGlue());

        selectTimeControl(TimeControl.NORMAL);

        JButton startButton = ChessTheme.createPrimaryButton("Start Match  ->");
        startButton.setPreferredSize(new Dimension(240, 44));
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
        add(centerStack, BorderLayout.CENTER);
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
        if (matchConfig == null) {
            return;
        }
        boolean vsAi = matchConfig.isVsAi();
        matchSummaryLabel.setText(vsAi
                ? "Vs AI (" + matchConfig.aiDifficulty().name() + ")  |  " + matchConfig.whiteSeat().getDisplayName() + " vs AI"
                : "Local PvP  |  " + matchConfig.whiteSeat().getDisplayName() + " vs " + matchConfig.blackSeat().getDisplayName());
        normalButton.setText(optionHtml("NORMAL", "10:00",
                vsAi ? "Standard  |  AI up to 2.0s" : "Standard  |  10 min per player"));
        blitzButton.setText(optionHtml("BLITZ", "03:00",
                vsAi ? "Rapid  |  AI up to 0.9s" : "Rapid  |  3 min per player"));
        flashButton.setText(optionHtml("FLASH", "01:00",
                vsAi ? "Bullet  |  AI up to 0.25s" : "Bullet  |  1 min per player"));
    }

    private void selectTimeControl(TimeControl timeControl) {
        selectedTimeControl = timeControl;
        normalButton.setSelected(timeControl == TimeControl.NORMAL);
        blitzButton.setSelected(timeControl == TimeControl.BLITZ);
        flashButton.setSelected(timeControl == TimeControl.FLASH);
        ChessTheme.applyOptionToggleStyle(normalButton, 18, 14);
        ChessTheme.applyOptionToggleStyle(blitzButton, 18, 14);
        ChessTheme.applyOptionToggleStyle(flashButton, 18, 14);
        String duration = switch (timeControl) {
            case NORMAL -> "10 minutes";
            case BLITZ -> "3 minutes";
            case FLASH -> "1 minute";
        };
        selectedSummaryLabel.setText(timeControl.name() + "  |  " + duration + " per player");
    }

    private static JToggleButton createOption(String title, String duration, String detail) {
        JToggleButton button = ChessTheme.createOptionToggle(optionHtml(title, duration, detail));
        button.setFont(ChessTheme.FONT_SUBTITLE);
        button.getAccessibleContext().setAccessibleName(title + ", " + duration + " per player");
        button.getAccessibleContext().setAccessibleDescription(detail);
        ChessTheme.applyOptionToggleStyle(button, 18, 14);
        return button;
    }

    private static String optionHtml(String title, String duration, String detail) {
        return "<html><div style='text-align:center;'>"
                + "<span style='font-size:14px; color:#F5B800;'><b>" + title + "</b></span><br><br>"
                + "<span style='font-size:24px; color:#F3F6FB;'><b>" + duration + "</b></span><br><br>"
                + "<span style='font-size:11px; color:#C5D0E2;'>" + detail + "</span>"
                + "</div></html>";
    }

    private static JLabel pageBadge(String text, Color accent) {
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
}
