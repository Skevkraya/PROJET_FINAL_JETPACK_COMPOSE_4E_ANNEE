Groupe : 
Augustin DESOMBRE
Sandrine EBELEBE

# SoundDeck

**SoundDeck transforme le téléphone en console de sons personnelle.** Chaque son est un bouton, joué en un seul appui.
On enrichit sa collection en **enregistrant** au micro ou en **important** des sons du catalogue en ligne
[Freesound](https://freesound.org), puis on peut les **découper** et changer leur **volume**. Tous les sons restent
disponibles **hors connexion**.

Projet final Android — ESGI 4e année. Application 100 % Kotlin et Jetpack Compose.

**Équipe :** Augustin Desombre ([@Skevkraya](https://github.com/Skevkraya)) · Sandrine Ebelebe-Akouala ([@svndrine](https://github.com/svndrine))

---

## Sommaire

1. [Fonctionnalités](#fonctionnalités)
2. [Installation et lancement](#installation-et-lancement)
3. [Contraintes du sujet](#contraintes-du-sujet)
4. [Architecture](#architecture)
5. [Choix techniques](#choix-techniques)
6. [Tests et couverture](#tests-et-couverture)
7. [Organisation Git](#organisation-git)
8. [Limites et pistes d'amélioration](#limites-et-pistes-damélioration)

---

## Fonctionnalités

L'application compte **6 écrans principaux** et un écran de paramètres. La barre du bas donne accès aux quatre
onglets ; le Détail et l'Édition s'ouvrent à partir d'un son.

| Écran | Ce qu'on y fait |
|---|---|
| **Soundboard** (accueil) | Grille de boutons colorés ; un appui joue le son, un second l'arrête. Plusieurs sons peuvent se superposer, et « Tout arrêter » les coupe. Appui long sur un bouton : le retirer de la soundboard. **Bouton flottant d'enregistrement** : on le maintient pour enregistrer, on le relâche pour créer un son et son bouton. |
| **Bibliothèque** | Tous les sons, du plus récent au plus ancien, avec origine, durée et date. Filtres *Tous / Enregistrés / Importés / Favoris*, recherche par nom, favori et suppression (avec confirmation) depuis le menu de chaque ligne. |
| **Recherche** | Recherche dans le catalogue Freesound pendant la frappe (une seule requête quand on s'arrête de taper), écoute des extraits en streaming, **import** d'un son dans la bibliothèque. Les dernières recherches restent consultables **hors ligne**. |
| **Enregistrement** | Enregistrement au micro avec chrono et **forme d'onde en direct**, réécoute, nom proposé automatiquement, sauvegarde dans la bibliothèque et sur la soundboard. Écran d'explication si le micro est refusé. |
| **Détail d'un son** | Forme d'onde et lecture, nom, origine, durée, date d'ajout, auteur et licence (sons Freesound). Favori, ajout ou retrait de la soundboard, édition, **export vers les fichiers du téléphone**, suppression avec confirmation. |
| **Édition** | Découpe du son sur sa forme d'onde, écoute de la sélection seule, volume de 0 à 200 %. Le résultat est enregistré comme une **copie** : l'original reste intact. |
| **Paramètres** | Thème *Système / Clair / Sombre* (mémorisé), vidage du cache des recherches. |

**Fonctionnement hors ligne :** les soundboards, la bibliothèque, le détail, l'enregistrement et l'édition
fonctionnent sans réseau, car **importer un son le télécharge** sur le téléphone. Sans réseau, la recherche
affiche les résultats déjà obtenus pour la même recherche, avec un bandeau « Hors ligne ».

Au premier lancement, la soundboard *Accueil* contient trois sons de démonstration (Bip, Ding, Buzz).

---

## Installation et lancement

### Prérequis

- **Android Studio** récent (Android Gradle Plugin 9.5), avec le **JDK 17** fourni.
- Le SDK Android **37** (compilation) ; l'application fonctionne à partir d'**Android 8.0 (API 26)**.
- Un émulateur ou un téléphone. Pour enregistrer depuis un émulateur, activer le micro de l'ordinateur :
  *Extended controls* → *Microphone* → « Virtual microphone uses host audio input »
  (ou `adb emu avd hostmicon`).

### Clé d'API Freesound

La recherche utilise l'[API Freesound](https://freesound.org/docs/api/). Chaque développeur utilise sa propre clé :

1. Créer un compte Freesound, puis une clé d'API sur <https://freesound.org/apiv2/apply/>.
2. Ajouter la clé dans le fichier `local.properties` à la racine du projet (ce fichier n'est pas versionné) :

   ```properties
   FREESOUND_API_KEY=votre_cle
   ```

3. Resynchroniser Gradle. Sans clé, l'application fonctionne, mais la recherche affiche « Clé Freesound absente
   ou invalide ».

### Lancement

```sh
git clone https://github.com/Skevkraya/PROJET_FINAL_JETPACK_COMPOSE_4E_ANNEE.git
```

Ouvrir le dossier dans Android Studio, attendre la synchronisation Gradle, choisir un appareil puis **Run ▶**.
En ligne de commande : `./gradlew installDebug` (sous Windows : `.\gradlew installDebug`).

---

## Contraintes du sujet

| Contrainte | Mise en œuvre |
|---|---|
| 5 à 6 écrans principaux, navigation fluide | 6 écrans + Paramètres, **Navigation Compose** : 4 onglets dont l'état est conservé, routes avec argument (`detail/{soundId}`, `edit/{soundId}`). |
| API externe : appels asynchrones, erreurs réseau, cache | **Retrofit + OkHttp** sur l'API Freesound, appels `suspend`. Les erreurs sont converties en résultat typé (`SearchResult` : pas de connexion, clé invalide, serveur, inconnue) affiché avec « Réessayer ». **Cache des recherches dans Room**, utilisé hors ligne. |
| Base locale Room | Sons, soundboards, boutons (clés étrangères avec suppression en cascade) et cache des recherches. **Migration** de la version 1 à la version 2 sans perte de données. |
| Dark mode natif | Thème **Material 3** clair et sombre, qui suit le téléphone par défaut ; choix *Système / Clair / Sombre* dans les Paramètres. |
| Kotlin uniquement, UI 100 % Compose | Aucun fichier Java ni layout XML. Les seuls XML sont le Manifest, les icônes vectorielles et les ressources du modèle Android Studio. |
| Tests unitaires ≥ 50 % | **179 tests unitaires**, **81,3 % des lignes** couvertes (Kover), plus 8 tests instrumentés pour Room. |
| Composables réutilisables, gestion de l'état | *State hoisting* systématique (voir [Architecture](#architecture)), `remember` / `rememberSaveable` pour l'état purement visuel, `key` sur les listes, composables partagés (`WaveformBars`, `SoundTile`…). |
| Architecture MVVM | ViewModels exposant un `StateFlow` d'état immuable, repositories pour les données, couche `domain` indépendante. |
| Git : branches, commits, PR | Branches `main` / `develop` / `feature/*`, une PR par ticket, commits conventionnels. |

---

## Architecture

### Les couches

```
┌───────────────────────────────────────────────────────────────────┐
│ ui        Écrans Compose (Route + Screen) ── ViewModels (StateFlow) │
└───────────────┬───────────────────────────────────────────────────┘
                │ dépend de
┌───────────────▼───────────────────────────────────────────────────┐
│ domain    Modèles (Sound, Soundboard, FreesoundSound…)              │
│           Contrats des repositories (interfaces) — Kotlin pur       │
└───────────────▲───────────────────────────────────────────────────┘
                │ implémente
┌───────────────┴───────────────────────────────────────────────────┐
│ data      Room (entités, DAO), Retrofit (DTO), fichiers, DataStore   │
│           Repositories : RoomSoundRepository, CachedFreesoundRepository… │
└───────────────────────────────────────────────────────────────────┘
  audio     Lecture (ExoPlayer), enregistrement (MediaRecorder),
            décodage et édition (MediaCodec), derrière des interfaces
```

- **`ui → domain ← data`** : les ViewModels ne connaissent que les interfaces du `domain`. Ils ne voient jamais une
  entité Room ni un DTO Retrofit : chaque frontière a son *mapping* (`SoundEntity.toDomain()`,
  `FreesoundSoundDto.toDomainOrNull()`).
- **Un repository coordonne plusieurs sources** : `RoomSoundRepository` gère la base et les fichiers audio ;
  `CachedFreesoundRepository` gère le réseau et le cache Room.
- **L'audio est isolé derrière des interfaces** (`AudioPlayer`, `AudioRecorder`, `WaveformReader`, `AudioEditor`) :
  les ViewModels sont testés avec des implémentations factices, sans appareil.

### Le flux d'un écran (MVVM, flux unidirectionnel)

```
          action (onTileClick, onFilterSelected…)
Écran ───────────────────────────────────────────▶ ViewModel ──▶ repository / lecteur
  ▲                                                     │
  └────────── uiState : StateFlow<…UiState> ◀───────────┘  combine(base, choix de l'utilisateur, lecteur…)
```

- Chaque écran est découpé en **`XxxRoute`** (récupère le ViewModel et branche ses actions) et **`XxxScreen`**
  (sans état : reçoit l'état et des lambdas). Les écrans sont ainsi prévisualisables (`@Preview`) et réutilisables.
- Les ViewModels **combinent** plusieurs `Flow` (`combine` + `stateIn(WhileSubscribed(5000))`) : la base Room émet
  à chaque changement, donc l'écran se met à jour sans rafraîchissement manuel.
- L'état est un *data class* immuable ou une `sealed interface` quand les états s'excluent
  (`SearchContent` : *Idle / Loading / Results / NoResult / Error*).

### Injection de dépendances

Injection **manuelle** : `DefaultAppContainer`, créé une fois dans `SoundDeckApplication`, construit les dépendances
à la demande (`by lazy`). Chaque ViewModel a une fabrique (`viewModelFactory { initializer { … } }`) qui y puise ses
dépendances. Ce choix, plutôt que Hilt, rend chaque dépendance visible et suffit pour la taille du projet.

### Organisation du code

```
com.esgi.sounddeck
├── audio/         lecteur, enregistreur, forme d'onde, édition audio
├── data/          AppContainer, local/ (Room), remote/ (Freesound), file/, repository/
├── domain/        model/, repository/ (interfaces)
└── ui/            un package par écran (soundboard, library, search, record, detail, edit, settings),
                   common/ (formats, WaveformBars), navigation/, permission/, theme/
```

---

## Choix techniques

| Sujet | Choix | Pourquoi |
|---|---|---|
| Lecture | **Media3 ExoPlayer**, un lecteur par son | Superposition des sons, streaming des extraits Freesound, lecture d'une partie d'un son (`ClippingConfiguration`). Le focus audio est désactivé pour ne pas couper les autres sons. |
| Enregistrement | **MediaRecorder**, AAC dans un fichier `.m4a` | Format compact et lisible partout ; `getMaxAmplitude()` alimente la forme d'onde en direct. Un enregistrement de moins d'une seconde est ignoré. |
| Forme d'onde et édition | **MediaExtractor + MediaCodec + MediaMuxer** | Décodage en PCM pour calculer les pics ; découpe, gain (avec écrêtage) puis réencodage en AAC. Les calculs sont des fonctions pures testées ; le traitement tourne sur `Dispatchers.Default`. |
| Réseau | **Retrofit 3 + OkHttp + Gson** | Clé envoyée dans l'en-tête `Authorization`, uniquement vers `freesound.org`, et masquée dans les logs (affichés seulement en debug). Téléchargement des sons en flux (`@Streaming`) sur `Dispatchers.IO`. |
| Recherche | `debounce` + `flatMapLatest` | Une seule requête quand l'utilisateur arrête de taper ; une recherche dépassée est annulée. |
| Cache | Réseau d'abord, **Room en secours** | Chaque recherche réussie est gardée (10 dernières) ; sans connexion, ses résultats sont affichés avec un bandeau « Hors ligne ». Les autres erreurs ne sont pas masquées. |
| Base de données | **Room**, version 2 avec migration | Clés étrangères en cascade (supprimer un son retire ses boutons), données de démonstration au premier lancement, migration qui conserve les sons existants. |
| Fichiers audio | Stockage interne privé | Les sons enregistrés, importés ou édités sont des fichiers de l'application, toujours disponibles hors ligne. Une opération ratée ne laisse ni fichier orphelin ni ligne sans fichier. |
| Préférences | **DataStore Preferences** | Thème choisi, lu en `Flow`. |
| Export | Sélecteur de fichiers du système (`CreateDocument`) | L'utilisateur choisit l'emplacement : aucune permission de stockage n'est nécessaire. |
| Permissions | `RECORD_AUDIO` à l'exécution | Distinction entre « jamais demandée » et « refusée définitivement », avec accès aux réglages du téléphone. |
| Clé d'API | `local.properties` → `BuildConfig` | La clé n'est jamais versionnée. |

---

## Tests et couverture

```sh
./gradlew testDebugUnitTest          # tests unitaires
./gradlew koverHtmlReportDebug       # rapport : app/build/reports/kover/htmlDebug/index.html
./gradlew connectedDebugAndroidTest  # tests instrumentés (émulateur ou appareil lancé)
```

Sous Windows, remplacer `./gradlew` par `.\gradlew`.

**Résultats :** 179 tests unitaires et 8 tests instrumentés, tous verts ; **81,3 % des lignes**, 86 % des classes
et 86 % des instructions couvertes.

**Ce qui est testé :**
- **les ViewModels** de chaque écran : états, filtres, recherche avec temps virtuel (`debounce`), lecture,
  enregistrement, import, édition, erreurs ;
- **les repositories** : mapping, stockage des fichiers, stratégie de cache (réseau OK, hors ligne avec et sans
  cache), import (aucun fichier laissé en cas d'échec) ;
- **les fonctions critiques** : formats de durée et de date, licences, calcul de la forme d'onde, gain audio,
  règle de la permission micro ;
- **Room** (tests instrumentés) : suppression en cascade, unicité des boutons, données initiales, remplacement et
  limite du cache.

**Outils :** JUnit 4, kotlinx-coroutines-test (`runTest`, `advanceTimeBy`, `MainDispatcherRule`), Turbine et Kover.
Les dépendances sont remplacées par des **implémentations factices écrites à la main** (`FakeSoundRepository`,
`FakeAudioPlayer`, `FakeFreesoundApi`…) plutôt que par des mocks (MockK est configuré mais n'a pas été nécessaire) :
elles se comportent comme les vraies, sont lisibles et sont réutilisées d'un test à l'autre.

### Périmètre de la couverture

Conformément au sujet, les tests unitaires portent sur les ViewModels, les repositories et la logique métier.
Sont exclus du calcul : les fonctions `@Composable` et `@Preview` (interface), le package `ui.theme`,
`MainActivity`, `SoundDeckApplication`, `ExoAudioPlayer` (lecture audio réelle, qui nécessite un appareil ;
les ViewModels sont testés avec `FakeAudioPlayer`), `MediaAudioRecorder` (enregistrement réel au micro ;
`RecordViewModel` est testé avec `FakeAudioRecorder`), `MediaWaveformReader` et `MediaAudioEditor` (décodage et
encodage audio réels ; le calcul de la forme d'onde et du volume est testé à part), `ContentResolverSoundExporter`
(copie vers le sélecteur de fichiers du système), `MicPermissionState` (demande de
permission au système ; la règle de décision `resolveMicPermissionStatus` est testée à part), `DefaultAppContainer`
et `FreesoundApiFactory` (assemblage des dépendances et du client réseau), la base Room (`SoundDeckDatabase`,
`SeedCallback` et le code généré `*_Impl`, couverts par les tests instrumentés de `app/src/androidTest`) et les
classes générées (`BuildConfig`, `ComposableSingletons`).

---

## Organisation Git

- **`main`** : versions livrées (tag `v1.0`). **`develop`** : intégration. **`feature/Txx-…`**, **`fix/…`**,
  **`chore/…`**, **`docs/…`** : une branche par ticket.
- Chaque ticket est une **issue GitHub** (objectif, critères d'acceptation, estimation), regroupée par sprint.
  Une branche est fusionnée dans `develop` par **pull request** (`Closes #xx`), sans *squash*, pour conserver
  l'historique.
- Commits conventionnels en français : `feat:`, `fix:`, `test:`, `chore:`, `docs:`. Le code et les tests d'une
  fonctionnalité sont dans des commits séparés.

---

## Limites et pistes d'amélioration

- **Une seule soundboard** (*Accueil*) : la base prévoit déjà plusieurs soundboards ; il reste l'interface pour les
  créer, les renommer et passer de l'une à l'autre.
- **Import Freesound :** l'application télécharge l'extrait MP3 haute qualité, car le fichier original exige une
  connexion OAuth2.
- **Édition :** pas de suivi de la position de lecture sur la forme d'onde ; le volume ne s'entend qu'une fois la
  copie créée.
- **Clé d'API :** placée dans `BuildConfig`, elle reste lisible dans l'APK. Une application publiée passerait par
  un serveur intermédiaire.
- Personnalisation des boutons, réorganisation par glisser-déposer, import de fichiers audio du téléphone.
