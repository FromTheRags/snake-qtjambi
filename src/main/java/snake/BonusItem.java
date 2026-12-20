// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import java.util.Random;

import io.qt.core.QObject;
import io.qt.core.QPointF;
import io.qt.core.QTimer;
import io.qt.gui.QFont;
import io.qt.gui.QPixmap;
import io.qt.widgets.QGraphicsPixmapItem;
import io.qt.widgets.QGraphicsScene;
import io.qt.widgets.QGraphicsTextItem;

/**
 * Bonus (ou malus) du mode Immortel : il s'affiche avec un compte à rebours et applique son effet
 * quand la tête du serpent passe dessus.
 *
 * @author FromTheRags
 */
public class BonusItem extends QObject {

    /** Émis à l'expiration du bonus, avec son identifiant. */
    public final Signal1<Long> expired = new Signal1<>();

    private final Random rand = new Random();
    private final QTimer countdown = new QTimer();
    private final QGraphicsScene scene;
    private final QGraphicsTextItem pause;
    private final Immortel game;
    private final long id;
    private final QPointF position = new QPointF();

    private QGraphicsPixmapItem pixItem;
    private QPixmap picture;
    private QGraphicsTextItem timeoutText;
    private int remainingMs = 5000;
    private int bonusId = -1;
    private int fontSize = 15;
    private int x = (rand.nextInt(660 - 30) / 30) * 30 + 10;
    private int y = (rand.nextInt(500 - 30) / 30) * 30 + 10;

    public BonusItem(QGraphicsScene scene, QGraphicsTextItem pause, long id, Immortel game) {
        this.scene = scene;
        this.pause = pause;
        this.id = id;
        this.game = game;
        countdown.setInterval(100);
        countdown.timeout.connect(this::timeout_aff);
    }

    /** Bonus placé à une position imposée (coffre au bout de la carte au trésor). */
    public BonusItem(QGraphicsScene scene, QGraphicsTextItem pause, long id, Immortel game, QPointF pos) {
        this(scene, pause, id, game);
        x = (int) pos.x();
        y = (int) pos.y();
    }

    public void set_pixmap(QPixmap pix) {
        picture = pix;
    }

    public QPixmap get_pixmap() {
        return picture;
    }

    public void set_police_size(int size) {
        fontSize = size;
    }

    public long get_id() {
        return id;
    }

    public int get_bonus_id() {
        return bonusId;
    }

    public boolean isTouched(QPointF pos) {
        return pos.x() == position.x() && pos.y() == position.y();
    }

    public void aff_bonus() {
        position.setX(x);
        position.setY(y);
        pixItem = scene.addPixmap(picture);
        timeoutText = scene.addText(String.valueOf(remainingMs / 1000.0),
                new QFont("Comic Sans MS", fontSize, QFont.Weight.Bold.value()));
        timeoutText.setPos(new QPointF(position.x() - 10, position.y() + 20));
        timeoutText.setZValue(6);
        if (pause == null) {
            countdown.start();
        }
        pixItem.setPos(position);
        pixItem.setZValue(5);
        scene.update();
    }

    public void timeout_aff() {
        if (remainingMs > 0) {
            remainingMs -= 100;
            timeoutText.setPlainText(String.valueOf(remainingMs / 1000.0));
            return;
        }
        if (bonusId == 999 && !game.full_heart_active()) {
            // la série de framboises (coeurs) est cassée
            game.breaked_heart_serie();
        }
        if (bonusId == 4) {
            // fraise apparue après une grappe, non attrapée
            game.Not_reached_one_four();
        } else if (bonusId == 996) {
            // gâteau raté : un malus apparaît
            game.add_malus();
        } else if (bonusId == 998 || bonusId == 500) {
            // pièce d'or ou carte non prise
            game.break_gold_serie();
        }
        expired.emit(id);
    }

    /** Durée d'affichage, en millisecondes. */
    public void setTime(int durationMs) {
        remainingMs = durationMs;
    }

    public void set_bonus(int b) {
        bonusId = b;
    }

    public int get_x() {
        return x;
    }

    public int get_y() {
        return y;
    }

    /** Applique l'effet du bonus si la tête est dessus ; renvoie true dans ce cas. */
    public boolean check(QPointF head) {
        if (!isTouched(head)) {
            return false;
        }
        switch (bonusId) {
            case 2: // cerises
                game.raccourcir_serpent(8);
                break;
            case 3: // grappe
                game.random_four();
                break;
            case 4: // fraise apparue après une grappe
                game.reached_one_four();
                break;
            case 5: // malus framboise : +10 de taille
                game.allonger_serpent(10);
                game.set_score(game.get_score() - 150);
                break;
            case 6: // malus myrtilles : moins de temps
                game.set_temps_de_jeu(game.get_temps_de_jeu() - 9);
                game.aff_compteur_temps();
                game.set_score(game.get_score() - 150);
                break;
            case 500: // carte au trésor
                game.TheWay();
                break;
            case 501: // coffre
                game.set_on_immortel();
                game.set_score(game.get_score() + 1500);
                break;
            case 502: // trésor
                game.set_on_immortel();
                game.set_score(game.get_score() + 1000);
                break;
            case 700: // temps supplémentaire
                game.set_temps_de_jeu(game.get_temps_de_jeu() + 17);
                game.aff_compteur_temps();
                break;
            case 996: // gâteau
                game.set_score(game.get_score() + 400);
                break;
            case 997: // escargot
                game.speed_up();
                game.instruction_snail_show();
                break;
            case 998: // or
                game.add_one_peseta();
                break;
            case 999: // coeur
                game.add_one_heart();
                break;
            default:
                break;
        }
        return true;
    }

    public void stop() {
        countdown.stop();
    }

    public void start() {
        countdown.start();
    }

    public void removing() {
        if (timeoutText != null) {
            scene.removeItem(timeoutText);
            timeoutText = null;
        }
        countdown.stop();
        if (pixItem != null) {
            scene.removeItem(pixItem);
            pixItem = null;
        }
    }
}
