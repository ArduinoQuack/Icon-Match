#!/usr/bin/env python3
import argparse, os, pathlib, shutil, subprocess, zipfile

p = argparse.ArgumentParser()
p.add_argument('--sdk')
p.add_argument('--android-jar')
p.add_argument('--build-tools')
p.add_argument('--ecj')
p.add_argument('--jdk', required=True)
args = p.parse_args()
root = pathlib.Path(__file__).resolve().parent
jdk=pathlib.Path(args.jdk)
sdk=pathlib.Path(args.sdk) if args.sdk else None
if not sdk and not (args.android_jar and args.build_tools):p.error('Supply --sdk or both --android-jar and --build-tools')
bt=pathlib.Path(args.build_tools) if args.build_tools else sdk/'build-tools/36.0.0'
platform=pathlib.Path(args.android_jar) if args.android_jar else sdk/'platforms/android-36/android.jar'
build = root / 'build'
if build.exists(): shutil.rmtree(build)
classes, dex = build / 'classes', build / 'dex'
classes.mkdir(parents=True, exist_ok=True)
dex.mkdir(parents=True, exist_ok=True)
env = dict(os.environ, JAVA_HOME=str(jdk), PATH=str(jdk / 'bin') + os.pathsep + os.environ['PATH'])
def run(*cmd):
    subprocess.run([str(c) for c in cmd], check=True, env=env, cwd=root)
key = root / 'private-signing.p12'
if not key.exists():
    run(jdk / 'bin/keytool', '-genkeypair', '-keystore', key, '-storetype', 'PKCS12',
        '-storepass', 'local-iconmatch-test', '-keypass', 'local-iconmatch-test',
        '-alias', 'iconmatch', '-keyalg', 'RSA', '-keysize', '3072', '-validity', '10000',
        '-dname', 'CN=Icon Match Local Test')
    os.chmod(key, 0o600)
# A resource-only package selects Samsung's native Theme Park file route.
renderer_assets=build/'renderer-assets'
renderer_assets.mkdir()
for folder,asset in [('renderer','samsung-renderer.apk'),('renderer-alternate','samsung-renderer-alternate.apk')]:
    renderer_res=build/(folder+'-resources.zip')
    renderer_base=build/(folder+'-base.apk')
    renderer_aligned=build/(folder+'-aligned.apk')
    run(bt/'aapt2','compile','--dir',root/folder/'res','-o',renderer_res)
    run(bt/'aapt2','link','-I',platform,'--manifest',root/folder/'AndroidManifest.xml','-o',renderer_base,renderer_res)
    run(bt/'zipalign','-f','-p','4',renderer_base,renderer_aligned)
    run(bt/'apksigner','sign','--ks',key,'--ks-key-alias','iconmatch',
        '--ks-pass','pass:local-iconmatch-test','--key-pass','pass:local-iconmatch-test',
        '--out',renderer_assets/asset,renderer_aligned)
    run(bt/'apksigner','verify',renderer_assets/asset)
base = build / 'base.apk'
compiled_res=build/'resources.zip'
run(bt/'aapt2','compile','--dir',root/'res','-o',compiled_res)
run(bt / 'aapt2', 'link', '-I', platform, '--manifest', root / 'AndroidManifest.xml',
    '-A', root / 'assets', '-A', renderer_assets, '-o', base,compiled_res)
dependencies=sorted((root/'libs').glob('*.jar'))
classpath=os.pathsep.join(str(x) for x in [platform,*dependencies])
sources=sorted((root/'src').rglob('*.java'))
if args.ecj:
    run(jdk/'bin/java','-jar',pathlib.Path(args.ecj),'-8','-nowarn','-encoding','UTF-8','-classpath',classpath,'-d',classes,*sources)
else:
    run(jdk/'bin/javac','--release','8','-encoding','UTF-8','-classpath',classpath,'-d',classes,*sources)
jar=build/'app-classes.jar'
with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED) as out:
    for f in sorted(classes.rglob('*.class')):out.write(f,str(f.relative_to(classes)))
run(bt / 'd8', '--lib', platform, '--min-api', '34', '--output', dex, jar,*dependencies)
unsigned = build / 'unsigned.apk'
with zipfile.ZipFile(base) as original, zipfile.ZipFile(unsigned, 'w', zipfile.ZIP_DEFLATED) as out:
    for info in original.infolist(): out.writestr(info, original.read(info.filename))
    for f in sorted(dex.glob('*.dex')): out.write(f, f.name)
    helper=build/'root-helper.jar'
    with zipfile.ZipFile(helper,'w',zipfile.ZIP_DEFLATED) as h:
        for f in sorted(dex.glob('*.dex')):h.write(f,f.name)
    out.write(helper,'assets/root-helper.jar')
aligned = build / 'aligned.apk'
run(bt / 'zipalign', '-f', '-p', '4', unsigned, aligned)
artifact = root / 'Icon-Match-0.17.apk'
run(bt / 'apksigner', 'sign', '--ks', key, '--ks-key-alias', 'iconmatch',
    '--ks-pass', 'pass:local-iconmatch-test', '--key-pass', 'pass:local-iconmatch-test',
    '--out', artifact, aligned)
run(bt / 'apksigner', 'verify', '--verbose', artifact)
print(artifact)
