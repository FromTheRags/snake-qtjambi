// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import io.qt.core.QEvent;
import io.qt.core.QEventLoop;
import io.qt.core.QLogging;
import io.qt.core.QTimer;
import io.qt.core.Qt;
import io.qt.gui.QKeyEvent;
import io.qt.widgets.QApplication;
import io.qt.widgets.QWidget;

/**
 * Joue de vraies parties avec Qt. Activé seulement si {@code QT_LIBS} désigne les bibliothèques
 * de Qt ; utilisable sans écran avec {@code QT_QPA_PLATFORM=offscreen}.
 * Les captures sont enregistrées dans {@code target/screenshots}.
 */
@EnabledIfEnvironmentVariable(named = "QT_LIBS", matches = ".+")
class GameSmokeTest {

    private static final Path SHOTS = Path.of("target", "screenshots");
    /** Exceptions levées dans les slots : Qt Jambi ne les propage pas à l'appelant. */
    private static final List<Throwable> ERRORS = Collections.synchronizedList(new ArrayList<>());

    @TempDir
    static Path data;

    private static SnakeGame window;

    @BeforeAll
    static void startQt() throws Exception {
        System.setProperty("snake.data.dir", data.toString());
        Files.createDirectories(SHOTS);
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> ERRORS.add(error));
        QApplication.initialize(new String[0]);
        SnakeGame.start();
        window = SnakeGame.MainWidget;
    }

    @AfterAll
    static void stopQt() {
        SnakeGame.disposeAll();
        QApplication.shutdown();
        System.clearProperty("snake.data.dir");
    }

    @BeforeEach
    void backToMenu() {
        window.restart();
        pump(50);
        ERRORS.clear();
    }

    private static void pump(int ms) {
        QEventLoop loop = new QEventLoop();
        QTimer.singleShot(ms, loop::quit);
        loop.exec();
    }

    private static void press(Qt.Key key) {
        QApplication.sendEvent(window, new QKeyEvent(QEvent.Type.KeyPress, key.value(),
                new Qt.KeyboardModifiers(Qt.KeyboardModifier.NoModifier)));
    }

    private static void shot(QWidget widget, String name) {
        pump(50);
        assertTrue(widget.grab().save(SHOTS.resolve(name).toString()), name);
    }

    private static void noErrors() {
        assertEquals(List.of(), ERRORS);
    }

    @Test
    void classicGame() throws Exception {
        shot(window, "menu.png");
        assertTrue(Assets.pixmap("snake_ico_exp.png").save(Path.of("target", "icon.png").toString()));
        assertTrue(window.versionInfo.text().matches("Version \\d+\\.\\d+\\.\\d+ \\(Qt 6\\.\\d+\\.\\d+\\)"),
                window.versionInfo.text());
        assertTrue(window.menuFichier.actions().contains(window.versionInfo));
        shot(window.menuFichier, "menu-version.png");
        window.bouton.click();
        assertTrue(window.IN_GAME);
        // le fruit est placé au hasard : on l'écarte pour qu'il ne soit pas mangé en chemin
        window.fruits.setPos(-300, -300);

        press(Qt.Key.Key_Left);
        assertTrue(window.playing);
        double x = window.serpent.get(0).pos().x();
        pump(350);
        assertTrue(window.serpent.get(0).pos().x() < x, "le serpent doit avancer vers la gauche");

        press(Qt.Key.Key_Down);
        pump(150);
        shot(window, "classic.png");

        press(Qt.Key.Key_Space);
        assertFalse(window.playing);
        double y = window.serpent.get(0).pos().y();
        pump(250);
        assertEquals(y, window.serpent.get(0).pos().y(), "le serpent ne bouge pas en pause");
        press(Qt.Key.Key_Space);
        assertTrue(window.playing);

        // manger un fruit
        window.vserp.stop();
        int size = window.serpent.size();
        window.fruits.setPos(window.serpent.get(0).pos().x(), window.serpent.get(0).pos().y() + 30);
        window.Moving();
        assertTrue(window.serpent.size() > size);
        int score = window.score_player;
        assertTrue(score == 20 || score == 40);

        // demi-tour interdit : fin de partie, puis saisie du nom
        press(Qt.Key.Key_Up);
        assertTrue(window.gameOver);
        assertTrue(window.fen.isVisible());
        shot(window, "game-over.png");
        window.wnom.setText("Zoé");
        window.write_score();
        assertEquals(new HighScores.Entry("Zoé", score), new HighScores("classic.txt").load().get(0));

        window.Score_Pannel();
        shot(window.scoresWindow, "scores.png");
        window.scoresWindow.close();

        window.reset.trigger();
        assertFalse(window.gameOver);
        assertEquals(6, window.serpent.size());
        noErrors();
    }

    @Test
    void immortalGame() {
        window.bimmortel.click();
        assertTrue(window.get_mode());
        Immortel game = SnakeGame.mod;
        press(Qt.Key.Key_Down);
        assertTrue(game.playing);
        pump(250);
        game.vserp.stop();

        for (int bonus : new int[] {3, 4, 2, 5, 6, 700, 996, 997, 998, 999, 500, 501, 502}) {
            BonusItem item = new BonusItem(game.scene, null, 100_000 + bonus, game);
            item.set_pixmap(Assets.pixmap("bonus/cake.png"));
            item.set_bonus(bonus);
            item.aff_bonus();
            assertTrue(item.check(new io.qt.core.QPointF(item.get_x(), item.get_y())), "bonus " + bonus);
            item.removing();
        }
        for (int i = 0; i < 4; i++) {
            game.add_one_heart();
        }
        assertTrue(game.full_heart_active());
        pump(1200);
        shot(window, "immortal.png");

        press(Qt.Key.Key_Space);
        assertFalse(game.playing);
        press(Qt.Key.Key_Space);
        assertTrue(game.playing);

        window.reset.trigger();
        assertEquals(6, game.serpent.size());
        assertTrue(window.get_mode(), "Reset garde le mode Immortel");

        // fin de partie par manque de temps
        press(Qt.Key.Key_Down);
        game.vserp.stop();
        game.set_temps_de_jeu(1);
        game.aff_compteur_temps();
        assertTrue(game.gameOver);
        shot(window, "immortal-over.png");
        if (game.fen != null) {
            game.fen.close();
        }
        noErrors();
    }

    @Test
    void aboutDialog() {
        QTimer.singleShot(200, () -> {
            QWidget dialog = QApplication.activeModalWidget();
            shot(dialog, "about.png");
            dialog.close();
        });
        window.me();
        noErrors();
    }
}
