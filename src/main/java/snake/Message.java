// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2015-2026 FromTheRags

package snake;

import io.qt.core.QObject;
import io.qt.core.QPointF;
import io.qt.core.QTimer;
import io.qt.gui.QColor;
import io.qt.gui.QFont;
import io.qt.widgets.QGraphicsScene;
import io.qt.widgets.QGraphicsTextItem;

/** Message temporaire affiché dans la scène, qui disparaît après un délai. */
public class Message extends QObject {

    /** Émis à l'expiration du message, avec son identifiant. */
    public final Signal1<Long> expired = new Signal1<>();

    private final QTimer timer = new QTimer();
    private final QGraphicsTextItem text;
    private final QGraphicsScene scene;
    private final long id;

    public Message(long id, QGraphicsScene scene, String s, int durationMs, int fontSize, QPointF pos, QColor colour) {
        this.scene = scene;
        this.id = id;
        text = scene.addText(s, new QFont("Comic Sans MS", fontSize, QFont.Weight.Bold.value()));
        if (colour != null) {
            text.setDefaultTextColor(colour);
        }
        text.setPos(pos);
        text.setZValue(21);
        timer.timeout.connect(this::remove);
        timer.setInterval(durationMs);
        timer.start();
        scene.update();
    }

    public long get_id() {
        return id;
    }

    public void remove() {
        removing();
        expired.emit(id);
    }

    public void removing() {
        timer.stop();
        scene.removeItem(text);
    }

    public void stop() {
        timer.stop();
    }

    public void start() {
        timer.start();
    }
}
