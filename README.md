# Snake (Qt Jambi)

[![build](https://github.com/FromTheRags/snake-qtjambi/actions/workflows/build.yml/badge.svg)](https://github.com/FromTheRags/snake-qtjambi/actions/workflows/build.yml)

Un jeu de Snake en Java avec deux modes : **Classique**, et **Immortel** avec chrono, bonus, malus,
vies et carte au trésor. L'interface utilise [Qt Jambi](https://www.qtjambi.io), les bindings Java
de Qt 6.

- [Installer et lancer](#installer-et-lancer)
- [Comment jouer](#comment-jouer)
- [Compatibilité](#compatibilité)
- [Compiler](#compiler)
- [Architecture et tests](README-ARCHITECTURE.md)
- [Licence](#licence)

## Installer et lancer

Téléchargez le paquet de votre système dans la
[dernière release](https://github.com/FromTheRags/snake-qtjambi/releases/latest), décompressez-le et
lancez le jeu. **Il n'y a ni Java ni Qt à installer** : tout est inclus.

| Système | Paquet | À lancer |
|---------|--------|----------|
| Windows, avec installateur (à partir de la 2.2) | `windows-x64-setup.exe` | menu Démarrer, « Snake » |
| Windows, sans installation | `windows-x64.zip` | `Snake.exe` |
| Linux | `linux-x64.tar.gz` | `bin/Snake` |
| Mac Apple Silicon (M1 et suivants) | `macos-arm64.tar.gz` | `Snake.app` |
| Mac Intel | `macos-x64.tar.gz` | `Snake.app` |

- **Installateur Windows** : il ne demande jamais de droits administrateur et installe le jeu pour
  l'utilisateur courant. Une nouvelle version s'installe par-dessus l'ancienne. La désinstallation,
  depuis les paramètres de Windows, conserve les scores.
- **Windows** : le programme n'est pas signé. Si SmartScreen s'affiche, choisissez
  « Informations complémentaires », puis « Exécuter quand même ».
- **macOS** : l'application n'est pas notariée par Apple. Dans le dossier décompressé, autorisez-la
  une fois avec `xattr -dr com.apple.quarantine Snake.app`.
- **Linux** : si le jeu ne s'ouvre pas, installez les bibliothèques d'affichage demandées par Qt :

  ```sh
  # Debian, Ubuntu
  sudo apt install libglib2.0-0 libgl1 libegl1 libfontconfig1 libdbus-1-3 libx11-xcb1 \
    libxkbcommon-x11-0 libxcb-cursor0 libxcb-icccm4 libxcb-keysyms1 libxcb-randr0 \
    libxcb-shape0 libxcb-sync1 libxcb-xfixes0 libxcb-xkb1
  ```

`SHA256SUMS` contient les empreintes des paquets.

## Comment jouer

### Commandes

| Touche | Action |
|--------|--------|
| Flèches ou Z Q S D | diriger le serpent ; la première touche lance la partie |
| Espace | pause et reprise |
| W / X | accélérer / revenir à la vitesse normale (Immortel, après un escargot) |
| C | ralentir (Immortel, une fois débloqué) |
| Ctrl+X | recommencer |
| Ctrl+W | retour au menu |
| Ctrl+M | à propos |

Sous macOS, utilisez Cmd à la place de Ctrl.

### Mode Classique

- Un raisin rapporte 20 points et ajoute un segment. Le raisin doré rapporte 40 points et 2 segments.
- Toucher un bord, se mordre la queue ou faire demi-tour met fin à la partie.

### Mode Immortel

Vous avez 60 secondes, à prolonger avec les chronomètres. Chaque bonus attrapé rapporte 50 points,
en plus de son effet :

| Bonus | Effet |
|-------|-------|
| Framboise | 4 framboises sans en rater donnent 3 cœurs, c'est-à-dire 3 vies |
| Grappe | fait apparaître 4 fraises ; les attraper toutes débloque le ralentissement, puis des bonus plus fréquents et des points |
| Cerises | raccourcissent le serpent |
| Gâteau | +400 points ; s'il est raté, un malus apparaît |
| Escargot | autorise une accélération ; au 6e, une médaille et +1000 points |
| Or | 3 pièces font apparaître une carte au trésor : suivez le chemin jusqu'au coffre (+1000 ou +1500 points et une immortalité temporaire) |
| Chronomètre | +16 secondes |
| Malus framboise | -150 points et +10 segments |
| Malus myrtilles | -150 points et -10 secondes |

### Scores

Les 20 meilleurs scores de chaque mode sont enregistrés sur votre ordinateur, dans le dossier
`.snake-qtjambi` de votre dossier personnel. Le jeu n'utilise aucune connexion réseau.

## Compatibilité

### Pour jouer

| Système | Version minimale | Architecture | Testé automatiquement sur |
|---------|------------------|--------------|---------------------------|
| Windows | 10 (1809) ou 11 | x64 | Windows Server 2025 |
| Linux | glibc 2.35 : Ubuntu 22.04, Debian 12 ou plus récent | x64 | Ubuntu 22.04 et 26.04, Debian 12 |
| macOS | 14.4 (Sonoma) | Apple Silicon et Intel | macOS 26 (Apple Silicon) et 15 (Intel) |

- **Linux** : le jeu utilise X11. Sous Wayland, il passe par XWayland, présent sur la plupart des
  distributions.
- **Pas de paquet** pour Windows et Linux ARM64, les systèmes 32 bits et Alpine (musl).

### Composants

| Composant | Version | Remarque |
|-----------|---------|----------|
| Java | 17 | inclus dans les paquets, réduit à 4 modules |
| Qt | 6.12.x | inclus dans les paquets ; mêmes deux premiers chiffres que Qt Jambi |
| Qt Jambi | 6.12.1 | téléchargé par Maven |
| Kit Qt sous Windows | MSVC 2022 64-bit | **les kits MinGW ne fonctionnent pas** |
| Maven | 3.9.16 | téléchargé par le wrapper `mvnw` |
| Python | 3.12 ou plus récent | seulement pour installer Qt par script et créer les paquets |
| Inno Setup | 6.3 ou plus récent | seulement pour créer l'installateur Windows |

## Compiler

Le fonctionnement du code, les frameworks et les tests sont expliqués dans
[README-ARCHITECTURE.md](README-ARCHITECTURE.md).

Il faut un **JDK 17** et Git, plus Python pour la méthode ci-dessous.

### 1. Récupérer le projet et Qt

```sh
git clone https://github.com/FromTheRags/snake-qtjambi.git
cd snake-qtjambi
```

Ce script télécharge la partie utile de Qt depuis le serveur officiel, sans compte Qt, et vérifie
son empreinte. Remplacez `windows` par `linux` ou `macos` selon votre système :

```sh
python .github/scripts/install_qt.py 6.12.1 windows .qt
```

Sous Linux, installez d'abord `libarchive-tools` (commande `bsdtar`). Vous pouvez aussi utiliser un
Qt 6.12 déjà installé avec l'[installeur officiel](https://www.qt.io/download-qt-installer).

Indiquez ensuite où sont les bibliothèques de Qt, `bin` sous Windows et `lib` ailleurs :

```powershell
# Windows (PowerShell)
$env:QT_LIBS = "$PWD\.qt\bin"
```

```sh
# Linux, macOS
export QT_LIBS="$PWD/.qt/lib"
```

### 2. Compiler, tester et lancer

```powershell
# Windows
.\mvnw.cmd verify
.\mvnw.cmd compile exec:exec
```

```sh
# Linux, macOS
./mvnw verify
./mvnw compile exec:exec
```

`verify` compile et teste, `exec:exec` lance le jeu. Les tests jouent de vraies parties ; sans
`QT_LIBS`, seuls ceux des scores sont exécutés. Sur une machine sans écran, définissez
`QT_QPA_PLATFORM=offscreen`.

### 3. Créer un paquet autonome

Après `verify`, avec `JAVA_HOME` pointant vers le JDK 17 :

```sh
python .github/scripts/package.py build windows-x64
```

Le paquet est créé dans `dist/`. Utilisez `linux-x64`, `macos-arm64` ou `macos-x64` sur ces
systèmes : chaque paquet se crée sur le système visé. Sous Windows, il faut Visual Studio ou ses
Build Tools pour un paquet à distribuer, à cause des bibliothèques Visual C++ à inclure.

Pour créer aussi l'installateur Windows, installez
[Inno Setup](https://jrsoftware.org/isinfo.php) 6.3 ou plus récent, puis :

```powershell
python .github/scripts/package.py installer
```

Son script est [`packaging/windows/snake.iss`](packaging/windows/snake.iss).

### 4. Publier une version

Mettez à jour `<version>` dans `pom.xml`, puis poussez le tag `vX.Y.Z` correspondant. Cette version
et celle de Qt sont affichées dans le menu du jeu et dans l'installateur. GitHub Actions compile, teste et lance les paquets sur chaque système, puis crée la release.

### Options

| Option Java | Effet |
|-------------|-------|
| `-Dsnake.data.dir=<dossier>` | change le dossier des scores |
| `-Dsnake.selftest=<dossier>` | capture la fenêtre, note le Java et le Qt utilisés, puis quitte |

### Changer les images

Tous les sprites sont dessinés par le code, dans
[`Assets.java`](src/main/java/snake/Assets.java) : le dépôt ne contient aucune image tierce. Pour en
remplacer un, déposez un PNG du même nom dans `src/main/resources/images/`, par exemple `head.png`
ou `bonus/cake.png`. La liste des noms est dans `Assets.draw()`. Vérifiez que la licence de ces
images autorise leur redistribution.

## Licence

Copyright (C) 2015-2026 FromTheRags.

Ce programme est un logiciel libre distribué sous la
[licence publique générale GNU, version 3](LICENSE) (`GPL-3.0-only`), sans aucune garantie.
Les composants inclus dans les paquets, leurs licences et leurs sources sont décrits dans
[THIRD-PARTY.md](THIRD-PARTY.md).

## Historique

- **2.2 (2026)** : installateur Windows.
- **2.1 (2026)** : paquets autonomes avec Java et Qt inclus, version pour Mac Intel, thème clair forcé.
- **2.0 (2026)** : passage à Qt Jambi 6.12 et Java 17, build Maven, sprites dessinés par le code,
  suppression du classement en ligne.
- **1.x (2015-2017)** : Qt Jambi 4.8 et Java 8.
