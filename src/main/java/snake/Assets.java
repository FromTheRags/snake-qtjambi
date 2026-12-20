// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import io.qt.core.QRectF;
import io.qt.core.Qt;
import io.qt.gui.QBrush;
import io.qt.gui.QColor;
import io.qt.gui.QFont;
import io.qt.gui.QIcon;
import io.qt.gui.QLinearGradient;
import io.qt.gui.QPainter;
import io.qt.gui.QPainterPath;
import io.qt.gui.QPen;
import io.qt.gui.QPixmap;
import io.qt.gui.QTransform;

/**
 * Fournit toutes les images du jeu.
 *
 * <p>Par défaut chaque sprite est dessiné par le code (aucune image tierce n'est livrée avec le
 * projet). Pour utiliser vos propres images, déposez un PNG portant le même nom dans
 * {@code src/main/resources/images/} (ex. {@code images/bonus/cake.png}) : il sera utilisé à la
 * place du dessin. Vérifiez que vous avez le droit de redistribuer ces images.</p>
 */
final class Assets {

    private static final Map<String, QPixmap> CACHE = new HashMap<>();

    private static final QColor SNAKE_DARK = new QColor(30, 110, 40);
    private static final QColor SNAKE_LIGHT = new QColor(120, 200, 70);
    private static final QColor SNAKE_BELLY = new QColor(200, 230, 110);

    private Assets() {
    }

    /** Retourne l'image demandée (ex. "head.png", "bonus/cake.png"). */
    static QPixmap pixmap(String name) {
        return CACHE.computeIfAbsent(name, Assets::load);
    }

    static QIcon icon(String name) {
        return new QIcon(pixmap(name));
    }

    private static QPixmap load(String name) {
        QPixmap override = fromClasspath(name);
        return override != null ? override : draw(name);
    }

    private static QPixmap fromClasspath(String name) {
        try (InputStream in = Assets.class.getResourceAsStream("/images/" + name)) {
            if (in == null) {
                return null;
            }
            QPixmap pix = new QPixmap();
            return pix.loadFromData(in.readAllBytes()) ? pix : null;
        } catch (IOException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ dessin procédural

    private static QPixmap draw(String name) {
        switch (name) {
            // Serpent : la tête "head" regarde vers la gauche, les autres sont des rotations.
            case "head.png": return snakeHead();
            case "head_R.png": return mirror(snakeHead());
            case "head_U.png": return rotate(snakeHead(), 90);
            case "head_D.png": return rotate(snakeHead(), -90);
            case "body.png": return snakeBody();
            case "body_V.png": return rotate(snakeBody(), 90);
            // La queue "queue" est celle d'un serpent qui va vers la gauche (pointe à droite).
            case "queue.png": return snakeTail();
            case "queue_R.png": return mirror(snakeTail());
            case "queue_U.png": return rotate(snakeTail(), 90);
            case "queue_D.png": return rotate(snakeTail(), -90);

            case "raisins.png": return fruit(new QColor(130, 60, 170), false);
            case "rasinsx2.png": return fruit(new QColor(230, 170, 20), true);
            case "boom_64.png": return boom();
            case "band_aid.png": return bandAid();
            case "fond.png": return background();
            case "feuilles_on.png": return frame();
            case "snake.png": return menuBackground();
            case "pointeur.png": return crosshair();
            case "snake_ico_exp.png":
            case "snake.bmp": return appIcon();
            case "mad.png": return madFace();
            case "tomb.png": return tomb();

            case "bonus/cake.png": return cake();
            case "bonus/cherries.png": return cherries();
            case "bonus/grappes.png": return berries(new QColor(120, 50, 160), new QColor(60, 140, 40));
            case "bonus/raspberry.png": return berries(new QColor(220, 40, 90), new QColor(60, 140, 40));
            case "bonus/strawberry.png": return strawberry();
            case "bonus/chest.png":
            case "bonus/chest_count.png": return chest(false);
            case "bonus/treasure.png": return chest(true);
            case "bonus/snail.png": return snail();
            case "bonus/gold.png": return goldStack();
            case "bonus/coin.png": return coin(30);
            case "bonus/time.png": return stopwatch();
            case "bonus/map.png": return treasureMap();
            case "bonus/medal.png": return medal();
            case "bonus/heart.png": return heart(false);
            case "bonus/heart_full.png": return heart(true);
            case "bonus/speed_up.png": return chevron();
            case "bonus/reset.png": return powerIcon();
            case "malus/raspberry_malus.png": return berries(new QColor(90, 20, 30), new QColor(40, 40, 40));
            case "malus/blueberries.png": return berries(new QColor(40, 60, 170), new QColor(40, 40, 40));
            default: return placeholder();
        }
    }

    private static QPixmap paint(int w, int h, Consumer<QPainter> body) {
        QPixmap pix = new QPixmap(w, h);
        pix.fill(Qt.GlobalColor.transparent);
        QPainter p = new QPainter(pix);
        p.setRenderHint(QPainter.RenderHint.Antialiasing, true);
        body.accept(p);
        p.end();
        return pix;
    }

    private static QPixmap mirror(QPixmap src) {
        return src.transformed(new QTransform().scale(-1, 1), Qt.TransformationMode.SmoothTransformation);
    }

    private static QPixmap rotate(QPixmap src, double degrees) {
        return src.transformed(new QTransform().rotate(degrees), Qt.TransformationMode.SmoothTransformation);
    }

    private static QPen pen(QColor c, double width) {
        return new QPen(c, width, Qt.PenStyle.SolidLine, Qt.PenCapStyle.RoundCap, Qt.PenJoinStyle.RoundJoin);
    }

    private static QBrush vertical(int h, QColor top, QColor bottom) {
        QLinearGradient g = new QLinearGradient(0, 0, 0, h);
        g.setColorAt(0, top);
        g.setColorAt(1, bottom);
        return new QBrush(g);
    }

    private static QPixmap snakeHead() {
        return paint(40, 35, p -> {
            QPainterPath head = new QPainterPath();
            head.moveTo(40, 6);
            head.cubicTo(20, 0, 2, 4, 2, 17.5);
            head.cubicTo(2, 31, 20, 35, 40, 29);
            head.closeSubpath();
            p.setPen(pen(SNAKE_DARK, 2));
            p.setBrush(vertical(35, SNAKE_LIGHT, SNAKE_DARK));
            p.drawPath(head);
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(255, 255, 255));
            p.drawEllipse(12, 6, 9, 9);
            p.drawEllipse(12, 20, 9, 9);
            p.setBrush(new QColor(0, 0, 0));
            p.drawEllipse(13, 8, 5, 5);
            p.drawEllipse(13, 22, 5, 5);
            p.setPen(pen(new QColor(200, 30, 40), 1.6));
            p.drawLine(2, 17, -2, 17);
        });
    }

    private static QPixmap snakeBody() {
        return paint(31, 30, p -> {
            p.setPen(pen(SNAKE_DARK, 2));
            p.setBrush(vertical(30, SNAKE_LIGHT, SNAKE_DARK));
            p.drawRoundedRect(new QRectF(-2, 4, 35, 22), 6, 6);
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(SNAKE_BELLY);
            p.drawEllipse(8, 10, 14, 10);
        });
    }

    private static QPixmap snakeTail() {
        return paint(40, 30, p -> {
            QPainterPath tail = new QPainterPath();
            tail.moveTo(0, 4);
            tail.cubicTo(18, 4, 30, 10, 39, 15);
            tail.cubicTo(30, 20, 18, 26, 0, 26);
            tail.closeSubpath();
            p.setPen(pen(SNAKE_DARK, 2));
            p.setBrush(vertical(30, SNAKE_LIGHT, SNAKE_DARK));
            p.drawPath(tail);
        });
    }

    private static QPixmap fruit(QColor color, boolean shiny) {
        return paint(30, 30, p -> {
            p.setPen(pen(color.darker(160), 1));
            p.setBrush(color);
            int[][] grapes = {{9, 7}, {17, 7}, {5, 13}, {13, 13}, {21, 13}, {9, 19}, {17, 19}, {13, 24}};
            for (int[] g : grapes) {
                p.drawEllipse(g[0] - 1, g[1] - 1, 9, 9);
            }
            p.setPen(pen(new QColor(90, 60, 20), 2));
            p.drawLine(15, 6, 18, 0);
            if (shiny) {
                p.setPen(pen(new QColor(255, 255, 255), 1.5));
                p.drawLine(24, 2, 28, 6);
                p.drawLine(26, 2, 26, 7);
            }
        });
    }

    private static QPixmap boom() {
        return paint(64, 64, p -> {
            p.setPen(pen(new QColor(150, 20, 20), 2));
            p.setBrush(new QColor(230, 40, 30));
            p.drawPath(star(32, 32, 31, 14, 10));
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(255, 210, 40));
            p.drawPath(star(32, 32, 18, 8, 10));
        });
    }

    private static QPainterPath star(double cx, double cy, double outer, double inner, int points) {
        QPainterPath path = new QPainterPath();
        for (int i = 0; i < points * 2; i++) {
            double r = (i % 2 == 0) ? outer : inner;
            double a = Math.PI * i / points - Math.PI / 2;
            double x = cx + r * Math.cos(a);
            double y = cy + r * Math.sin(a);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closeSubpath();
        return path;
    }

    private static QPixmap bandAid() {
        return paint(64, 64, p -> {
            p.translate(32, 32);
            for (int angle : new int[] {45, -45}) {
                p.save();
                p.rotate(angle);
                p.setPen(pen(new QColor(190, 140, 80), 1.5));
                p.setBrush(new QColor(240, 200, 140));
                p.drawRoundedRect(new QRectF(-30, -10, 60, 20), 9, 9);
                p.setBrush(new QColor(225, 180, 120));
                p.drawRect(new QRectF(-9, -9, 18, 18));
                p.restore();
            }
        });
    }

    private static QPixmap background() {
        return paint(679, 529, p -> {
            p.fillRect(0, 0, 679, 529, new QColor(250, 250, 240));
            p.setPen(pen(new QColor(225, 235, 215), 1));
            for (int x = 10; x < 679; x += 30) {
                p.drawLine(x, 0, x, 529);
            }
            for (int y = 10; y < 529; y += 30) {
                p.drawLine(0, y, 679, y);
            }
        });
    }

    /** Cadre au premier plan (le centre reste transparent pour laisser voir le serpent). */
    private static QPixmap frame() {
        return paint(668, 529, p -> {
            QColor cane = new QColor(110, 170, 70);
            p.setPen(pen(cane.darker(140), 2));
            p.setBrush(cane);
            p.drawRect(0, 0, 668, 8);
            p.drawRect(0, 521, 668, 8);
            p.drawRect(0, 0, 8, 529);
            p.drawRect(660, 0, 8, 529);
            p.setPen(pen(cane.darker(170), 2));
            for (int x = 60; x < 668; x += 90) {
                p.drawLine(x, 0, x, 8);
                p.drawLine(x, 521, x, 529);
            }
            for (int y = 60; y < 529; y += 90) {
                p.drawLine(0, y, 8, y);
                p.drawLine(660, y, 668, y);
            }
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(50, 140, 50));
            int[][] leaves = {{40, 4, 30}, {360, 4, -25}, {640, 4, 20}, {20, 520, -30}, {330, 520, 25}, {600, 520, -20}};
            for (int[] l : leaves) {
                p.save();
                p.translate(l[0], l[1]);
                p.rotate(l[2]);
                p.drawEllipse(new QRectF(-6, -2, 12, 34));
                p.restore();
            }
        });
    }

    private static QPixmap menuBackground() {
        return paint(680, 530, p -> {
            p.fillRect(0, 0, 680, 530, vertical(530, new QColor(20, 60, 30), new QColor(5, 20, 10)));
            QPainterPath body = new QPainterPath();
            body.moveTo(40, 430);
            body.cubicTo(160, 330, 240, 520, 360, 420);
            body.cubicTo(470, 330, 420, 230, 300, 230);
            body.cubicTo(180, 230, 90, 250, 120, 140);
            p.setPen(new QPen(SNAKE_DARK, 46, Qt.PenStyle.SolidLine, Qt.PenCapStyle.RoundCap, Qt.PenJoinStyle.RoundJoin));
            p.setBrush(Qt.BrushStyle.NoBrush);
            p.drawPath(body);
            p.setPen(new QPen(SNAKE_LIGHT, 34, Qt.PenStyle.SolidLine, Qt.PenCapStyle.RoundCap, Qt.PenJoinStyle.RoundJoin));
            p.drawPath(body);
            p.setPen(pen(SNAKE_DARK, 3));
            p.setBrush(SNAKE_LIGHT);
            p.save();
            p.translate(-235, 20);
            p.drawEllipse(new QRectF(310, 80, 90, 72));
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(255, 255, 255));
            p.drawEllipse(345, 92, 22, 22);
            p.drawEllipse(370, 92, 22, 22);
            p.setBrush(new QColor(0, 0, 0));
            p.drawEllipse(354, 99, 10, 10);
            p.drawEllipse(379, 99, 10, 10);
            p.setPen(pen(new QColor(220, 40, 60), 4));
            p.drawLine(400, 128, 430, 136);
            p.drawLine(430, 136, 440, 128);
            p.drawLine(430, 136, 440, 146);
            p.restore();
            p.setPen(new QColor(230, 240, 200));
            p.setFont(new QFont("Comic Sans MS", 54, QFont.Weight.Bold.value()));
            p.drawText(new QRectF(0, 0, 680, 80), Qt.AlignmentFlag.AlignCenter.value(), "SNAKE");
        });
    }

    private static QPixmap crosshair() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(0, 0, 0), 2.5));
            p.drawEllipse(5, 5, 22, 22);
            p.drawLine(16, 1, 16, 10);
            p.drawLine(16, 22, 16, 31);
            p.drawLine(1, 16, 10, 16);
            p.drawLine(22, 16, 31, 16);
        });
    }

    private static QPixmap appIcon() {
        return paint(64, 64, p -> {
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(20, 60, 30));
            p.drawRoundedRect(new QRectF(0, 0, 64, 64), 14, 14);
            p.drawPixmap(12, 14, rotate(snakeHead(), 180));
        });
    }

    private static QPixmap madFace() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(150, 40, 0), 1.5));
            p.setBrush(new QColor(240, 90, 40));
            p.drawEllipse(2, 2, 28, 28);
            p.setPen(pen(new QColor(40, 0, 0), 2));
            p.drawLine(8, 10, 14, 13);
            p.drawLine(24, 10, 18, 13);
            p.drawLine(10, 23, 22, 23);
        });
    }

    private static QPixmap tomb() {
        return paint(128, 128, p -> {
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(110, 80, 50));
            p.drawEllipse(new QRectF(8, 100, 112, 28));
            QPainterPath stone = new QPainterPath();
            stone.moveTo(30, 112);
            stone.lineTo(30, 40);
            stone.cubicTo(30, 5, 98, 5, 98, 40);
            stone.lineTo(98, 112);
            stone.closeSubpath();
            p.setPen(pen(new QColor(80, 80, 90), 3));
            p.setBrush(vertical(128, new QColor(190, 190, 200), new QColor(120, 120, 130)));
            p.drawPath(stone);
            p.setPen(new QColor(60, 60, 70));
            p.setFont(new QFont("Arial", 20, QFont.Weight.Bold.value()));
            p.drawText(new QRectF(30, 40, 68, 40), Qt.AlignmentFlag.AlignCenter.value(), "RIP");
        });
    }

    private static QPixmap cake() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(150, 90, 40), 1.5));
            p.setBrush(new QColor(240, 200, 150));
            p.drawRoundedRect(new QRectF(4, 14, 24, 15), 3, 3);
            p.setBrush(new QColor(250, 150, 190));
            p.drawRoundedRect(new QRectF(4, 12, 24, 6), 3, 3);
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(220, 30, 50));
            p.drawEllipse(13, 6, 6, 6);
        });
    }

    private static QPixmap cherries() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(70, 120, 30), 2));
            p.drawLine(10, 20, 20, 3);
            p.drawLine(23, 22, 20, 3);
            p.setPen(pen(new QColor(120, 0, 20), 1));
            p.setBrush(new QColor(210, 20, 40));
            p.drawEllipse(3, 17, 13, 13);
            p.drawEllipse(17, 18, 13, 13);
        });
    }

    private static QPixmap berries(QColor fruit, QColor leaf) {
        return paint(32, 32, p -> {
            p.setPen(pen(fruit.darker(150), 1));
            p.setBrush(fruit);
            int[][] dots = {{8, 9}, {16, 9}, {24, 9}, {12, 15}, {20, 15}, {8, 21}, {16, 21}, {24, 21}, {16, 26}};
            for (int[] d : dots) {
                p.drawEllipse(d[0] - 4, d[1] - 2, 8, 8);
            }
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(leaf);
            p.drawEllipse(new QRectF(10, 1, 12, 6));
        });
    }

    private static QPixmap strawberry() {
        return paint(32, 32, p -> {
            QPainterPath s = new QPainterPath();
            s.moveTo(16, 31);
            s.cubicTo(2, 22, 2, 8, 16, 8);
            s.cubicTo(30, 8, 30, 22, 16, 31);
            p.setPen(pen(new QColor(140, 10, 20), 1.2));
            p.setBrush(new QColor(225, 30, 45));
            p.drawPath(s);
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(255, 230, 120));
            for (int[] d : new int[][] {{11, 14}, {19, 14}, {15, 19}, {11, 23}, {19, 23}}) {
                p.drawEllipse(d[0], d[1], 2, 3);
            }
            p.setBrush(new QColor(50, 150, 50));
            p.drawPath(star(16, 8, 8, 3, 5));
        });
    }

    private static QPixmap chest(boolean open) {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(80, 40, 10), 1.5));
            p.setBrush(new QColor(160, 90, 40));
            p.drawRect(new QRectF(3, 14, 26, 15));
            if (open) {
                p.setBrush(new QColor(250, 200, 40));
                p.drawEllipse(new QRectF(6, 8, 20, 10));
                p.setBrush(new QColor(160, 90, 40));
                p.drawRect(new QRectF(3, 2, 26, 6));
            } else {
                p.drawRoundedRect(new QRectF(3, 5, 26, 11), 5, 5);
            }
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(240, 190, 40));
            p.drawRect(new QRectF(14, 12, 4, 7));
        });
    }

    private static QPixmap snail() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(120, 90, 60), 1.5));
            p.setBrush(new QColor(230, 200, 150));
            p.drawRoundedRect(new QRectF(2, 22, 28, 7), 3, 3);
            p.setBrush(new QColor(200, 120, 50));
            p.drawEllipse(8, 6, 18, 18);
            p.setBrush(Qt.BrushStyle.NoBrush);
            p.drawEllipse(12, 10, 10, 10);
            p.drawEllipse(15, 13, 4, 4);
            p.drawLine(5, 22, 3, 14);
            p.drawLine(8, 22, 8, 14);
        });
    }

    private static QPixmap coin(int size) {
        return paint(size, size, p -> {
            p.setPen(pen(new QColor(170, 120, 0), 2));
            p.setBrush(new QColor(250, 200, 30));
            p.drawEllipse(new QRectF(2, 2, size - 4, size - 4));
            p.setBrush(Qt.BrushStyle.NoBrush);
            p.drawEllipse(new QRectF(size * 0.28, size * 0.28, size * 0.44, size * 0.44));
        });
    }

    private static QPixmap goldStack() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(170, 120, 0), 1.5));
            p.setBrush(new QColor(250, 200, 30));
            for (int i = 0; i < 4; i++) {
                p.drawEllipse(new QRectF(4, 22 - i * 5, 18, 8));
                p.drawEllipse(new QRectF(12, 24 - i * 4, 16, 7));
            }
        });
    }

    private static QPixmap stopwatch() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(60, 60, 60), 2));
            p.setBrush(new QColor(250, 160, 40));
            p.drawEllipse(4, 6, 24, 24);
            p.drawRect(new QRectF(13, 1, 6, 4));
            p.setBrush(new QColor(255, 255, 255));
            p.drawEllipse(8, 10, 16, 16);
            p.drawLine(16, 18, 16, 12);
            p.drawLine(16, 18, 20, 20);
        });
    }

    private static QPixmap treasureMap() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(140, 110, 60), 1.5));
            p.setBrush(new QColor(235, 215, 160));
            p.drawRect(new QRectF(3, 4, 26, 24));
            p.setPen(new QPen(new QColor(140, 110, 60), 1.5, Qt.PenStyle.DashLine));
            p.drawLine(7, 24, 15, 14);
            p.drawLine(15, 14, 20, 16);
            p.setPen(pen(new QColor(200, 20, 20), 2.5));
            p.drawLine(19, 8, 26, 15);
            p.drawLine(26, 8, 19, 15);
        });
    }

    private static QPixmap medal() {
        return paint(32, 32, p -> {
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(40, 90, 200));
            p.drawRect(new QRectF(9, 0, 6, 14));
            p.setBrush(new QColor(220, 40, 40));
            p.drawRect(new QRectF(17, 0, 6, 14));
            p.setPen(pen(new QColor(170, 120, 0), 1.5));
            p.setBrush(new QColor(250, 200, 30));
            p.drawEllipse(7, 12, 18, 18);
            p.setPen(Qt.PenStyle.NoPen);
            p.setBrush(new QColor(255, 240, 150));
            p.drawPath(star(16, 21, 6, 2.5, 5));
        });
    }

    private static QPixmap heart(boolean full) {
        return paint(32, 32, p -> {
            QPainterPath h = new QPainterPath();
            h.moveTo(16, 28);
            h.cubicTo(2, 18, 2, 6, 9, 5);
            h.cubicTo(13, 4, 15, 7, 16, 9);
            h.cubicTo(17, 7, 19, 4, 23, 5);
            h.cubicTo(30, 6, 30, 18, 16, 28);
            p.setPen(pen(new QColor(200, 20, 40), 2.5));
            p.setBrush(full ? new QBrush(new QColor(220, 20, 50)) : new QBrush(Qt.BrushStyle.NoBrush));
            p.drawPath(h);
        });
    }

    private static QPixmap chevron() {
        return paint(24, 19, p -> {
            p.setPen(pen(new QColor(140, 60, 200), 3));
            p.drawLine(3, 15, 12, 5);
            p.drawLine(12, 5, 21, 15);
        });
    }

    private static QPixmap powerIcon() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(30, 30, 30), 3));
            p.drawArc(new QRectF(5, 6, 22, 22), 120 * 16, -240 * 16);
            p.drawLine(16, 3, 16, 15);
        });
    }

    private static QPixmap placeholder() {
        return paint(32, 32, p -> {
            p.setPen(pen(new QColor(200, 0, 200), 2));
            p.drawRect(2, 2, 28, 28);
        });
    }
}
