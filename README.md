# Miquella Open

An independent English-language Android app for learning Taiwan Traditional Chinese.
Search words or Pinyin, view original MOE definitions and stroke order, save your own
English study notes, and review cards with spaced intervals.

Application ID: `org.miquella.open`. This app installs alongside the personal Miquella
app and uses separate private storage. Version 0.1.1 removes the initial OCR integration.

## Current features

- Dictionary lookup with distinct readings, Pinyin and Zhuyin.
- Original MOE definitions and original XML stroke-order playback.
- Create/edit/delete cards; Again/Hard/Good/Easy review intervals.
- Import/export study-card JSON, with transactional merges.
- Install external dictionary ZIP packs with file hashes and atomic activation.
- Pronunciation through an offline Taiwan Chinese device voice, if installed.

**OCR is not integrated.** The Scan tab is a placeholder for a future issue and
contribution. There is no OCR engine, model catalog, downloader, runtime dependency,
model pack or network permission in this version. Type or paste Chinese to look it up.

UI and documentation are English. Original MOE definitions remain Traditional Chinese.
English dictionary meanings are not yet supplied; learners can add their own meanings.
Generated audio and independent examples are future content. Original examples embedded
in MOE text remain part of that unchanged source.

## Install

Install the appropriate debug APK for Android 9+, then open **Data → Install a
 dictionary pack** and select a `.miquella.zip` file. Full MOE and starter packs are
built separately under the Git-ignored `artifacts/packs/` directory. No dictionary,
stroke corpus, recorded audio or model is bundled in the APK or source archive.
Nothing has been published to GitHub, Hugging Face or Drive yet.

## Build and verify

Android SDK 37 and JDK 25 are required. Set `ANDROID_HOME` or create local.properties
with your own SDK path. Gradle downloads dependencies on the first build.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
python -m unittest discover -s tools -p 'test_*.py'
python tools/build_packs.py --assets PATH_TO_EXISTING_MIQUELLA_ASSETS
python tools/verify_pack.py artifacts/packs/moe-full-v1.miquella.zip
python tools/package_source.py
```

The pack builder opens the original asset database read-only and verifies its checksum.
It exports MOE text, raw source records and original stroke XML. It excludes Vietnamese
enrichment, independent generated examples, MOE audio and private study data.
See [pack format](docs/PACK_FORMAT.md), [provenance](docs/DATA_PROVENANCE.md),
[validation](docs/VALIDATION.md), and [future OCR evaluation](docs/OCR_EVALUATION.md).

## Privacy and license

The current app does not request network or camera access. Study data stays in its
private SQLite database; exports are written only through the document picker.
The review schedule is a small heuristic, not FSRS.

Code: [Apache-2.0](LICENSE). Content licenses are separate:
MOE text is CC BY-ND 3.0 Taiwan; MOE stroke XML is CC BY-NC-ND 3.0 Taiwan.
Attribution: 中華民國教育部. The data pack is not unrestricted open-source content.
See each pack's notice and provenance. No official endorsement is implied.
