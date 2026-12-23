# Agenda+ for Windows 🪟🚀

**Agenda+ for Windows** is the native Windows desktop version of [Agenda+](https://github.com/EpicMemazGuy/Agenda-plus) — a modern, fast and privacy-friendly Magister school companion. It is built with **Kotlin** and **Compose Multiplatform** and keeps the look and feel of the Android app, including all themes.

[🇳🇱 Lees deze README in het Nederlands](README.nl.md)

---

## ⬇️ Download (pre-built)

Go to the [**Releases**](https://github.com/EpicMemazGuy/agendaplusforwindows/releases) page and download the latest installer:

- `*.exe` — easy installer
- `*.msi` — MSI package

The installers include a complete Java 17 runtime and the embedded Chromium browser (JCEF), so you do not need a separate Java install. App data is stored in `%APPDATA%\AgendaPlus`.

---

## ✨ Key Features

- ⚡ **10x Faster than Magister**: Direct local cache, no slow loading screens.
- 🎨 **All Themes**: Material You, Nothing OS, One UI 8.5, Windows Phone (Metro), iOS Liquid Glass and AXOLA Studio custom themes.
- 🔐 **In-App Magister Login**: The login page opens in an embedded Chromium browser inside the app window, just like the original Android app. Study pages and ELO links open in the same browser.
- 📊 **Grades & What-If Calculator**: Progress rings, target grade calculator and grade trend charts.
- 🧮 **Overgangsnorm Simulator**: Calculate your promotion chances and needed grades.
- 📝 **Homework & Tests**: Tasks, test checklists, study guides and a focus timer.
- 🗓️ **Schedule**: Day and week views, room/hour changes, KWT, custom schedule items and `.ics` export.
- 🚌 **Live OV Bus Times & Commute**: Real-time Dutch bus data (OVapi), rain alerts and smart commute modes.
- 📴 **Offline Mode**: Your schedule, grades and homework stay available without internet.
- 🔒 **Privacy-First**: Log in directly with your own Magister school environment. No external intermediate servers.
- 🖥️ **Desktop UI**: Sidebar navigation, multi-column card layouts and a resizable window (default 1280×760).

---

## 🛠️ Automatic Building & Releases on GitHub

The file `.github/workflows/release.yml` contains a complete **GitHub Actions workflow**. When you push this repository to GitHub, you can build a ready-to-use `.exe` and `.msi` installer with one click or a tag and publish it on your GitHub Releases page.

### Option 1: Automatically via a Git Tag (Recommended)

Run these commands in your terminal:
```bash
git tag v1.0.0
git push origin v1.0.0
```
GitHub Actions starts directly:
1. The Windows project is compiled with JDK 17 and Gradle.
2. `packageExe` and `packageMsi` create the installers (`AgendaPlus-v1.0.0.exe` and `AgendaPlus-v1.0.0.msi`), including Java and the embedded browser.
3. A **GitHub Release** is created automatically under the **Releases** tab with the downloadable installers.

---

### Option 2: Manually via the GitHub Web Interface

1. Go to your repository on [GitHub](https://github.com).
2. Click the **Actions** tab at the top.
3. Select the workflow **Build & Release Windows Installers** in the left menu.
4. Click the **Run workflow** button.
5. Fill in the fields:
   - **Versietag** — for example `v1.0.0` or `v1.0.0-beta`
   - **Release naam** — optional custom name for the release and the installer files
   - **New Features** — new features for the release notes (separate with `;`, `|` or a new line)
   - **Release notes** — optional short text at the top of the release
   - **Pre-Release** — check this for a pre-release, uncheck it for a stable release
6. Click **Run workflow**. After a few minutes your release is ready under **Releases**!

---

### Option 3: Create a Release in the GitHub UI

1. Go to your repository on GitHub.
2. Click **Releases** -> **Draft a new release**.
3. Choose or create a tag (for example type `v1.0.0` and click *Create new tag: v1.0.0 on publish*).
4. Fill in a title and description.
5. Click **Publish release**.
6. The GitHub Action is triggered by the tag and automatically adds `AgendaPlus-v1.0.0.exe` and `AgendaPlus-v1.0.0.msi` to the release!

---

## 💻 Local Building

Do you want to build the app locally on your own PC?
```bash
# Run the app (development)
./gradlew run

# Build the Windows installers
./gradlew packageExe packageMsi
```
The generated installers are located after building in:
`app/build/compose/binaries/main/exe/Agenda+-<version>.exe` and `app/build/compose/binaries/main/msi/Agenda+-<version>.msi`

---

## 📁 Project Structure
- `app/`: The full Windows desktop application in Kotlin and Compose Multiplatform.
- `app/src/main/kotlin/com/example/desktop/`: Embedded Chromium browser (JCEF), single instance, deep links (`agendaplus://` and `m6loapp://`) and desktop helpers.
- `.github/workflows/`: Automated CI/CD and release pipeline.
- `gradle/libs.versions.toml`: Library and version definitions.

---

## 🔗 Related
- Android app: [EpicMemazGuy/Agenda-plus](https://github.com/EpicMemazGuy/Agenda-plus)
