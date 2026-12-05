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
les ViewModels sont testés avec `FakeAudioPlayer`) et les classes générées (`BuildConfig`, `ComposableSingletons`).

Outils : JUnit 4, MockK, kotlinx-coroutines-test, Turbine, Kover.