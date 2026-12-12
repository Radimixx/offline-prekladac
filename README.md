# MaBri – offline překladač (Android, Kotlin, Jetpack Compose)

## 📲 Stažení

**[⬇️ Stáhnout OfflinePrekladac.apk](https://github.com/Radimixx/offline-prekladac/releases/latest/download/OfflinePrekladac.apk)** (Android 8.0+)

Po stažení otevřete APK v telefonu a povolte instalaci z neznámých zdrojů.
APK se automaticky sestaví z tohoto repozitáře (GitHub Actions) po každé změně ve větvi `main`.

Plně offline překladač postavený na **Google ML Kit On-Device Translation**.
Po jednorázovém stažení jazykových balíčků (~30 MB na jazyk) překládá bez internetu,
bez API klíčů a zdarma.

## Funkce
- Překlad v reálném čase (debounce 300 ms), výchozí pár čeština ↔ angličtina, 50+ jazyků
- Prohození jazyků včetně přeloženého textu, vložení ze schránky, smazání, kopírování
- Hlasové čtení (nativní Android TextToSpeech)
- Správce offline balíčků: stav, stažení (s upozorněním na mobilní data), smazání
- Upozornění na nestažený jazyk + stažení jedním kliknutím přímo na hlavní obrazovce
- Historie (Room) a frázovník (oblíbené ⭐), dostupné offline
- Material 3, světlý/tmavý režim, dynamické barvy (Android 12+), celé UI česky

## Architektura (MVVM)
```
UI (Compose screens) → ViewModel (StateFlow) → Repository → ML Kit / Room / TTS
```
- `ModelRepository` – stažené/stahované modely (jediný zdroj pravdy pro všechny obrazovky)
- `TranslationRepository` – překlad, drží jeden Translator pro aktuální pár
- `HistoryRepository` – Room databáze historie a frázovníku
- `AppContainer` – jednoduchá ruční dependency injection

## Struktura projektu
```
OfflinePrekladac/
├── build.gradle.kts                 (project level)
├── settings.gradle.kts
├── gradle.properties
├── gradlew, gradlew.bat, gradle/wrapper/
└── app/
    ├── build.gradle.kts             (app level)
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/ (values/strings.xml – čeština, themes, colors, ikona)
        └── java/cz/offline/prekladac/
            ├── PrekladacApp.kt, MainActivity.kt
            ├── di/AppContainer.kt
            ├── data/ Language.kt, ModelRepository.kt, TranslationRepository.kt,
            │         HistoryRepository.kt, AppPreferences.kt
            ├── data/db/ TranslationEntity.kt, TranslationDao.kt, AppDatabase.kt
            ├── tts/TtsManager.kt
            ├── util/ NetworkMonitor.kt, TextUtils.kt
            └── ui/
                ├── theme/ Color.kt, Theme.kt, Type.kt
                ├── navigation/AppNavigation.kt
                ├── components/ LanguagePickerSheet.kt, ModelStatusViews.kt, Dialogs.kt
                ├── translator/ TranslatorScreen.kt, TranslatorViewModel.kt
                ├── models/ ModelsScreen.kt, ModelsViewModel.kt
                └── history/ HistoryScreen.kt, HistoryViewModel.kt
```

## Jak projekt otevřít a sestavit APK

### 1. Otevření v Android Studiu
1. Nainstalujte **Android Studio** (Ladybug 2024.2 nebo novější).
2. Rozbalte ZIP a v Android Studiu zvolte **File › Open** a vyberte složku `OfflinePrekladac`.
3. Počkejte na **Gradle Sync** (poprvé stáhne Gradle 8.9 a knihovny – trvá několik minut).
   Pokud Studio nabídne instalaci Android SDK 35, potvrďte ji.

### 2. Spuštění na telefonu
1. Na telefonu zapněte **Možnosti pro vývojáře** (Nastavení › O telefonu › 7× klepnout na „Číslo sestavení“)
   a v nich **Ladění USB**.
2. Připojte telefon kabelem, nahoře vyberte zařízení a klikněte na ▶ **Run**.

### 3. Vytvoření instalačního APK
- **Debug APK:** menu **Build › Build App Bundle(s) / APK(s) › Build APK(s)**
  → výsledek: `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK (menší, optimalizované):** v panelu **Build Variants** přepněte na `release`
  a znovu **Build APK(s)** → `app/build/outputs/apk/release/app-release.apk`
  (pro snadnou instalaci je podepsán debug klíčem; pro Google Play použijte
  **Build › Generate Signed Bundle / APK** s vlastním klíčem).

Z příkazové řádky (ve složce projektu, potřeba JDK 17 a Android SDK):
```
./gradlew assembleDebug      # Windows: gradlew.bat assembleDebug
./gradlew assembleRelease
```

### 4. Instalace APK do telefonu
Zkopírujte APK do telefonu a otevřete ho (povolte „Instalaci z neznámých zdrojů“),
nebo použijte `adb install app-debug.apk`.

## Poznámky
- **Arabština:** ML Kit podporuje spisovnou arabštinu. Tuniský dialekt (Derja) ML Kit nepodporuje.
- **Hlasový výstup offline** funguje, pokud má TTS engine v telefonu (např. Google Speech Services)
  stažená hlasová data daného jazyka (Nastavení › Převod textu na řeč).
- Překlady ML Kitu jsou rychlé a soukromé, ale kvalitou mírně zaostávají za cloudovými službami.
