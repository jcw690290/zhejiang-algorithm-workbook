"""Generate the offline content ZIP without an Android SDK."""
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile
from content import compile_assets

if __name__ == '__main__':
    output = Path(__file__).resolve().parent / 'build/content.zip'
    output.parent.mkdir(exist_ok=True)
    with TemporaryDirectory(dir=output.parent) as folder:
        assets = Path(folder)
        compile_assets(assets)
        files = sorted(assets.iterdir())
        assert len(files) <= 512 and sum(p.stat().st_size for p in files) <= 32*1024**2
        with ZipFile(output.with_suffix('.tmp'), 'w', ZIP_DEFLATED) as archive:
            for path in files:
                assert path.stat().st_size <= (12 if path.name=='book.json' else 4)*1024**2
                archive.write(path, path.name)
        output.with_suffix('.tmp').replace(output)
    print(output)
