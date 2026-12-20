// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import io.qt.widgets.QApplication;

/** Point d'entrée de l'application. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        QApplication.initialize(args);
        QApplication.setApplicationName("Snake");
        try {
            SnakeGame.start();
            QApplication.exec();
        } finally {
            SnakeGame.disposeAll();
            QApplication.shutdown();
        }
    }
}
