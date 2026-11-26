# OCR and deep-learning evaluation

## Planned contribution — no current OCR implementation

Version 0.1.1 has no OCR model, engine, downloader or inference runtime. The Scan tab
only explains this status. The project owner will open an issue and add an OCR
integration later. Model selection, licensing, preprocessing, local-vs-network behavior,
Traditional Chinese fidelity and download verification must be specified in that issue.
The protocol below is a proposal for that future implementation, not completed results.

## Reproducible course experiment

Use your own consented photos of Taiwan signs, menus, printed pages and packaging.
Do not upload identifiable people, private messages, IDs, addresses or copyrighted
pages without permission. Record each image's source and sharing permission.

1. Manually transcribe exact ground-truth Traditional Chinese and punctuation.
2. Include horizontal/vertical text, different sizes, glare, blur, skew and mixed
   Latin/Chinese. Keep a clean subset and a difficult subset.
3. Fix the model revision and app version. Record Android/device, input dimensions,
   scaling, cold-load time and inference time separately.
4. Run each image with the same preprocessing. Export/transcribe the raw OCR result
   before manually correcting it.
5. Calculate character error rate (substitutions + deletions + insertions divided by
   ground-truth character count). State any normalization explicitly. Preserve script
   substitutions as errors when evaluating Traditional Chinese fidelity.
6. Group errors by condition, inspect detector misses versus recognition mistakes,
   and discuss vocabulary, domain shift and preprocessing limitations.

`tools/ocr_metrics.py` calculates CER from JSONL with `reference` and `hypothesis`.
Results have not yet been collected. A successful APK build is not OCR accuracy evidence.

## Meaningful public engagement

When the repository becomes public, report a reproducible OCR issue with consented
input, model hashes, expected/actual text, runtime details and a minimal procedure.
Discuss upstream technical questions where appropriate; respond to feedback and
document what changed. Keep links to real issues, discussions, reviews and PRs.
The course reflection should explain model behavior and what you learned, rather
than list UI features or count commits. No public interaction is fabricated here.
