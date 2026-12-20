#!/bin/sh
# Lance Snake. QT_LIBS doit désigner le dossier "lib" de Qt 6.12.
cd "$(dirname "$0")" || exit 1
if [ ! -d "${QT_LIBS:-}" ]; then
    echo "Définissez QT_LIBS, par exemple :" >&2
    echo "  QT_LIBS=\$HOME/Qt/6.12.1/gcc_64/lib ./snake.sh     (Linux)" >&2
    echo "  QT_LIBS=\$HOME/Qt/6.12.1/macos/lib ./snake.sh      (macOS)" >&2
    exit 1
fi
if [ "$(uname)" = Darwin ]; then
    set -- -XstartOnFirstThread "$@"
fi
exec java "-Djava.library.path=$QT_LIBS" "$@" -jar snake-qtjambi.jar
