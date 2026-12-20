#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Crée et vérifie les paquets autonomes (jeu + Java minimal + Qt minimal).

Usage :
  package.py build <windows-x64|linux-x64|macos-arm64|macos-x64>
        Crée dist/snake-qtjambi-<version>-<système>.zip (ou .tar.gz).
        Nécessite "mvnw verify", JAVA_HOME (JDK 17) et QT_LIBS.
  package.py check <archive> [--run <dossier>]
        Vérifie le contenu ; --run lance le jeu et place son autotest dans le dossier.
  package.py sources <dossier> <archive>...
        Télécharge les sources des composants tiers inclus dans ces archives.
"""
import hashlib
import io
import os
import pathlib
import re
import shutil
import struct
import subprocess
import sys
import tarfile
import tempfile
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
POM = {"m": "http://maven.apache.org/POM/4.0.0"}
# Modules Java exigés par Qt Jambi (jdeps) : rien de plus n'est embarqué.
JAVA_MODULES = "java.base,java.logging,java.prefs,java.xml"
QT_SOURCE = "https://download.qt.io/official_releases/qt/{0}/{1}/submodules/qtbase-everywhere-src-{1}.tar.xz"
ICU_LICENSE = "https://raw.githubusercontent.com/unicode-org/icu/release-73-2/icu4c/LICENSE"
EXE = ".exe" if sys.platform == "win32" else ""


def pom(path):
    return ET.parse(ROOT / "pom.xml").getroot().findtext(path, namespaces=POM)


def run(*command):
    subprocess.run([str(c) for c in command], check=True)


def fetch(url):
    with urllib.request.urlopen(url, timeout=300) as response:
        return response.read()


def qt_source():
    """Archive des sources de qtbase, vérifiée puis gardée dans target/."""
    version = pom("m:properties/m:qtjambi.version")
    url = QT_SOURCE.format(version.rsplit(".", 1)[0], version)
    path = ROOT / "target" / url.rsplit("/", 1)[1]
    if not path.exists():
        data = fetch(url)
        if hashlib.sha256(data).hexdigest() != fetch(url + ".sha256").decode("ascii").split()[0]:
            sys.exit("Empreinte incorrecte : sources de Qt")
        path.write_bytes(data)
    return path


# ------------------------------------------------------------------- création

def icon():
    """Icône du jeu (dessinée pendant les tests) au format attendu par jpackage."""
    source = ROOT / "target" / "icon.png"
    png = source.read_bytes()
    if sys.platform == "win32":
        data = struct.pack("<HHH", 0, 1, 1) + struct.pack("<BBBBHHII", 64, 64, 0, 0, 1, 32, len(png), 22) + png
        target = source.with_suffix(".ico")
    elif sys.platform == "darwin":
        data = b"icns" + struct.pack(">I", 16 + len(png)) + b"icp6" + struct.pack(">I", 8 + len(png)) + png
        target = source.with_suffix(".icns")
    else:
        return source
    target.write_bytes(data)
    return target


def needed(binary):
    """Bibliothèques demandées par un binaire Linux ou macOS."""
    if sys.platform == "darwin":
        output = subprocess.check_output(["otool", "-L", str(binary)], text=True)
        return set(re.findall(r"@rpath/(Qt\w+)\.framework", output))
    output = subprocess.check_output(["readelf", "-d", str(binary)], text=True)
    return set(re.findall(r"\(NEEDED\).*\[(.+?)\]", output))


def copy_qt(target):
    """Copie uniquement les bibliothèques et plugins Qt utilisés par le jeu."""
    libs = pathlib.Path(os.environ["QT_LIBS"])
    plugins = libs.parent / "plugins"
    if sys.platform == "win32":
        wanted = ["platforms/qwindows.dll", "styles/qmodernwindowsstyle.dll"]
    elif sys.platform == "darwin":
        wanted = ["platforms/libqcocoa.dylib", "styles/libqmacstyle.dylib"]
    else:
        wanted = ["platforms/libqxcb.so", "platforminputcontexts/libcomposeplatforminputcontextplugin.so"]
    for name in wanted:
        (target / "plugins" / name).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(plugins / name, target / "plugins" / name)

    destination = target / libs.name
    destination.mkdir(parents=True, exist_ok=True)
    if sys.platform == "win32":
        for name in ("Qt6Core", "Qt6Gui", "Qt6Widgets"):
            shutil.copy2(libs / f"{name}.dll", destination)
        return

    mac = sys.platform == "darwin"
    todo = {"QtCore", "QtGui", "QtWidgets"} if mac else {f"libQt6{m}.so.6" for m in ("Core", "Gui", "Widgets")}
    for name in wanted:
        todo |= needed(plugins / name)
    done = set()
    while todo - done:
        name = (todo - done).pop()
        done.add(name)
        if mac:
            framework = libs / f"{name}.framework"
            shutil.copytree(framework, destination / framework.name, symlinks=True,
                            ignore=shutil.ignore_patterns("Headers", "*.prl"))
            todo |= needed(framework / name)
        elif (libs / name).exists():  # sinon : bibliothèque du système
            shutil.copy2((libs / name).resolve(), destination / name)
            todo |= needed(libs / name)


def copy_msvc_runtime(image):
    """Bibliothèques C++ de Microsoft : le JRE n'en contient qu'une partie."""
    found = []
    for base in (os.environ.get("ProgramFiles", ""), os.environ.get("ProgramFiles(x86)", "")):
        found += pathlib.Path(base).glob("Microsoft Visual Studio/*/*/VC/Redist/MSVC/*/x64/Microsoft.VC14*.CRT")
    if found:
        source = max(found, key=lambda p: [int(n) for n in re.findall(r"\d+", p.parts[-3])])
    else:
        print("ATTENTION : Visual Studio absent, copie depuis System32 (essai local uniquement)")
        source = pathlib.Path(r"C:\Windows\System32")
    for name in ("msvcp140", "msvcp140_1", "msvcp140_2", "vcruntime140", "vcruntime140_1"):
        # à côté de l'exécutable (recherché en premier) et dans le JRE : une seule version chargée
        shutil.copy2(source / f"{name}.dll", image)
        shutil.copy2(source / f"{name}.dll", image / "runtime" / "bin")


def copy_notices(target):
    """Licences du jeu et des composants tiers."""
    target.mkdir(parents=True)
    shutil.copy2(ROOT / "LICENSE", target / "LICENSE.txt")
    shutil.copy2(ROOT / "THIRD-PARTY.md", target)
    with tarfile.open(qt_source()) as archive:
        for member in archive:
            path = member.name.split("/", 1)[-1]
            notice = path.startswith("LICENSES/") or (
                path.startswith("src/3rdparty/") and re.search(r"licen[cs]e|copying|copyright", path.rsplit("/", 1)[1], re.I))
            if member.isfile() and notice:
                file = target / "qt" / path.removeprefix("src/")
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_bytes(archive.extractfile(member).read())
    if sys.platform.startswith("linux"):
        (target / "ICU-LICENSE.txt").write_bytes(fetch(ICU_LICENSE))
    release = (pathlib.Path(os.environ["JAVA_HOME"]) / "release").read_text()
    java = re.search(r'JAVA_RUNTIME_VERSION="(.+?)"', release)[1]
    (target / "VERSIONS.txt").write_text(f"java={java}\nqt={pom('m:properties/m:qtjambi.version')}\n"
                                         f"qtjambi={pom('m:properties/m:qtjambi.version')}\n")


def build(system):
    version = pom("m:version")
    if f'VERSION = "{version}"' not in (ROOT / "src/main/java/snake/SnakeGame.java").read_text(encoding="utf-8"):
        sys.exit("VERSION (SnakeGame.java) et <version> (pom.xml) sont différentes")
    jdk = pathlib.Path(os.environ["JAVA_HOME"])
    work = ROOT / "target" / "package"
    if work.exists():
        for file in work.rglob("*"):  # jlink crée des fichiers en lecture seule
            if not file.is_symlink():
                file.chmod(0o755)
        shutil.rmtree(work)

    jars = work / "input"
    main_jar = f"snake-qtjambi-{version}.jar"
    shutil.copytree(ROOT / "target" / "lib", jars / "lib")
    shutil.copy2(ROOT / "target" / main_jar, jars)

    run(jdk / "bin" / f"jlink{EXE}", "--add-modules", JAVA_MODULES, "--strip-debug", "--strip-native-commands",
        "--no-man-pages", "--no-header-files", "--compress", "2", "--output", work / "runtime")
    options = ["--java-options", "-Djava.library.path=$APPDIR/qt/" + pathlib.Path(os.environ["QT_LIBS"]).name]
    if sys.platform == "darwin":
        options += ["--java-options", "-XstartOnFirstThread", "--mac-package-identifier", "io.github.fromtherags.snake"]
    run(jdk / "bin" / f"jpackage{EXE}", "--type", "app-image", "--name", "Snake", "--app-version", version,
        "--input", jars, "--main-jar", main_jar, "--main-class", "snake.Main",
        "--runtime-image", work / "runtime", "--icon", icon(), "--dest", work / "image", *options)

    name = f"snake-qtjambi-{version}-{system}"
    folder = work / name
    (image,) = (work / "image").iterdir()
    if sys.platform == "darwin":  # dossier contenant Snake.app et les licences
        folder.mkdir()
        image = image.rename(folder / image.name)
    else:
        image = image.rename(folder)
    (app,) = [p for p in image.rglob("app") if (p / main_jar).exists()]
    copy_qt(app / "qt")
    if sys.platform == "win32":
        copy_msvc_runtime(image)
    copy_notices(folder / "licenses")
    shutil.copy2(ROOT / "README.md", folder)
    if sys.platform == "darwin":
        run("codesign", "--force", "--deep", "--sign", "-", image)
        run("codesign", "--verify", "--deep", image)

    dist = ROOT / "dist"
    dist.mkdir(exist_ok=True)
    kind = "zip" if sys.platform == "win32" else "gztar"  # tar garde liens symboliques et droits
    archive = pathlib.Path(shutil.make_archive(str(dist / name), kind, work, name))
    print(f"{archive} : {archive.stat().st_size / 1e6:.1f} Mo")



# --------------------------------------------------------------- vérification

def members(archive):
    if str(archive).endswith(".zip"):
        with zipfile.ZipFile(archive) as z:
            if z.testzip():
                sys.exit("Archive corrompue")
            return z.namelist()
    with tarfile.open(archive) as t:
        return t.getnames()


def check(archive, out=None):
    archive = pathlib.Path(archive).resolve()
    names = members(archive)
    windows, mac = "-windows-" in archive.name, "-macos-" in archive.name
    expected = [r"/licenses/LICENSE\.txt$", r"/licenses/THIRD-PARTY\.md$", r"/licenses/VERSIONS\.txt$",
                r"/licenses/qt/LICENSES/", r"/legal/java\.base/", r"/README\.md$",
                r"/app/snake-qtjambi-[\d.]+\.jar$", r"/app/lib/qtjambi-[\d.]+\.jar$", r"/app/lib/qtjambi-native-"]
    if windows:
        expected += [r"^[^/]+/Snake\.exe$", r"/qt/bin/Qt6Widgets\.dll$", r"/platforms/qwindows\.dll$",
                     r"^[^/]+/msvcp140_1\.dll$", r"^[^/]+/msvcp140_2\.dll$"]
    elif mac:
        expected += [r"/MacOS/Snake$", r"/QtWidgets\.framework/", r"/platforms/libqcocoa\.dylib$"]
    else:
        expected += [r"/bin/Snake$", r"/libQt6Widgets\.so\.6$", r"/libicudata\.so", r"/platforms/libqxcb\.so$"]
    missing = [e for e in expected if not any(re.search(e, n) for n in names)]
    if missing:
        sys.exit(f"Éléments absents de {archive.name} : {missing}")
    print(f"Contenu correct : {archive.name} ({archive.stat().st_size / 1e6:.1f} Mo)")
    if out:
        launch(archive, pathlib.Path(out).resolve(), windows, mac)


def launch(archive, out, windows, mac):
    """Lance le paquet comme un joueur, sans Java ni Qt du système, et contrôle son autotest."""
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as tmp:
        tmp = pathlib.Path(tmp).resolve()
        if windows:
            with zipfile.ZipFile(archive) as z:
                z.extractall(tmp)
        else:
            with tarfile.open(archive) as t:
                t.extractall(tmp, filter="tar")
        (folder,) = tmp.iterdir()
        program = folder / ("Snake.exe" if windows else "Snake.app/Contents/MacOS/Snake" if mac else "bin/Snake")
        hidden = ("QT_", "JAVA", "LD_LIBRARY_PATH", "DYLD_")
        env = {k: v for k, v in os.environ.items() if not k.upper().startswith(hidden)}
        env["PATH"] = r"C:\Windows\System32;C:\Windows" if windows else "/usr/bin:/bin"
        env["JAVA_TOOL_OPTIONS"] = f'"-Dsnake.selftest={out}" "-Dsnake.data.dir={out / "scores"}"'
        command = [str(program)]
        if sys.platform.startswith("linux") and "DISPLAY" not in env:
            command = ["xvfb-run", "-a", *command]
        result = subprocess.run(command, env=env, cwd=tmp, timeout=120, capture_output=True, text=True, errors="replace")
        print(result.stdout, result.stderr)
        report = out / "selftest.txt"
        if result.returncode or not report.exists():
            sys.exit(f"Le jeu ne démarre pas (code {result.returncode})")
        info = dict(line.split("=", 1) for line in report.read_text(encoding="utf-8").splitlines())
        print(info)
        for key in ("java.home", "qt.plugins"):
            if not pathlib.Path(info[key]).resolve().is_relative_to(folder):
                sys.exit(f"{key} n'est pas celui du paquet : {info[key]}")
        platform = "windows" if windows else "cocoa" if mac else "xcb"
        if info["window"] != "true" or info["qt.platform"] != platform:
            sys.exit("La fenêtre du jeu ne s'est pas affichée correctement")
    print("Le jeu s'affiche avec le Java et le Qt du paquet")


# -------------------------------------------------------------------- sources

def sources(target, archives):
    """Sources correspondant exactement aux binaires GPL redistribués."""
    target = pathlib.Path(target)
    target.mkdir(parents=True, exist_ok=True)
    urls = set()
    for archive in archives:
        (name,) = [n for n in members(archive) if n.endswith("/licenses/VERSIONS.txt")]
        if str(archive).endswith(".zip"):
            with zipfile.ZipFile(archive) as z:
                text = z.read(name)
        else:
            with tarfile.open(archive) as t:
                text = t.extractfile(name).read()
        info = dict(line.split("=", 1) for line in text.decode().splitlines())
        java = info["java"]
        urls.add(("https://github.com/adoptium/temurin17-binaries/releases/download/"
                  f"jdk-{java.replace('+', '%2B')}/OpenJDK17U-jdk-sources_{java.replace('+', '_')}.tar.gz", None))
        urls.add((f"https://github.com/OmixVisualization/qtjambi/archive/refs/tags/v{info['qtjambi']}.tar.gz",
                  f"qtjambi-{info['qtjambi']}-sources.tar.gz"))
    for url, name in sorted(urls, key=lambda u: u[0]):
        file = target / (name or url.rsplit("/", 1)[1])
        data = fetch(url)
        if not name and hashlib.sha256(data).hexdigest() != fetch(url + ".sha256.txt").decode().split()[0]:
            sys.exit(f"Empreinte incorrecte : {url}")
        tarfile.open(fileobj=io.BytesIO(data)).next()  # archive lisible
        file.write_bytes(data)
        print(file, len(data))
    (ROOT / "target").mkdir(exist_ok=True)
    shutil.copy2(qt_source(), target)


if __name__ == "__main__":
    args = sys.argv[1:]
    if len(args) == 2 and args[0] == "build":
        build(args[1])
    elif len(args) == 2 and args[0] == "check":
        check(args[1])
    elif len(args) == 4 and args[0] == "check" and args[2] == "--run":
        check(args[1], args[3])
    elif len(args) >= 3 and args[0] == "sources":
        sources(args[1], args[2:])
    else:
        sys.exit(__doc__)
