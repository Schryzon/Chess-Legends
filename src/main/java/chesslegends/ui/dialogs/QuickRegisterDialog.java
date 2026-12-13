package chesslegends.ui.dialogs;

import chesslegends.controller.GameController;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import chesslegends.ui.ChessTheme;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

@SuppressWarnings("serial")
public final class QuickRegisterDialog extends JDialog {

    private final GameController controller;
    private final JTextField usernameField;
    private final JPasswordField pinField;
    private final JPasswordField confirmPinField;
    private final JLabel feedbackLabel;
    private final JButton registerButton;
    private final JButton cancelButton;

    private PlayerEntity createdPlayer;

    public QuickRegisterDialog(Window owner, GameController controller) {
        super(owner, "Quick Register Account", ModalityType.APPLICATION_MODAL);
        this.controller = controller;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ChessTheme.BG_SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Create Ranked Account (Starts at 1200 ELO)");
        title.setFont(ChessTheme.FONT_SUBTITLE);
        title.setForeground(ChessTheme.ACCENT_MAGENTA);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        usernameField = createStyledTextField(18);
        pinField = createStyledPinField();
        confirmPinField = createStyledPinField();
        usernameField.getAccessibleContext().setAccessibleName("Username, 3 to 32 characters");
        pinField.getAccessibleContext().setAccessibleName("Four digit PIN");
        confirmPinField.getAccessibleContext().setAccessibleName("Confirm four digit PIN");

        addRow(form, gbc, 0, "Username (3-32 chars):", usernameField);
        addRow(form, gbc, 1, "4-Digit PIN:", pinField);
        addRow(form, gbc, 2, "Confirm 4-Digit PIN:", confirmPinField);

        feedbackLabel = new JLabel(" ");
        feedbackLabel.setFont(ChessTheme.FONT_SMALL);
        feedbackLabel.setForeground(ChessTheme.TEXT_SECONDARY);
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        form.add(feedbackLabel, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        cancelButton = ChessTheme.createSecondaryButton("Cancel");
        registerButton = ChessTheme.createPrimaryButton("Create Account");

        cancelButton.addActionListener(e -> dispose());
        registerButton.addActionListener(e -> submitRegistration());

        buttons.add(cancelButton);
        buttons.add(registerButton);

        root.add(title, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(registerButton);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setLocationRelativeTo(owner);
    }

    public PlayerEntity getCreatedPlayer() {
        return createdPlayer;
    }

    private void submitRegistration() {
        String username = usernameField.getText().trim();
        String pin = new String(pinField.getPassword()).trim();
        String confirmPin = new String(confirmPinField.getPassword()).trim();

        if (!pin.equals(confirmPin)) {
            feedbackLabel.setForeground(ChessTheme.DANGER);
            feedbackLabel.setText("PIN confirmation does not match.");
            return;
        }

        registerButton.setEnabled(false);
        cancelButton.setEnabled(false);
        feedbackLabel.setForeground(ChessTheme.ACCENT_MAGENTA_HOVER);
        feedbackLabel.setText("Creating account...");

        controller.registerPlayerAsync(
                username,
                pin,
                player -> {
                    createdPlayer = player;
                    dispose();
                },
                errorMessage -> {
                    registerButton.setEnabled(true);
                    cancelButton.setEnabled(true);
                    feedbackLabel.setForeground(ChessTheme.DANGER);
                    feedbackLabel.setText(errorMessage);
                });
    }

    private static void addRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        JLabel label = new JLabel(labelText);
        label.setFont(ChessTheme.FONT_BODY);
        label.setForeground(ChessTheme.TEXT_PRIMARY);
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private static JTextField createStyledTextField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(ChessTheme.FONT_BODY);
        field.setBackground(ChessTheme.BG_WINDOW);
        field.setForeground(ChessTheme.TEXT_PRIMARY);
        field.setCaretColor(ChessTheme.ACCENT_MAGENTA);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        return field;
    }

    private static JPasswordField createStyledPinField() {
        JPasswordField field = new JPasswordField(8);
        field.setFont(ChessTheme.FONT_BODY);
        field.setBackground(ChessTheme.BG_WINDOW);
        field.setForeground(ChessTheme.TEXT_PRIMARY);
        field.setCaretColor(ChessTheme.ACCENT_MAGENTA);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChessTheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        return field;
    }
}
