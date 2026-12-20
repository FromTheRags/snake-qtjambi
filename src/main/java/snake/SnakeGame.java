// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.Vector;

import io.qt.core.QLibraryInfo;
import io.qt.core.QPointF;
import io.qt.core.QTimer;
import io.qt.core.Qt;
import io.qt.gui.QAction;
import io.qt.gui.QColor;
import io.qt.gui.QCursor;
import io.qt.gui.QFont;
import io.qt.gui.QKeyEvent;
import io.qt.gui.QKeySequence;
import io.qt.gui.QPixmap;
import io.qt.gui.QStandardItem;
import io.qt.gui.QStandardItemModel;
import io.qt.widgets.QDialog;
import io.qt.widgets.QGraphicsPixmapItem;
import io.qt.widgets.QGraphicsScene;
import io.qt.widgets.QGraphicsTextItem;
import io.qt.widgets.QGraphicsView;
import io.qt.widgets.QGridLayout;
import io.qt.widgets.QHeaderView;
import io.qt.widgets.QLabel;
import io.qt.widgets.QLineEdit;
import io.qt.widgets.QMainWindow;
import io.qt.widgets.QMenu;
import io.qt.widgets.QMessageBox;
import io.qt.widgets.QPushButton;
import io.qt.widgets.QSizePolicy;
import io.qt.widgets.QSpacerItem;
import io.qt.widgets.QTabWidget;
import io.qt.widgets.QTableView;
import io.qt.widgets.QVBoxLayout;

/**
 * Fenêtre principale et mode de jeu classique.
 *
 * <p>Le serpent est un vecteur d'éléments graphiques : à chaque pas la tête avance d'une case et
 * chaque morceau prend la position du précédent. Le mode {@link Immortel} hérite de cette classe et
 * redéfinit les méthodes dont il a besoin ; l'instance {@link #MainWidget} reste la seule fenêtre
 * affichée.</p>
 *
 * @author FromTheRags
 */
public class SnakeGame extends QMainWindow {

    /** Version du pom.xml, identique au tag de la release. */
    static final String VERSION = readVersion();

    /** Hauteur et largeur de l'aire de jeu. */
    static final int HAUTEUR = 510;
    static final int LARGEUR = 650;
    private static final int RANKING_SIZE = HighScores.SIZE;

    static SnakeGame MainWidget;
    static Immortel mod;
    static boolean In_modded;

    private static final HighScores CLASSIC_SCORES = new HighScores("classic.txt");
    private static final HighScores IMMORTAL_SCORES = new HighScores("immortal.txt");

    protected QPushButton bouton;
    protected QPushButton score;
    protected QPushButton bimmortel;
    protected QLabel main;
    protected QGridLayout start;
    protected QSpacerItem h_spacer;
    protected QSpacerItem v_spacer;
    protected boolean menuBarReady;

    protected Vector<QGraphicsPixmapItem> serpent = new Vector<>();
    protected final QPixmap head = Assets.pixmap("head.png");
    protected final QPixmap head_R = Assets.pixmap("head_R.png");
    protected final QPixmap head_U = Assets.pixmap("head_U.png");
    protected final QPixmap head_D = Assets.pixmap("head_D.png");
    protected final QPixmap body = Assets.pixmap("body.png");
    protected final QPixmap body_V = Assets.pixmap("body_V.png");
    protected final QPixmap queue = Assets.pixmap("queue.png");
    protected final QPixmap queue_R = Assets.pixmap("queue_R.png");
    protected final QPixmap queue_D = Assets.pixmap("queue_D.png");
    protected final QPixmap queue_U = Assets.pixmap("queue_U.png");

    protected char key_last = 'L';
    protected QGraphicsScene scene;
    protected QGraphicsView vue;
    protected QTimer vserp;
    protected QGraphicsTextItem pause;
    protected QGraphicsTextItem begin;
    protected QGraphicsPixmapItem fruits;
    protected QGraphicsPixmapItem boom_item;
    protected final QPixmap fruits_image_simple = Assets.pixmap("raisins.png");
    protected final QPixmap fruits_image_double = Assets.pixmap("rasinsx2.png");
    protected final QPixmap boom_go = Assets.pixmap("boom_64.png");
    protected final QPixmap bandaid = Assets.pixmap("band_aid.png");

    protected boolean isSimple;
    protected boolean playing;
    /** Vrai une fois la partie perdue, jusqu'au prochain Reset. */
    protected boolean gameOver;
    protected final Random rand = new Random();
    protected final QPointF obj = new QPointF();
    protected int score_player;
    protected QLineEdit wnom;
    protected int wclassement;
    protected QDialog fen;
    protected QTabWidget scoresWindow;

    protected boolean IN_GAME;
    protected QMenu menuFichier;
    protected QAction reset;
    protected QAction menuprincipal;
    protected QAction about;
    protected QAction versionInfo;

    private static String readVersion() {
        Properties properties = new Properties();
        try (InputStream in = SnakeGame.class.getResourceAsStream("version.properties")) {
            properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties.getProperty("version");
    }

    /** Version du jeu et de Qt, par exemple "2.2.0 (Qt 6.12.1)". */
    static String versionText() {
        return VERSION + " (Qt " + QLibraryInfo.version().toString() + ")";
    }

    /** Crée et affiche la fenêtre principale. */
    static void start() {
        MainWidget = new SnakeGame();
        MainWidget.first_screen();
        MainWidget.show();
    }

    /** Libère les ressources natives avant l'arrêt de Qt. */
    static void disposeAll() {
        if (mod != null) {
            mod.dispose();
            mod = null;
        }
        if (MainWidget != null) {
            MainWidget.dispose();
            MainWidget = null;
        }
    }

    public void set_mode(boolean immortal) {
        In_modded = immortal;
    }

    public boolean get_mode() {
        return In_modded;
    }

    /** Classement local du mode en cours. */
    protected HighScores scores() {
        return get_mode() ? IMMORTAL_SCORES : CLASSIC_SCORES;
    }

    public void Game() {
        IN_GAME = true;
        MainWidget.reset.setEnabled(true);
        MainWidget.setMinimumSize(682, 585);

        QGraphicsScene oldScene = scene;
        scene = new QGraphicsScene(this);

        QGraphicsPixmapItem back = scene.addPixmap(Assets.pixmap("fond.png"));
        back.setPos(0, 0);
        back.setZValue(-1);
        // cadre toujours au-dessus (centre transparent pour laisser voir le serpent)
        back = scene.addPixmap(Assets.pixmap("feuilles_on.png"));
        back.setZValue(1);
        back.setPos(5, 0);

        serpent.add(scene.addPixmap(head));
        for (int i = 0; i < 4; i++) {
            serpent.add(scene.addPixmap(body));
        }
        serpent.add(scene.addPixmap(queue));

        MainWidget.statusBar().showMessage("SCORE : 0");

        serpent.get(0).setPos(220, 40);
        serpent.get(0).setZValue(20);
        for (int i = 1; i < serpent.size(); i++) {
            serpent.get(i).setPos(220 + 30 * i, 40);
        }

        vue = new QGraphicsView(scene, MainWidget);
        vue.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff);
        vue.setVerticalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff);
        // la vue ne doit pas consommer les flèches : le clavier va à la fenêtre principale
        vue.setFocusPolicy(Qt.FocusPolicy.NoFocus);
        vue.show();
        MainWidget.setCentralWidget(vue);
        if (oldScene != null) {
            oldScene.dispose();
        }
        MainWidget.setFocusPolicy(Qt.FocusPolicy.StrongFocus);
        MainWidget.activateWindow();
        MainWidget.setFocus();

        vserp = new QTimer(this);
        vserp.setInterval(100);
        vserp.timeout.connect(this::Moving);
        QFont police = new QFont("Comic Sans MS", 25, QFont.Weight.Light.value());
        police.setStyle(QFont.Style.StyleOblique);
        begin = scene.addText("Press any Key to start", police);
        begin.setPos(50, 150);
        begin.setZValue(21);
        Amanger();
    }

    @Override
    protected void keyPressEvent(QKeyEvent e) {
        if (this == MainWidget && In_modded && mod != null) {
            mod.handleKey(e);
        } else {
            handleKey(e);
        }
    }

    /** Gestion des touches pendant une partie (redéfinie par le mode Immortel). */
    protected void handleKey(QKeyEvent e) {
        if (!IN_GAME || gameOver) {
            return;
        }
        if (!playing && begin != null) {
            // premier appui : la partie démarre
            scene.removeItem(begin);
            scene.update();
            begin = null;
            vserp.start();
            playing = true;
        }

        QPointF point = serpent.get(0).pos();
        int key = e.key();
        // Ne pas utiliser rotate() sur les items : cela modifie aussi leur positionnement.
        if (key == Qt.Key.Key_Left.value() || key == Qt.Key.Key_Q.value()) {
            turn('L', 'R', head, point);
        }
        if (key == Qt.Key.Key_Right.value() || key == Qt.Key.Key_D.value()) {
            turn('R', 'L', head_R, point);
        }
        if (key == Qt.Key.Key_Up.value() || key == Qt.Key.Key_Z.value()) {
            turn('U', 'D', head_U, point);
        }
        if (key == Qt.Key.Key_Down.value() || key == Qt.Key.Key_S.value()) {
            turn('D', 'U', head_D, point);
        }
        if (key == Qt.Key.Key_Space.value() && pause == null && playing) {
            vserp.stop();
            MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                    + "                         PAUSE HIT SPACE AGAIN TO PLAY");
            pause = scene.addText("Pause :D ", new QFont("Comic Sans MS", 44, QFont.Weight.Bold.value()));
            pause.setPos(300, 290);
            pause.setZValue(21);
            playing = false;
        } else if (key == Qt.Key.Key_Space.value() && pause != null) {
            MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                    .replace("                         PAUSE HIT SPACE AGAIN TO PLAY", ""));
            scene.removeItem(pause);
            scene.update();
            pause = null;
            vserp.start();
            playing = true;
        }
        if (IN_GAME && !serpent.isEmpty()) {
            serpent.get(0).setPos(point);
        }
    }

    /**
     * Change la direction du serpent. Faire demi-tour est mortel (sauf en mode à plusieurs vies,
     * où l'on retourne simplement la tête).
     */
    private void turn(char direction, char opposite, QPixmap headPixmap, QPointF point) {
        boolean perpendicular = key_last != direction && key_last != opposite;
        if (perpendicular || (key_last == opposite && MainWidget.get_mode())) {
            scene.removeItem(serpent.get(0));
            serpent.set(0, scene.addPixmap(headPixmap));
            serpent.get(0).setZValue(20);
        }
        if (key_last == opposite) {
            serpent.get(0).setPos(point);
            key_last = direction; // pour que Game_Over détecte la mauvaise touche
            Game_Over();
        }
        key_last = direction;
    }

    public void first_screen() {
        MainWidget.set_mode(false);
        start = new QGridLayout();
        main = new QLabel();
        main.setPixmap(Assets.pixmap("snake.png"));
        main.setScaledContents(true);
        main.setStyleSheet("background-color: black;");

        h_spacer = new QSpacerItem(200, 50, QSizePolicy.Policy.Preferred, QSizePolicy.Policy.Ignored);
        v_spacer = new QSpacerItem(0, 50);

        bimmortel = new QPushButton("Immortel");
        bimmortel.setStyleSheet("background-color: rgb(125, 125, 125);");
        bouton = new QPushButton("Start");
        bouton.setStyleSheet("background-color: rgb(224, 0, 0);");
        score = new QPushButton("Scores");
        score.setStyleSheet("background-color: pink;");
        QCursor cursor = new QCursor(Assets.pixmap("pointeur.png"));
        QFont buttonFont = new QFont("Comic Sans MS", 18, QFont.Weight.Bold.value());
        for (QPushButton b : new QPushButton[] {bouton, score, bimmortel}) {
            b.setFont(buttonFont);
            b.setCursor(cursor);
        }
        bouton.setMaximumSize(300, 50);

        bouton.clicked.connect(this::Game);
        score.clicked.connect(this::Score_Pannel);
        if (mod == null) {
            mod = new Immortel();
        }
        bimmortel.clicked.connect(mod::Launch);

        setWindowTitle("Snake Game");
        setWindowIcon(Assets.icon("snake_ico_exp.png"));

        start.addItem(h_spacer, 0, 0);
        start.addWidget(bouton, 0, 1);
        start.addWidget(score, 1, 1);
        start.addWidget(bimmortel, 2, 1);
        start.addItem(v_spacer, 2, 1);
        main.setLayout(start);
        setCentralWidget(main);
        if (!menuBarReady) {
            setBar();
            menuBarReady = true;
        }
        reset.setEnabled(false);
        show();
    }

    public void setBar() {
        menuFichier = menuBar().addMenu("&Menu");
        menuprincipal = new QAction("Menu Principal", this);
        menuprincipal.setIcon(Assets.icon("snake.bmp"));
        menuprincipal.setShortcut(new QKeySequence("Ctrl+W"));
        menuprincipal.triggered.connect(this::restart);
        menuFichier.addAction(menuprincipal);

        reset = new QAction("Reset ! ", this);
        reset.setIcon(Assets.icon("bonus/reset.png"));
        reset.setShortcut(new QKeySequence("Ctrl+X"));
        reset.triggered.connect(this::onResetAction);
        menuFichier.addAction(reset);

        menuFichier.addSeparator();
        versionInfo = new QAction("Version " + versionText(), this);
        versionInfo.setEnabled(false);
        menuFichier.addAction(versionInfo);

        about = menuBar().addAction("?");
        about.setShortcut(new QKeySequence("Ctrl+M"));
        about.triggered.connect(this::me);
        statusBar().showMessage("GAME READY", 10000);
    }

    /** Action du menu « Reset » : relance la partie du mode en cours. */
    private void onResetAction() {
        if (get_mode() && mod != null && mod.IN_GAME) {
            mod.reset();
        } else if (IN_GAME) {
            reset();
        }
    }

    /** Place un fruit au hasard sur la grille de 30 px. */
    public void Amanger() {
        int x = (rand.nextInt(660 - 30) / 30) * 30 + 10;
        int y = (rand.nextInt(500 - 30) / 30) * 30 + 10; // 10 = décalage dû au décor
        obj.setX(x);
        obj.setY(y);
        if (rand.nextInt(5) >= 3) {
            fruits = scene.addPixmap(fruits_image_double);
            isSimple = false;
        } else {
            fruits = scene.addPixmap(fruits_image_simple);
            isSimple = true;
        }
        fruits.setPos(obj);
        fruits.setZValue(4);
        scene.update();
    }

    /** Retour au menu principal. */
    public void restart() {
        if (mod != null && MainWidget.get_mode()) {
            mod.restart();
        } else if (IN_GAME) {
            vserp.stop();
            playing = false;
            IN_GAME = false;
            MainWidget.statusBar().showMessage("TRY AGAIN !", 10000);
            Clean();
            first_screen();
        }
    }

    public void reset() {
        Clean();
        Game();
    }

    protected void Clean() {
        pause = null;
        begin = null;
        if (vserp != null && vserp.isActive()) {
            vserp.stop();
        }
        if (scene != null) {
            scene.clear();
        }
        serpent.clear();
        fruits = null;
        boom_item = null;
        playing = false;
        gameOver = false;
        score_player = 0;
        key_last = 'L';
    }

    public void Moving() {
        QPointF point = new QPointF(serpent.get(0).pos().x(), serpent.get(0).pos().y());
        QPointF[] cop = new QPointF[serpent.size() + 2];
        for (int a = 0; a < serpent.size(); a++) {
            cop[a] = serpent.get(a).pos();
        }
        if (key_last == 'L') {
            point.setX(point.x() - 30);
        }
        if (key_last == 'R') {
            point.setX(point.x() + 30);
        }
        if (key_last == 'U') {
            point.setY(point.y() - 30);
        }
        if (key_last == 'D') {
            point.setY(point.y() + 30);
        }
        QPointF headPos = serpent.get(0).pos();
        boolean coupDeBambou = (headPos.x() - 30 <= 0 && key_last == 'L')
                || (headPos.x() + 30 >= LARGEUR && key_last == 'R')
                || (headPos.y() - 30 <= 0 && key_last == 'U')
                || (headPos.y() + 30 >= HAUTEUR && key_last == 'D');
        if (coupDeBambou) {
            Game_Over();
        }
        // en mode Immortel (plusieurs vies), le serpent continue d'avancer
        if (serpent.isEmpty() || !(!coupDeBambou || (MainWidget.get_mode() && playing))) {
            return;
        }
        serpent.get(0).setPos(point);

        for (int i = 1; i < serpent.size(); i++) {
            QPointF h = serpent.get(0).pos();
            QPointF b = serpent.get(i).pos();
            if (h.x() > b.x() - 5 && h.x() < b.x() + 5 && h.y() > b.y() - 5 && h.y() < b.y() + 5) {
                Game_Over();
                break;
            }
        }
        if (serpent.isEmpty()) {
            return;
        }

        if (fruits != null && serpent.get(0).pos().x() == fruits.x() && serpent.get(0).pos().y() == fruits.y()) {
            scene.removeItem(fruits);
            MainWidget.statusBar().showMessage(MainWidget.statusBar().currentMessage()
                    .replaceFirst("SCORE : " + score_player, ""));
            if (isSimple) {
                score_player += 20;
                allonger_serpent(1);
            } else {
                score_player += 40;
                allonger_serpent(2);
            }
            scene.update();
            MainWidget.statusBar().showMessage("SCORE : " + score_player + MainWidget.statusBar().currentMessage());
            Amanger();
        }

        // les deux derniers éléments ont pu changer (allongement)
        for (int a = serpent.size() - 2; a < serpent.size(); a++) {
            cop[a] = serpent.get(a).pos();
        }

        for (int i = 1; i < serpent.size(); i++) {
            point = cop[i - 1];
            QPointF current = serpent.get(i).pos();
            boolean last = i == serpent.size() - 1;
            if (current.y() != point.y()) {
                QPixmap pix = !last ? body_V : (current.y() < point.y() ? queue_D : queue_U);
                scene.removeItem(serpent.get(i));
                serpent.set(i, scene.addPixmap(pix));
            } else if (current.x() != point.x()) {
                QPixmap pix = !last ? body : (current.x() < point.x() ? queue_R : queue);
                scene.removeItem(serpent.get(i));
                serpent.set(i, scene.addPixmap(pix));
            }
            serpent.get(i).setPos(point);
        }
    }

    public void allonger_serpent(int taille) {
        for (int i = 0; i < taille; i++) {
            QPointF last = serpent.get(serpent.size() - 1).pos();
            QGraphicsPixmapItem nouveau = serpent.get(serpent.size() - 1);
            serpent.add(nouveau);
            QGraphicsPixmapItem ref = serpent.get(serpent.size() - 3);
            // sens de marche par rapport au dernier élément fixe
            if (nouveau.x() > ref.x() && nouveau.y() == ref.y()) {
                nouveau.setPos(last.x() + 30, last.y());
                serpent.set(serpent.size() - 2, scene.addPixmap(body));
            } else if (nouveau.x() < ref.x() && nouveau.y() == ref.y()) {
                nouveau.setPos(last.x() - 30, last.y());
                serpent.set(serpent.size() - 2, scene.addPixmap(body));
            } else if (nouveau.y() > ref.y() && nouveau.x() == ref.x()) {
                serpent.set(serpent.size() - 2, scene.addPixmap(body_V));
                nouveau.setPos(last.x(), last.y() + 30);
            } else {
                serpent.set(serpent.size() - 2, scene.addPixmap(body_V));
                nouveau.setPos(last.x(), last.y() - 30);
            }
            serpent.get(serpent.size() - 2).setPos(last);
        }
    }

    public void Game_Over() {
        if (gameOver) {
            return;
        }
        gameOver = true;
        vserp.stop();
        QPointF p = serpent.get(0).pos();
        QPointF p2 = serpent.get(1).pos();

        boolean hitWall = (p.x() <= 30 && key_last == 'L') || (p.y() <= 30 && key_last == 'U')
                || (p.y() >= HAUTEUR - 30 && key_last == 'D') || (p.x() >= LARGEUR - 30 && key_last == 'R');
        if (hitWall) {
            boom_item = scene.addPixmap(boom_go);
            boom_item.setZValue(100);
            if (p.x() <= 30 && key_last == 'L') {
                boom_item.setPos(p.x() - 32.0, p.y() - 16);
            } else if (p.y() <= 30 && key_last == 'U') {
                boom_item.setPos(p.x() - 16, p.y() - 32);
            } else if (p.y() >= HAUTEUR - 30 && key_last == 'D') {
                boom_item.setPos(p.x() - 16, p.y());
            } else {
                boom_item.setPos(p.x(), p.y() - 16);
            }
        } else if ((p.x() > p2.x() && key_last == 'L') || (p.x() < p2.x() && key_last == 'R')
                || (p.y() > p2.y() && key_last == 'U') || (p.y() < p2.y() && key_last == 'D')
                || (p.y() == p2.y() && p.x() == p2.x())) {
            // mauvaise touche (demi-tour) : un pansement entre la tête et le corps
            boom_item = scene.addPixmap(bandaid);
            boom_item.setPos((p2.x() - 32 + p.x()) / 2, (p2.y() - 32 + p.y()) / 2);
            boom_item.setZValue(100);
        }

        playing = false;
        QGraphicsTextItem aka = scene.addText("GAME OVER");
        aka.setFont(new QFont("Comic Sans MS", 60, QFont.Weight.Bold.value()));
        aka.setPos(10, 20);
        aka.setZValue(80);
        aka.setDefaultTextColor(new QColor(0, 0, 0));
        aka.setToolTip("Crois en la sagesse du serpent !");
        aka.setCursor(new QCursor(Assets.pixmap("mad.png")));

        QPushButton retry = new QPushButton(vue);
        retry.setText(" Retry !");
        retry.setFocusPolicy(Qt.FocusPolicy.NoFocus);
        retry.setStyleSheet("background-color: rgb(224, 0, 0);");
        retry.setFont(new QFont("Comic Sans MS", 30, QFont.Weight.Bold.value()));
        retry.adjustSize();
        retry.move(vue.width() / 2 - 70, vue.height() / 2 - 50);
        retry.clicked.connect(this::reset);
        retry.show();

        try {
            int classement = scores().rankFor(score_player);
            if (classement >= 0) {
                Input_Name_Player(classement);
            }
        } catch (IOException e) {
            showStorageError(e);
        }
    }

    private void showStorageError(IOException e) {
        QMessageBox.warning(MainWidget, "Scores indisponibles",
                "Impossible de lire ou d'écrire le classement dans " + HighScores.dataDirectory()
                        + "\n" + e.getMessage());
    }

    public void Input_Name_Player(int classement) {
        QVBoxLayout lay = new QVBoxLayout();
        wnom = new QLineEdit();
        wnom.setMaxLength(40);
        QPushButton record = new QPushButton("Enregistrer");
        lay.addWidget(new QLabel("Vous êtes numéro " + (classement + 1) + " Félicitations !"));
        lay.addWidget(wnom);
        lay.addWidget(new QLabel("Votre score est : " + score_player));
        lay.addWidget(record);
        fen = new QDialog(MainWidget);
        fen.setWindowTitle("Best Players");
        fen.setLayout(lay);
        fen.setModal(true);
        wclassement = classement;
        record.setDefault(true);
        record.clicked.connect(this::write_score);
        fen.show();
        wnom.setFocus();
    }

    public void Score_Pannel() {
        if (scoresWindow != null) {
            scoresWindow.close();
            scoresWindow.dispose();
        }
        QTabWidget onglets = new QTabWidget(MainWidget);
        onglets.setWindowFlags(Qt.WindowType.Window);
        onglets.setAttribute(Qt.WidgetAttribute.WA_DeleteOnClose, false);
        scoresWindow = onglets;

        onglets.addTab(localScoresView(CLASSIC_SCORES, onglets), Assets.icon("bonus/snail.png"), "  Partie Classique  ");
        onglets.addTab(localScoresView(IMMORTAL_SCORES, onglets), Assets.icon("bonus/cake.png"), "  Partie Immortelle  ");

        onglets.setWindowTitle("Classement");
        onglets.setWindowIcon(Assets.icon("bonus/coin.png"));
        onglets.setMinimumSize(520, 410);
        onglets.setMovable(true);
        onglets.show();
    }

    private QTableView localScoresView(HighScores source, QTabWidget parent) {
        QStandardItemModel model = new QStandardItemModel(RANKING_SIZE, 2, parent);
        model.setHeaderData(0, Qt.Orientation.Horizontal, "JOUEUR");
        model.setHeaderData(1, Qt.Orientation.Horizontal, "SCORE");
        try {
            List<HighScores.Entry> entries = source.load();
            for (int i = 0; i < entries.size(); i++) {
                model.setItem(i, 0, new QStandardItem(entries.get(i).name()));
                model.setItem(i, 1, new QStandardItem(String.valueOf(entries.get(i).score())));
            }
        } catch (IOException e) {
            showStorageError(e);
        }
        return tableFor(model);
    }

    private static QTableView tableFor(QStandardItemModel model) {
        QTableView view = new QTableView();
        view.setModel(model);
        view.setEditTriggers(QTableView.EditTrigger.NoEditTriggers);
        view.horizontalHeader().setSectionResizeMode(QHeaderView.ResizeMode.Stretch);
        return view;
    }

    public void write_score() {
        String name = wnom.text().strip();
        int number = wclassement;
        if (number > RANKING_SIZE - 1 || number < 0) {
            fen.close();
            QMessageBox.critical(this, "Triche détectée !",
                    "Veuillez arrêter de tricher ! :p vous ne pourrez pas enregistrer ce score.");
            return;
        }
        if (name.isEmpty()) {
            QMessageBox.critical(this, "Saisie invalide", "Veuillez entrer un nom (assume-toi :p )");
            wnom.setFocus();
            return;
        }
        fen.close();
        try {
            scores().insert(number, name, score_player);
        } catch (IOException e) {
            showStorageError(e);
        }
    }

    /** Fenêtre « À propos ». */
    public void me() {
        QMessageBox.about(MainWidget, "À propos : version " + VERSION,
                "<h3>Snake</h3>"
                        + "<p>Copyright (C) 2015-2026 FromTheRags.</p>"
                        + "<p>Logiciel libre sous licence GNU GPL version 3, sans aucune garantie.</p>"
                        + "<p>Programme écrit en Java avec "
                        + "<a href=\"https://www.qtjambi.io\">Qt Jambi</a> (LGPL) et Qt " + QLibraryInfo.version().toString() + ".</p>"
                        + "<p>Merci à tous les joueurs !</p>");
    }
}
