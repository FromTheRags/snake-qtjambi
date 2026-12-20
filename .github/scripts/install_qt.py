#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Installe le module qtbase de Qt depuis le serveur officiel, avec contrôle SHA-256.

Usage : install_qt.py <version> <windows|linux|macos> <dossier>
La dernière ligne affichée est le dossier des bibliothèques (à donner à QT_LIBS).
"""
import hashlib
import pathlib
import shutil
import subprocess
import sys
import urllib.request
import xml.etree.ElementTree as ET

SERVER = "https://download.qt.io/online/qtsdkrepository"
# système : (dossier du serveur, suffixe du dépôt, paquet, bibliothèques)
PLATFORMS = {
    "windows": ("windows_x86", "_msvc2022_64", "win64_msvc2022_64", "bin"),
    "linux": ("linux_x64", "", "linux_gcc_64", "lib"),
    "macos": ("mac_x64", "", "clang_64", "lib"),
}


def fetch(url):
    with urllib.request.urlopen(url, timeout=120) as response:
        return response.read()


def extract(archive, target):
    # bsdtar lit le format 7z et, contrairement à 7z, accepte les liens symboliques
    # en chaîne de Qt. Il s'appelle "tar" sous Windows et macOS.
    if sys.platform == "win32":
        tar = r"C:\Windows\System32\tar.exe"
    else:
        tar = shutil.which("bsdtar") or "tar"
    subprocess.run([tar, "-xf", str(archive), "-C", str(target)], check=True)

def main(version, system, target):
    folder, suffix, package, libs = PLATFORMS[system]
    digits = version.replace(".", "")
    repo = f"{SERVER}/{folder}/desktop/qt6_{digits}/qt6_{digits}{suffix}"
    target = pathlib.Path(target).resolve()
    target.mkdir(parents=True, exist_ok=True)

    name = f"qt.qt6.{digits}.{package}"
    for update in ET.fromstring(fetch(f"{repo}/Updates.xml")).iter("PackageUpdate"):
        if update.findtext("Name") == name:
            break
    else:
        sys.exit(f"Paquet {name} introuvable dans {repo}")

    archives = [a.strip() for a in update.findtext("DownloadableArchives").split(",")]
    # icu : nécessaire à QtCore sous Linux
    wanted = [a for a in archives if a.startswith(("qtbase-", "icu"))]
    if not any(a.startswith("qtbase-") for a in wanted):
        sys.exit(f"Archive qtbase introuvable : {archives}")
    for archive in wanted:
        url = f"{repo}/{name}/{update.findtext('Version')}{archive}"
        print("Téléchargement", url, file=sys.stderr)
        data = fetch(url)
        expected = fetch(url + ".sha256").decode("ascii").split()[0]
        if hashlib.sha256(data).hexdigest() != expected.lower():
            sys.exit(f"Empreinte SHA-256 incorrecte : {archive}")
        path = target / archive
        path.write_bytes(data)
        # l'archive ICU contient directement les bibliothèques, sans dossier
        destination = target / libs if archive.startswith("icu") else target
        destination.mkdir(exist_ok=True)
        extract(path, destination)
        path.unlink()

    candidates = [p for p in (target, *target.glob("*"), *target.glob("*/*"))
                  if (p / libs).is_dir() and (p / "plugins" / "platforms").is_dir()]
    if not candidates:
        sys.exit(f"Dossier {libs} introuvable dans {target}")
    print(candidates[0] / libs)


if __name__ == "__main__":
    if len(sys.argv) != 4 or sys.argv[2] not in PLATFORMS:
        sys.exit(__doc__)
    main(*sys.argv[1:])
