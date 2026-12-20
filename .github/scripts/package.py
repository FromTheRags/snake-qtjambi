#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Crée et vérifie l'archive distribuée.

Usage :
  package.py build <windows-x64|linux-x64|macos>   crée dist/snake-qtjambi-<version>-<système>.zip
  package.py check <archive.zip> [--run]           vérifie le contenu ; --run lance aussi le jeu
"""
import os
import pathlib
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
JAR = "snake-qtjambi.jar"


def version():
    return ET.parse(ROOT / "pom.xml").getroot().findtext("{http://maven.apache.org/POM/4.0.0}version")


def build(system):
    name = f"snake-qtjambi-{version()}-{system}"
    script = "snake.bat" if system.startswith("windows") else "snake.sh"
    files = {
        JAR: ROOT / "target" / f"snake-qtjambi-{version()}.jar",
        script: ROOT / "packaging" / script,
        "LICENSE": ROOT / "LICENSE",
        "README.md": ROOT / "README.md",
    }
    for lib in sorted((ROOT / "target" / "lib").glob("*.jar")):
        files[f"lib/{lib.name}"] = lib

    archive = ROOT / "dist" / f"{name}.zip"
    archive.parent.mkdir(exist_ok=True)
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED) as z:
        for target, source in files.items():
            info = zipfile.ZipInfo.from_file(source, f"{name}/{target}")
            info.compress_type = zipfile.ZIP_DEFLATED
            info.create_system = 3  # Unix : conserve le bit exécutable
            info.external_attr = (0o100755 if target.endswith(".sh") else 0o100644) << 16
            z.writestr(info, source.read_bytes())
    print(archive)


def check(archive, run):
    archive = pathlib.Path(archive).resolve()
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as tmp:
        with zipfile.ZipFile(archive) as z:
            if z.testzip():
                sys.exit("Archive corrompue")
            names = z.namelist()
            z.extractall(tmp)
        (folder,) = pathlib.Path(tmp).iterdir()
        present = {n.split("/", 1)[1] for n in names}
        native = [n for n in present if n.startswith("lib/qtjambi-native-")]
        missing = {JAR, "LICENSE", "README.md"} - present
        if missing or len(native) != 1 or not present & {"snake.bat", "snake.sh"}:
            sys.exit(f"Contenu incorrect : manquants={missing}, natifs={native}")
        with zipfile.ZipFile(folder / JAR) as z:
            manifest = z.read("META-INF/MANIFEST.MF").decode().replace("\r\n ", "").replace("\n ", "")
            z.getinfo("META-INF/LICENSE")
        class_path = next(l for l in manifest.splitlines() if l.startswith("Class-Path:")).split()[1:]
        absent = [c for c in class_path if c not in present]
        if absent:
            sys.exit(f"Bibliothèques du manifeste absentes : {absent}")
        print("Contenu correct :", archive.name, "-", native[0])
        if run:
            launch(folder, tmp)


def launch(folder, tmp):
    """Le jeu doit toujours tourner au bout de quelques secondes."""
    command = ["java", f"-Djava.library.path={os.environ['QT_LIBS']}", f"-Dsnake.data.dir={tmp}/scores"]
    if sys.platform == "darwin":
        command.append("-XstartOnFirstThread")
    game = subprocess.Popen([*command, "-jar", JAR], cwd=folder, stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, text=True, errors="replace")
    time.sleep(10)
    code = game.poll()
    if code is None:
        game.terminate()
    output = game.communicate(timeout=30)[0]
    print(output)
    if code is not None or "Exception" in output:
        sys.exit(f"Le jeu ne démarre pas correctement (code {code})")
    print("Le jeu démarre correctement")


if __name__ == "__main__":
    if len(sys.argv) >= 3 and sys.argv[1] == "build":
        build(sys.argv[2])
    elif len(sys.argv) >= 3 and sys.argv[1] == "check":
        check(sys.argv[2], "--run" in sys.argv[3:])
    else:
        sys.exit(__doc__)
