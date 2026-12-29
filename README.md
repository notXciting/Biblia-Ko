<div align="center">

# Biblia Ko

**An offline Tagalog & English Bible for Android: fast, clean, and built for daily reading.**

[![Download the latest APK](https://img.shields.io/badge/Download-Latest%20APK-2E7D32?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest)

![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Offline](https://img.shields.io/badge/Internet-not%20required-555555)

</div>

<p align="center">
  <img src="docs/screenshots/reader.png" width="200" alt="Reader with a highlight, a note and Listen reading aloud">
  <img src="docs/screenshots/search.png" width="200" alt="Full-text search for pag-ibig">
  <img src="docs/screenshots/verse-actions.png" width="200" alt="Verse panel: highlight, copy, share, compare, note">
  <img src="docs/screenshots/compare.png" width="200" alt="Compare a passage across versions">
</p>

Biblia Ko works **completely offline**. It needs no account and no internet, and asks for **no permissions by default** (no internet, storage, location, and so on). The only optional exception is the daily Verse of the Day reminder, which needs Android's notification permission on Android 13+. It bundles eleven translations (two Tagalog, nine English), searches across the whole Bible quickly, opens any verse instantly, and can **read the Bible aloud** in Tagalog or English using your phone's built-in offline voices.

> **New in 5.2.0:** **Verse card (Larawan)** — turn any verse into a picture to share or save: eight themes, four layouts, 1:1, 4:5, 9:16 and 16:9 sizes, seven reading fonts, four text sizes (Small, Medium, Large, Extra large) and five textures; the reference and Bible version are never cut off, at any layout or aspect ratio. **All references (Lahat)** — browse every cross-reference offline, sorted by top votes or canon order and filtered by testament, source book and minimum votes. Everything now fits at large text and app sizes, each highlight colour has its own symbol, and the **Verse of the Day widgets** get a new adaptive 2×2 and 4×2 design.

## Features

### Reading
- **Eleven Bible versions** in Tagalog and English, switchable at any time. The reader **stays on the verse you are reading** when you switch.
- **Load only the Bibles you use.** The version picker lists your loaded Bibles for one-tap switching; **Manage Bibles** shows all eleven with their size, so you can load or remove any of them (about 8 MB each). Highlights and notes are never affected.
- **Swipe between chapters**, or use the reading bar at the bottom (previous/next chapter, My Study, Verse of the Day, Listen), which slides away while you read. Choose compact, normal or large bars in Settings. Your place is remembered between sessions.
- **The book and verse always fit** in the top bar: on small screens or large text sizes it switches to the short book name (e.g. *1 Tes 4:16*).
- **Everything fits at large text sizes:** version badges, the reader bars, selection rows and the verse-panel actions grow with your phone's display size and the app-size setting instead of clipping.
- **Combined verses are labelled as ranges.** Where a translation merges verses (common in the Tagalog versions), the reader shows e.g. Ruth 1:**1-2**. References, highlights, Compare and Listen all use the full range.
- **Two verse layouts:** a flowing *Paragraph* or *Verse by verse*, each verse on its own line.
- **Seven reading fonts:** Merriweather (default), Lora, EB Garamond, Noto Sans, Atkinson Hyperlegible, OpenDyslexic, or your phone's serif font. Your choice is used for Bible text, headings, notes, highlights and search results. All of them work offline.
- Adjustable **font size** and **line spacing**. One live preview in Settings shows your font, size, spacing and verse layout together.

### Verse of the Day
- Open **Talata ng Araw** from the reading bar for one verse each day, taken from the Bible you are reading. The page, the notification and the home-screen widgets all show the same verse for the day.
- **Browse past days** with the arrows beside the date; the date and verse update. Tap the heart to save or remove the verse (it is stored as a highlight and also appears in **My Study → Highlights**). The color dot beside it shows the current highlight color and opens the five-color picker; the reader and this page stay in sync.
- **Two home-screen widgets:** 2×2 and 4×2, in light and dark, following the app's theme and accent. Each adapts to its real size and your font scale: the 2×2 is a centred card, the 4×2 an editorial card with an accent rail and the reference in a pill beside the title, and on small or large-text footprints the header is dropped so the verse and reference always fit. They refresh around midnight and whenever you open the app. Choose **Follow app**, **Dark** or **Transparent** under Settings → Appearance → Widget theme. Tap a widget to open the Verse of the Day page.
- **Optional daily reminder:** choose a time and get one notification a day. It is off by default; on Android 13+ the app asks for the notification permission only when you turn it on. The notification expands to the full verse and has **Share**, **Copy** and **Open** actions. It works offline.
- **Open in Bible** is the wide primary button, with icon-only **Copy** and **Share** buttons beside it. Copy and Share use the verse in quotes followed by the reference and version on its own line, e.g. *“…”* then *1 Corinto 16:14 · MBB12*.

### Listen (read aloud, offline)
- Tap the **headphones** button to have the Bible read aloud, verse by verse, using your phone's own text-to-speech. It works **without internet**: only installed, offline voices are ever used.
- The **voice follows the Bible version**: Tagalog versions are read in Filipino (fil-PH), English versions in English (en-US). Switching versions while listening continues from the same verse in the new voice.
- The verse being read is **highlighted and scrolled into view**. By default, reading continues into the next chapter and book. Empty verses are skipped.
- **Choose what you hear before the text:** *Text only*, *Verse numbers*, *Guided* (default), *Full reference* or *Custom*. Guided starts with "John, chapter 3, verse 16", then says "17", "18"… and announces each new chapter. *Custom* lets you choose what is said at the start, at each new chapter and before each verse. Settings shows the exact words and can play a sample.
- **Natural wording in the Bible's language:** "Unang Samuel" or "First Samuel", "Awit 23" or "Psalm 23".
- **Sleep timer:** after 15, 30, 45 or 60 minutes, it finishes the current verse, then pauses.
- **Choose where to stop:** keep going, pause at the end of the chapter or book, or repeat the chapter. After a pause from the timer or a stopping point, **Resume** continues with the next verse or chapter.
- A floating player has **previous/next verse, play/pause and stop**. Tap its text for quick settings: speed, sleep timer, where to stop and announcements. Reading pauses when headphones are unplugged or a call comes in, and resumes after the call.
- **Settings → Listen:** speed (0.75×–1.5×), pitch, a voice picker per language (offline voices only), announcements, where to stop, a **Test voice** button, and a **Voice status** row per language: *Installed offline*, *Needs download* or *Engine missing*.
- If a voice is missing, a guided dialog (in Filipino) explains how to install it, with buttons that open the voice installer and the phone's Text-to-speech settings. Other languages keep working.
- Listen works best with the app open and the screen on. Android may stop it when the screen is off or you leave the app.

### Search & navigation
- **Type a reference and jump straight to it:** `juan 3:16`, `john 3:16`, `1 cor 13`, `awit 23`. The verse is scrolled into view and briefly highlighted.
- **Full-text search** across the Bible, accent- and case-insensitive, with matches highlighted in each result. Exact phrases are listed first, and hyphenated Tagalog words are found however you type them: *pag-ibig*, *pag ibig* or *pagibig*.
- **Book filters** grouped by Old Testament, New Testament and themes: Law, Gospels, Paul's Letters, Prophecy, Prison Letters, One-Chapter Books, and more.
- Browse books → chapters → verses as a **list or a grid**.

### Verse tools
Tap any verse to open the verse panel:
- **Highlight** in five colours — each colour has its own symbol (sun, leaf, drop, heart, sparkle) and spoken colour name. Highlights are saved per verse and show in every translation.
- **Copy** or **Share** with a formatted reference, e.g. *"…" – Juan 3:16-17 (MBB12)*.
- **Compare** the selected verses side by side in every Bible you have loaded.
- **Cross-references:** the verse panel lists up to 10 related passages for the selected verse, with their text in the Bible you are reading. Tap one to jump to it. Works offline in every version, including verses that a translation combines (e.g. Ruth 1:1-2).
- **All references (Lahat):** a link in the panel's cross-references header opens the full references browser: every cross-reference in the OpenBible.info set, sorted by top votes or canon order, filtered by testament, source book and minimum votes. Opened from a verse, it starts filtered to that verse and loads 100 more rows as you scroll.
- **Verse card (Larawan):** turn the selected verses into a picture to share or save. Eight themes, four layouts (centred, top left, framed, quote marks / *sipi*), 1:1, 4:5, 9:16 and 16:9 sizes, all seven reading fonts, four text sizes (Small, Medium, Large, Extra large) and five textures; the reference and Bible version are drawn on the card and the version can be hidden. The verse always auto-fits so the reference and version are never cut off, at any aspect ratio or layout. **Share** opens the share sheet, **Save image** writes a PNG to *Pictures/BibliaKo* on Android 10+ (below 10 it opens the folder picker) with no storage permission. Your last-used card style is remembered and included in backups.
- **Notes:** write a personal note, prayer or reflection on one or more verses. A small note icon marks noted verses in the reader; tap it to read or edit the note. Notes **save automatically as you type**, so pressing Back doesn't lose your text; **Cancel** undoes your changes. Like highlights, notes show in every translation.
- **My Study (Aking Pag-aaral):** one place for everything you've marked. The **Notes** tab lists your notes (edit, share, jump to the verse). The **Highlights** tab lists your highlighted passages, with consecutive verses grouped and shown in the Bible you're reading. You can filter them by colour, change their colour, add a note, share them or remove them. Search and sort (newest or Bible order) work in both tabs.

### Personalisation
- **Eight themes:** System, Light, Sepia, **Paper** (a printed-Bible page: white paper on a desk, red verse numbers, evenly broken lines, optional paper grain), Sage, Dark, Slate, and Midnight (true black for OLED screens).
- **Ten accent colours.** Each has a tone tuned separately for light and dark themes, and every combination is unit-tested for WCAG text contrast, including on top of highlights.
- **App language:** Tagalog, English, or *Follow the Bible*, which uses Tagalog for Tagalog versions and English for English ones. Book names follow the selected Bible's language.
- **App size:** make the whole app bigger or smaller (80%–130%), independent of the phone's display-size setting.
- **Three home-screen icons** to choose from: Sunrise, Night and Sky.
- **Organised Settings:** a short menu (Reading, Appearance, Listen, App, Backup and transfer, About) that summarises each page.

### Backup & transfer
- **Export** your settings, highlights and notes to a file (Downloads, Google Drive, …) and **import** it on another phone. Importing never deletes notes or highlights: it adds them, and a highlight is replaced only by a newer one. If the file includes settings, they replace your current ones. Importing the same file twice doesn't create duplicates. No storage permission is needed.
- **Automatic backup** (off by default) to a folder you choose: when something changes, daily, weekly or monthly. It checks when you open or leave the app and skips the backup if nothing changed. It keeps the newest 1, 3 or 5 automatic backups and deletes an old one only after the new one is saved and checked.
- **See backup problems:** Settings shows the last backup and warns you if the folder can't be used. You can also back up at any time with **Back up now**.
- **Restore from a list** of the backups in your folder, with their dates and note and highlight counts. Manual exports appear too if their names still start with `BibliaKo-`. Restoring works like importing.
- **Undo the last import or restore** that changed something. Notes and highlights you added or edited afterwards stay. If it included settings, they all go back to how they were before, including any you changed later.

Backups saved only on your phone won't help if it is lost, so keep a copy somewhere else too. Android doesn't allow the main Downloads folder for automatic backups; create a folder such as `Documents/BibliaKo`.

<p align="center">
  <img src="docs/screenshots/notes.png" width="200" alt="All notes in one list">
  <img src="docs/screenshots/note.png" width="200" alt="A note with go-to-verse and share">
  <img src="docs/screenshots/versions.png" width="200" alt="Bible version picker">
  <img src="docs/screenshots/themes.png" width="200" alt="Themes and accent colours (Takipsilim)">
</p>

## Download & install

1. Open the [latest release](../../releases/latest) and download the **`.apk`** file under *Assets*.
2. Open it on your phone. If asked, allow your browser or file manager to *install unknown apps*.
3. On first launch the app prepares the default Bible (a few seconds). Load more Bibles any time from the version picker → **Manage Bibles**.

**Requirements:** Android 7.0 (API 24) or newer, and roughly 8 MB of free storage per loaded Bible (about 110 MB with all eleven). Reading aloud uses the phone's text-to-speech engine (for example *Speech Services by Google*, preinstalled on most phones) with a downloaded offline voice for each language.

> From v5.0.0, releases are signed with Biblia Ko's own release key. v4.3.0 and older used a development key. The app is not distributed through Google Play.

### Check that an APK is official

Official releases from v5.0.0 onward are signed with the certificate that has this SHA-256 fingerprint:

```
7F:6B:53:89:00:E7:CC:0F:F2:0C:A4:3E:73:DA:F8:87:07:6A:E9:AC:F1:03:E8:8C:97:51:3C:A5:E4:36:5D:7C
```

To check a downloaded APK, run this with the Android SDK build tools:

```bash
apksigner verify --print-certs your-download.apk
```

The **certificate SHA-256 digest** must match. `apksigner` shows it in lowercase without colons:

```
7f6b538900e7cc0ff20ca43e73daf887076ae9acf103e88c97513ca5e4365d7c
```

This is different from the SHA-256 in each release's notes. That one identifies a single APK file and changes with every release; the certificate fingerprint stays the same.

### Moving from v4.3.0 or older

v5.0.0 has a new app ID (`io.github.notxciting.bibliako`) and signing key, so Android installs it as a **separate app** instead of updating the old one. Your data doesn't move automatically. **Don't uninstall the old app until you've checked your data in the new one**, because uninstalling it deletes its notes, highlights and settings.

1. **Update the old app first.** If it's older than v4.3.0, install [v4.3.0](../../releases/tag/v4.3.0) over it without uninstalling.
2. **Export your data.** In the old app, open **Settings → Backup and transfer → Export**. Save the file somewhere you can find it, such as your Documents folder.
3. **Install v5.0.0 or newer.** You'll have two apps called Biblia Ko. To tell them apart, check the version in **Settings → About**: the old app shows 4.3.0.
4. **Import your data.** In the new app, open **Settings → Backup and transfer → Import** and choose the file.
5. **Check your data.** Compare your notes and highlights in **My Study** in both apps, and check your settings.
6. **Finish setting up the new app.** Load your other Bibles. If you use automatic backup, turn it on again and choose its folder. Your reading position doesn't carry over.
7. **Uninstall the old app** once everything is there. Keep the backup file.

## Bible versions

| | Version | Language | Copyright |
|---|---|---|---|
| **MBB12** | Magandang Balita Biblia (2012) | Tagalog | New Testament © 2012, Old Testament © 2005 Philippine Bible Society |
| **ASD** | Ang Salita ng Dios (2015) | Tagalog | © 2009, 2011, 2014, 2015 Biblica, Inc. |
| **AMP** | Amplified Bible | English | © 2015 The Lockman Foundation |
| **CSB** | Christian Standard Bible | English | © 2017 Holman Bible Publishers |
| **ESV** | English Standard Version | English | © 2001 Crossway Bibles (Text Edition 2016) |
| **HCSB** | Holman Christian Standard Bible | English | © 2004 Holman Bible Publishers |
| **KJV** | King James Version | English | Public domain |
| **NASB** | New American Standard Bible (1995) | English | © 1960–1995 The Lockman Foundation |
| **NIV** | New International Version (2011) | English | © 1973, 1978, 1984, 2011 Biblica, Inc. |
| **NKJV** | New King James Version | English | © 1982 Thomas Nelson |
| **NLT** | New Living Translation | English | © 1996, 2004, 2015 Tyndale House Foundation |

All Bible texts remain the property of their respective copyright holders.

Cross-references from [OpenBible.info](https://www.openbible.info/labs/cross-references/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), based on the Treasury of Scripture Knowledge.

The bundled fonts use the [SIL Open Font License 1.1](https://openfontlicense.org). Their full licenses are in [`app/src/main/assets/licenses/`](app/src/main/assets/licenses) and in the app under **Settings → About → Open source licenses**.

## Tech stack

| Area | Technology |
|---|---|
| Language | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Storage | Room (SQLite) with an **FTS4** full-text index; Preferences DataStore |
| Concurrency | Kotlin Coroutines & Flow |
| Read aloud | Android `TextToSpeech` (on-device voices only), audio focus |
| Verse of the Day | Curated daily rotation; Jetpack Glance widgets (2×2, 4×2) |
| Daily reminder | WorkManager, opt-in notification |
| Architecture | MVVM, manual dependency injection (`AppContainer`) |
| Build | Gradle 8.13 (Kotlin DSL), AGP 8.13, KSP, R8 minification |

### How it works

- **Import:** each version ships as XML in `app/src/main/assets/bibles/`. On first use it is streamed through an `XmlPullParser` and inserted into Room in batches, together with that version's own accent-folded FTS4 search index. The import's temporary copy is deleted afterwards.
- **Fast navigation:** the reader pages over a flat index of all 1,189 chapters. Jumping to a verse first loads the target chapter into a shared in-memory cache, so the reader's first frame already shows the text.
- **Fast, compact search:** each version has its own lean full-text index that stores no second copy of the text. Results come back in Bible order straight from the index and stop at the result limit, so even very common words return in well under a second.
- **Read aloud:** a pure-Kotlin `TtsController` queues one verse at a time and follows the reader across chapters and books. The Android speech engine and audio focus sit behind small interfaces, so the logic is unit-tested on the JVM, including announcements, the sleep timer, stopping points, offline-voice selection and missing-engine handling.
- **Verse of the Day:** a curated rotation of 486 references is picked from the local date, so the page, notification and both widgets show the same verse all day. The optional reminder is a self-rescheduling WorkManager job; the widgets are drawn with Glance using the app's theme and accent (or the Follow app / Dark / Transparent widget theme), refresh around midnight, and follow the selected Bible.
- **References browser and verse cards:** all 343,594 cross-reference rows are stored and read with keyset paging (a page boundary never repeats or skips a row, and deep pages cost the same as the first). One Compose renderer draws a card at its export pixel size (never in dp), so the PNG captured from the preview's graphics layer is identical at any phone font size or app size.
- **Safe automatic backups:** the app saves through Android's folder picker, with no background service or storage permission. It reads each new backup back before deleting an old one, never backs up when there are no notes or highlights, and deletes only automatic backups made by the same install.
- **Your data is kept separate:** highlights and notes live in their own database (`user.db`) and can be exported to a JSON backup, so updating or re-importing a Bible never touches them. Schema changes there always use a real migration.

## Building from source

**Prerequisites:** JDK 17 and the Android SDK (platform 35). Point `local.properties` at your SDK:

```properties
sdk.dir=C\:\\path\\to\\Android\\Sdk
```

```bash
./gradlew assembleDebug          # debug APK  -> app/build/outputs/apk/debug/
./gradlew assembleRelease        # release APK (needs the release key, see below)
./gradlew :app:testDebugUnitTest # unit tests
```

Debug builds need no signing key. They install beside the real app as **Biblia Ko (Debug)**, with their own data.

Release builds stop if the signing key is missing; they never use the debug key. The key and its password stay outside the repository, in `.bibliako` in the developer's home folder. To use another location, set `BIBLIAKO_SIGNING` to the path of its `keystore.properties`. `tools/create-release-key.ps1` created the official key and **must not be used to replace it**. If you build your own version of the app, use your own app ID and key.

On Windows, use `gradlew.bat`. To run a single test class:

```bash
./gradlew :app:testDebugUnitTest --tests "com.example.biblia.ThemeContrastTest"
```

### Project structure

```
app/src/main/java/com/example/biblia/
├── data/        Room databases, XML import, repositories, backups, speech engine, version registry, app-icon switching, Verse of the Day
├── di/          AppContainer (manual DI) and the reader navigation bus
├── domain/      Models and testable logic: references, search, Listen, backups, cross-references, verse cards, Verse of the Day
├── ui/          Compose screens: reader, Listen player, selection and search, My Study, references browser, verse card, Verse of the Day, Manage Bibles, settings, theme
└── widget/      Glance home-screen widgets (2×2 and 4×2)
app/src/main/assets/bibles/     Bundled Bible XML files
app/src/main/assets/votd/       Curated Verse of the Day rotation
app/src/main/assets/crossrefs/  Cross-reference data
app/src/main/assets/licenses/   Font licenses
app/src/main/res/font/          Bundled reading fonts
tools/                          Script that creates the release signing key
design/icons/                   Source artwork for the launcher icons
```

### Adding a Bible version

1. Put the XML (same `<bible><testament><book><chapter><verse>` schema) in `app/src/main/assets/bibles/`.
2. Add one `BibleVersion` entry to `data/BibleVersionRegistry.kt` with its name, language and copyright notice.

Import, search, comparison and the About screen pick it up automatically.

## Developer

Designed and developed by **Jee.**

## License

No open-source license is granted for this repository; all rights reserved by the developer. This doesn't apply to third-party material: the Bible texts belong to their respective copyright holders, except the public-domain KJV (see [Bible versions](#bible-versions)), and the fonts and cross-references keep their own licenses, credited above.
