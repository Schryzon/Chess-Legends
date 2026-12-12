package chesslegends.ui;

import chesslegends.domain.model.StatusEffect;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.Skill;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

// Pure Graphics2D mythical piece renderer with ivory, cyan, and plum faction details.
public final class MythicalPieceRenderer {

    private static final Color WHITE_TOP = new Color(244, 255, 255);
    private static final Color WHITE_MID = new Color(156, 229, 238);
    private static final Color WHITE_BASE = new Color(67, 139, 157);
    private static final Color WHITE_STROKE = new Color(12, 50, 63);
    private static final Color WHITE_GEM = new Color(56, 212, 248);
    private static final Color WHITE_TRIM = new Color(55, 151, 170);
    private static final Color WHITE_TRIM_HIGHLIGHT = new Color(119, 243, 255);

    private static final Color BLACK_TOP = new Color(86, 71, 112);
    private static final Color BLACK_MID = new Color(32, 29, 53);
    private static final Color BLACK_BASE = new Color(8, 13, 25);
    private static final Color BLACK_STROKE = new Color(56, 212, 248);
    private static final Color BLACK_GEM = new Color(239, 94, 212);
    private static final Color BLACK_TRIM = new Color(255, 158, 228);

    private MythicalPieceRenderer() {
    }

    public static void drawPiece(
            Graphics2D g2,
            ChessPiece piece,
            int sx,
            int sy,
            int tile,
            boolean showReadyGlow) {
        double cx = sx + tile * 0.5;
        double cy = sy + tile * 0.5;
        double s = tile / 64.0;
        boolean isWhite = piece.getOwner() == PlayerColor.WHITE;

        drawPieceHalo(g2, cx, cy, tile, isWhite);
        drawBaseAura(g2, piece, cx, cy, tile, s, showReadyGlow);
        drawDropShadow(g2, cx, sy + tile * 0.84, s);

        LinearGradientPaint bodyPaint = createBodyGradient(isWhite, sx, sy, tile);
        Color stroke = isWhite ? WHITE_STROKE : BLACK_STROKE;
        Color gem = isWhite ? WHITE_GEM : BLACK_GEM;
        Color trim = isWhite ? WHITE_TRIM : BLACK_TRIM;

        g2.setStroke(new BasicStroke((float) Math.max(1.5, 1.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawMythicalPedestal(g2, cx, sy + tile * 0.85, s, bodyPaint, stroke, trim);

        switch (piece.getPieceType()) {
            case PAWN -> drawMythicalPawn(g2, cx, sy, s, bodyPaint, stroke, gem, trim);
            case KNIGHT -> drawMythicalKnight(g2, cx, sy, s, bodyPaint, stroke, gem, trim);
            case BISHOP -> drawMythicalBishop(g2, cx, sy, s, bodyPaint, stroke, gem, trim);
            case ROOK -> drawMythicalRook(g2, cx, sy, s, bodyPaint, stroke, gem, trim);
            case QUEEN -> drawMythicalQueen(g2, cx, sy, s, bodyPaint, stroke, gem, trim);
            case KING -> drawMythicalKing(g2, cx, sy, s, bodyPaint, stroke, gem, trim);
        }

        drawForegroundStatusOverlay(g2, piece, sx, sy, tile, s);
    }

    // Draws a compact mythical piece silhouette using uniform affine scaling for crisp HUD icons.
    public static void drawMiniPiece(
            Graphics2D g2,
            PieceType type,
            PlayerColor owner,
            int sx,
            int sy,
            int size) {
        if (type == null || owner == null || size <= 0) {
            return;
        }
        Graphics2D mini = (Graphics2D) g2.create();
        try {
            mini.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            mini.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            AffineTransform tx = mini.getTransform();
            tx.translate(sx, sy);
            double scale = size / 64.0;
            tx.scale(scale, scale);
            mini.setTransform(tx);

            boolean isWhite = owner == PlayerColor.WHITE;
            LinearGradientPaint bodyPaint = createBodyGradient(isWhite, 0, 0, 64);
            Color stroke = isWhite ? WHITE_STROKE : BLACK_STROKE;
            Color gem = isWhite ? WHITE_GEM : BLACK_GEM;
            Color trim = isWhite ? WHITE_TRIM : BLACK_TRIM;

            // Soft backing halo separates tightly overlapped captured icons cleanly on dark cards.
            mini.setColor(new Color(8, 12, 20, 130));
            mini.fill(new Ellipse2D.Double(12, 10, 40, 48));

            mini.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            drawMythicalPedestal(mini, 32.0, 54.4, 1.0, bodyPaint, stroke, trim);
            switch (type) {
                case PAWN -> drawMythicalPawn(mini, 32.0, 0, 1.0, bodyPaint, stroke, gem, trim);
                case KNIGHT -> drawMythicalKnight(mini, 32.0, 0, 1.0, bodyPaint, stroke, gem, trim);
                case BISHOP -> drawMythicalBishop(mini, 32.0, 0, 1.0, bodyPaint, stroke, gem, trim);
                case ROOK -> drawMythicalRook(mini, 32.0, 0, 1.0, bodyPaint, stroke, gem, trim);
                case QUEEN -> drawMythicalQueen(mini, 32.0, 0, 1.0, bodyPaint, stroke, gem, trim);
                case KING -> drawMythicalKing(mini, 32.0, 0, 1.0, bodyPaint, stroke, gem, trim);
            }
        } finally {
            mini.dispose();
        }
    }

    public static void drawSkillGlyph(Graphics2D g2, PieceType type, double cx, double cy, double r, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke((float) Math.max(1.6, r * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case PAWN -> {
                // Double upward vanguard chevrons
                drawChevron(g2, cx, cy - r * 0.18, r * 0.45);
                drawChevron(g2, cx, cy + r * 0.22, r * 0.45);
            }
            case KNIGHT -> {
                // Assassin lock crosshair
                g2.draw(new Ellipse2D.Double(cx - r * 0.42, cy - r * 0.42, r * 0.84, r * 0.84));
                g2.drawLine((int) (cx - r * 0.62), (int) cy, (int) (cx + r * 0.62), (int) cy);
                g2.drawLine((int) cx, (int) (cy - r * 0.62), (int) cx, (int) (cy + r * 0.62));
            }
            case BISHOP -> {
                // Radiant purify star-cross
                Path2D star = new Path2D.Double();
                star.moveTo(cx, cy - r * 0.58);
                star.lineTo(cx + r * 0.18, cy - r * 0.18);
                star.lineTo(cx + r * 0.58, cy);
                star.lineTo(cx + r * 0.18, cy + r * 0.18);
                star.lineTo(cx, cy + r * 0.58);
                star.lineTo(cx - r * 0.18, cy + r * 0.18);
                star.lineTo(cx - r * 0.58, cy);
                star.lineTo(cx - r * 0.18, cy - r * 0.18);
                star.closePath();
                g2.fill(star);
            }
            case ROOK -> {
                // Aegis fortress shield
                Path2D shield = new Path2D.Double();
                shield.moveTo(cx, cy - r * 0.54);
                shield.lineTo(cx + r * 0.46, cy - r * 0.34);
                shield.lineTo(cx + r * 0.38, cy + r * 0.16);
                shield.lineTo(cx, cy + r * 0.56);
                shield.lineTo(cx - r * 0.38, cy + r * 0.16);
                shield.lineTo(cx - r * 0.46, cy - r * 0.34);
                shield.closePath();
                g2.draw(shield);
            }
            case QUEEN -> {
                // Flicker nova 4-ray burst + ring
                g2.draw(new Ellipse2D.Double(cx - r * 0.28, cy - r * 0.28, r * 0.56, r * 0.56));
                g2.drawLine((int) (cx - r * 0.54), (int) (cy - r * 0.54), (int) (cx + r * 0.54), (int) (cy + r * 0.54));
                g2.drawLine((int) (cx + r * 0.54), (int) (cy - r * 0.54), (int) (cx - r * 0.54), (int) (cy + r * 0.54));
            }
            case KING -> {
                // Royal sanctuary crown
                Path2D crown = new Path2D.Double();
                crown.moveTo(cx - r * 0.48, cy + r * 0.34);
                crown.lineTo(cx - r * 0.52, cy - r * 0.22);
                crown.lineTo(cx - r * 0.20, cy + r * 0.04);
                crown.lineTo(cx, cy - r * 0.42);
                crown.lineTo(cx + r * 0.20, cy + r * 0.04);
                crown.lineTo(cx + r * 0.52, cy - r * 0.22);
                crown.lineTo(cx + r * 0.48, cy + r * 0.34);
                crown.closePath();
                g2.fill(crown);
            }
        }
    }

    private static void drawChevron(Graphics2D g2, double cx, double cy, double w) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx - w, cy + w * 0.35);
        p.lineTo(cx, cy - w * 0.45);
        p.lineTo(cx + w, cy + w * 0.35);
        g2.draw(p);
    }

    private static LinearGradientPaint createBodyGradient(boolean isWhite, int sx, int sy, int tile) {
        float[] fractions = {0.0f, 0.55f, 1.0f};
        Color[] colors = isWhite
                ? new Color[]{WHITE_TOP, WHITE_MID, WHITE_BASE}
                : new Color[]{BLACK_TOP, BLACK_MID, BLACK_BASE};
        return new LinearGradientPaint(sx, sy + tile * 0.12f, sx + tile * 0.85f, sy + tile * 0.88f, fractions, colors);
    }

    private static void drawPieceHalo(Graphics2D g2, double cx, double cy, int tile, boolean isWhite) {
        Color accent = isWhite ? ChessTheme.MLBB_CYAN : ChessTheme.ACCENT_MAGENTA;
        RadialGradientPaint halo = new RadialGradientPaint(
                new Point2D.Double(cx, cy + tile * 0.1),
                tile * 0.48f,
                new float[]{0.0f, 0.55f, 1.0f},
                new Color[]{
                    new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 48),
                    new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 19),
                    new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 0)
                });
        g2.setPaint(halo);
        g2.fill(new Ellipse2D.Double(cx - tile * 0.48, cy - tile * 0.38, tile * 0.96, tile * 0.96));
    }

    private static void drawDropShadow(Graphics2D g2, double cx, double baseBottom, double s) {
        g2.setColor(new Color(0, 0, 0, 105));
        g2.fill(new Ellipse2D.Double(cx - 21 * s, baseBottom - 4 * s, 42 * s, 10 * s));
    }

    private static void drawBaseAura(
            Graphics2D g2,
            ChessPiece piece,
            double cx,
            double cy,
            int tile,
            double s,
            boolean showReadyGlow) {
        if (piece.hasStatus(StatusType.IMMUNE)) {
            RadialGradientPaint halo = new RadialGradientPaint(
                    new Point2D.Double(cx, cy),
                    (float) (tile * 0.48),
                    new float[]{0.35f, 1.0f},
                    new Color[]{new Color(239, 94, 212, 95), new Color(239, 94, 212, 0)});
            g2.setPaint(halo);
            g2.fill(new Ellipse2D.Double(cx - tile * 0.46, cy - tile * 0.46, tile * 0.92, tile * 0.92));
        }
        if (piece.hasStatus(StatusType.SHIELDED)) {
            RadialGradientPaint dome = new RadialGradientPaint(
                    new Point2D.Double(cx, cy),
                    (float) (tile * 0.48),
                    new float[]{0.4f, 1.0f},
                    new Color[]{new Color(56, 189, 248, 45), new Color(56, 189, 248, 125)});
            g2.setPaint(dome);
            g2.fill(new Ellipse2D.Double(cx - tile * 0.46, cy - tile * 0.46, tile * 0.92, tile * 0.92));
        }
        if (showReadyGlow) {
            Skill skill = piece.getSignatureSkill();
            if (skill != null && skill.isReady() && (!piece.isSilenced() || skill.isUnstoppable())) {
                g2.setColor(new Color(56, 189, 248, 165));
                g2.setStroke(new BasicStroke((float) Math.max(1.2, 1.5 * s)));
                g2.draw(new Ellipse2D.Double(cx - 21 * s, cy + 16 * s, 42 * s, 10 * s));
            }
        }
    }

    private static void drawMythicalPedestal(
            Graphics2D g2,
            double cx,
            double bottom,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color trim) {
        RoundRectangle2D lower = new RoundRectangle2D.Double(cx - 19 * s, bottom - 6 * s, 38 * s, 6 * s, 5 * s, 5 * s);
        RoundRectangle2D upper = new RoundRectangle2D.Double(cx - 14.5 * s, bottom - 10 * s, 29 * s, 4.5 * s, 3 * s, 3 * s);
        fillAndStroke(g2, bodyPaint, stroke, lower, upper);
        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(1.8, 2.3 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int) (cx - 13 * s), (int) (bottom - 5.5 * s), (int) (cx + 13 * s), (int) (bottom - 5.5 * s));
        g2.setStroke(new BasicStroke((float) Math.max(1.5, 1.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    private static void drawMythicalPawn(
            Graphics2D g2,
            double cx,
            int sy,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color gem,
            Color trim) {
        // Armored vanguard breastplate + pauldrons
        Path2D torso = new Path2D.Double();
        torso.moveTo(cx - 12 * s, sy + 45 * s);
        torso.curveTo(cx - 13 * s, sy + 34 * s, cx - 10 * s, sy + 28 * s, cx - 13 * s, sy + 27 * s);
        torso.lineTo(cx - 7 * s, sy + 25 * s);
        torso.lineTo(cx + 7 * s, sy + 25 * s);
        torso.lineTo(cx + 13 * s, sy + 27 * s);
        torso.curveTo(cx + 10 * s, sy + 28 * s, cx + 13 * s, sy + 34 * s, cx + 12 * s, sy + 45 * s);
        torso.closePath();

        // Crested hoplite helm
        Path2D crest = new Path2D.Double();
        crest.moveTo(cx - 3.5 * s, sy + 14 * s);
        crest.curveTo(cx - 3 * s, sy + 6 * s, cx + 3 * s, sy + 6 * s, cx + 3.5 * s, sy + 14 * s);
        crest.closePath();
        Ellipse2D helm = new Ellipse2D.Double(cx - 9.5 * s, sy + 11 * s, 19 * s, 16 * s);

        fillAndStroke(g2, bodyPaint, stroke, torso, crest, helm);

        // Glowing visor slit + chest chevron
        g2.setColor(gem);
        g2.fill(new RoundRectangle2D.Double(cx - 5.5 * s, sy + 18 * s, 11 * s, 2.8 * s, 2 * s, 2 * s));
        g2.setColor(stroke);
        g2.setStroke(new BasicStroke((float) Math.max(1.0, 1.1 * s)));
        g2.draw(new RoundRectangle2D.Double(cx - 5.5 * s, sy + 18 * s, 11 * s, 2.8 * s, 2 * s, 2 * s));
        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(2.0, 2.5 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawChevron(g2, cx, sy + 34 * s, 4.8 * s);
    }

    private static void drawMythicalKnight(
            Graphics2D g2,
            double cx,
            int sy,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color gem,
            Color trim) {
        // Swept bladed warhorse silhouette echoing assets/App-Icon-Spectrum.png
        Path2D horse = new Path2D.Double();
        horse.moveTo(cx - 13 * s, sy + 45 * s);
        horse.curveTo(cx - 16 * s, sy + 35 * s, cx - 17 * s, sy + 24 * s, cx - 12 * s, sy + 15 * s);
        horse.lineTo(cx - 17 * s, sy + 17 * s);
        horse.lineTo(cx - 8 * s, sy + 10 * s);
        horse.lineTo(cx - 11 * s, sy + 6 * s);
        horse.lineTo(cx - 1 * s, sy + 10 * s);
        horse.lineTo(cx + 3 * s, sy + 6 * s);
        horse.lineTo(cx + 6 * s, sy + 12 * s);
        horse.lineTo(cx + 16 * s, sy + 19 * s);
        horse.lineTo(cx + 14 * s, sy + 26 * s);
        horse.lineTo(cx + 5 * s, sy + 25 * s);
        horse.curveTo(cx + 6 * s, sy + 31 * s, cx + 11 * s, sy + 36 * s, cx + 13 * s, sy + 45 * s);
        horse.closePath();

        fillAndStroke(g2, bodyPaint, stroke, horse);

        // Glowing assassin eye and magenta neck armor trim
        g2.setColor(gem);
        Path2D eye = new Path2D.Double();
        eye.moveTo(cx + 1 * s, sy + 16.5 * s);
        eye.lineTo(cx + 6.5 * s, sy + 17.5 * s);
        eye.lineTo(cx + 2.5 * s, sy + 19.8 * s);
        eye.closePath();
        g2.fill(eye);

        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(2.0, 2.5 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int) (cx - 10 * s), (int) (sy + 34 * s), (int) (cx + 7 * s), (int) (sy + 31 * s));
        g2.drawLine((int) (cx - 8 * s), (int) (sy + 39 * s), (int) (cx + 9 * s), (int) (sy + 36 * s));
    }

    private static void drawMythicalBishop(
            Graphics2D g2,
            double cx,
            int sy,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color gem,
            Color trim) {
        // Winged arcane robe + split miter
        Path2D wings = new Path2D.Double();
        wings.moveTo(cx - 15 * s, sy + 37 * s);
        wings.lineTo(cx - 18 * s, sy + 24 * s);
        wings.lineTo(cx - 9 * s, sy + 30 * s);
        wings.lineTo(cx + 9 * s, sy + 30 * s);
        wings.lineTo(cx + 18 * s, sy + 24 * s);
        wings.lineTo(cx + 15 * s, sy + 37 * s);
        wings.closePath();

        Path2D miter = new Path2D.Double();
        miter.moveTo(cx - 12 * s, sy + 45 * s);
        miter.curveTo(cx - 14 * s, sy + 30 * s, cx - 10 * s, sy + 19 * s, cx, sy + 13 * s);
        miter.curveTo(cx + 10 * s, sy + 19 * s, cx + 14 * s, sy + 30 * s, cx + 12 * s, sy + 45 * s);
        miter.closePath();

        fillAndStroke(g2, bodyPaint, stroke, wings, miter);

        // Levitating crystal diamond orb above miter
        Path2D crystal = new Path2D.Double();
        crystal.moveTo(cx, sy + 4.5 * s);
        crystal.lineTo(cx + 4.5 * s, sy + 9.5 * s);
        crystal.lineTo(cx, sy + 14 * s);
        crystal.lineTo(cx - 4.5 * s, sy + 9.5 * s);
        crystal.closePath();
        g2.setColor(gem);
        g2.fill(crystal);
        g2.setColor(stroke);
        g2.draw(crystal);

        // Arcane cross emblem
        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(2.1, 2.6 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int) cx, (int) (sy + 22 * s), (int) cx, (int) (sy + 38 * s));
        g2.drawLine((int) (cx - 5.5 * s), (int) (sy + 29 * s), (int) (cx + 5.5 * s), (int) (sy + 29 * s));
    }

    private static void drawMythicalRook(
            Graphics2D g2,
            double cx,
            int sy,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color gem,
            Color trim) {
        // Armored bastion fortress with beveled battlements
        Path2D citadel = new Path2D.Double();
        citadel.moveTo(cx - 14.5 * s, sy + 45 * s);
        citadel.lineTo(cx - 12 * s, sy + 23 * s);
        citadel.lineTo(cx - 17 * s, sy + 20 * s);
        citadel.lineTo(cx - 17 * s, sy + 10 * s);
        citadel.lineTo(cx - 10 * s, sy + 10 * s);
        citadel.lineTo(cx - 10 * s, sy + 15 * s);
        citadel.lineTo(cx - 4 * s, sy + 15 * s);
        citadel.lineTo(cx - 4 * s, sy + 9 * s);
        citadel.lineTo(cx + 4 * s, sy + 9 * s);
        citadel.lineTo(cx + 4 * s, sy + 15 * s);
        citadel.lineTo(cx + 10 * s, sy + 15 * s);
        citadel.lineTo(cx + 10 * s, sy + 10 * s);
        citadel.lineTo(cx + 17 * s, sy + 10 * s);
        citadel.lineTo(cx + 17 * s, sy + 20 * s);
        citadel.lineTo(cx + 12 * s, sy + 23 * s);
        citadel.lineTo(cx + 14.5 * s, sy + 45 * s);
        citadel.closePath();

        fillAndStroke(g2, bodyPaint, stroke, citadel);

        // Glowing Aegis shield rune in tower core
        Path2D core = new Path2D.Double();
        core.moveTo(cx, sy + 25 * s);
        core.lineTo(cx + 5.5 * s, sy + 28 * s);
        core.lineTo(cx + 4.5 * s, sy + 36 * s);
        core.lineTo(cx, sy + 40 * s);
        core.lineTo(cx - 4.5 * s, sy + 36 * s);
        core.lineTo(cx - 5.5 * s, sy + 28 * s);
        core.closePath();
        g2.setColor(gem);
        g2.fill(core);
        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(1.8, 2.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(core);
    }

    private static void drawMythicalQueen(
            Graphics2D g2,
            double cx,
            int sy,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color gem,
            Color trim) {
        // 5-spire astral diadem crown + regal mantle
        Path2D crown = new Path2D.Double();
        crown.moveTo(cx - 14 * s, sy + 45 * s);
        crown.lineTo(cx - 19 * s, sy + 17 * s);
        crown.lineTo(cx - 10 * s, sy + 27 * s);
        crown.lineTo(cx - 8 * s, sy + 11 * s);
        crown.lineTo(cx - 3 * s, sy + 24 * s);
        crown.lineTo(cx, sy + 8 * s);
        crown.lineTo(cx + 3 * s, sy + 24 * s);
        crown.lineTo(cx + 8 * s, sy + 11 * s);
        crown.lineTo(cx + 10 * s, sy + 27 * s);
        crown.lineTo(cx + 19 * s, sy + 17 * s);
        crown.lineTo(cx + 14 * s, sy + 45 * s);
        crown.closePath();

        fillAndStroke(g2, bodyPaint, stroke, crown);

        // Crown spire pearls + arcane chest diamond
        double[][] spireTips = {
            {cx - 19 * s, sy + 15 * s},
            {cx - 8 * s, sy + 9.5 * s},
            {cx, sy + 6 * s},
            {cx + 8 * s, sy + 9.5 * s},
            {cx + 19 * s, sy + 15 * s}
        };
        for (double[] tip : spireTips) {
            Ellipse2D pearl = new Ellipse2D.Double(tip[0] - 2.4 * s, tip[1] - 2.4 * s, 4.8 * s, 4.8 * s);
            g2.setColor(trim);
            g2.fill(pearl);
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke((float) Math.max(1.0, 1.2 * s)));
            g2.draw(pearl);
        }

        Path2D novaGem = new Path2D.Double();
        novaGem.moveTo(cx, sy + 29 * s);
        novaGem.lineTo(cx + 4.5 * s, sy + 35 * s);
        novaGem.lineTo(cx, sy + 41 * s);
        novaGem.lineTo(cx - 4.5 * s, sy + 35 * s);
        novaGem.closePath();
        g2.setColor(gem);
        g2.fill(novaGem);
        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(1.8, 2.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(novaGem);
    }

    private static void drawMythicalKing(
            Graphics2D g2,
            double cx,
            int sy,
            double s,
            LinearGradientPaint bodyPaint,
            Color stroke,
            Color gem,
            Color trim) {
        // Winged sovereign battle-crown + imperial mantle
        Path2D imperial = new Path2D.Double();
        imperial.moveTo(cx - 15 * s, sy + 45 * s);
        imperial.lineTo(cx - 19 * s, sy + 21 * s);
        imperial.lineTo(cx - 10 * s, sy + 24 * s);
        imperial.lineTo(cx - 7 * s, sy + 16 * s);
        imperial.lineTo(cx, sy + 20 * s);
        imperial.lineTo(cx + 7 * s, sy + 16 * s);
        imperial.lineTo(cx + 10 * s, sy + 24 * s);
        imperial.lineTo(cx + 19 * s, sy + 21 * s);
        imperial.lineTo(cx + 15 * s, sy + 45 * s);
        imperial.closePath();

        fillAndStroke(g2, bodyPaint, stroke, imperial);

        // Sovereign greatsword-cross finial
        Path2D swordCross = new Path2D.Double();
        swordCross.moveTo(cx, sy + 4.5 * s);
        swordCross.lineTo(cx + 2.5 * s, sy + 9 * s);
        swordCross.lineTo(cx + 7.5 * s, sy + 9 * s);
        swordCross.lineTo(cx + 7.5 * s, sy + 12.5 * s);
        swordCross.lineTo(cx + 2.5 * s, sy + 12.5 * s);
        swordCross.lineTo(cx + 2.5 * s, sy + 19.5 * s);
        swordCross.lineTo(cx - 2.5 * s, sy + 19.5 * s);
        swordCross.lineTo(cx - 2.5 * s, sy + 12.5 * s);
        swordCross.lineTo(cx - 7.5 * s, sy + 12.5 * s);
        swordCross.lineTo(cx - 7.5 * s, sy + 9 * s);
        swordCross.lineTo(cx - 2.5 * s, sy + 9 * s);
        swordCross.closePath();
        Color finialTop = trim == WHITE_TRIM ? WHITE_TRIM_HIGHLIGHT : trim;
        Color finialBottom = trim == WHITE_TRIM ? new Color(22, 77, 92) : ChessTheme.ACCENT_MAGENTA;
        g2.setPaint(new GradientPaint(
                (float) cx, (float) (sy + 4 * s), finialTop,
                (float) cx, (float) (sy + 20 * s), finialBottom));
        g2.fill(swordCross);
        g2.setColor(stroke);
        g2.draw(swordCross);

        // Radiant royal core gem + burnished collar band
        g2.setColor(trim);
        g2.setStroke(new BasicStroke((float) Math.max(2.0, 2.4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int) (cx - 10 * s), (int) (sy + 24 * s), (int) (cx + 10 * s), (int) (sy + 24 * s));
        Ellipse2D royalGem = new Ellipse2D.Double(cx - 4.2 * s, sy + 30 * s, 8.4 * s, 8.4 * s);
        g2.setColor(gem);
        g2.fill(royalGem);
        g2.setColor(trim);
        g2.draw(royalGem);
    }

    private static void drawForegroundStatusOverlay(
            Graphics2D g2,
            ChessPiece piece,
            int sx,
            int sy,
            int tile,
            double s) {
        List<StatusEffect> statuses = piece.getStatuses();
        if (statuses.isEmpty()) {
            return;
        }
        double cx = sx + tile * 0.5;
        double cy = sy + tile * 0.5;

        if (piece.hasStatus(StatusType.SHIELDED)) {
            g2.setColor(ChessTheme.STATUS_SHIELDED);
            g2.setStroke(new BasicStroke((float) Math.max(1.8, 2.2 * s)));
            g2.draw(new Ellipse2D.Double(sx + 3 * s, sy + 3 * s, tile - 6 * s, tile - 6 * s));
        }
        if (piece.hasStatus(StatusType.ROOTED)) {
            g2.setColor(ChessTheme.STATUS_ROOTED);
            g2.setStroke(new BasicStroke((float) Math.max(2.0, 2.4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) (cx - 18 * s), (int) (sy + tile * 0.80), (int) (cx + 18 * s), (int) (sy + tile * 0.86));
            g2.drawLine((int) (cx + 18 * s), (int) (sy + tile * 0.80), (int) (cx - 18 * s), (int) (sy + tile * 0.86));
        }
        if (piece.hasStatus(StatusType.SILENCED)) {
            g2.setColor(ChessTheme.STATUS_SILENCED);
            g2.setStroke(new BasicStroke((float) Math.max(1.8, 2.0 * s)));
            g2.draw(new Ellipse2D.Double(cx - 7 * s, sy + 5 * s, 14 * s, 14 * s));
            g2.drawLine((int) (cx - 5 * s), (int) (sy + 7 * s), (int) (cx + 5 * s), (int) (sy + 17 * s));
        }

        int offset = 0;
        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
        for (StatusEffect effect : statuses) {
            StatusType type = effect.getType();
            Color badgeColor = switch (type) {
                case SHIELDED -> ChessTheme.STATUS_SHIELDED;
                case IMMUNE -> ChessTheme.STATUS_IMMUNE;
                case ROOTED -> ChessTheme.STATUS_ROOTED;
                case SILENCED -> ChessTheme.STATUS_SILENCED;
            };
            String tag = switch (type) {
                case SHIELDED -> "SH";
                case IMMUNE -> "IM";
                case ROOTED -> "RT";
                case SILENCED -> "SL";
            };
            int bx = sx + 3 + offset * 18;
            int by = sy + 3;
            g2.setColor(new Color(12, 18, 30, 230));
            g2.fillRoundRect(bx, by, 17, 13, 4, 4);
            g2.setColor(badgeColor);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(bx, by, 17, 13, 4, 4);
            g2.drawString(tag, bx + 2, by + 10);
            offset++;
        }
    }

    private static void fillAndStroke(Graphics2D g2, LinearGradientPaint paint, Color stroke, Shape... shapes) {
        for (Shape shape : shapes) {
            g2.setPaint(paint);
            g2.fill(shape);
            Rectangle2D bounds = shape.getBounds2D();
            Shape previousClip = g2.getClip();
            g2.clip(shape);
            g2.setPaint(new GradientPaint(
                    (float) bounds.getMinX(), (float) bounds.getMinY(), new Color(255, 255, 255, 72),
                    (float) (bounds.getMinX() + bounds.getWidth() * 0.72),
                    (float) (bounds.getMinY() + bounds.getHeight()),
                    new Color(255, 255, 255, 0)));
            g2.fill(bounds);
            g2.setClip(previousClip);
            g2.setColor(stroke);
            g2.draw(shape);
        }
    }
}
