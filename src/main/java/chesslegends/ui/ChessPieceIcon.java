package chesslegends.ui;

import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.Icon;

final class ChessPieceIcon implements Icon {
    private final PieceType pieceType;
    private final int size;

    ChessPieceIcon(PieceType pieceType, int size) {
        this.pieceType = pieceType;
        this.size = size;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            MythicalPieceRenderer.drawMiniPiece(g2, pieceType, PlayerColor.WHITE, x, y, size);
        } finally {
            g2.dispose();
        }
    }
}
