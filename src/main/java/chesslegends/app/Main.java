package chesslegends.app;

import chesslegends.controller.GameController;
import chesslegends.ui.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Keep default Look and Feel if cross-platform fails.
            }
            GameController controller = new GameController();
            MainFrame frame = new MainFrame(controller);
            frame.setVisible(true);
            frame.initializeAndStartDefaultMatch();
        });
    }
}
