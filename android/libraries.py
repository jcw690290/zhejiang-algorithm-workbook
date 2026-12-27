"""Pinned build-time dependencies for the native Markdown renderer."""
from hashlib import sha256
from pathlib import Path
from urllib.request import urlopen
from zipfile import ZipFile

VERSION = '0.21.0'
CHECKSUMS = {
    'commonmark': '81084a7035046fe306f0dbf16ef57a68d08ee5c97004ea867e62b5db46e98afb',
    'commonmark-ext-gfm-tables': 'fc05fe991f2254ab0c8f6ccb9f0b6ec1c2b6df350389ed3e411ac6f52e7a75e5',
    'commonmark-ext-gfm-strikethrough': 'b5ed6fa18214e588e502385d95e878a8150f122c7a874a75a389682837b906f8',
}

def libraries():
    cache = Path(__file__).resolve().parent / 'build-libs'
    cache.mkdir(exist_ok=True)
    paths = []
    for name, digest in CHECKSUMS.items():
        path = cache / (name+'.jar')
        if not path.exists() or sha256(path.read_bytes()).hexdigest()!=digest:
            url = f'https://repo.maven.apache.org/maven2/org/commonmark/{name}/{VERSION}/{name}-{VERSION}.jar'
            with urlopen(url,timeout=30) as response:
                data = response.read()
            if sha256(data).hexdigest()!=digest:
                raise RuntimeError('Checksum mismatch for '+name)
            path.write_bytes(data)
        paths.append(path)
    return paths

def resources(apk,paths):
    for path in paths:
        with ZipFile(path) as lib:
            apk.writestr('assets/licenses/'+path.stem+'.txt',lib.read('META-INF/LICENSE.txt'))
            for name in lib.namelist():
                if name.startswith('org/commonmark/') and name.endswith('.properties'):
                    apk.writestr(name,lib.read(name))
