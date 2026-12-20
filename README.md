# Snake (Qt Jambi)

[![build](https://github.com/FromTheRags/snake-qtjambi/actions/workflows/build.yml/badge.svg)](https://github.com/FromTheRags/snake-qtjambi/actions/workflows/build.yml)

Un jeu de Snake en Java avec un mode « Immortel » : chrono, bonus, malus, vies et carte au trésor.
L'interface utilise [Qt Jambi](https://www.qtjambi.io) 6, les bindings Java de Qt.

## Télécharger

Les paquets sont dans les [releases](https://github.com/FromTheRags/snake-qtjambi/releases).
Ils contiennent tout le nécessaire, **sans Java ni Qt à installer** :

| Système | Paquet | Lancement |
|---------|--------|-----------|
| Windows 10/11 x64 | `windows-x64.zip` | `Snake.exe` |
| Linux x64 | `linux-x64.tar.gz` | `bin/Snake` |
| macOS Apple Silicon | `macos-arm64.tar.gz` | `Snake.app` |
| macOS Intel | `macos-x64.tar.gz` | `Snake.app` |

- **Windows** : le programme n'est pas signé. Si SmartScreen s'affiche, choisissez
  « Informations complémentaires », puis « Exécuter quand même ».
- **macOS** : l'application n'est pas notariée par Apple. Autorisez-la une fois avec
  `xattr -dr com.apple.quarantine Snake.app`.
- **Linux** : si le jeu signale l'absence de `libxcb-cursor`, installez le paquet
  `libxcb-cursor0` (Debian, Ubuntu) ou `xcb-util-cursor` (Fedora, Arch).

`SHA256SUMS` contient les empreintes de contrôle des paquets. Les liens vers les sources officielles
des composants tiers sont dans [THIRD-PARTY.md](THIRD-PARTY.md).

La suite de ce document s'adresse à ceux qui veulent compiler le jeu.
## Prérequis

| Outil | Version |
|-------|---------|
| JDK | 17 ou plus récent |
| Qt | **6.12.x**, même version mineure que Qt Jambi 6.12.1 |
| Maven | inutile : le wrapper `mvnw` est fourni |

Qt Jambi ne contient pas les bibliothèques Qt elles-mêmes : installez Qt 6.12 avec
l'[installeur officiel](https://www.qt.io/download-qt-installer).
Sous Windows, prenez le kit **MSVC 2022 64-bit** (`msvc2022_64`). Les binaires Qt Jambi publiés
sur Maven ne fonctionnent pas avec les kits MinGW.

## Compiler

```sh
./mvnw package          # Linux / macOS
mvnw.cmd package        # Windows
```

Cette commande produit `target/snake-qtjambi-2.1.1.jar` et copie ses dépendances dans `target/lib/`.
Le profil Maven choisit automatiquement le module natif Qt Jambi du système : Windows x64,
Linux x64 ou macOS.

Si `QT_LIBS` est définie, la compilation lance aussi des tests qui jouent de vraies parties.
Sans écran, ajoutez `QT_QPA_PLATFORM=offscreen`.

Pour publier une version, mettez à jour `<version>` dans `pom.xml` (ainsi que ce fichier et `VERSION` dans
`SnakeGame.java`), puis poussez un tag `vX.Y.Z` : GitHub Actions construit et vérifie les paquets,
puis crée la release.

## Lancer

Indiquez à Java le dossier des bibliothèques Qt (`bin` sous Windows, `lib` sous Linux et macOS) :

```sh
# Windows
java -Djava.library.path=C:\Qt\6.12.1\msvc2022_64\bin -jar target\snake-qtjambi-2.1.1.jar

# Linux
java -Djava.library.path=$HOME/Qt/6.12.1/gcc_64/lib -jar target/snake-qtjambi-2.1.1.jar

# macOS
java -XstartOnFirstThread -Djava.library.path=$HOME/Qt/6.12.1/macos/lib -jar target/snake-qtjambi-2.1.1.jar
```

Vous pouvez aussi lancer le jeu depuis Maven :
`./mvnw compile exec:exec -Dqt.libs=<dossier des bibliothèques Qt>`.
La variable d'environnement `QT_LIBS` remplace l'option `-Dqt.libs`.

### Paquets autonomes

`python .github/scripts/package.py build windows-x64` crée dans `dist/` un paquet contenant un Java
réduit à 4 modules (`jlink`) et les seules bibliothèques Qt utilisées. Il faut avoir compilé avec
`QT_LIBS` définie et `JAVA_HOME` pointant vers un JDK 17. Remplacez `windows-x64` par `linux-x64`,
`macos-arm64` ou `macos-x64` sur ces systèmes.
## Règles

**Commandes** : flèches ou Z Q S D pour diriger le serpent, Espace pour la pause.
Raccourcis : Ctrl+W pour le menu principal, Ctrl+X pour recommencer, Ctrl+M pour « À propos ».

### Partie classique

- Un raisin rapporte 20 points et fait grandir le serpent d'un segment. Le raisin doré rapporte 40 points et 2 segments.
- Toucher un bord, se mordre la queue ou faire demi-tour fait perdre la partie.

### Partie Immortelle

Vous avez 60 secondes. Chaque bonus attrapé rapporte 50 points et a son propre effet :

| Bonus | Effet |
|-------|-------|
| Framboise | 4 framboises sans en rater donnent 3 cœurs, c'est-à-dire 3 vies |
| Grappe | fait apparaître 4 fraises ; les attraper toutes débloque le ralentissement (touche C), puis des bonus plus fréquents et des points |
| Cerises | raccourcissent le serpent |
| Gâteau | +400 points ; s'il est raté, un malus apparaît |
| Escargot | autorise une accélération (W ; X pour revenir à la vitesse normale) ; au 6e escargot, une médaille et +1000 points |
| Or | 3 pièces d'or font apparaître une carte au trésor : suivez le chemin jusqu'au coffre pour gagner des points et une immortalité temporaire |
| Chronomètre | +16 secondes |
| Malus framboise / myrtilles | -150 points, et +10 segments (framboise) ou -10 secondes (myrtilles) |

## Scores

Les deux classements locaux (20 meilleurs scores) sont enregistrés dans `~/.snake-qtjambi/`.
L'option `-Dsnake.data.dir=<dossier>` permet de choisir un autre dossier.

## Images

Tous les sprites sont dessinés par le code ([`Assets.java`](src/main/java/snake/Assets.java)) :
le dépôt ne contient aucune image tierce. Pour changer l'apparence du jeu, déposez un PNG portant
le même nom dans `src/main/resources/images/`, par exemple `head.png`, `body.png`, `fond.png` ou
`bonus/cake.png`. La liste complète des noms se trouve dans `Assets.draw()`.
Vérifiez que la licence de ces images autorise leur redistribution.

## Licence

Copyright (C) 2015-2026 FromTheRags.

Ce programme est un logiciel libre distribué sous la
[licence publique générale GNU, version 3](LICENSE) (`GPL-3.0-only`).
Il est fourni sans aucune garantie.

### Bibliothèques tierces

| Bibliothèque | Licence |
|--------------|---------|
| [Qt Jambi](https://github.com/OmixVisualization/qtjambi) | LGPL-2.1 ou GPL-3.0 |
| [Qt](https://www.qt.io/licensing/) | LGPL-3.0 ou GPL-3.0 (version open source) |

Les paquets incluent aussi d'autres composants : voir [THIRD-PARTY.md](THIRD-PARTY.md).
## Historique

- **1.x (2015-2017)** : Qt Jambi 4.8, Java 8, scores enregistrés dans des fichiers locaux et dans une base distante.
- **2.0** : passage à Qt Jambi 6.12 et Java 17, build Maven, sprites dessinés par le code,
  suppression du classement en ligne : le jeu n'utilise plus aucune connexion réseau.
