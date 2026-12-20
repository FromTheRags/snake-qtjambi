// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Vector;

import io.qt.core.QPointF;
import io.qt.core.QTimer;
import io.qt.core.Qt;
import io.qt.gui.QColor;
import io.qt.gui.QFont;
import io.qt.gui.QKeyEvent;
import io.qt.gui.QPixmap;
import io.qt.widgets.QGraphicsPixmapItem;
import io.qt.widgets.QGraphicsTextItem;

/**
 * Mode « Immortel » : partie chronométrée avec bonus, malus, vies et carte au trésor.
 *
 * <p>Fonctionne comme un mod : toute méthode redéfinie ici remplace celle du jeu classique.</p>
 *
 * @author FromTheRags
 */
public class Immortel extends SnakeGame {

    private QTimer time;
    private QTimer time_bonus;
    private QTimer time_snail;
    private QTimer time_refull;
    private QTimer immortality;
    private QTimer timer_immunity;

    private final Vector<QGraphicsPixmapItem> chemin = new Vector<>();
    private final LinkedList<BonusItem> item = new LinkedList<>();
    private final LinkedList<Message> mg = new LinkedList<>();
    private final QGraphicsTextItem[] afficheur = new QGraphicsTextItem[3];
    private final QGraphicsPixmapItem[] Item_heart = new QGraphicsPixmapItem[3];
    private final QGraphicsPixmapItem[] Item_coin = new QGraphicsPixmapItem[3];

    private int temps_de_jeu = 60;
    private int speed_allowed;
    private int restant;
    private int valeur_left;
    private short berry_count;
    private short coin_count;
    private short special_strawberry;
    private short nombre_de_coeurs = -1;
    private boolean four_bonus_unlocked;
    private int BONUS_CST = 8000;
    private boolean OUTSIDE;
    private boolean IMMORTEL;
    private boolean Immunity_lose_one_life;
    private short immunity_clignote = 16;
    private short multiplier = 7;
    private boolean instruction_snail;

    /** Compteur d'identifiants : ne revient jamais en arrière. */
    private long unique_id;

    private final QPixmap bonus_cake = Assets.pixmap("bonus/cake.png");
    private final QPixmap bonus_cherries = Assets.pixmap("bonus/cherries.png");
    private final QPixmap bonus_grappes = Assets.pixmap("bonus/grappes.png");
    private final QPixmap bonus_rasberry = Assets.pixmap("bonus/raspberry.png");
    private final QPixmap bonus_snail = Assets.pixmap("bonus/snail.png");
    private final QPixmap bonus_gold = Assets.pixmap("bonus/gold.png");
    private final QPixmap bonus_time = Assets.pixmap("bonus/time.png");
    private final QPixmap coin = Assets.pixmap("bonus/coin.png");
    private final QPixmap chest_count = Assets.pixmap("bonus/chest_count.png");
    private final QPixmap map = Assets.pixmap("bonus/map.png");
    private final QPixmap treasure = Assets.pixmap("bonus/treasure.png");
    private final QPixmap chest = Assets.pixmap("bonus/chest.png");
    private final QPointF pos_map = new QPointF(0, 0);
    private final QPixmap medal = Assets.pixmap("bonus/medal.png");
    private final QPixmap tomb = Assets.pixmap("tomb.png");
    private final QPixmap malus_raspberry = Assets.pixmap("malus/raspberry_malus.png");
    private final QPixmap malus_blueberries = Assets.pixmap("malus/blueberries.png");
    private final QPixmap heart = Assets.pixmap("bonus/heart.png");
    private final QPixmap heart_full = Assets.pixmap("bonus/heart_full.png");
    private final QPixmap bonus_special_strawberry = Assets.pixmap("bonus/strawberry.png");
    private final QPixmap chevrons = Assets.pixmap("bonus/speed_up.png");
    private final QPointF pos_chevrons = new QPointF(640, 300);

    /** Retour au menu principal. */
    @Override
    public void restart() {
        stop_compteurs();
        bonus_clear();
        message_clear();
        break_gold_serie();
        IN_GAME = false;
        Clean();
        reinitialisation_des_variables();
        MainWidget.first_screen();
        MainWidget.statusBar().showMessage("TRY AGAIN MY IMMORTEL !", 10000);
    }

    /** Relance une partie. */
    @Override
    public void reset() {
        stop_compteurs();
        bonus_clear();
        message_clear();
        break_gold_serie();
        reinitialisation_des_variables();
        super.reset();
    }

    public void reinitialisation_des_variables() {
        nombre_de_coeurs = -1;
        unique_id = 0;
        berry_count = 0;
        coin_count = 0;
        special_strawberry = 0;
        speed_allowed = 0;
        restant = 0;
        four_bonus_unlocked = false;
        BONUS_CST = 8000;
        Immunity_lose_one_life = false;
        multiplier = 7;
        IMMORTEL = false;
        OUTSIDE = false;
        pos_chevrons.setY(300);
        // les éléments graphiques ont été supprimés avec la scène
        Arrays.fill(Item_heart, null);
        Arrays.fill(Item_coin, null);
        chemin.clear();
        if (immortality != null) {
            immortality.stop();
            immortality = null;
        }
        if (timer_immunity != null) {
            timer_immunity.stop();
        }
    }

    public void bonus_clear() {
        for (BonusItem b : item) {
            b.removing();
        }
        item.clear();
    }

    public void message_clear() {
        for (Message m : mg) {
            m.removing();
        }
        mg.clear();
    }

    /** Bouton « Immortel » du menu. */
    public void Launch() {
        MainWidget.set_mode(true);
        Game();
    }

    @Override
    public void Game() {
        super.Game();
        temps_de_jeu = 60;
        restant = 0;
        speed_allowed = 0;

        time = new QTimer();
        time.timeout.connect(this::aff_compteur_temps);
        time.setInterval(1000);

        time_bonus = new QTimer();
        time_bonus.timeout.connect(this::aff_bonus);
        time_bonus.setInterval(15000);

        time_snail = new QTimer();
        time_snail.timeout.connect(this::aff_snail);
        time_snail.setInterval(7000);

        time_refull = new QTimer();
        time_refull.timeout.connect(this::aff_time_refull);
        time_refull.setInterval(15000);

        afficheur[0] = scene.addText("Temps: ", new QFont("Comic Sans MS", 20, QFont.Weight.Bold.value()));
        afficheur[1] = scene.addText(String.valueOf(temps_de_jeu), new QFont("Comic Sans MS", 20, QFont.Weight.Black.value()));
        afficheur[2] = scene.addText("Warning !", new QFont("Comic Sans MS", 30, QFont.Weight.Black.value()));
        afficheur[2].setDefaultTextColor(new QColor(255, 0, 0));
        afficheur[2].setZValue(50);
        afficheur[2].hide();
        afficheur[0].setPos(495, HAUTEUR - 60);
        afficheur[0].setZValue(50);
        afficheur[1].setPos(615, HAUTEUR - 60);
        afficheur[1].setZValue(50);
    }

    /** Retire de la liste le bonus dont l'identifiant est donné. */
    public void bonus_destroyed(long id) {
        Iterator<BonusItem> it = item.iterator();
        while (it.hasNext()) {
            BonusItem a = it.next();
            if (a.get_id() == id) {
                a.removing();
                it.remove();
            }
        }
    }

    private void addMessage(String text, int durationMs, int fontSize, QPointF pos, QColor colour) {
        Message m = new Message(unique_id, scene, text, durationMs, fontSize, pos, colour);
        m.expired.connect(this::remove_message);
        mg.add(m);
    }

    private BonusItem addItem(BonusItem b) {
        b.expired.connect(this::bonus_destroyed);
        item.add(b);
        return b;
    }

    public void set_on_immortel() {
        IMMORTEL = true;
        if (immortality != null) {
            immortality.stop();
        }
        immortality = new QTimer();
        immortality.timeout.connect(this::set_off_immortel);
        immortality.setInterval(15000);
        immortality.start();
        unique_id++;
        addMessage("Vous êtes maintenant Immortel ! \n (pour une durée que vous devrez deviner :p )",
                5000, 13, new QPointF(10, 50), null);
        addMessage("Immortel :D", 15000, 25, new QPointF(200, 10), new QColor(0, 255, 255));
    }

    public void set_off_immortel() {
        IMMORTEL = false;
        if (immortality != null) {
            immortality.stop();
            immortality = null;
        }
    }

    public int get_score() {
        return score_player;
    }

    public void set_score(int s) {
        MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                .replaceFirst("SCORE : " + score_player, ""));
        score_player = s;
        MainWidget.statusBar().showMessage("SCORE : " + score_player + MainWidget.statusBar().currentMessage());
    }

    /** Framboise attrapée : la 4e sans en rater donne 3 coeurs (vies). */
    public void add_one_heart() {
        if (berry_count < 3 && nombre_de_coeurs < 0) {
            Item_heart[berry_count] = scene.addPixmap(heart);
            Item_heart[berry_count].setZValue(21);
            Item_heart[berry_count].setPos(new QPointF(40 * (berry_count + 1), 20));
            berry_count++;
        } else if (berry_count == 3 && nombre_de_coeurs < 0) {
            for (int i = 0; i < 3; i++) {
                if (Item_heart[i] != null) {
                    scene.removeItem(Item_heart[i]);
                }
                Item_heart[i] = scene.addPixmap(heart_full);
                Item_heart[i].setPos(new QPointF(40 * (i + 1), 20));
                Item_heart[i].setZValue(21);
            }
            nombre_de_coeurs = 3;
        } else if (nombre_de_coeurs == 0) {
            // les 3 coeurs ont été perdus : nouvelle série
            berry_count = 0;
            nombre_de_coeurs = -1;
            add_one_heart();
        }
    }

    public void breaked_heart_serie() {
        berry_count = 0;
        for (int i = 0; i < 3; i++) {
            if (Item_heart[i] != null) {
                scene.removeItem(Item_heart[i]);
                Item_heart[i] = null;
            }
        }
    }

    public boolean full_heart_active() {
        return nombre_de_coeurs > 0;
    }

    public void remove_one_heart() {
        for (int i = 2; i >= 0; i--) {
            if (Item_heart[i] != null) {
                scene.removeItem(Item_heart[i]);
                Item_heart[i] = null;
                break;
            }
        }
        nombre_de_coeurs--;
    }

    public void raccourcir_serpent(int nb) {
        if (serpent.size() > 3) {
            for (int i = 0; serpent.size() >= 3 && i < nb + 1; i++) {
                scene.removeItem(serpent.get(serpent.size() - 1));
                serpent.remove(serpent.size() - 1);
            }
            // on remet une queue
            allonger_serpent(1);
        }
    }

    public void random_four() {
        for (int i = 0; i < 4; i++) {
            unique_id++;
            BonusItem b = addItem(new BonusItem(scene, pause, unique_id, this));
            b.set_pixmap(bonus_special_strawberry);
            b.set_bonus(4);
            b.setTime(7000);
            b.aff_bonus();
        }
    }

    public void reached_one_four() {
        special_strawberry++;
        if (special_strawberry == 4) {
            four_bonus();
        }
    }

    public void Not_reached_one_four() {
        special_strawberry = 0;
    }

    public void four_bonus() {
        special_strawberry = 0;
        unique_id++;
        if (!four_bonus_unlocked) {
            four_bonus_unlocked = true;
            addMessage("Slow Down Unlocked ! Press C to use :D ", 4000, 15, new QPointF(10, 100), null);
        } else if (BONUS_CST > 4000) {
            BONUS_CST -= 1500;
            addMessage("Bonus frequency enhancement ! :D", 4000, 15, new QPointF(10, 150), null);
        } else {
            addMessage("Max Bonus frequency, bonus + " + multiplier * 100 + "! :D ", 4000, 15, new QPointF(10, 150), null);
            multiplier++;
            set_score(get_score() + multiplier * 100);
        }
    }

    /** Bonus raté : un malus apparaît (bonus et malus partagent la même liste). */
    public void add_malus() {
        unique_id++;
        BonusItem b = addItem(new BonusItem(scene, pause, unique_id, this));
        if (rand.nextBoolean()) {
            b.set_pixmap(malus_blueberries);
            b.set_bonus(6);
            addMessage("Berry mortelle : Malus encouru: -10s ", 3000, 14, new QPointF(10, 200), null);
        } else {
            b.set_pixmap(malus_raspberry);
            b.set_bonus(5);
            addMessage("Berry mortelle : Malus encouru: +10 de taille", 3000, 14, new QPointF(10, 250), null);
        }
        b.setTime(50000);
        b.set_police_size(10);
        b.aff_bonus();
    }

    public void aff_bonus() {
        unique_id++;
        BonusItem b = addItem(new BonusItem(scene, pause, unique_id, this));
        int a = rand.nextInt(9);
        if (a < 3) {
            b.set_pixmap(bonus_grappes);
            b.set_bonus(3);
            b.setTime(3000);
        } else if (a < 6) {
            b.set_bonus(999);
            b.set_pixmap(bonus_rasberry);
        } else if (a < 8) {
            b.set_pixmap(bonus_cherries);
            b.setTime(3000);
            b.set_bonus(2);
        } else {
            b.set_bonus(996);
            b.set_pixmap(bonus_cake);
        }
        b.aff_bonus();
    }

    public void aff_snail() {
        unique_id++;
        BonusItem b = addItem(new BonusItem(scene, pause, unique_id, this));
        if (rand.nextBoolean()) {
            b.set_pixmap(bonus_snail);
            b.set_bonus(997);
        } else {
            b.set_pixmap(bonus_gold);
            b.set_bonus(998);
        }
        b.aff_bonus();
    }

    public void add_one_peseta() {
        if (coin_count < 3) {
            Item_coin[coin_count] = scene.addPixmap(chest_count);
            Item_coin[coin_count].setZValue(21);
            Item_coin[coin_count].setPos(new QPointF(400 + 40 * coin_count, 480));
            coin_count++;
        }
        if (coin_count == 3) {
            ActivationMap();
        }
    }

    public void break_gold_serie() {
        for (int i = 0; i < coin_count; i++) {
            if (Item_coin[i] != null) {
                scene.removeItem(Item_coin[i]);
                Item_coin[i] = null;
            }
        }
        coin_count = 0;
    }

    /** Affiche la carte au trésor. */
    public void ActivationMap() {
        unique_id++;
        BonusItem a = addItem(new BonusItem(scene, pause, unique_id, this));
        a.set_pixmap(map);
        a.set_bonus(500);
        pos_map.setX(a.get_x());
        pos_map.setY(a.get_y());
        a.aff_bonus();
        break_gold_serie();
    }

    /** Trace un chemin de pièces depuis la carte jusqu'à un coffre (souvent hors de l'écran). */
    public void TheWay() {
        chemin.clear();
        int x_obj = (rand.nextInt(630 * 3) / 30) * 30;
        int y_obj = (rand.nextInt(470 * 3) / 30) * 30;
        if (x_obj < 630) {
            x_obj = -x_obj;
        }
        if (y_obj < 470) {
            y_obj = -y_obj;
        }
        if (rand.nextBoolean()) {
            chemin_y(chemin_x(x_obj, (int) pos_map.y()), y_obj);
        } else {
            chemin_x(x_obj, chemin_y((int) pos_map.x(), y_obj));
        }
        QPointF end = chemin.get(chemin.size() - 1).pos();
        unique_id++;
        addMessage("Suivez la carte pour atteindre le trésor !", 2000, 12,
                new QPointF(10, 250 + 50 * (mg.size() + 1)), null);
        BonusItem b = addItem(new BonusItem(scene, pause, unique_id, this, new QPointF((int) end.x(), (int) end.y())));
        if (rand.nextBoolean()) {
            b.set_pixmap(chest);
            b.set_bonus(501);
            b.setTime(20000);
        } else {
            b.set_pixmap(treasure);
            b.set_bonus(502);
            b.setTime(30000);
        }
        b.aff_bonus();
    }

    public int chemin_y(int x, int y_obj) {
        int y = 1;
        do {
            QGraphicsPixmapItem c = scene.addPixmap(coin);
            chemin.add(c);
            if (y_obj <= pos_map.y()) {
                c.setPos(new QPointF(x, pos_map.y() - 30 * y));
            } else {
                c.setPos(new QPointF(x, pos_map.y() + 30 * y));
            }
            y++;
        } while (Math.abs(y_obj - pos_map.y()) - 32 * (y - 1) > 30);
        return (int) chemin.get(chemin.size() - 1).pos().y();
    }

    public int chemin_x(int x_obj, int y) {
        int x = 1;
        do {
            QGraphicsPixmapItem c = scene.addPixmap(coin);
            chemin.add(c);
            if (x_obj <= pos_map.x()) {
                c.setPos(new QPointF(pos_map.x() - 30 * x, y));
            } else {
                c.setPos(new QPointF(pos_map.x() + 30 * x, y));
            }
            x++;
        } while (Math.abs(x_obj - pos_map.x()) - 32 * x > 30);
        return (int) chemin.get(chemin.size() - 1).pos().x();
    }

    public void remove_message(long id) {
        for (int i = 0; i < mg.size(); i++) {
            if (mg.get(i).get_id() == id) {
                mg.remove(i);
                break;
            }
        }
    }

    public void aff_time_refull() {
        unique_id++;
        BonusItem b = addItem(new BonusItem(scene, pause, unique_id, this));
        b.set_pixmap(bonus_time);
        b.set_bonus(700);
        b.aff_bonus();
    }

    /** Décompte du temps ; la couleur passe du vert au rouge. */
    public void aff_compteur_temps() {
        temps_de_jeu--;
        if (temps_de_jeu > 60) {
            afficheur[1].setDefaultTextColor(new QColor(0, 255, 0));
        } else if (temps_de_jeu >= 40) {
            afficheur[1].setDefaultTextColor(new QColor(0, 255, (60 - temps_de_jeu) * 11));
        } else if (temps_de_jeu >= 20) {
            afficheur[1].setDefaultTextColor(new QColor(125, 0, (60 - temps_de_jeu) * 6));
        } else if (temps_de_jeu > 5) {
            afficheur[1].setDefaultTextColor(new QColor(255, 0, Math.min(255, (60 - temps_de_jeu) * 4)));
        } else {
            afficheur[1].setDefaultTextColor(new QColor(255, 0, 0));
        }
        afficheur[1].setPlainText(String.valueOf(temps_de_jeu));
        if (temps_de_jeu <= 5) {
            afficheur[2].setPos(serpent.get(0).pos().x(), serpent.get(0).y() + 30);
            afficheur[2].show();
        }
        if (temps_de_jeu <= 0) {
            Game_Over();
        }
    }

    @Override
    public void Game_Over() {
        // immunité temporaire, immortalité ou hors de la carte : rien ne se passe
        if (Immunity_lose_one_life || IMMORTEL || OUTSIDE) {
            return;
        }
        if (nombre_de_coeurs > 0) {
            remove_one_heart();
            immunity_clignote = 48;
            Immunity_lose_one_life = true;
            if (timer_immunity == null) {
                timer_immunity = new QTimer();
                timer_immunity.timeout.connect(this::clignoter);
                timer_immunity.setInterval(21);
            }
            timer_immunity.start();
            return;
        }
        stop_compteurs();
        if (get_temps_de_jeu() <= 0) {
            // mort par manque de temps : une tombe près du chrono
            boom_item = scene.addPixmap(tomb);
            boom_item.setPos((LARGEUR + tomb.width()) / 2.0, HAUTEUR - tomb.height());
        }
        super.Game_Over();
    }

    /** Fait clignoter les coeurs pendant l'immunité qui suit la perte d'une vie. */
    public void clignoter() {
        immunity_clignote--;
        if (immunity_clignote > 0) {
            boolean visible = immunity_clignote % 2 != 0;
            for (QGraphicsPixmapItem h : Item_heart) {
                if (h != null) {
                    h.setVisible(visible);
                }
            }
        } else {
            timer_immunity.stop();
            Immunity_lose_one_life = false;
        }
    }

    @Override
    public void Moving() {
        super.Moving();
        if (serpent.isEmpty() || gameOver) {
            return;
        }
        QPointF h = serpent.get(0).pos();
        if (h.x() <= 0 || h.x() >= LARGEUR || h.y() <= 0 || h.y() >= HAUTEUR) {
            vue.centerOn(serpent.get(0));
            OUTSIDE = true;
        } else {
            vue.centerOn(new QPointF(LARGEUR / 2.0, HAUTEUR / 2.0));
            OUTSIDE = false;
        }

        for (int i = 0; i < item.size(); i++) {
            BonusItem b = item.get(i);
            if (b.check(serpent.get(0).pos())) {
                if (b.get_bonus_id() != 2) {
                    allonger_serpent(1);
                }
                b.removing();
                item.remove(b);
                MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                        .replaceFirst("SCORE : " + score_player, ""));
                score_player += 50;
                MainWidget.statusBar().showMessage("SCORE : " + score_player + MainWidget.statusBar().currentMessage());
                time_bonus.setInterval(rand.nextInt(BONUS_CST) + 100);
            }
        }
    }

    public void start_compteurs() {
        time_snail.start();
        time.start();
        time_bonus.start();
        time_refull.start();
        if (timer_immunity != null && Immunity_lose_one_life) {
            timer_immunity.start();
        }
        if (IMMORTEL && immortality != null) {
            immortality.start();
        }
        item.forEach(BonusItem::start);
        mg.forEach(Message::start);
    }

    public void stop_compteurs() {
        if (time == null) {
            return; // aucune partie lancée
        }
        time_snail.stop();
        time.stop();
        time_bonus.stop();
        time_refull.stop();
        if (timer_immunity != null && Immunity_lose_one_life) {
            timer_immunity.stop();
        }
        if (IMMORTEL && immortality != null) {
            immortality.stop();
        }
        item.forEach(BonusItem::stop);
        mg.forEach(Message::stop);
    }

    /** Escargot attrapé : autorise une accélération supplémentaire. */
    public void speed_up() {
        speed_allowed++;
        restant++;
        if (speed_allowed <= 5) {
            QGraphicsPixmapItem chev = scene.addPixmap(chevrons);
            chev.setZValue(50);
            chev.setPos(pos_chevrons);
            pos_chevrons.setY(pos_chevrons.y() - 15);
        } else if (speed_allowed == 6) {
            QGraphicsPixmapItem medaille = scene.addPixmap(medal);
            medaille.setZValue(50);
            medaille.setPos(new QPointF(pos_chevrons.x() - 3, pos_chevrons.y() + 92));
            set_score(get_score() + 1000);
        }
    }

    public void set_temps_de_jeu(int t) {
        temps_de_jeu = t;
    }

    public int get_temps_de_jeu() {
        return temps_de_jeu;
    }

    public void instruction_snail_show() {
        if (!instruction_snail) {
            instruction_snail = true;
            unique_id++;
            addMessage("Vous pouvez maintenant appuyer sur W pour accélérer ! \n"
                    + "(et sur X pour revenir à la vitesse normale)", 5000, 13, new QPointF(10, 400), null);
        }
    }

    @Override
    protected void handleKey(QKeyEvent e) {
        if (!IN_GAME || gameOver) {
            return;
        }
        int key = e.key();
        if (!playing && begin != null) {
            // première touche : démarrage des compteurs
            aff_compteur_temps();
            start_compteurs();
            aff_bonus();
        } else {
            clean_statut_bar();
        }
        if (key == Qt.Key.Key_Space.value() && pause == null && playing) {
            stop_compteurs();
        } else if (key == Qt.Key.Key_Space.value() && pause != null) {
            start_compteurs();
        }
        String status = MainWidget.statusBar().currentMessage();
        if (key == Qt.Key.Key_W.value() && vserp.interval() - 10 >= 50 && pause == null
                && speed_allowed > (100 - vserp.interval()) / 10) {
            vserp.setInterval(vserp.interval() - 10);
            MainWidget.statusBar().showMessage(status + "                         SPEED UP !! x"
                    + (100 - vserp.interval()) / 10);
        } else if (key == Qt.Key.Key_X.value() && pause == null) {
            if (restant != 0) {
                vserp.setInterval(100);
                MainWidget.statusBar().showMessage(status + "                         SLOW DOWN AS A SNAIL !!  __@/\"   ~left x"
                        + restant + "~");
                valeur_left = restant;
                restant--;
            } else {
                MainWidget.statusBar().showMessage(status + "                                              NOT ALLOWED !!");
            }
        } else if (key == Qt.Key.Key_W.value() && pause == null) {
            MainWidget.statusBar().showMessage(status + (speed_allowed < 6
                    ? "                                              NOT ALLOWED !!"
                    : "                                              DON'T GO TO FAST CHAMPION :3 !!"));
        }
        if (four_bonus_unlocked && pause == null && key == Qt.Key.Key_C.value() && vserp.interval() + 10 < 200) {
            vserp.setInterval(vserp.interval() + 10);
            MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                    + "                         SPEED UP !! x" + (100 - vserp.interval()) / 10);
        } else if (key == Qt.Key.Key_C.value() && pause == null) {
            MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                    + "                                              NOT ALLOWED !!");
        }
        super.handleKey(e);
    }

    /** Efface les messages temporaires de la barre d'état en conservant le score. */
    public void clean_statut_bar() {
        String msg = MainWidget.statusBar().currentMessage();
        msg = msg.replace("                         SPEED UP !! x" + (100 - vserp.interval()) / 10, "");
        msg = msg.replace("                         SLOW DOWN AS A SNAIL !!  __@/\"   ~left x" + valeur_left + "~", "");
        msg = msg.replace("                                              NOT ALLOWED !!", "");
        msg = msg.replace("                                              DON'T GO TO FAST CHAMPION :3 !!", "");
        MainWidget.statusBar().showMessage(msg);
    }
}
