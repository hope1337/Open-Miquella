# Miquella Open

An independent English-language Android app for learning Taiwan Traditional Chinese.
Search words or Pinyin, view original MOE definitions and stroke order, save your own
English study notes, and review cards with spaced intervals.

Application ID: `org.miquella.open`. This app installs alongside the personal Miquella
app and uses separate private storage. Version 0.1.1 removes the initial OCR integration.

## App demo

Actual captures from version 0.1.1 on an Android emulator. The dictionary screens
use the external **MOE Taiwan starter pack (200 readings)**; the review screen uses
a sample learner card. No dictionary or model weights are bundled in the APK.

<table>
  <tr>
    <th>Search Traditional Chinese or Pinyin</th>
    <th>Read the original dictionary entry</th>
  </tr>
  <tr>
    <td><img src="docs/images/dictionary.png" width="280" alt="Pinyin search for zheng hou returning 徵候 with Pinyin, Zhuyin, and its MOE definition"></td>
    <td><img src="docs/images/word-detail.png" width="280" alt="Word details showing pronunciation and the unchanged original MOE definition"></td>
  </tr>
  <tr>
    <th>Review your own study cards</th>
    <th>Watch stroke order (animated GIF)</th>
  </tr>
  <tr>
    <td><img src="docs/images/review.png" width="280" alt="A sample study card for 測試 with Show answer, Edit card, and Create a card controls"></td>
    <td><img src="docs/images/stroke-order.gif" width="280" alt="Actual playback of the 15 strokes of 徵 using original MOE stroke data"></td>
  </tr>
  <tr>
    <th>Select a separate data pack</th>
    <th>Use the installed library offline</th>
  </tr>
  <tr>
    <td><img src="docs/images/import-picker.png" width="280" alt="Android document picker selecting the moe-starter-v1.miquella.zip file from Downloads"></td>
    <td><img src="docs/images/data-installed.png" width="280" alt="Data screen confirming installation of MOE Taiwan starter with 200 readings"></td>
  </tr>
</table>

**Try the import flow:** copy or download a `.miquella.zip` pack to your phone,
leave it zipped, then open **Data → Install a dictionary pack** and select the file.
The app checks the pack before activating it; study cards are stored separately.

The stroke animation renders original XML from 中華民國教育部
(CC BY-NC-ND 3.0 Taiwan). Dictionary text retains its separate MOE license;
see [data provenance](docs/DATA_PROVENANCE.md). English meanings and independent
generated examples are not supplied in this demo. The **Listen** button uses an
installed offline device voice, not a bundled recording. OCR remains a placeholder.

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
Dictionary packs are not yet hosted publicly on Hugging Face or Drive.
They can currently be built locally and transferred to the phone.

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
