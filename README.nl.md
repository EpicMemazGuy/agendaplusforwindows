# Agenda+ voor Windows 🪟🚀

**Agenda+ voor Windows** is de native Windows-desktopversie van [Agenda+](https://github.com/EpicMemazGuy/Agenda-plus) — een moderne, razendsnelle en privacy-vriendelijke Magister-app voor scholieren. De app is gebouwd met **Kotlin** en **Compose Multiplatform** en houdt de look & feel van de Android-app, inclusief alle thema's.

Deze README staat ook in [README.md](README.md).

---

## ⬇️ Downloaden (kant-en-klaar)

Ga naar de [**Releases**](https://github.com/EpicMemazGuy/agendaplusforwindows/releases)-pagina en download de nieuwste installer:

- `*.exe` — makkelijke installer
- `*.msi` — MSI-pakket

De installers bevatten een complete Java 17 runtime en de ingebouwde Chromium-browser (JCEF). Je hoeft dus geen aparte Java-installatie te doen. App-gegevens worden opgeslagen in `%APPDATA%\AgendaPlus`.

---

## ✨ Belangrijkste Functies

- ⚡ **10x Sneller dan Magister**: Directe lokale cache, geen trage laadwieltjes.
- 🎨 **Alle Thema's**: Material You, Nothing OS, One UI 8.5, Windows Phone (Metro), iOS Liquid Glass en AXOLA Studio custom thema's.
- 🔐 **In-App Magister Login**: De loginpagina opent in een ingebouwde Chromium-browser in het app-venster, net als in de originele Android-app. Studiewijzers en ELO-links openen in dezelfde browser.
- 📊 **Cijfers & What-If Calculator**: Voortgangsringen, streefcijfer-rekenmachine en cijfer-trendgrafieken.
- 🧮 **Overgangsnorm Simulator**: Bereken je slaagkansen en benodigde cijfers.
- 📝 **Huiswerk & Toetsen**: Taken, toetschecklists, studiewijzers en een focustimer.
- 🗓️ **Rooster**: Dag- en weekweergave, wijzigingen, KWT, eigen roosteritems en `.ics`-export.
- 🚌 **Live OV Bustijden & Woon-werkverkeer**: Realtime Nederlandse busdata (OVapi), regenmeldingen en slimme vervoersmodi.
- 📴 **100% Offline-modus**: Je rooster, cijfers en huiswerk blijven altijd beschikbaar zonder internet.
- 🔒 **Privacy-First**: Direct inloggen via je eigen Magister-schoolomgeving. Geen externe tussenliggende servers.
- 🖥️ **Desktop-UI**: Zijbalknavigatie, kaarten in meerdere kolommen en een aanpasbaar venster (standaard 1280×760).

---

## 🛠️ Automatisch Bouwen & Releases op GitHub

In de map `.github/workflows/release.yml` is een complete **GitHub Actions workflow** geconfigureerd. Zodra je deze repository naar GitHub pusht, kun je met één klik of tag een kant-en-klare `.exe` en `.msi` installer laten bouwen en publiceren op je GitHub Releases-pagina!

### Optie 1: Automatisch via een Git Tag (Aanbevolen)

Voer in je terminal de volgende commando's uit:
```bash
git tag v1.0.0
git push origin v1.0.0
```
GitHub Actions start direct:
1. Het Windows-project wordt gecompileerd met JDK 17 en Gradle.
2. `packageExe` en `packageMsi` maken de installers (`AgendaPlus-v1.0.0.exe` en `AgendaPlus-v1.0.0.msi`), inclusief Java en de ingebouwde browser.
3. Er wordt automatisch een **GitHub Release** aangemaakt onder de tab **Releases** met de downloadbare installers!

---

### Optie 2: Handmatig via de GitHub Webinterface

1. Ga naar je repository op [GitHub](https://github.com).
2. Klik op het tabblad **Actions** bovenaan.
3. Selecteer in het linkermenu de workflow **Windows-installers bouwen en publiceren**.
4. Klik op de knop **Run workflow**.
5. Vul de velden in:
   - **Versietag** — bijv. `v1.0.0` of `v1.0.0-beta`
   - **Release naam** — optionele eigen naam voor de release en de installer-bestanden
   - **Nieuwe functies** — nieuwe functies voor de release-opmerkingen (scheid met `;`, `|` of een nieuwe regel)
   - **Release-opmerkingen** — optionele korte toelichting bovenaan de release
   - **Pre-release** — vink aan voor een pre-release, vink uit voor een stabiele release
6. Klik op **Run workflow**. Na een paar minuten staat je release klaar onder **Releases**!

---

### Optie 3: Release aanmaken in de GitHub UI

1. Ga naar je repository op GitHub.
2. Klik rechts op **Releases** -> **Draft a new release**.
3. Kies een tag (bijv. typ `v1.0.0` en klik op *Create new tag: v1.0.0 on publish*).
4. Vul een titel en beschrijving in.
5. Klik op **Publish release**.
6. De GitHub Action wordt getriggerd door de tag en voegt automatisch `AgendaPlus-v1.0.0.exe` en `AgendaPlus-v1.0.0.msi` toe aan de release!

---

## 💻 Lokaal Bouwen

Wil je de app lokaal op je eigen computer bouwen?
```bash
# App starten (ontwikkeling)
./gradlew run

# Windows installers bouwen
./gradlew packageExe packageMsi
```
De gegenereerde installers bevinden zich na het bouwen in:
`app/build/compose/binaries/main/exe/Agenda+-<versie>.exe` en `app/build/compose/binaries/main/msi/Agenda+-<versie>.msi`

---

## 📁 Projectstructuur
- `app/`: De volledige Windows-desktopapplicatie in Kotlin en Compose Multiplatform.
- `app/src/main/kotlin/com/example/desktop/`: Ingebouwde Chromium-browser (JCEF), single instance, deep links (`agendaplus://` en `m6loapp://`) en desktop-helpers.
- `.github/workflows/`: Geautomatiseerde CI/CD en release pipeline.
- `gradle/libs.versions.toml`: Bibliotheek- en versiedefinities.

---

## 🔗 Gerelateerd
- Android-app: [EpicMemazGuy/Agenda-plus](https://github.com/EpicMemazGuy/Agenda-plus)
