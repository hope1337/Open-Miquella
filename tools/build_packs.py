#!/usr/bin/env python3
"""Build external packs from a read-only Miquella asset directory. Standard library only.

MOE source text/XML stays verbatim. Vietnamese enrichment, recordings, generated
examples, rankings and personal learning data are deliberately not exported.
"""
import argparse
import hashlib
import json
import shutil
import sqlite3
import tempfile
import zipfile
from pathlib import Path


def sha(path):
    with Path(path).open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def write_pack(root, output, kind, pack_id, title, sources, **extra):
    files = {p.relative_to(root).as_posix(): {'bytes': p.stat().st_size, 'sha256': sha(p)}
             for p in sorted(root.rglob('*')) if p.is_file() and p.name != 'manifest.json'}
    manifest = dict(format='miquella-pack', version=1, kind=kind, id=pack_id,
                    title=title, sources=sources, files=files, **extra)
    (root / 'manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
    output.parent.mkdir(parents=True, exist_ok=True)
    pending = output.with_suffix(output.suffix + '.pending')
    try:
        with zipfile.ZipFile(pending, 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as z:
            for p in sorted(root.rglob('*')):
                if p.is_file():
                    info = zipfile.ZipInfo(p.relative_to(root).as_posix(), (2026, 1, 1, 0, 0, 0))
                    info.compress_type = zipfile.ZIP_DEFLATED
                    z.writestr(info, p.read_bytes())
        pending.replace(output)
    finally:
        pending.unlink(missing_ok=True)
    report = dict(file=output.name, bytes=output.stat().st_size, sha256=sha(output), **extra)
    output.with_suffix(output.suffix + '.sha256').write_text(f"{report['sha256']}  {output.name}\n", encoding='utf-8')
    return report


def dictionary_pack(assets, output, limit=0):
    source = assets / 'lexicon/lexicon.db'
    source_hash = sha(source)
    old_manifest = json.loads((assets / 'lexicon/manifest.json').read_text(encoding='utf-8'))
    # The manifest is a provenance record, not authority to rewrite official text.
    if old_manifest['database_sha256'] != source_hash:
        raise ValueError('Original database checksum differs from recorded provenance')
    sources = [dict(name='MOE Taiwan dictionaries', attribution='中華民國教育部',
                    url=old_manifest['sourceUrl'], license='CC-BY-ND-3.0-TW',
                    revision=old_manifest.get('moeCommit', ''), source_sha256=old_manifest.get('sourceSha256', '')),
               dict(name='MOE Taiwan stroke order', attribution='中華民國教育部',
                    url='https://stroke-order.learningweb.moe.edu.tw/', license='CC-BY-NC-ND-3.0-TW')]
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        db = sqlite3.connect(root / 'lexicon.db')
        db.execute('PRAGMA user_version=1')
        db.execute('CREATE TABLE entries(id TEXT PRIMARY KEY, hanzi TEXT NOT NULL,pinyin TEXT NOT NULL,zhuyin TEXT NOT NULL,meaning_moe TEXT NOT NULL,raw_json TEXT NOT NULL,meaning_en TEXT NOT NULL DEFAULT "",pinyin_key TEXT NOT NULL,tone_key TEXT NOT NULL)')
        original = sqlite3.connect(source.resolve().as_uri() + '?mode=ro', uri=True)
        try:
            sql = 'SELECT id,hanzi,pinyin,zhuyin,meaning_moe,raw_json,pinyin_key,tone_key FROM entries ORDER BY id'
            if limit:
                sql += ' LIMIT ' + str(int(limit))
            characters = set(); count = 0
            for row in original.execute(sql):
                db.execute('INSERT INTO entries VALUES(?,?,?,?,?,?,?, ?,?)', (*row[:6], '', *row[6:]))
                characters.update(row[1]); count += 1
        finally:
            original.close()
        if not count:
            raise ValueError('No readings found')
        for col in ['hanzi', 'pinyin_key', 'tone_key']:
            db.execute(f'CREATE INDEX by_{col} ON entries({col})')
        db.commit()
        if db.execute('PRAGMA integrity_check').fetchone()[0] != 'ok':
            raise ValueError('Database integrity check failed')
        db.close()
        strokes = root / 'strokes'; strokes.mkdir()
        stroke_count = 0
        names = [f'U+{ord(char):X}.xml' for char in sorted(characters)] if limit else sorted(p.name for p in (assets / 'stroke_order/originals').glob('U+*.xml'))
        for name in names:
            src = assets / 'stroke_order/originals' / name
            if src.is_file():
                shutil.copyfile(src, strokes / name)
                stroke_count += 1
        provenance = root / 'provenance'; provenance.mkdir()
        for name in ['manifest.json', 'official-sources.json']:
            src = assets / 'lexicon' / name
            if src.is_file():
                shutil.copyfile(src, provenance / ('source-' + name))
        (root / 'NOTICE.txt').write_text(
            'MOE Taiwan dictionary text: 中華民國教育部, CC BY-ND 3.0 Taiwan.\n'
            'MOE stroke XML: 中華民國教育部, CC BY-NC-ND 3.0 Taiwan.\n'
            'Original text and XML are preserved. Generated notes are not MOE material.\n'
            'Source examples embedded in original definitions are retained verbatim.\n'
            'No MOE recordings, Vietnamese enrichment or independently generated examples are included.\n'
            'Licenses: https://creativecommons.org/licenses/by-nd/3.0/tw/ and\n'
            'https://creativecommons.org/licenses/by-nc-nd/3.0/tw/\n', encoding='utf-8')
        return write_pack(root, output, 'dictionary', 'moe-starter-v1' if limit else 'moe-full-v1',
                          'MOE Taiwan starter' if limit else 'MOE Taiwan reference library', sources,
                          entries=count, strokes=stroke_count, source_database_sha256=source_hash,
                          english_meanings=0, generated_examples=0, audio_files=0)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--assets', type=Path, required=True)
    parser.add_argument('--output', type=Path, default=Path('artifacts/packs'))
    parser.add_argument('--starter', type=int, default=200)
    args = parser.parse_args()
    if args.starter < 1:
        parser.error('--starter must be positive')
    reports = [dictionary_pack(args.assets, args.output / 'moe-starter-v1.miquella.zip', args.starter),
               dictionary_pack(args.assets, args.output / 'moe-full-v1.miquella.zip')]
    (args.output / 'catalog.json').write_text(json.dumps(reports, indent=2), encoding='utf-8')
    print(json.dumps(reports, indent=2))


if __name__ == '__main__':
    main()
