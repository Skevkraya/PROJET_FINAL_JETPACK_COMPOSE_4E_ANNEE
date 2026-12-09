# SoundDeck

Application Android de soundboard (Kotlin, Jetpack Compose), projet final ESGI 4e année.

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
`RecordViewModel` est testé avec `FakeAudioRecorder`), `MicPermissionState` (demande de permission au système ;
la règle de décision `resolveMicPermissionStatus` est testée à part), `DefaultAppContainer` (assemblage des dépendances),
la base Room (`SoundDeckDatabase`, `SeedCallback` et le code généré `*_Impl`, couverts par les tests instrumentés de `app/src/androidTest`) et les classes générées (`BuildConfig`, `ComposableSingletons`).

Outils : JUnit 4, MockK, kotlinx-coroutines-test, Turbine, Kover.

### Tests instrumentés (base de données)

Les règles de la base Room (suppression en cascade, données initiales) sont vérifiées sur un émulateur ou un appareil :

```sh
./gradlew connectedDebugAndroidTest
```
