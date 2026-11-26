# Current validation — version 0.1.1

OCR integration was removed at the owner's request. The initial 0.1.0 OCR smoke
results and screenshots describe a historical build and are not current features.
No physical phone was modified. The original personal Miquella project remains separate.

Version 0.1.1: clean APK/test-APK build, five JVM tests, seven Python tests and
Android lint passed. On the isolated emulator, corruption rollback and invalid-card
backup rollback passed; the full-dictionary test was skipped in this run because
no external-pack argument was supplied. Its earlier dictionary check remains historical.
APK contents were checked for absence of Paddle/ONNX/OpenCV/model artifacts.
ARM64 debug APK: 29,933,830 bytes. Source archive: approximately 87 KB.
The previously installed OCR pack and its cached archive were also removed from
the isolated test app. No commands were sent to a physical phone.

Current checks are recorded with the build artifacts. Dictionary installer, corruption
rollback, backup transactions, tone-sensitive lookup and study scheduling tests remain.
The full external MOE pack retains 226,632 readings and 6,063 original stroke XMLs.
No English meanings, independent generated examples or recorded audio are claimed.

The Scan screen is a future-feature placeholder. There is no OCR code, model catalog,
downloader, runtime dependency or network permission. Current screenshots should be
retaken after this change; older screenshots under artifacts are historical only.

Original source baseline: 282 code/config files and original dictionary SHA-256
1079c5ba14a85706f13fa16d9acaf735c9678a37c593506332a4e68f5c28257f.
