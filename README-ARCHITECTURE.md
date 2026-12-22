# Architecture

Ce document s'adresse à ceux qui veulent comprendre ou modifier le code. Pour installer le jeu, jouer
ou compiler, voir le [README](README.md).

- [Vue d'ensemble](#vue-densemble)
- [Frameworks et outils](#frameworks-et-outils)
- [Les classes](#les-classes)
- [Fonctionnement](#fonctionnement)
- [Le mode Immortel](#le-mode-immortel)
- [Tests](#tests)
- [Construction et livraison](#construction-et-livraison)
- [Choix et limites](#choix-et-limites)

Les schémas de classes, de séquence et d'états suivent la notation UML ; les autres sont de simples
organigrammes. Ils sont écrits avec [Mermaid](https://mermaid.js.org), que GitHub affiche directement, et se
modifient comme du texte.

## Vue d'ensemble

Le jeu est une application de bureau en Java, sans serveur ni réseau. L'affichage, le clavier et le
temps sont gérés par Qt, une bibliothèque C++. Qt Jambi fait le lien entre les deux.

```mermaid
flowchart TB
    subgraph java["Java 17"]
        jeu["Code du jeu<br/>paquet snake"]
        jambi["Qt Jambi<br/>io.qt.core, io.qt.gui, io.qt.widgets"]
    end
    subgraph natif["Code natif"]
        jni["Module natif Qt Jambi<br/>(JNI)"]
        qt["Qt 6.12<br/>QtCore, QtGui, QtWidgets"]
        plugin["Plugin de plateforme<br/>windows, xcb, cocoa ou offscreen"]
    end
    os["Système : fenêtres, clavier, écran"]
    disque[("~/.snake-qtjambi<br/>classic.txt, immortal.txt")]

    jeu -->|appels de méthodes| jambi
    jambi --> jni
    jni --> qt
    qt --> plugin
    plugin --> os
    qt -.->|signaux et événements| jeu
    jeu -->|HighScores| disque
```

L'idée centrale : **le jeu ne contient aucune boucle**. Il réagit à des événements. Un timer Qt se
déclenche toutes les 100 ms pour faire avancer le serpent, et une touche appelle une méthode.

## Frameworks et outils

| Outil | Rôle | Pourquoi |
|-------|------|----------|
| [Qt 6 Widgets](https://doc.qt.io/qt-6/qtwidgets-index.html) | fenêtres, menus, boîtes de dialogue | un même code sur Windows, Linux et macOS |
| [Graphics View](https://doc.qt.io/qt-6/graphicsview.html) (dans Qt Widgets) | la scène de jeu | chaque sprite est un objet que l'on déplace ; Qt redessine ce qui change |
| [Qt Jambi](https://www.qtjambi.io) | utiliser Qt depuis Java | le jeu a été écrit avec, dès la version 1 |
| [Maven](https://maven.apache.org) | compilation, dépendances, tests | choisit seul le module natif du système |
| [JUnit](https://junit.org) | tests | standard en Java |
| `jlink`, `jpackage` (JDK) | Java réduit et exécutable natif | rien à installer pour le joueur |
| [Inno Setup](https://jrsoftware.org/isinfo.php) | installateur Windows | installation sans droits administrateur |
| GitHub Actions | compilation, tests et releases | essaie le jeu sur chaque système |

### Les notions de Qt à connaître

- **Signal et slot** : un objet émet un signal, et les méthodes connectées sont appelées. Par exemple,
  `vserp.timeout.connect(this::Moving)` appelle `Moving()` à chaque déclenchement du timer.
- **Boucle d'événements** : `QApplication.exec()` attend les événements et les distribue, un par un,
  dans un seul thread. Une méthode ne peut donc pas être interrompue par une autre, et le code n'a
  besoin d'aucun verrou. En contrepartie, une méthode lente figerait la fenêtre.
- **Scène, vue et items** : `QGraphicsScene` contient les items (serpent, fruit, textes) et
  `QGraphicsView` les affiche. La valeur Z d'un item décide de ce qui passe devant.
- **Mémoire native** : derrière un objet Java Qt se trouve un objet C++. Vider la scène détruit ses
  items : il ne faut plus utiliser les références Java qui restent. `SnakeGame.disposeAll()` libère
  les fenêtres avant l'arrêt de Qt.

## Les classes

```mermaid
classDiagram
    direction TB
    class QMainWindow {
        <<Qt>>
    }
    class QObject {
        <<Qt>>
    }
    class Main {
        +main(args)$
        -selfTest(dir)$
    }
    class SnakeGame {
        ~MainWidget : SnakeGame$
        ~mod : Immortel$
        ~In_modded : boolean$
        #serpent : Vector~QGraphicsPixmapItem~
        #scene : QGraphicsScene
        #vserp : QTimer
        #key_last : char
        +first_screen()
        +Game()
        +Moving()
        #handleKey(event)
        +allonger_serpent(taille)
        +Game_Over()
        +reset()
        +restart()
    }
    class Immortel {
        -item : LinkedList~BonusItem~
        -mg : LinkedList~Message~
        -temps_de_jeu : int
        -nombre_de_coeurs : short
        +Launch()
        +Game()
        +Moving()
        #handleKey(event)
        +Game_Over()
        +reset()
        +restart()
    }
    class BonusItem {
        +expired : Signal1~Long~
        +aff_bonus()
        +check(tete) boolean
        +removing()
    }
    class Message {
        +expired : Signal1~Long~
        +remove()
    }
    class HighScores {
        -file : Path
        ~load() List~Entry~
        ~rankFor(score) int
        ~insert(rang, nom, score)
    }
    class Entry {
        <<record>>
        name : String
        score : int
    }
    class Assets {
        ~pixmap(nom)$ QPixmap
        ~icon(nom)$ QIcon
    }

    QMainWindow <|-- SnakeGame
    SnakeGame <|-- Immortel
    QObject <|-- BonusItem
    QObject <|-- Message
    Main ..> SnakeGame : démarre
    SnakeGame o-- Immortel : mod
    SnakeGame --> "2" HighScores : classique, immortel
    HighScores *-- "20" Entry
    Immortel *-- "*" BonusItem
    Immortel *-- "*" Message
    BonusItem --> Immortel : applique l'effet
    SnakeGame ..> Assets
    Immortel ..> Assets
```

| Classe | Responsabilité |
|--------|----------------|
| [`Main`](src/main/java/snake/Main.java) | démarre et arrête Qt ; contient l'autotest des paquets |
| [`SnakeGame`](src/main/java/snake/SnakeGame.java) | la fenêtre, le menu et toute la partie classique |
| [`Immortel`](src/main/java/snake/Immortel.java) | le second mode, qui redéfinit une partie de `SnakeGame` |
| [`BonusItem`](src/main/java/snake/BonusItem.java) | un bonus ou un malus : compte à rebours et effet |
| [`Message`](src/main/java/snake/Message.java) | un texte qui disparaît après un délai |
| [`HighScores`](src/main/java/snake/HighScores.java) | lecture et écriture d'un classement ; seule classe sans aucun lien avec Qt |
| [`Assets`](src/main/java/snake/Assets.java) | dessine les images par le code, ou charge un PNG de remplacement, puis les garde en cache |

### Une fenêtre, deux instances

`Immortel` hérite de `SnakeGame`, donc de la fenêtre. Pourtant, une seule fenêtre est affichée :
`SnakeGame.MainWidget`. L'instance `mod` reste invisible et dessine dans `MainWidget`. C'est pourquoi
le code écrit souvent `MainWidget.statusBar()` plutôt que `statusBar()`.

```mermaid
flowchart LR
    clavier(["Touche"]) --> kpe["MainWidget.keyPressEvent"]
    kpe --> mode{"In_modded ?"}
    mode -->|non| c["MainWidget.handleKey<br/>partie classique"]
    mode -->|oui| i["mod.handleKey<br/>partie Immortelle"]
    i -->|"super.handleKey"| commun["Direction et pause<br/>code commun"]
    c --> commun
```

## Fonctionnement

### Démarrage et arrêt

```mermaid
sequenceDiagram
    actor J as Joueur
    participant M as Main
    participant Q as QApplication
    participant S as SnakeGame
    participant T as QTimer vserp

    M->>Q: initialize(args)
    M->>S: start()
    S->>S: first_screen(), menu et boutons
    M->>Q: exec()
    activate Q
    Note over Q: boucle d'événements
    J->>Q: clic sur Start
    Q->>S: Game()
    S->>S: crée la scène, le serpent et le fruit
    J->>Q: première touche
    Q->>S: handleKey(event)
    S->>T: start(), toutes les 100 ms
    loop à chaque déclenchement
        T-->>S: Moving()
    end
    J->>Q: ferme la fenêtre
    deactivate Q
    M->>S: disposeAll()
    M->>Q: shutdown()
```

### Les états d'une partie

```mermaid
stateDiagram-v2
    [*] --> Menu
    Menu --> Prete : Start ou Immortel
    Prete --> EnJeu : première touche
    EnJeu --> Pause : Espace
    Pause --> EnJeu : Espace
    EnJeu --> Perdue : Game_Over
    Perdue --> Prete : Retry ou Ctrl+X
    EnJeu --> Prete : Ctrl+X
    Pause --> Prete : Ctrl+X
    Prete --> Menu : Ctrl+W
    EnJeu --> Menu : Ctrl+W
    Pause --> Menu : Ctrl+W
    Perdue --> Menu : Ctrl+W
    Menu --> [*] : fermeture

    Prete : Prête
    EnJeu : En jeu
```

Le code n'a pas de type « état ». Il se déduit de quelques variables :

| État | `IN_GAME` | `playing` | `gameOver` | Autre |
|------|-----------|-----------|------------|-------|
| Menu | faux | faux | faux | |
| Prête | vrai | faux | faux | `begin` non nul (« Press any Key ») |
| En jeu | vrai | vrai | faux | `vserp` actif |
| Pause | vrai | faux | faux | `pause` non nul |
| Perdue | vrai | faux | vrai | bouton « Retry » |

### Un pas du serpent

Le serpent est une liste d'items : la tête, le corps, puis la queue. Le plateau est une grille de
30 pixels. À chaque pas, la tête avance d'une case et chaque morceau prend la place du précédent.

```mermaid
flowchart TD
    A(["vserp : timeout"]) --> B["Mémoriser les positions<br/>et calculer la case suivante"]
    B --> C{"Un bord ?"}
    C -->|oui| D["Game_Over()"]
    D --> E{"Mode Immortel et<br/>partie toujours en cours ?"}
    E -->|non| Z(["Fin du pas"])
    E -->|oui| F
    C -->|non| F["Avancer la tête"]
    F --> G{"La tête touche<br/>le corps ?"}
    G -->|oui| H["Game_Over()"]
    G -->|non| I
    H --> I{"Un fruit ?"}
    I -->|oui| K["Points, allongement,<br/>nouveau fruit"]
    I -->|non| L
    K --> L["Chaque morceau prend<br/>la place du précédent"]
    L --> Z
```

Le demi-tour, mortel lui aussi, est détecté plus tôt, au moment de la touche, dans `turn()`.

### Fin de partie et scores

```mermaid
sequenceDiagram
    actor J as Joueur
    participant S as SnakeGame
    participant H as HighScores
    participant F as Fichier

    S->>S: Game_Over()
    S->>H: rankFor(score)
    H->>F: lecture
    H-->>S: rang, ou -1
    alt parmi les 20 premiers
        S->>J: demande le nom
        J->>S: Enregistrer
        S->>H: insert(rang, nom, score)
        H->>F: écrit un fichier temporaire
        H->>F: remplace l'ancien fichier
    end
```

Le fichier contient une ligne `score<TAB>nom` par joueur. Passer par un fichier temporaire évite de
perdre le classement si l'écriture est interrompue. Une ligne illisible est ignorée.

## Le mode Immortel

`Immortel` fonctionne comme un *mod* : il redéfinit une méthode, ajoute son comportement, et appelle
souvent la version d'origine avec `super`. Le jeu classique ne sait rien des bonus.

| Méthode redéfinie | Ce qu'elle ajoute |
|-------------------|-------------------|
| `Game()` | le chrono et les timers d'apparition des bonus |
| `Moving()` | la caméra qui suit le serpent hors du plateau, et le ramassage des bonus |
| `handleKey()` | accélérer, ralentir, et mettre tous les timers en pause |
| `Game_Over()` | les vies et les périodes d'immunité |
| `reset()`, `restart()` | l'arrêt des timers et la remise à zéro des bonus |

### Les timers

| Timer | Période | Effet |
|-------|---------|-------|
| `vserp` | 100 ms, de 50 à 190 selon la vitesse | un pas du serpent |
| `time` | 1 s | décompte des 60 secondes |
| `time_bonus` | 15 s, puis au hasard après chaque bonus attrapé | grappe, framboise, cerises ou gâteau |
| `time_snail` | 7 s | escargot ou or |
| `time_refull` | 15 s | chronomètre |
| `immortality` | 15 s | fin de l'immortalité donnée par un coffre |
| `timer_immunity` | 21 ms, 48 fois | cœurs qui clignotent après une vie perdue |

Chaque `BonusItem` et chaque `Message` possède aussi son propre timer.

### La vie d'un bonus

```mermaid
sequenceDiagram
    participant T as time_bonus
    participant I as Immortel
    participant B as BonusItem
    participant S as Scène

    T-->>I: aff_bonus()
    I->>B: new BonusItem(...)
    I->>B: aff_bonus()
    B->>S: ajoute l'image et le compte à rebours
    alt le serpent l'attrape
        I->>B: check(position de la tête)
        B->>I: applique l'effet
        B-->>I: true
        I->>B: removing()
        I->>I: +50 points
    else le temps est écoulé
        B->>I: pénalité éventuelle
        B-->>I: signal expired(id)
        I->>B: removing()
    end
    B->>S: retire l'image et le texte
```

### Perdre une vie

```mermaid
flowchart TD
    A(["Game_Over()"]) --> B{"Immunité, immortalité<br/>ou hors du plateau ?"}
    B -->|oui| C(["Rien ne se passe"])
    B -->|non| D{"Reste-t-il<br/>un cœur ?"}
    D -->|oui| E["Retirer un cœur"] --> F(["Immunité d'environ 1 s"])
    D -->|non| G["Arrêter tous les timers"] --> H{"Temps écoulé ?"}
    H -->|oui| I["Afficher la tombe"] --> J
    H -->|non| J["super.Game_Over()"]
    J --> K(["Partie perdue"])
```

Hors du plateau, rien ne peut tuer le serpent : c'est ce qui permet de suivre la carte au trésor.
Pour sortir, il faut être immortel ou avoir une vie à perdre.

## Tests

### Philosophie

1. **Tester ce que le joueur reçoit.** Un code qui compile ne prouve pas que le jeu démarre : il peut
   manquer une bibliothèque native. La CI lance donc le paquet final, pas seulement le code.
2. **Utiliser le vrai Qt.** Rien n'est simulé par des *mocks*. Les tests cliquent sur les boutons,
   envoient des touches et attendent de vrais timers. Pour atteindre vite une situation rare, ils
   appellent parfois une méthode du jeu directement. Un faux Qt cacherait les erreurs les plus
   probables, qui sont à la frontière entre Java et le code natif.
3. **Isoler ce qui peut l'être.** `HighScores` ne dépend pas de Qt : ses tests sont rapides et
   tournent partout.
4. **Rester reproductible.** Le hasard et les données du joueur sont écartés : le fruit est déplacé
   hors du trajet, et les scores vont dans un dossier temporaire.
5. **Ne pas promettre sans essayer.** Les distributions Linux annoncées dans le README sont
   essayées, avec exactement les bibliothèques que le README demande d'installer.

### Les niveaux

```mermaid
flowchart BT
    n1["1. Unitaires : HighScoresTest<br/>6 tests, sans Qt"]
    n2["2. Parties jouées : GameSmokeTest<br/>3 tests, avec Qt, sans écran"]
    n3["3. Autotest du paquet<br/>vrai affichage, Java et Qt du paquet"]
    n4["4. Installateur Windows<br/>installer, mettre à jour, lancer, désinstaller"]
    n5["5. Compatibilité Linux<br/>Ubuntu 22.04 et 26.04, Debian 12"]
    n1 --> n2 --> n3
    n3 --> n4
    n3 --> n5
```

| Niveau | Technologie | Ce qu'il vérifie |
|--------|-------------|------------------|
| 1 | JUnit, `@TempDir` | ordre et taille du classement, noms nettoyés, fichier abîmé |
| 2 | JUnit, Qt, plugin `offscreen` | menus, déplacement, pause, fruit, fin de partie, score enregistré, chaque effet de bonus |
| 3 | `package.py check --run` | la fenêtre s'affiche, avec la bonne version et sans utiliser le Java ni le Qt de la machine |
| 4 | Inno Setup en mode silencieux | installation sans administrateur, aucun reste après désinstallation |
| 5 | Docker, Xvfb | le paquet Linux démarre sur un système minimal |

Les niveaux 1 et 2 se lancent avec `./mvnw verify`. Sans la variable `QT_LIBS`, le niveau 2 est
ignoré : on peut travailler sur les scores sans installer Qt.

### Comment une partie est jouée

```mermaid
sequenceDiagram
    participant T as GameSmokeTest
    participant Q as Boucle Qt
    participant S as SnakeGame

    T->>S: bouton.click()
    T->>S: envoie un QKeyEvent (flèche)
    T->>Q: pump(350 ms)
    activate Q
    Q-->>S: Moving(), plusieurs fois
    deactivate Q
    T->>S: lit la position de la tête
    T->>T: assert, le serpent a avancé
    T->>S: grab(), capture dans target/screenshots
```

- **`pump(ms)`** fait tourner la boucle d'événements pendant un temps donné. Sans elle, aucun timer
  ne se déclencherait.
- **Exceptions** : une erreur dans une méthode appelée par un timer ne remonte pas jusqu'au test. Un
  gestionnaire global les collecte, et `noErrors()` fait échouer le test s'il y en a.
- **Captures d'écran** : elles sont jointes à chaque exécution de la CI. Elles servent à un contrôle
  à l'œil et ne sont pas comparées automatiquement.

### L'autotest des paquets

Avec `-Dsnake.selftest=<dossier>`, le jeu démarre normalement, capture sa fenêtre, note le Java, le
Qt et le plugin réellement chargés, puis se ferme.
[`package.py`](.github/scripts/package.py) le lance dans un environnement où le Java et le Qt de la
machine sont masqués, puis vérifie que ces chemins sont bien dans le paquet.

### Ce qui n'est pas testé

- la jouabilité, la fluidité et l'aspect des images ;
- les écrans de l'assistant d'installation, qui n'est essayé qu'en mode silencieux ;
- Windows 10 et macOS 14, annoncés d'après les minimums de Qt et des bibliothèques incluses.

## Construction et livraison

```mermaid
flowchart LR
    push(["push ou<br/>pull request"]) --> build
    tag(["tag vX.Y.Z"]) --> build
    subgraph build["build.yml, sur 4 systèmes"]
        direction TB
        a["Installer Qt<br/>install_qt.py"] --> b["Compiler et tester<br/>mvnw verify"]
        b --> c["jlink, jpackage<br/>package.py build"]
        c --> d["Lancer le paquet<br/>package.py check"]
        d --> e["Installateur<br/>Windows seulement"]
    end
    build --> compat["Essai sur 3<br/>distributions Linux"]
    compat -->|"tag seulement"| release["release.yml<br/>empreintes et publication"]
```

- **Une seule source pour la version** : `<version>` dans [`pom.xml`](pom.xml). Maven la copie dans
  `version.properties`, le jeu l'affiche, et la release échoue si elle diffère du tag.
- **Paquets minimaux** : `jlink` ne garde que les 4 modules Java nécessaires, et `package.py` ne copie
  que les bibliothèques Qt dont le jeu dépend.
- **Téléchargements vérifiés** : les archives de Qt et de Maven sont contrôlées par leur empreinte
  SHA-256.

## Choix et limites

Le code vient d'un projet commencé en 2015. La version 2 l'a porté sur les outils actuels en gardant
la logique du jeu, plutôt que de le réécrire. Il en reste des traces :

- **`SnakeGame` fait beaucoup** : fenêtre, règles, affichage et scores sont dans la même classe. Les
  règles ne peuvent donc pas être testées sans Qt.
- **Héritage plutôt que composition** : `Immortel` est une fenêtre jamais affichée. Séparer la fenêtre
  des règles de chaque mode serait plus clair.
- **État global** : `MainWidget`, `mod` et `In_modded` sont statiques. Une seule partie est possible
  à la fois.
- **Bonus identifiés par des nombres** (3, 996, 501...) : une énumération serait plus lisible.
- **Noms mélangés** : français et anglais, avec ou sans majuscule. Ils sont restés proches de
  l'original.
- **Pause** : à la reprise, les timers d'apparition et d'immortalité repartent de leur durée complète.

### Ajouter un bonus

1. Dessiner son image dans `Assets.draw()`.
2. Le faire apparaître dans `Immortel`, par exemple dans `aff_bonus()`, avec un nouvel identifiant.
3. Ajouter son effet dans le `switch` de `BonusItem.check()`.
4. Ajouter l'identifiant à la liste testée par `GameSmokeTest.immortalGame()`.
