# SoundDeck

Application Android de soundboard (Kotlin, Jetpack Compose), projet final ESGI 4e année.

## Installation

La recherche de sons utilise l'API [Freesound](https://freesound.org/docs/api/). Chaque développeur utilise sa propre clé :

1. Créer un compte Freesound, puis une clé d'API sur <https://freesound.org/apiv2/apply/>.
2. Ajouter la clé dans le fichier `local.properties` à la racine du projet (ce fichier n'est pas versionné) :

   ```properties
   FREESOUND_API_KEY=votre_cle
   ```

3. Resynchroniser Gradle. Sans clé, l'application fonctionne, mais la recherche renvoie une erreur de clé invalide.

## Tests

Lancer les tests unitaires :

```sh
./gradlew testDebugUnitTest
```

Générer le rapport de couverture (Kover) :

```sh
./gradlew koverHtmlReportDebug
```

Le rapport est généré dans `app/build/reports/kover/htmlDebug/index.html`.

Sous Windows, remplacer `./gradlew` par `.\gradlew`.

### Périmètre de la couverture

Conformément au sujet, les tests unitaires portent sur les ViewModels, les repositories et la logique métier.
Sont exclus du calcul : les fonctions `@Composable` et `@Preview` (interface), le package `ui.theme`,
`MainActivity`, `SoundDeckApplication`, `ExoAudioPlayer` (lecture audio réelle, qui nécessite un appareil ;
les ViewModels sont testés avec `FakeAudioPlayer`), `MediaAudioRecorder` (enregistrement réel au micro ;
`RecordViewModel` est testé avec `FakeAudioRecorder`), `MediaWaveformReader` et `MediaAudioEditor` (décodage et encodage audio réels ;
le calcul de la forme d'onde et du volume est testé à part), `MicPermissionState` (demande de permission au système ;
la règle de décision `resolveMicPermissionStatus` est testée à part), `DefaultAppContainer` et `FreesoundApiFactory` (assemblage des dépendances et du client réseau),
la base Room (`SoundDeckDatabase`, `SeedCallback` et le code généré `*_Impl`, couverts par les tests instrumentés de `app/src/androidTest`) et les classes générées (`BuildConfig`, `ComposableSingletons`).

Outils : JUnit 4, MockK, kotlinx-coroutines-test, Turbine, Kover.

### Tests instrumentés (base de données)

Les règles de la base Room (suppression en cascade, données initiales) sont vérifiées sur un émulateur ou un appareil :

```sh
./gradlew connectedDebugAndroidTest
```
