#!/usr/bin/env python3
"""Build a resource-free split for isolation tests. Uses ONLY the disposable debug key."""
import argparse, os, pathlib, subprocess
p = argparse.ArgumentParser()
p.add_argument('--sdk', default=os.environ.get('ANDROID_HOME', os.environ.get('ANDROID_SDK_ROOT')))
p.add_argument('--debug-keystore', required=True, help='The debug key used by :fixture:assembleDebug')
a = p.parse_args()
if not a.sdk:
    p.error('--sdk or ANDROID_HOME is required')
root = pathlib.Path(__file__).resolve().parents[1]
sdk = pathlib.Path(a.sdk)
build = sdk / 'build-tools/36.0.0'
out = root / 'fixture/build/split'
out.mkdir(parents=True, exist_ok=True)
subprocess.run([str(build/'aapt2'), 'link', '-I', str(sdk/'platforms/android-37.0/android.jar'), '--manifest', str(root/'fixture/split/AndroidManifest.xml'), '-o', str(out/'unsigned.apk')], check=True)
subprocess.run([str(build/'apksigner'), 'sign', '--ks', a.debug_keystore, '--ks-key-alias', 'androiddebugkey', '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', str(out/'config.en.apk'), str(out/'unsigned.apk')], check=True)
print(out/'config.en.apk')
