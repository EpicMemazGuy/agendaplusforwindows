# Agenda+ voor Windows 🪟🚀

**Agenda+ voor Windows** is de native Windows-desktopversie van [Agenda+](https://github.com/EpicMemazGuy/Agenda-plus) — een moderne, snelle en privacyvriendelijke Magister-app voor scholieren. De app is gebouwd met **Kotlin** en **Compose Multiplatform** en houdt het uiterlijk en gevoel van de Android-app, inclusief alle thema's.

---

## ⬇️ Downloaden (kant-en-klaar)

Ga naar de [**Releases**](https://github.com/EpicMemazGuy/agendaplusforwindows/releases)-pagina en download de nieuwste installer:

- `*.exe` — makkelijke installer
- `*.msi` — MSI-pakket

De installers bevatten een complete Java 17-runtime en de ingebouwde Chromium-browser (JCEF). Je hebt dus geen aparte Java-installatie nodig. App-gegevens worden opgeslagen in `%APPDATA%\AgendaPlus`.

---

## ✨ Belangrijkste functies

- ⚡ **10x sneller dan Magister**: Directe lokale cache, geen trage laadschermen.
- 🎨 **Alle thema's**: Material You, Nothing OS, One UI 8.5, Windows Phone (Metro), iOS Liquid Glass en AXOLA Studio-thema's op maat.
- 🔐 **In-app Magister-login**: De loginpagina opent in een ingebouwde Chromium-browser in het app-venster, net als in de originele Android-app. Studiewijzers en ELO-links openen in dezelfde browser.
- 📊 **Cijfers & what-if-calculator**: Voortgangsringen, streefcijfer-calculator en cijfer-trendgrafieken.
- 🧮 **Overgangsnorm-simulator**: Bereken je overgangskansen en benodigde cijfers.
- 📝 **Huiswerk & toetsen**: Taken, toetschecklists, studiewijzers en een focustimer.
- 🗓️ **Rooster**: Dag- en weekweergave, lokaal-/uurwijzigingen, KWT, eigen roosteritems en `.ics`-export.
- 🚌 **Live OV-bustijden & reisadvies**: Realtime Nederlandse busdata (OVapi), regenmeldingen en slimme reismodi.
- 📴 **Offline modus**: Je rooster, cijfers en huiswerk blijven beschikbaar zonder internet.
- 🔒 **Privacy voorop**: Log direct in bij je eigen Magister-schoolomgeving. Geen externe tussenservers.
- 🖥️ **Desktop-interface**: Zijbalknavigatie, kaarten in meerdere kolommen en een schaalbaar venster (standaard 1280×760).

---

## 🛠️ Automatisch bouwen & releases op GitHub

Het bestand `.github/workflows/release.yml` bevat een complete **GitHub Actions-workflow**. Wanneer je deze repository naar GitHub pusht, kun je met één klik of tag een kant-en-klare `.exe`- en `.msi`-installer bouwen en op je GitHub Releases-pagina publiceren.

### Optie 1: Automatisch via een git-tag (aanbevolen)

Voer deze commando's uit in je terminal:
```bash
git tag v1.0.0
git push origin v1.0.0
```
GitHub Actions start direct:
1. Het Windows-project wordt gecompileerd met JDK 17 en Gradle.
2. `packageExe` en `packageMsi` maken de installers (`AgendaPlus-v1.0.0.exe` en `AgendaPlus-v1.0.0.msi`), inclusief Java en de ingebouwde browser.
3. Er wordt automatisch een **GitHub Release** aangemaakt onder het tabblad **Releases** met de downloadbare installers.

---

### Optie 2: Handmatig via de GitHub-webinterface

1. Ga naar je repository op [GitHub](https://github.com).
2. Klik bovenaan op het tabblad **Actions**.
3. Selecteer in het linkermenu de workflow **Windows-installers bouwen en publiceren**.
4. Klik op de knop **Run workflow**.
5. Vul de velden in:
   - **Versietag** — bijvoorbeeld `v1.0.0` of `v1.0.0-beta`
   - **Release-naam** — optionele eigen naam voor de release en de installerbestanden
   - **Nieuwe functies** — nieuwe functies voor de release-opmerkingen (scheid met `;`, `|` of een nieuwe regel)
   - **Release-opmerkingen** — optionele korte tekst bovenaan de release
   - **Pre-release** — vink dit aan voor een pre-release, vink het uit voor een stabiele release
6. Klik op **Run workflow**. Na een paar minuten staat je release klaar onder **Releases**!

---

### Optie 3: Een release aanmaken in de GitHub-interface

1. Ga naar je repository op GitHub.
2. Klik op **Releases** -> **Draft a new release**.
3. Kies een tag of maak een nieuwe aan (typ bijvoorbeeld `v1.0.0` en klik op *Create new tag: v1.0.0 on publish*).
4. Vul een titel en beschrijving in.
5. Klik op **Publish release**.
6. De GitHub Action wordt geactiveerd door de tag en voegt automatisch `AgendaPlus-v1.0.0.exe` en `AgendaPlus-v1.0.0.msi` toe aan de release!

---

## 💻 Lokaal bouwen

Wil je de app lokaal op je eigen pc bouwen?
```bash
# De app draaien (ontwikkeling)
./gradlew run

# De Windows-installers bouwen
./gradlew packageExe packageMsi
```
De gegenereerde installers staan na het bouwen in:
`app/build/compose/binaries/main/exe/Agenda+-<versie>.exe` en `app/build/compose/binaries/main/msi/Agenda+-<versie>.msi`

---

## 📁 Projectstructuur
- `app/`: De volledige Windows-desktopapplicatie in Kotlin en Compose Multiplatform.
- `app/src/main/kotlin/com/example/desktop/`: Ingebouwde Chromium-browser (JCEF), single instance, deep links (`agendaplus://` en `m6loapp://`) en desktop-hulpfuncties.
- `.github/workflows/`: Geautomatiseerde CI/CD en release-pipeline.
- `gradle/libs.versions.toml`: Bibliotheek- en versiedefinities.

---

## 🔗 Gerelateerd
- Android-app: [EpicMemazGuy/Agenda-plus](https://github.com/EpicMemazGuy/Agenda-plus)
