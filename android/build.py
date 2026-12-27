"""Build a standalone Android package using the SDK command-line tools."""
from pathlib import Path
from subprocess import run
from zipfile import ZipFile, ZIP_DEFLATED
import os, shutil, sys

root = Path(__file__).resolve().parent
sdk = Path(os.environ['ANDROID_HOME'])
tools = sdk / 'build-tools' / os.getenv('BUILD_TOOLS', '34.0.0')
jar = sdk / 'platforms/android-34/android.jar'
out = root / 'build'
preview = '--preview' in sys.argv

def call(*args):
    run(args, check=True, cwd=root)

from content import compile_assets
from libraries import libraries, resources
libs = libraries()
if out.exists():
    shutil.rmtree(out)
(out / 'assets').mkdir(parents=True)
(out / 'classes').mkdir()
compile_assets(out / 'assets')
manifest = (root / 'AndroidManifest.xml').read_text(encoding='utf8')
if preview:
    manifest = manifest.replace('package="com.jcw690290.zjalgorithm"', 'package="com.jcw690290.zjalgorithm.nativepreview"')
    manifest = manifest.replace('浙江算法真题练习册', '算法练习 · 原生版')
(out / 'AndroidManifest.xml').write_text(manifest, encoding='utf8')
call(tools/'aapt2', 'compile', '--dir', 'res', '-o', 'build/res.zip')
call(tools/'aapt2', 'link', '-I', jar, '--manifest', 'build/AndroidManifest.xml',
     '-A', 'build/assets', '-o', 'build/base.apk', 'build/res.zip')
call('javac', '-encoding', 'UTF-8', '--release', '8', '-classpath', os.pathsep.join(map(str,[jar]+libs)),
     '-d', 'build/classes', *sorted((root/'src').glob('*.java')))
call(tools/'d8', '--min-api', '21', '--lib', jar, '--output', out, *libs,
     *sorted((out/'classes').rglob('*.class')))
with ZipFile(out/'base.apk', 'a', ZIP_DEFLATED) as apk:
    apk.write(out/'classes.dex', 'classes.dex')
    resources(apk,libs)
call(tools/'zipalign', '-f', '4', 'build/base.apk', 'build/unsigned.apk')
if preview:
    key = root/'preview.jks'
    if not key.exists():
        call('keytool', '-genkeypair', '-keystore', key, '-alias', 'preview',
             '-keyalg', 'RSA', '-keysize', '2048', '-validity', '3650',
             '-storepass', 'android', '-keypass', 'android', '-dname', 'CN=Local Preview')
    call(tools/'apksigner', 'sign', '--ks', key, '--ks-pass', 'pass:android',
         '--out', 'build/preview.apk', 'build/unsigned.apk')
    call(tools/'apksigner', 'verify', 'build/preview.apk')
