// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import io.qt.core.QLibraryInfo;
import io.qt.core.QTimer;
import io.qt.core.Qt;
import io.qt.gui.QGuiApplication;
import io.qt.widgets.QApplication;

/** Point d'entrée de l'application. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        QApplication.initialize(args);
        QApplication.setApplicationName("Snake");
        // le décor est clair : en thème sombre, les textes du jeu seraient blancs sur fond clair
        QGuiApplication.styleHints().setColorScheme(Qt.ColorScheme.Light);
        try {
            SnakeGame.start();
            String selfTest = System.getProperty("snake.selftest");
            if (selfTest != null) {
                QTimer.singleShot(1500, () -> selfTest(Path.of(selfTest)));
            }
            QApplication.exec();
        } finally {
            SnakeGame.disposeAll();
            QApplication.shutdown();
        }
    }

    /**
     * Diagnostic des paquets ({@code -Dsnake.selftest=dossier}) : capture la fenêtre, note quels
     * Java et Qt sont réellement utilisés, puis quitte.
     */
    private static void selfTest(Path dir) {
        try {
            boolean saved = SnakeGame.MainWidget.isVisible()
                    && SnakeGame.MainWidget.grab().save(dir.resolve("window.png").toString());
            Files.writeString(dir.resolve("selftest.txt"), String.join("\n",
                    "window=" + saved,
                    "version=" + SnakeGame.versionText(),
                    "java.home=" + System.getProperty("java.home"),
                    "qt.plugins=" + QLibraryInfo.path(QLibraryInfo.LibraryPath.PluginsPath),
                    "qt.platform=" + QGuiApplication.platformName(),
                    "style=" + QApplication.style().name()) + "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            QApplication.quit();
        }
    }
}
