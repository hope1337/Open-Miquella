# Data provenance

The new repository does not redistribute the old app's CVDICT/Vietnamese enrichment,
Hán-Việt dictionary, MOE recordings, generated flashcards, frequency corpus, or private
study databases. It builds new, external archives from a read-only source snapshot.

MOE definition strings, raw source-record strings, spelling and pronunciation fields
are copied without translation or editorial rewriting. The database container and
search indexes are new; they are separate from the source's content. The builder
preserves original MOE XML bytes rather than distributing the old app's converted
stroke JSON. Runtime display reads the original outline paths.

The original definitions can themselves contain examples. Removing or translating
those embedded examples would change source text. They therefore remain labeled as
MOE source examples. The independent generated-example collection starts empty.

Official references checked on 2026-11-26:

* [MOE stroke-order FAQ](https://stroke-order.learningweb.moe.edu.tw/page.jsp?ID=47&la=1):
  stroke animation and whole-character stroke order are under CC BY-NC-ND 3.0 Taiwan.
* [MOE Revised Dictionary copyright notice](https://language.moe.gov.tw/001/Upload/Files/site_content/M0001/respub/reviseddict_10312.pdf):
  dictionary materials are under CC BY-ND 3.0 Taiwan.
* [CC BY-ND 3.0 TW](https://creativecommons.org/licenses/by-nd/3.0/tw/)
* [CC BY-NC-ND 3.0 TW](https://creativecommons.org/licenses/by-nc-nd/3.0/tw/)

Attribution: 中華民國教育部. The local MOE pack records source URLs, pinned source
revision and hashes, plus file-level hashes for every copied XML. These content
licenses remain separate from the application's open-source license. The project
must not imply official MOE endorsement or call restricted MOE content unrestricted.

Version 0.1.1 removes the initial Paddle OCR source, model source catalog, runtime
libraries and model pack. OCR is reserved for a future contribution.
