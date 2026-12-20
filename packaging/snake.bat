@echo off
rem Lance Snake. QT_LIBS doit designer le dossier "bin" de Qt 6.12 (kit MSVC 2022).
cd /d "%~dp0"
if not defined QT_LIBS set "QT_LIBS=C:\Qt\6.12.1\msvc2022_64\bin"
if not exist "%QT_LIBS%\Qt6Core.dll" (
    echo Qt 6.12 introuvable dans "%QT_LIBS%".
    echo Definissez la variable QT_LIBS avec le dossier "bin" de Qt 6.12 msvc2022_64.
    pause
    exit /b 1
)
java "-Djava.library.path=%QT_LIBS%" -jar snake-qtjambi.jar
