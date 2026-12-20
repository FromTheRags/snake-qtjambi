# Composants tiers inclus dans les paquets

Le jeu est distribué sous licence GPL-3.0. Les paquets des
[releases](https://github.com/FromTheRags/snake-qtjambi/releases) contiennent aussi les composants
suivants, non modifiés. Les versions exactes sont dans `licenses/VERSIONS.txt`.

| Composant | Licence retenue | Textes dans le paquet |
|-----------|-----------------|-----------------------|
| [Qt](https://www.qt.io) (qtbase) | GPL-3.0 (aussi disponible en LGPL-3.0) | `licenses/LICENSE.txt` et `licenses/qt/` |
| [Qt Jambi](https://github.com/OmixVisualization/qtjambi) | GPL-3.0 (aussi disponible en LGPL-2.1) | `licenses/LICENSE.txt` |
| [Eclipse Temurin](https://adoptium.net) (OpenJDK 17), réduit avec `jlink` | GPL-2.0 avec *Classpath Exception* | dossier `legal/` du Java inclus |
| [ICU](https://icu.unicode.org) (Linux) | Licence Unicode | `licenses/ICU-LICENSE.txt` |
| Bibliothèques Visual C++ (Windows) | Redistribuables Microsoft | aucun |

## Sources

Les sources de Qt, de Qt Jambi et d'OpenJDK correspondant à ces binaires sont jointes à chaque
release, à côté des paquets. Celles du jeu sont dans ce dépôt, au tag de la version.

Qt is a registered trademark of The Qt Company Ltd. Ce projet n'est pas affilié à The Qt Company.
