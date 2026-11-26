"""Validate a downloadable pack independently before publishing it."""
import hashlib
import json
import sqlite3
import tempfile
import zipfile
from contextlib import closing
from pathlib import Path


def verify(path):
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        assert len(names) == len(set(names)) and len(names) <= 20000, 'Duplicate/excessive files'
        for name in names:
            assert name and len(name) <= 240 and '\\' not in name and ':' not in name and not name.startswith('/'), 'Invalid path'
            assert all(part not in ['', '.', '..'] for part in name.split('/')), 'Invalid path'
        assert sum(i.file_size for i in z.infolist()) <= 1_500_000_000, 'Oversized pack'
        assert z.getinfo('manifest.json').file_size <= 8_000_000
        m = json.loads(z.read('manifest.json'))
        assert m['format'] == 'miquella-pack' and m['version'] == 1
        assert set(names) == set(m['files']) | {'manifest.json'}
        assert m['sources']
        for source in m['sources']:
            assert all(source.get(k) for k in ['name', 'url', 'license', 'attribution'])
        for name, spec in m['files'].items():
            b = z.read(name)
            assert len(b) == spec['bytes'] and hashlib.sha256(b).hexdigest() == spec['sha256'], name
        if m['kind'] == 'dictionary':
            with tempfile.TemporaryDirectory() as tmp:
                db_path = Path(tmp) / 'lexicon.db'; db_path.write_bytes(z.read('lexicon.db'))
                with closing(sqlite3.connect(db_path)) as db:
                    assert db.execute('PRAGMA user_version').fetchone()[0] == 1
                    assert db.execute('PRAGMA integrity_check').fetchone()[0] == 'ok'
                    count, unique = db.execute('SELECT count(*),count(distinct id) FROM entries').fetchone()
                    assert count == unique == m['entries']
                    assert db.execute("SELECT count(*) FROM entries WHERE meaning_en<>''").fetchone()[0] == m['english_meanings']
                    columns = [x[1] for x in db.execute('PRAGMA table_info(entries)')]
                    assert not any(x in columns for x in ['meaning_vi', 'audio', 'examples', 'hanviet'])
            assert sum(name.startswith('strokes/') for name in names) == m['strokes']
        else:
            raise AssertionError('Unknown pack kind')
        return {k: m[k] for k in ['id', 'kind', 'title']}


if __name__ == '__main__':
    import sys
    for path in sys.argv[1:]:
        print(verify(Path(path)))
