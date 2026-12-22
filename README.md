# lqs Android Tweaks

Native Android-Anwendung für **System-Monitoring, sichere Optimierungs-Shortcuts, Gaming-Profile, Live-Wallpaper-Studio, sandboxed Erweiterungen sowie lokales Backup & Restore** — vollständig **ohne Root**.

---

## Überblick & Funktionen

| Bereich | Beschreibung |
| --- | --- |
| **Dashboard** | Gerätename, Hersteller/Modell, Android-Version, RAM, freier Speicher, CPU, Akku, Akkutemperatur, Optimierungsstatus-Gauge, letzter Scan, Schnellzugriffe & lokales Änderungsprotokoll |
| **Live-Monitoring** | Echte Android-APIs (`ActivityManager`, `StatFs`, `BatteryManager`, `ConnectivityManager`, `PowerManager.currentThermalStatus`), Intervallwahl (`1s–10s`), Pause/Fortsetzen & Verlaufsgrafiken. Nicht verfügbare Werte werden ausdrücklich als „Nicht verfügbar“ gekennzeichnet. |
| **Android Optimizer** | Sichere Kategorien (*System, Speicher, Akku, Hintergrund*) mit offiziellen Android-Einstellungs-Intents, eigenem App-Cache-Reset und App-Berechtigungs-Inspektor (`<queries>` ohne `QUERY_ALL_PACKAGES`). |
| **Gaming Booster** | Profile (*Performance, Balanced, Battery Saver, Custom*), eigene Spieleliste (Room), Session-Telemetrie, DND-/Benachrichtigungs-Shortcuts. Keine künstlichen FPS-Versprechen. |
| **Wallpaper Studio** | 4 exklusive lqs-Designs + natives, akkuschonendes `WallpaperService`-Live-Wallpaper (`LqsLiveWallpaperService`), Favoriten (Room), Import per zero-permission Android **Photo Picker**, Vorschau & direktes Setzen für Start-/Sperrbildschirm. |
| **Erweiterungen** | Statisch gebündelte, lokal geprüfte Module mit Checksumme, Berechtigungsübersicht, Ein-/Aus-Schalter, Selbsttest und Fehlerprotokoll. Kein dynamisches Nachladen von ausführbarem Code. |
| **Backup & Restore** | Lokale Snapshots (Room) sowie JSON-Export/-Import per **Storage Access Framework** mit Sicherheitsabfrage vor der Wiederherstellung. |
| **Einstellungen & Updates** | Sofortiger Wechsel zwischen **Deutsch / English**, Dark Mode, Animationen, Monitoring-Intervall, optionale Benachrichtigungen (`POST_NOTIFICATIONS` zur Laufzeit), sichere Update-Schnittstelle mit SHA-256-/RSA-Prüfhelfern (explizit „Noch nicht verbunden“, bis ein signierter HTTPS-Endpunkt hinterlegt wird). |

---

## Projektstruktur

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── core/
│   ├── i18n/AppStrings.kt                # Deutsch & Englisch
│   ├── model/Models.kt                   # Unveränderliche Domain-Modelle
│   └── system/
│       ├── SystemTelemetryProvider.kt    # Echte Android-System-APIs
│       ├── SystemSettingsLauncher.kt     # Sichere Android-Settings-Intents
│       └── UpdateManager.kt              # UpdateSource, SHA-256 & RSA-Verifikation
├── data/
│   ├── local/
│   │   ├── Entities.kt                   # Room-Entities
│   │   ├── Daos.kt                       # Reaktive Room-DAOs
│   │   ├── LqsDatabase.kt                # Room-DB & Standardmodule
│   │   └── PreferencesStore.kt           # DataStore-Einstellungen
│   └── repository/LqsRepositories.kt     # Repository-Schicht & JSON-Backup
├── viewmodel/
│   ├── AppContainer.kt                   # Leichtgewichtige Dependency Injection
│   └── LqsMainViewModel.kt               # MVVM StateFlow-Orchestrierung
├── wallpaper/
│   └── LqsLiveWallpaperService.kt        # Akkuschonendes Canvas-Live-Wallpaper
└── ui/
    ├── theme/                            # Obsidian Dark/Light Theme, Space Grotesk / Inter / JetBrains Mono
    ├── components/LqsComponents.kt       # GlassCard, NeonRingGauge, SparklineChart, L-Logo
    ├── navigation/LqsNavigation.kt       # Adaptive NavigationBar / NavigationRail
    └── screens/                          # Dashboard, Monitor, Optimizer, Gaming, Wallpaper, Extensions, Backup, Settings
```

---

## Sicherheit & Datenschutz

- **Kein Root erforderlich**
- **Keine breiten Speicherberechtigungen** (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` werden nicht angefordert; stattdessen Android Photo Picker & SAF)
- **Kein `QUERY_ALL_PACKAGES`** (verwendet `<queries>` mit `MAIN`/`LAUNCHER`)
- **Keine Passwörter, kein Tracking, keine versteckten Hintergrundprozesse**
- **Keine privaten Signaturschlüssel im Quellcode**

---

## Build & Installation

### Debug-APK erstellen

```bash
./gradlew :app:assembleDebug
```

Die fertige Debug-APK liegt anschließend unter:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Automatisierte Tests ausführen

```bash
./gradlew :app:testDebugUnitTest
```

### Signierte Release-APK erstellen

Speichere deinen Upload-Keystore **außerhalb** des Repositories und übergebe die Zugangsdaten ausschließlich über Umgebungsvariablen:

```bash
export KEYSTORE_PATH="/pfad/zu/deinem-upload-key.jks"
export STORE_PASSWORD="***"
export KEY_PASSWORD="***"
./gradlew :app:assembleRelease
```

---

## Bekannte Android-Einschränkungen (ohne Root)

- Normale Apps dürfen **keine fremden Apps zwangsweise beenden** oder geschützte System-Flags (z. B. globale Animationsskalen) direkt beschreiben. Die App öffnet dafür die offiziellen Android-Einstellungsseiten.
- CPU-Taktfrequenzen (`/sys/devices/.../cpufreq`) oder einzelne Hardware-Sensoren sind auf manchen Geräten/Android-Versionen durch SELinux gesperrt und werden transparent als **„Nicht verfügbar“** angezeigt.
- Das Backup umfasst ausschließlich die lokalen Daten von **lqs Android Tweaks**, kein vollständiges Android-System-Backup.
- Ein Produktiv-Update-Server ist noch nicht angebunden; die Update-Schnittstelle meldet daher ehrlich **„Noch nicht verbunden“**.

---

## Weiterentwicklung

1. **Signierten Update-Server anbinden:** Eigene `UpdateSource`-Implementierung hinter `SecureUpdateSource` ergänzen und vor jedem Download SHA-256 + RSA-Signatur prüfen.
2. **Zusätzliche gebündelte Live-Wallpaper:** Neue Canvas-Renderer in `LqsLiveWallpaperService` als auswählbare Presets ergänzen.
3. **Weitere Sprachen:** Zusätzliche `AppStrings`-Instanz in `core/i18n/AppStrings.kt` registrieren.
