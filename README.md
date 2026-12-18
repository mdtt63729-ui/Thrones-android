# PICS — Android wallpaper & video app

Kotlin + Jetpack Compose + Material 3 app for browsing Pinterest wallpapers,
images and videos with its own home feed, in-app viewer and settings screen.
Saved files land in `Downloads/PinterestGrab`.

## Build

Release APKs are built by GitHub Actions (`.github/workflows/android.yml`) and
attached to each run as the `PICS-release-apk` artifact.

Signing comes from repository secrets:

| Secret | Meaning |
|---|---|
| `KEYSTORE_B64` | base64 of the release `.jks` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias (`pinterestgrab`) |
| `KEY_PASSWORD` | key password |

Locally:

```bash
gradle assembleRelease    # needs keystore.properties next to settings.gradle.kts
```

## Structure

```
app/src/main/java/com/smith/pinterestgrab/
├── data/        engine: PinRepository, PinterestParser, Downloader, Pin (unchanged since 1.0)
├── vm/          MainViewModel — feed, search, downloads, settings
├── prefs/       AppSettings + SettingsStore
├── history/     download history + MediaStore lookup
└── ui/          App, Discover, Search, Downloads, Settings, Viewer, Components, theme
```

Requirements: JDK 17, Android SDK 36 (platform + build-tools 36.0.0), Gradle 8.13.

## Note

Personal use only. Pinterest's terms restrict automated access and re-hosting of
media; images remain the property of their uploaders.

## Plugin Tester module (`plugintester`)

A second app in this repo: paste a Nuvio-style plugin repository manifest URL,
see every plugin it declares, and test whether each one really works — live
logs, HTTP range checks and a play button per working plugin.

```bash
gradle :plugintester:assembleRelease   # signed with the same keystore.properties
```

The release APK is uploaded as the `plugin-tester-release-apk` artifact by
`.github/workflows/android.yml`. It uses the same signing secrets as the main app.
