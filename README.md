<div align="center">
  <img src="screenshots/banner.png" alt="One Store Banner" width="520" />
  <h1>One Store</h1>
  <p>
    <strong>An open-source, 10-foot Android TV &amp; Google TV client combining Google Play, GitHub TV releases, and F-Droid TV apps in a clean Leanback UI.</strong>
  </p>
  <p>
    <img src="https://img.shields.io/badge/Platform-Android%20TV%20%2F%20Google%20TV-3DDC84?style=flat-square&logo=android" alt="Android TV" />
    <img src="https://img.shields.io/badge/Min%20SDK-23%20(Android%206.0%2B)-blue?style=flat-square" alt="Min SDK 23" />
    <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Installer-Shizuku%20%7C%20Session-orange?style=flat-square" alt="Shizuku" />
    <img src="https://img.shields.io/badge/License-GPL--3.0-purple?style=flat-square" alt="GPL-3.0" />
    <a href="https://github.com/ArchFinder/Aurora-TV/releases/latest"><img src="https://img.shields.io/github/v/release/ArchFinder/Aurora-TV?style=flat-square&color=brightgreen" alt="Latest Release" /></a>
  </p>
</div>

---

One Store adapts [Aurora Store](https://gitlab.com/AuroraOSS/AuroraStore) for televisions and set-top boxes with a dark 10-foot Jetpack Compose layout inspired by the **Google Play Store TV** interface. Browse and install apps from **Google Play**, **GitHub Releases**, and **F-Droid** using a standard TV remote, with switchable app themes, silent **Shizuku** installation, and Android TV device spoofing built in.

> **Disclaimer:** One Store does not host, own, license, or distribute Google Play apps. Play Store listings and downloads are accessed directly from Google's servers, while GitHub and F-Droid apps are fetched from their respective public repositories. One Store is not affiliated with Google LLC.

---

## Features

- **10-Foot Play Store-Inspired TV Interface**
  - Minimalist top bar with expandable focus pills (`Search`, `Apps`, `Games`, `FOSS`, `Account`) and clean 16:9 landscape app banners that zoom smoothly with ambient glow and metadata on D-pad focus.
  - Dedicated **FOSS** tab displaying open-source Android TV apps sorted into category rows (`Launcher`, `Keyboard`, `App Store`, `Media Player`, streaming, utilities, and more) following [Awesome-Android-TV-FOSS-Apps](https://github.com/Generator/Awesome-Android-TV-FOSS-Apps).
  - Full-screen TV search (`Popular apps` rail + 4-column banner results), rich App Details pages, two-column **Account Hub** (`Updates`, `Downloads`, `On this device`, `Settings`), and 4-column `On this device` app management.
- **Customizable Look & Styles**
  - Switch between themes under **Settings → Customization → Styles** — explore them for a hidden surprise!
- **Multi-Source App Catalogs**
  - **Google Play Store:** Anonymous token dispenser or personal Google account login, curated Essential OTT & TV rails, categories, ratings, changelogs, and updates.
  - **GitHub TV Apps:** Bundled catalog (`github_catalog.json`) of 135+ actively maintained Android TV apps sourced from [`topics/android-tv-apps`](https://github.com/topics/android-tv-apps) and [`Awesome-Android-TV-FOSS-Apps`](https://github.com/Generator/Awesome-Android-TV-FOSS-Apps) (filtered to exclude archived, stopped, mobile-only, and >6-month stale releases), with SHA-256 verification, 16:9 TV banners, and direct APK installs/updates.
  - **F-Droid TV Apps:** Curated actively maintained TV-ready & FOSS F-Droid catalog with 16:9 TV banners and ABI-aware APK selection.
  - **GitHub Auth Key:** Optional Personal Access Token option in **Account → Settings → GitHub Auth Key** (and Account Manager) to raise the GitHub API rate limit from 60 to 5,000 requests/hour when refreshing releases.
- **Unified My Apps & Games**
  - Lists installed **Google Play**, **GitHub**, **F-Droid**, and sideloaded APKs side-by-side with local icons, APK sizes, update dates, sorting/filtering, and direct **Open** / **Uninstall** actions.
- **Automatic Shizuku Setup**
  - Detects Shizuku on first launch and, once permission is granted, automatically configures install/storage/background permissions and switches the active installer to **Shizuku** for unattended installs and updates.
- **Android TV Device Spoofing**
  - Trimmed to Android TV profiles only—defaults to **Xiaomi Mi Box 3 (Android TV)** and also includes a custom **Xiaomi MiTV-MOOQ3 (Android TV)** profile (Android 10 / API 29, `armeabi-v7a`) alongside support for importing custom `.properties` device configs.
- **Privacy Tools**
  - Built-in [Exodus Privacy](https://exodus-privacy.eu.org/) tracker breakdown, [Plexus](https://plexus.techlore.tech/) microG/de-Googled compatibility data, and update blacklisting.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <img src="screenshots/home.png" alt="One Store Home" width="100%" /><br />
      <sub><strong>Apps Home</strong> — One Store top bar &amp; 16:9 TV banners</sub>
    </td>
    <td align="center" width="50%">
      <img src="screenshots/catalogs.png" alt="Multi-Source Rails" width="100%" /><br />
      <sub><strong>Multi-Source Rails</strong> — Play, GitHub &amp; F-Droid TV catalogs</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="screenshots/apps.png" alt="Games Tab" width="100%" /><br />
      <sub><strong>Games Tab</strong> — Curated Android TV &amp; controller games</sub>
    </td>
    <td align="center" width="50%">
      <img src="screenshots/details.png" alt="App Details" width="100%" /><br />
      <sub><strong>App Details</strong> — Hero metadata, screenshots &amp; changelog</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="screenshots/search.png" alt="TV Search" width="100%" /><br />
      <sub><strong>Search</strong> — Pill search bar &amp; Popular apps rail</sub>
    </td>
    <td align="center" width="50%">
      <img src="screenshots/installed.png" alt="On This Device" width="100%" /><br />
      <sub><strong>On this device</strong> — 4-column Play, GitHub &amp; sideloaded grid</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="screenshots/more.png" alt="Account Hub" width="100%" /><br />
      <sub><strong>Account Hub</strong> — Two-column updates, downloads &amp; settings hub</sub>
    </td>
    <td align="center" width="50%">
      <img src="screenshots/spoof.png" alt="Spoof Manager" width="100%" /><br />
      <sub><strong>Spoof Manager</strong> — Android TV device profiles</sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="screenshots/foss.png" alt="FOSS Tab" width="60%" /><br />
      <sub><strong>FOSS Tab</strong> — Open-source TV apps sorted by category</sub>
    </td>
  </tr>
</table>

---

## Device Spoof Profiles

One Store removes mobile phone/tablet spoof configs and ships two Android TV profiles under [`app/src/main/assets/spoof`](app/src/main/assets/spoof):

| Profile Name | File | Android / API | ABIs | Default |
| :--- | :--- | :--- | :--- | :---: |
| **Xiaomi Mi Box 3 (Android TV)** | [`mibox3.properties`](app/src/main/assets/spoof/mibox3.properties) | Android 9 (API 28) | `armeabi-v7a, armeabi` | Yes |
| **Xiaomi MiTV-MOOQ3 (Android TV)** | [`mitv_mooq3.properties`](app/src/main/assets/spoof/mitv_mooq3.properties) | Android 10 (API 29) | `armeabi-v7a, armeabi` | — |

You can import additional `.properties` profiles at runtime from **More → Spoof manager**.

---

## Download

Download the latest signed release APK from [**GitHub Releases**](https://github.com/ArchFinder/Aurora-TV/releases/latest) (`One-Store-*.apk` or `Aurora-TV-*.apk`, package ID `com.auroratv.store`), then install it directly on Android TV / Google TV or via ADB:

```bash
adb install -r One-Store-*.apk
```

---

## Building from Source

### Prerequisites

- **JDK 21**
- **Android SDK** (Compile SDK 37 / Target SDK 37 / Min SDK 23)
- Local `sdk.dir` set in `local.properties` or via `ANDROID_HOME`

### Build Commands

```bash
# Clone the repository
git clone https://github.com/ArchFinder/Aurora-TV.git
cd Aurora-TV

# Build debug APK (applicationId: com.auroratv.store.debug)
./gradlew assembleVanillaDebug

# Build signed, R8-minified release APK (applicationId: com.auroratv.store)
./gradlew assembleVanillaRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleVanillaDebug
.\gradlew.bat assembleVanillaRelease
```

> **Note:** Release builds use `signing.properties` if present in `app/`, and fall back to the included AOSP test key (`app/testkey.jks`) otherwise. For public distribution, provide your own signing keystore in `app/signing.properties`.

### Install via ADB

```bash
adb install -r app/build/outputs/apk/vanilla/release/app-vanilla-release.apk
```

---

## Permissions

- `INTERNET` / `ACCESS_NETWORK_STATE` — Fetch Play, GitHub, and F-Droid metadata and APKs.
- `QUERY_ALL_PACKAGES` — Detect installed Play, GitHub, F-Droid, and sideloaded apps for updates and **My apps & games**.
- `REQUEST_INSTALL_PACKAGES` / `REQUEST_DELETE_PACKAGES` — Install, update, and uninstall apps.
- `ENFORCE_UPDATE_OWNERSHIP` / `UPDATE_PACKAGES_WITHOUT_USER_ACTION` — Silent updates on supported installers.
- `MANAGE_EXTERNAL_STORAGE` / `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` — OBB and APK download handling.
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` / `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — Reliable background downloads and updates.
- `rikka.shizuku.permission.API_V23` — Optional Shizuku integration for automated permission setup and silent installs.

---

## Repository Layout

```text
Aurora-TV/
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   ├── github_catalog.json       # Curated GitHub TV app catalog
│   │   │   └── spoof/                    # Android TV spoof .properties configs
│   │   ├── java/com/aurora/store/
│   │   │   ├── compose/ui/tv/            # Play Store-inspired TV screens & components
│   │   │   ├── data/                     # Play, GitHub, F-Droid repos & Shizuku setup
│   │   │   └── viewmodel/                # ViewModels for TV discovery, search & installed
│   │   └── res/                          # Leanback banner, launcher icons & strings
│   └── build.gradle.kts                  # Application ID (com.auroratv.store) & build config
├── screenshots/                          # TV screenshots featured in this README
├── README.md
└── LICENSE
```

---

## Credits & License

- Built on **[Aurora Store](https://gitlab.com/AuroraOSS/AuroraStore)** by Rahul Kumar Patel and contributors.
- TV layout inspired by the **Google Play Store TV** interface, with bundled **GitHub Releases** and **F-Droid** TV app catalogs.
- Licensed under the **GNU General Public License v3.0 (GPL-3.0-or-later)** — see [LICENSE](LICENSE) for details.
