"""Create a small reviewable source archive using an explicit allowlist."""
import hashlib
import json
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
output = root / 'artifacts/MiquellaOpen-source.zip'
output.parent.mkdir(exist_ok=True)
names = ['README.md','LICENSE','NOTICE','CONTRIBUTING.md','.gitignore','build.gradle.kts',
         'settings.gradle.kts','gradle.properties','gradlew','gradlew.bat','app/build.gradle.kts']
paths = [root / n for n in names]
for folder in ['app/src','gradle','licenses','docs','.github','tools']:
    paths += [p for p in (root / folder).rglob('*') if p.is_file() and '__pycache__' not in p.parts]
paths = sorted(set(paths))
for p in paths:
    assert p.suffix not in ['.db','.sqlite','.onnx','.gguf','.apk','.keystore','.jks'], p
    assert p.name != 'local.properties'
with zipfile.ZipFile(output,'w',zipfile.ZIP_DEFLATED) as archive:
    for p in paths:
        archive.write(p,p.relative_to(root).as_posix())
with output.open('rb') as f:
    digest = hashlib.file_digest(f,'sha256').hexdigest()
output.with_suffix('.zip.sha256').write_text(f'{digest}  {output.name}\n')
print(json.dumps(dict(files=len(paths),bytes=output.stat().st_size,sha256=digest),indent=2))
