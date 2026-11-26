# External pack format, version 1

An archive is named `*.miquella.zip`. Files are at the archive root, with no wrapping
directory and no ZIP directory entries. File paths use forward slashes. Absolute,
drive-qualified, duplicate, empty-component, backslash and traversal paths are rejected.

```json
{
  "format": "miquella-pack",
  "version": 1,
  "kind": "dictionary",
  "id": "moe-full-v1",
  "title": "MOE Taiwan reference library",
  "entries": 226632,
  "sources": [{
    "name": "MOE Taiwan dictionaries",
    "url": "https://dict.revised.moe.edu.tw/",
    "license": "CC-BY-ND-3.0-TW",
    "attribution": "中華民國教育部"
  }],
  "files": {
    "lexicon.db": {"bytes": 123, "sha256": "<64 lowercase hexadecimal digits>"}
  }
}
```

The numbers and hash above illustrate the schema, not an installable manifest.
Every payload file must be declared with its actual byte size and SHA-256. No file
other than `manifest.json` may be undeclared. The manifest is not self-listed.
Version 1 allows up to 20,000 files, 600 MB per file and 1.5 GB total extracted data;
the manifest is limited to 8 MB. A pack carries its own attribution and licenses.
Hashes detect corruption, not publisher identity: obtain packs and their outer ZIP
checksums from a trusted distribution page.

## Dictionary

`lexicon.db` is SQLite with `PRAGMA user_version=1` and an `entries` table:

| Column | Meaning |
| --- | --- |
| id | Stable reading ID, primary key |
| hanzi | Original Traditional Chinese headword |
| pinyin / zhuyin | Original pronunciation |
| meaning_moe | Verbatim source-definition field |
| raw_json | Verbatim original source-record field, retained for provenance |
| meaning_en | Separate English enrichment; empty in the initial MOE pack |
| pinyin_key / tone_key | Separate search metadata |

Index `hanzi`, `pinyin_key` and `tone_key`. Do not convert Traditional to Simplified,
overwrite source definitions with translations, or combine distinct readings.

Optional `strokes/U+4E00.xml` etc. contain **unchanged original MOE XML**, not derived
JSON. The app renders their outline commands in stroke sequence. Original source
examples inside definitions/raw records stay with the source; no separate generated
example collection or MOE audio is included.

The builder also retains source provenance records and a notice in the archive.
The English enrichment field is available for later separately attributed releases;
generated audio/example schemas are not yet implemented in version 1.

## Reserved future integration

Only `kind: dictionary` is accepted in version 0.1.1. OCR model packs are rejected.
OCR integration and its model format will be defined through a future contribution.

## Installation and updates

Android's document picker supplies a stream; no broad storage permission is needed.
The installer extracts into an app-private staging directory, verifies the complete
manifest and file checksums, checks the dictionary SQLite schema/integrity/count,
then moves it into an immutable directory addressed by manifest hash. An `AtomicFile`
pointer changes only after verification succeeds. Failed imports leave the previous
active pack and user cards intact. Prior versions are retained for recovery in this
initial implementation; a storage cleanup UI is future work.

## Publishing later

Upload the ZIP, `.sha256`, `NOTICE.txt` and dataset/model card to the selected host.
Document source licenses separately; the code's Apache license does not relicense
MOE content. Replace local file links in the README with real public URLs only after
publication. Neither a Google Drive account nor a Hugging Face repository is required
to install a locally transferred pack.
