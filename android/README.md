# Nieuws Android-app

Offline-first Kotlin + Jetpack Compose-app die betrouwbare RSS-bronnen samenvoegt en niet-Nederlandse koppen automatisch naar het Nederlands vertaalt met ML Kit.

## Architectuur

- MVVM + unidirectional data flow (`NewsIntent` → `NewsViewModel` → `StateFlow`)
- Room-cache voor artikelen, vertalingen, bladwijzers, leesstatus, bronstatus en feed-ETags
- Parallelle OkHttp-fetches met cache, per-bron health tracking en WorkManager-verversing
- ML Kit Translation met lokale cache en fallback naar de originele tekst

## Bouwen

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

De debug-APK staat daarna in `app/build/outputs/apk/debug/app-debug.apk`.

## Categorieën

- Nederlands nieuws
- Oorlog nieuws
- Midden-Oosten
- Sport
