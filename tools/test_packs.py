import json
import sqlite3
import tempfile
import unittest
import zipfile
from contextlib import closing
from pathlib import Path
from build_packs import dictionary_pack, sha
from verify_pack import verify


class PackBuildTest(unittest.TestCase):
    def test_export_preserves_source_and_strips_enrichment(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp); assets = root / 'assets'
            lex = assets / 'lexicon'; lex.mkdir(parents=True)
            strokes = assets / 'stroke_order/originals'; strokes.mkdir(parents=True)
            xml = b'<Word version="1.0"><Stroke/></Word>'
            (strokes / 'U+4E00.xml').write_bytes(xml)
            (strokes / 'U+4E8C.xml').write_bytes(xml)  # Keep full stroke corpus, even outside selected text.
            source = lex / 'lexicon.db'
            with closing(sqlite3.connect(source)) as db:
                db.execute('CREATE TABLE entries(id,hanzi,pinyin,zhuyin,meaning_moe,raw_json,pinyin_key,tone_key,meaning_vi,audio)')
                db.execute('INSERT INTO entries VALUES(?,?,?,?,?,?,?,?,?,?)',
                           ('reading-1','一','yī','ㄧ','原文[例]一個。','{"title":"一"}','yi','yi1','private enrichment','audio.flac'))
                db.commit()
            source_hash = sha(source)
            (lex / 'manifest.json').write_text(json.dumps(dict(database_sha256=source_hash,sourceUrl='https://example.org/source')))
            output = root / 'pack.zip'
            dictionary_pack(assets, output)
            verify(output)
            self.assertEqual(sha(source), source_hash)
            with zipfile.ZipFile(output) as z:
                m = json.loads(z.read('manifest.json'))
                self.assertEqual(m['entries'], 1)
                self.assertEqual(m['strokes'], 2)
                self.assertEqual(z.read('strokes/U+4E00.xml'), xml)
                extracted = root / 'new.db'; extracted.write_bytes(z.read('lexicon.db'))
                with closing(sqlite3.connect(extracted)) as db:
                    self.assertEqual(db.execute('SELECT meaning_moe,raw_json,meaning_en FROM entries').fetchone(),
                                     ('原文[例]一個。','{"title":"一"}',''))
                    self.assertNotIn('meaning_vi', [x[1] for x in db.execute('PRAGMA table_info(entries)')])

    def test_verifier_rejects_unlisted_payload(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / 'invalid.zip'
            with zipfile.ZipFile(p, 'w') as z:
                z.writestr('manifest.json',json.dumps(dict(format='miquella-pack',version=1,files={},sources=[])))
                z.writestr('extra.txt','not declared')
            with self.assertRaises(AssertionError):
                verify(p)

    def test_verifier_rejects_traversal(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / 'invalid.zip'
            with zipfile.ZipFile(p, 'w') as z:
                z.writestr('../escape','no')
            with self.assertRaises(AssertionError):
                verify(p)
