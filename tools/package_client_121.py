#!/usr/bin/env python3
"""Local candidate integrates experimental PS5 generational ZGC using exact accepted204 inputs. No releases.

Original343/OpenAL groups are retained byte for byte from the relink kit.
Main, explicit libjava handle hook, SDL, graphics inventory and matched333 are rebuilt.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import struct
import subprocess
from tempfile import TemporaryDirectory
import zipfile

from host_toolchain import ROOT, java_home
from build_controlify263_keyboard import MOD as CONTROLIFY_KEYBOARD_MOD, build as build_controlify_keyboard
from build_lwjgl333 import sha
from storage_bootstrap_policy import normalize

BASE_PACKAGE = '89167d01c7da0ece733b0dd8b7871a05ee38ff5f79ee45b4ce9beefc5d4c14a0'
BASE_RELINK = '4351224b234d2b16a688afc4d31f23f0c6badc30670d034ad065cc629bce9f0f'


TINYFD_JAR = 'lwjgl-tinyfd-3.4.1.jar'
TINYFD_SHA256 = '3ffad01103b6cbc8c12c7156691fd87a96f063600a5ff5c9087d321c6736963a'
TINYFD_CLASSPATH = '/app0/assets/java25/ports/' + TINYFD_JAR
OSHI6410_PIN = ROOT / 'client/ports/oshi6410/sources.json'
OSHI6410_JAR = 'oshi-6.4.10-ps5-platform.jar'
APP_VERSIONS = tuple(f'01.000.{number}' for number in (*range(248, 277), 278, 279, 280, 281, 282, 283, 284, 285, 286, 287, 288, 289, 290, 291, 292, 293, 294, 295, 296, 297, 298, 299, 300, 301, 302, 303, 304, 305, 306, 307, 308, 309, 310, 311, 312, 313, 314, 315, 316, 317, 319, 320, 321, 322, 323, 324, 325, 326, 327, 328, 329, 330, 331, 332, 333, 334, 335, 336, 337, 338, 339, 340, 341, 342, 343, 344, 345, 346, 347, 348, 349, 350, 351, 352, 353, 354, 355, 356))


def release121_gate(app_version):
    if app_version in ("01.000.272", "01.000.273", "01.000.274", "01.000.275", "01.000.276", "01.000.278", "01.000.279", "01.000.280", "01.000.281", "01.000.282", "01.000.283", "01.000.284", "01.000.285", "01.000.286", "01.000.287", "01.000.288", "01.000.289", "01.000.290", "01.000.291", "01.000.292", "01.000.293", "01.000.294", "01.000.295", "01.000.296", "01.000.297", "01.000.298", "01.000.299", "01.000.300", "01.000.301", "01.000.302", "01.000.303", "01.000.304", "01.000.305", "01.000.306", "01.000.307", "01.000.308", "01.000.309", "01.000.310", "01.000.311", "01.000.312", "01.000.313", "01.000.314", "01.000.315", "01.000.316", "01.000.317", "01.000.319", "01.000.320", "01.000.321", "01.000.322", "01.000.323", "01.000.324", "01.000.325", "01.000.326", "01.000.327", "01.000.328", "01.000.329", "01.000.330", "01.000.331", "01.000.332", "01.000.333", "01.000.334", "01.000.335", "01.000.336", "01.000.337", "01.000.338", "01.000.339", "01.000.340", "01.000.341", "01.000.342", "01.000.343", "01.000.344", "01.000.345", "01.000.346", "01.000.347", "01.000.348", "01.000.349", "01.000.350", "01.000.351", "01.000.352", "01.000.353", "01.000.354", "01.000.355", "01.000.356"):
        return b"vanilla-fabric-1.21-1.21.11-zink-v7\n"
    if app_version in ("01.000.265", "01.000.266", "01.000.267", "01.000.268", "01.000.269", "01.000.270", "01.000.271"):
        return b"vanilla-fabric-1.21-1.21.11-zink-v6\n"
    if app_version in ('01.000.258', '01.000.259', '01.000.260', '01.000.261', '01.000.262', '01.000.263', '01.000.264', '01.000.265', '01.000.266', '01.000.267', '01.000.268', '01.000.269', '01.000.270', '01.000.271'):
        return b'vanilla-fabric-1.21-1.21.11-zink-v5\n'
    if app_version == '01.000.257':
        return b'vanilla-1.21-1.21.11-zink-v4\n'
    return b'vanilla-1.21.9-1.21.11-zink-v3\n'


def extract(archive, directory, prefix=None):
    with zipfile.ZipFile(archive) as source:
        if source.testzip():
            raise ValueError('Input ZIP CRC failure')
        for info in source.infolist():
            if info.is_dir() or (prefix and not info.filename.startswith(prefix)):
                continue
            path = Path(info.filename)
            if path.is_absolute() or '..' in path.parts:
                raise ValueError('Unsafe input ZIP entry')
            target = directory / path
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(source.read(info))


HTTP_MODULE = 'java.net.http'
HTTP_IMAGE_AUDIT = 'http-client-image-audit.json'


def image_contents(jdk, image, destination):
    subprocess.run([str(jdk / 'bin/jimage'), 'extract', '--dir', str(destination), str(image)], check=True)
    return {path.relative_to(destination): sha(path) for path in destination.rglob('*') if path.is_file()}


def verify_hotspot_features(nm, hotspot, candidate):
    definitions = subprocess.check_output([str(nm), '-C', '--defined-only', '--format=just-symbols', str(hotspot)], text=True).splitlines()
    for required in ('ZCollectedHeap::initialize()', 'C2Compiler::initialize()'):
        if required not in definitions:
            raise ValueError('Required HotSpot feature is absent: ' + required)
    layout = subprocess.check_output([str(nm), '-C', '-S', '--defined-only', str(hotspot)], text=True)
    ledger = re.search(r'^\S+\s+([0-9a-f]+)\s+\w\s+ps5_native_direct::state\(\)::value$', layout, re.M)
    if ledger is None or int(ledger[1], 16) != (72 + 49152 * 32 if candidate in ("294", "295", "296", "297", "298", "299", "300", "301", "302", "303", "304", "305", "306", "307", "308", "309", "310", "311", "312", "313", "314", "315", "316", "317", "319", "320", "321", "322", "323", "324", "325", "326", "327", "328", "329", "330", "331", "332", "333", "334", "335", "336", "337", "338", "339", "340", "341", "342", "343", "344", "345", "346", "347", "348", "349", "350", "351", "352", "353", "354", "355", "356") else 64 + 32768 * 32):
        raise ValueError('Unexpected compiled full-budget native ledger storage')


def verify_http_image(jdk, original, expanded, legacy_unsafe=False):
    with TemporaryDirectory(prefix='prosperocraft-http-image-') as temporary:
        work = Path(temporary)
        old = image_contents(jdk, original, work / 'original')
        new = image_contents(jdk, expanded, work / 'expanded')
    added = new.keys() - old.keys()
    changed = {path for path in old.keys() & new.keys() if old[path] != new[path]}
    module_table = Path('java.base/jdk/internal/module/SystemModules$all.class')
    http_client = Path(HTTP_MODULE, 'java/net/http/HttpClient.class')
    expected_changes = {module_table}
    compatibility = None
    if legacy_unsafe:
        compatibility = json.loads((ROOT/'client/ports/java25-unsafe-compatibility.json').read_text())
        bridge = Path(compatibility['class'])
        if old.get(bridge) != compatibility['baseline_class_sha256'] or new.get(bridge) != compatibility['patched_class_sha256']:
            raise ValueError('Legacy Unsafe compatibility class differs from the pinned target build')
        expected_changes.add(bridge)
        for name, hashes in compatibility['build_resource_changes'].items():
            resource = Path(name)
            if resource.parts[0] != 'jdk.unsupported' or not resource.name.startswith('_the.jdk.unsupported_'):
                raise ValueError('Unexpected compatibility build metadata path')
            if old.get(resource) != hashes['baseline_sha256'] or new.get(resource) != hashes['patched_sha256']:
                raise ValueError('Legacy Unsafe build metadata differs from the pin')
            expected_changes.add(resource)
    if (old.keys() - new.keys() or changed != expected_changes
            or http_client not in added or Path(HTTP_MODULE, 'module-info.class') not in added
            or any(path.parts[0] != HTTP_MODULE for path in added)):
        raise ValueError('Expected only the java.net.http module and updated system module table')
    return {
        'module': HTTP_MODULE,
        'module_entries': len(added),
        'http_client_class_sha256': new[http_client],
        'baseline_image_sha256': sha(original),
        'image_sha256': sha(expanded),
        **({'legacy_unsafe_compatibility': compatibility} if compatibility else {}),
    }


def release_with_http_module(release):
    declaration = re.search(r'^MODULES="([^"]+)"$', release, re.M)
    if declaration is None or HTTP_MODULE in declaration[1].split():
        raise ValueError('Unexpected baseline Java module declaration')
    names = declaration[1].split()
    names.insert(names.index('java.naming') + 1, HTTP_MODULE)
    return release[:declaration.start(1)] + ' '.join(names) + release[declaration.end(1):]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('runtime-workspace', 'baseline-package', 'baseline-relink', 'base-header', 'llvm-home', 'lld', 'lwjgl333-build'):
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--presenter-object',type=Path,required=True)
    parser.add_argument('--graphics-build', type=Path, required=True)
    parser.add_argument('--sdl-build',type=Path,required=True)
    parser.add_argument('--oshi665-build',type=Path,required=True)
    parser.add_argument('--oshi6410-build', type=Path)
    parser.add_argument('--jna-build', type=Path)
    parser.add_argument('--hotspot-object', type=Path, required=True)
    parser.add_argument('--tinyfd-jar', type=Path, required=True)
    parser.add_argument('--java-home', type=Path)
    parser.add_argument('--http-module-image', type=Path, help='Target-built Java 25 image for builds 280 and later (lib/modules)')
    parser.add_argument('--controlify-jar', type=Path)
    parser.add_argument('--mixin-jar', type=Path)
    parser.add_argument('--minecraft-263-jar', type=Path)
    parser.add_argument('--output-dir', type=Path, required=True)
    parser.add_argument('--work-dir', type=Path, required=True)
    parser.add_argument('--app-version', choices=APP_VERSIONS, default=APP_VERSIONS[-1])
    parser.add_argument('--check-only', action='store_true', help='Compile/link/convert without signing or a candidate ZIP')
    args = parser.parse_args()
    if sha(args.tinyfd_jar) != TINYFD_SHA256:
        raise ValueError('Wrong publisher TinyFD 3.4.1 artifact')
    app_version = args.app_version
    candidate = app_version.split('.')[-1]
    if (candidate in ('280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356')) != (args.http_module_image is not None):
        parser.error('--http-module-image is required for builds 280 through 356')
    if candidate in ('281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        if not (args.controlify_jar and args.mixin_jar and args.minecraft_263_jar):
            parser.error('Builds 281 through 356 require --controlify-jar, --mixin-jar and --minecraft-263-jar')
    elif args.controlify_jar or args.mixin_jar or args.minecraft_263_jar:
        parser.error('Keyboard companion build inputs apply to builds 281 through 356')
    if (candidate in ('260', '261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356')) != (args.jna_build is not None):
        parser.error('--jna-build is required only for builds 260 through 356')
    if (candidate in ('257', '258', '259', '260', '261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356')) != (args.oshi6410_build is not None):
        parser.error('--oshi6410-build is required for builds 257 through 356')
    runtime, llvm, jdk = args.runtime_workspace.resolve(), args.llvm_home.resolve() / 'bin', java_home(args.java_home)
    work, output = args.work_dir.resolve(), args.output_dir.resolve()
    work.mkdir(parents=True, exist_ok=True)
    output.mkdir(parents=True, exist_ok=True)
    package = output / 'PPSA99874.zip'
    if package.exists():
        raise FileExistsError('Preserve existing candidate ZIP; choose a new output directory')
    if sha(args.baseline_package) != BASE_PACKAGE or sha(args.baseline_relink) != BASE_RELINK:
        raise ValueError('Exact accepted204 package/relink inputs required')
    baseline = work / 'baseline204'
    extract(args.baseline_relink, baseline)
    manifest = json.loads((baseline / 'manifest.json').read_text())
    for row in manifest['files']:
        if sha(baseline / row['path']) != row['sha256']:
            raise ValueError('Relink input mismatch: ' + row['path'])
    # Preserve204 bootstrap/VM policy and native consumer adapters exactly.
    source_base = baseline / 'consumer-source'
    for subtree in ('client/startup', 'client/save_headroom', 'client/bootstrap', 'client/native'):
        for original in (source_base / subtree).rglob('*'):
            if original.suffix in ('.c', '.cpp', '.h', '.hpp'):
                current = ROOT / original.relative_to(source_base)
                if not current.is_file():
                    raise ValueError('Missing204 native bootstrap source: ' + str(current))
                body = normalize(str(original.relative_to(source_base)), current.read_text()).encode()
                if str(original.relative_to(source_base)) == 'client/startup/bootstrap.cpp':
                    text, count = re.subn(r'^#ifdef PROSPERO_LWJGL333_CLOSURE_RESERVE\n.*?^#endif\n', '', body.decode(), flags=re.M | re.S)
                    if count != 2:
                        raise ValueError('Expected exactly the two explicit333 reserve bootstrap blocks')
                    text, count = re.subn(
                        r'^#if defined\(PROSPERO_CHUNK_WORKER_TRIAL\)\n.*?^#else\n(   \{const_cast<char \*>\("-XX:ActiveProcessorCount=4"\),nullptr\},\n)^#endif\n',
                        r'\1', text, flags=re.M | re.S)
                    if count != 1:
                        raise ValueError('Expected exactly one chunk worker override block')
                    text, count = re.subn(r'^#ifdef PROSPERO_CHUNK_WORKER_TRIAL\n.*?^#endif\n', '', text, flags=re.M | re.S)
                    if count != 1:
                        raise ValueError('Expected exactly one chunk worker selection block')
                    text, count = re.subn(r'^#ifdef PROSPERO_HOST_BETA\n(?:(?!^#else\n|^#endif\n).)*?(?:^#else\n(.*?))?^#endif\n',
                                          lambda match: match[1] or '', text, flags=re.M | re.S)
                    if count != 5:
                        raise ValueError('Expected five dedicated hosting bootstrap blocks')
                    body = text.encode()
                if hashlib.sha256(body).hexdigest() != sha(original):
                    raise ValueError('204 native bootstrap/policy changed beyond explicit overrides: ' + str(current))
    report_pin=json.loads((ROOT/'client/launcher/report-runtime.json').read_text())
    pin = json.loads((ROOT / 'client/ports/lwjgl333/runtime.json').read_text())
    for name, digest in pin['source_sha256'].items():
        expected=report_pin['source_sha256'].get(name,digest)
        if sha(runtime / name) != expected:
            raise ValueError('Wrong runtime namespace/report integration: ' + name)
    if sha(runtime / '.tools/java25/openjdk/build/ps5-bootstrap/support/native/java.base/libjava/NativeLibraries.o') != pin['nativeLibrariesObjectSha256']:
        raise ValueError('Target libjava needs the pinned137 build')
    report_pin=json.loads((ROOT/'client/launcher/report-runtime.json').read_text())
    for name,digest in report_pin['source_sha256'].items():
        if sha(runtime/name)!=digest:raise ValueError('Report runtime integration mismatch')
    build = args.lwjgl333_build.resolve()
    native = build / 'ps5/lwjgl333.o'
    overlay = build / 'lwjgl-3.3.3-ps5-overlay.jar'
    native_audit = json.loads((native.parent / 'audit.json').read_text())
    java_audit = json.loads((build / 'java-audit.json').read_text())
    if native_audit.get('staticCallbacks', False) != (candidate in ('352', '353', '354', '355', '356')):
        raise ValueError('Incorrect static callback policy')
    if native_audit.get('closureReserveCount', 64) != (512 if candidate in ('263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else 64):
        raise ValueError('Wrong callback reserve capacity for this candidate')
    if sha(native) != native_audit['outputSha256'] or sha(overlay) != java_audit['outputSha256']:
        raise ValueError('Stale333 native/overlay output')
    for name, key in [('0001-ps5-java-dispatch.patch', 'patchSha256')]:
        if sha(ROOT / 'client/ports/lwjgl333' / name) != java_audit[key]:
            raise ValueError('Rebuild333 overlay after source change')
    for name, key in [('0002-ps5-native-ownership.patch', 'nativePatchSha256'), ('0003-explicit-libffi-abi-selection.patch', 'ffiAbiPatchSha256')]:
        if sha(ROOT / 'client/ports/lwjgl333' / name) != native_audit[key]:
            raise ValueError('Rebuild333 native after source change')
    for name, digest in java_audit['localSourceSha256'].items():
        if sha(ROOT / 'client/ports/lwjgl333' / name) != digest:
            raise ValueError('Stale333 Java helper: ' + name)
    for file in (ROOT / 'client/ports/lwjgl333/bridge.c', ROOT / 'client/native/lwjgl_resident.c', ROOT / 'client/ports/libffi/closures_wx.c'):
        if sha(file) != native_audit['sourceUnitsSha256'][file.name]:
            raise ValueError('Stale333 native helper: ' + file.name)
    if sha(ROOT / 'client/ports/lwjgl/PS5Config.h') != native_audit['sharedConfigSha256']:
        raise ValueError('Stale333 target configuration')
    # Scope native allocator,stdio,etc imports to the existing actual graphics
    # provider. Matched333's own definitions get a separate runtime namespace.
    scoped = work / 'lwjgl333-scoped-imports.o'
    subprocess.run([str(llvm / 'llvm-objcopy'), '--redefine-syms=' + str(baseline / 'provider-bindings.txt'),
                    str(native), str(scoped)], check=True)
    sdl_build=args.sdl_build.resolve();sdl_object=sdl_build/'resident-sdl.o';sdl_audit=json.loads((sdl_build/'audit.json').read_text())
    if sha(sdl_object)!=sdl_audit['object_sha256']:raise ValueError('Stale SDL output')
    for name,digest in sdl_audit['port_sha256'].items():
        if sha(ROOT/'client/ports/sdl'/name)!=digest:raise ValueError('Stale SDL source: '+name)
    sdl_scoped=work/'sdl-scoped.o'
    subprocess.run([str(llvm/'llvm-objcopy'),'--redefine-syms='+str(baseline/'provider-bindings.txt'),str(sdl_object),str(sdl_scoped)],check=True)
    os_build=args.oshi665_build.resolve();os_overlay=os_build/'oshi-6.6.5-ps5-platform.jar';os_audit=json.loads((os_build/'audit.json').read_text())
    if sha(os_overlay)!=os_audit['output_sha256']:raise ValueError('Stale OSHI665 overlay')
    for name,digest in os_audit['source_sha256'].items():
        if sha(ROOT/'client/ports/oshi665'/name)!=digest:raise ValueError('Stale OSHI665 source: '+name)
    if args.oshi6410_build:
        old_overlay = args.oshi6410_build / OSHI6410_JAR
        old_audit = json.loads((args.oshi6410_build / 'audit.json').read_text())
        if (old_audit['version'] != '6.4.10' or old_audit['source_pin_sha256'] != sha(OSHI6410_PIN)
                or old_audit['output_sha256'] != sha(old_overlay)
                or old_audit['source_sha256'] != os_audit['source_sha256']):
            raise ValueError('Wrong or stale OSHI 6.4.10 overlay')
    graphics_build = args.graphics_build.resolve()
    graphics_object = graphics_build / 'graphics-support.o'
    graphics_audit = json.loads((graphics_build / 'audit.json').read_text())
    if sha(graphics_object) != graphics_audit['objects_sha256']['graphics-support.o']:
        raise ValueError('Stale graphics output')
    recipe = graphics_audit['wsi_diagnostics']['source_recipe']
    stack_patch = '0008-radv-shader-object-stage-storage.patch'
    if (stack_patch in recipe['patches']) != (candidate in ('250', '251', '252', '253', '254', '255', '256', '257', '258', '259', '260', '261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356')):
        raise ValueError('Wrong RADV shader-stage storage for this build')
    for category, directory in (('patches','zink'),('wsi_patches','mesa'),('wsi_headers','mesa')):
        for name, digest in recipe[category].items():
            if sha(ROOT / 'client/ports' / directory / name) != digest:
                raise ValueError('Stale graphics source: ' + name)
    presenter=args.presenter_object.resolve();presenter_audit=json.loads(presenter.with_suffix('.json').read_text());presentation_pin=json.loads((ROOT/'client/launcher/presentation-runtime.json').read_text())
    if sha(presenter)!=presenter_audit['output_sha256']:raise ValueError('Stale native presenter')
    for name,digest in presentation_pin['source_sha256'].items():
        if sha(runtime/name)!=digest:raise ValueError('Wrong presentation runtime source: '+name)
    for name,digest in presenter_audit['source_sha256'].items():
        if sha(runtime/name)!=digest:raise ValueError('Stale presenter object source: '+name)
    groups = []
    old_groups = {}
    for item in manifest['arguments']:
        match = re.fullmatch(r'inputs/\d+-embedded-([a-z0-9_]+)\.o', item)
        if match:
            old_groups[match[1]] = baseline / item
    core = {'jvm', 'java', 'zip', 'jimage', 'net', 'nio', 'verify', 'management', 'management_ext', 'awt', 'lcms'}
    if args.jna_build:
        jna_pin = json.loads((ROOT / 'client/launcher/jna-loader-runtime.json').read_text())
        jna_object = args.jna_build / 'jnidispatch.o'
        jna_audit = json.loads((args.jna_build / 'audit.json').read_text())
        if (jna_audit['host'] or sha(jna_object) != jna_pin['object_sha256']
                or jna_audit['output_sha256'] != sha(jna_object)
                or jna_audit['patches_sha256'] != jna_pin['patches_sha256']):
            raise ValueError('Wrong JNA checked-loader native build')
        for name, digest in jna_pin['source_sha256'].items():
            if sha(runtime / name) != digest:
                raise ValueError('JNA runtime source pin mismatch: ' + name)
        if candidate in ('262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
            provider = json.loads((ROOT / 'client/launcher/jna-provider.json').read_text())
            if (sha(jna_object) != provider['input_sha256']
                    or jna_audit['ffi_header_sha256'] != provider['ffi_header_sha256']
                    or native_audit['ffiHeadersSha256']['ffi.h'] != provider['ffi_header_sha256']):
                raise ValueError('JNA provider input or libffi ABI mismatch')
            exports = subprocess.check_output([str(llvm / 'llvm-nm'), '--defined-only', str(graphics_object), str(old_groups['ps5clientgpu'])], text=True)
            bindings = provider['bindings']
            allocator_bindings = dict(line.split() for line in (baseline / 'provider-bindings.txt').read_text().splitlines())
            for source, target in bindings.items():
                if source in ('malloc', 'calloc', 'free', 'strdup'):
                    if target != allocator_bindings[source] or not re.search(r'\b' + re.escape(target) + r'$', exports, re.M):
                        raise ValueError('JNA allocator provider mismatch: ' + source)
                elif target != 'lwjgl333_' + source or source not in ('ffi_closure_alloc', 'ffi_closure_free', 'ffi_prep_closure_loc'):
                    raise ValueError('JNA closure provider mismatch')
            if set(bindings) != {'malloc', 'calloc', 'free', 'strdup', 'ffi_closure_alloc', 'ffi_closure_free', 'ffi_prep_closure_loc'}:
                raise ValueError('Incomplete JNA allocation ownership')
            mapping = work / 'jna-provider-bindings.txt'
            mapping.write_text(''.join(a + ' ' + b + '\n' for a, b in bindings.items()))
            selected_jna = work / 'jnidispatch-scoped.o'
            subprocess.run([str(llvm / 'llvm-objcopy'), '--redefine-syms=' + str(mapping), str(jna_object), str(selected_jna)], check=True)
            if sha(selected_jna) != provider['scoped_object_sha256']:
                raise ValueError('JNA provider object differs from pin')
            jna_object = selected_jna
    for name, obj in old_groups.items():
        if name not in core:
            selected = sdl_scoped if name == 'ps5sdl' else obj
            if name == 'jnidispatch' and args.jna_build:
                selected = jna_object
            groups.append({'name': name, 'objects': [str(selected)]})
    groups.append({'name': 'lwjgl333', 'objects': [str(scoped)]})
    registry = work / 'registry'
    registry.mkdir(exist_ok=True)
    sync_pin = json.loads((ROOT / ('client/launcher/native-pressure-runtime.json' if candidate in ('294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else 'client/launcher/native-ledger-runtime.json' if candidate == '293' else 'client/launcher/extra-mutex-runtime.json')).read_text())
    if sha(args.hotspot_object) != sync_pin['object_sha256'] or sha(runtime / sync_pin['patch']) != sync_pin['patch_sha256']:
        raise ValueError('HotSpot object or source does not match the PS5 synchronization pin')
    if candidate in ('293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        verify_hotspot_features(llvm/'llvm-nm', args.hotspot_object, candidate)
    shutil.copyfile(args.hotspot_object, registry / 'embedded-jvm.o')
    imageio = registry / 'imageio-target'
    if not imageio.exists():
        imageio.symlink_to(runtime / 'build/java25/imageio-target', target_is_directory=True)
    spec = work / 'resident-libraries.json'
    spec.write_text(json.dumps(groups, indent=2) + '\n')
    command = ['--management-extensions', '--imageio', '--library-symbol-prefix', 'lwjgl333=lwjgl333_',
        '--library-alias', 'SDL3=ps5sdl', '--alias-symbol', 'SDL3:SDL_SetEventFilter=prospero_controlify_SetEventFilter',
        '--alias-symbol', 'SDL3:SDL_GetEventFilter=prospero_controlify_GetEventFilter',
        '--alias-symbol', 'SDL3:SDL_PollEvent=prospero_controlify_PollEvent',
        '--library-alias', 'libzstd-jni_dh-1.5.7-12=ps5zstddh',
        '--library-alias', 'zstd-jni_dh-1.5.7-12=ps5zstddh', '--library-alias', 'sqlitejdbc=ps5sqlitedh',
        '--external-libraries', str(spec)]
    if candidate in ('261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        if pin.get('scoped_jni_groups') != ['jnidispatch', 'ps5glfw', 'ps5openal']:
            raise ValueError('Missing native lookup ownership policy')
        for group in pin['scoped_jni_groups']:
            command.extend(['--library-scoped-handle', group])
    # Select a separate output workspace without changing runtime generator defaults.
    driver = work / 'generate-registry.py'
    driver.write_text('import sys\nfrom pathlib import Path\nsys.path.insert(0,' + repr(str(runtime / 'tools')) + ')\n'
        'import java25_builtin_runtime as generator\ngenerator.WORK=Path(' + repr(str(registry)) + ')\n'
        'sys.argv=["java25_builtin_runtime.py",*' + repr(command) + ']\ngenerator.main()\n')
    subprocess.run(['python3', str(driver)], check=True)
    app = work / 'PPSA99874'
    if app.exists():
        shutil.rmtree(app)
    extract(args.baseline_package, work, prefix='PPSA99874/')
    java = app / 'assets/java25'
    http_image_audit = None
    if args.http_module_image:
        image = java / 'lib/modules'
        http_image_audit = verify_http_image(jdk, image, args.http_module_image, legacy_unsafe=candidate in ('291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'))
        shutil.copyfile(args.http_module_image, image)
        (java / HTTP_IMAGE_AUDIT).write_text(json.dumps(http_image_audit, indent=2) + '\n')
        release = java / 'release'
        release.write_text(release_with_http_module(release.read_text()))
    keyboard_mod = None
    if args.controlify_jar:
        keyboard_mod = build_controlify_keyboard(jdk, args.controlify_jar, args.mixin_jar,
                                              args.minecraft_263_jar, java / 'ports' / CONTROLIFY_KEYBOARD_MOD)
    # Replace retired logo payloads too, not only the compiled picker pixels.
    shutil.copyfile(ROOT / 'client/launcher/instance_icons.hpp', java / 'launcher-toolkit/instance_icons.hpp')
    icons = ROOT / 'assets/launcher-icons'
    for directory, suffixes in (('launcher-icons', ('.svg', '.png')), ('launcher-icon-source', ('.svg',))):
        destination = java / directory
        for retired in ('flame', 'modrinth'):
            for suffix in suffixes:
                (destination / (retired + suffix)).unlink()
        for replacement in ('amethyst', 'compass'):
            for suffix in suffixes:
                shutil.copyfile(icons / (replacement + suffix), destination / (replacement + suffix))
        shutil.copyfile(icons / 'attribution.json', destination / 'attribution.json')
    shutil.copyfile(ROOT/'client/startup/log4j2-startup.xml',java/'log4j2-startup.xml')
    shutil.copyfile(overlay, java / 'ports' / overlay.name)
    (java/'graphics-resolution-audit.json').write_text(json.dumps(graphics_audit,indent=2)+'\n')
    shutil.copyfile(os_overlay,java/'ports'/os_overlay.name)
    (java/'oshi665-platform-audit.json').write_text(json.dumps(os_audit,indent=2)+'\n')
    if args.oshi6410_build:
        shutil.copyfile(old_overlay, java / 'ports' / OSHI6410_JAR)
        shutil.copyfile(OSHI6410_PIN, java / 'oshi6410-source-pin.json')
        (java / 'oshi6410-platform-audit.json').write_text(json.dumps(old_audit, indent=2) + '\n')
    (java/'sdl-resolution-audit.json').write_text(json.dumps(sdl_audit,indent=2)+'\n')
    shutil.copyfile(runtime / '.tools/java25/openjdk/build/ps5-bootstrap/support/modules_libs/java.base/libjava.so', java / 'lib/libjava.so')
    shutil.copyfile(registry / 'builtin-resident-audit.json', java / 'resident-libraries-audit.json')
    (java / 'lwjgl333-integration-audit.json').write_text(json.dumps({'runtime': pin, 'java': java_audit, 'native': native_audit,
        'importsScopedSha256': sha(scoped), 'groupSha256': sha(registry / 'embedded-lwjgl333.o'), 'console': 'NOT RUN'}, indent=2) + '\n')
    # Restore TinyFD to the parent that owns the other 26.x LWJGL bindings.
    header = args.base_header.read_text()
    cp_value = re.fullmatch(r'#pragma once\n#define CLIENT_CLASSPATH_OPTION "([^"\n]+)"\s*', header)
    if not cp_value or cp_value[1].encode() + b'\0' not in (baseline / 'inputs/104-main.o').read_bytes():
        raise ValueError('Classpath header differs from actual accepted204 main object')
    if 'lwjgl-tinyfd' in cp_value[1]:
        raise ValueError('Unexpected existing TinyFD classpath entry')
    tinyfd = java / 'ports' / TINYFD_JAR
    shutil.copyfile(args.tinyfd_jar, tinyfd)
    (work / 'client_classpath.hpp').write_text(
        header.replace(cp_value[1], cp_value[1] + ':' + TINYFD_CLASSPATH))
    from build_launcher_toolkit import dispatch
    dispatch(work)
    parent = [java / 'ports/lwjgl-3.4.3-ps5-modules.jar', java / 'ports/lwjgl-3.4.3-ps5-platform.jar',
              java / 'ports/lwjgl-glfw-3.4.1-ps5-callback343.jar', tinyfd, *sorted((java / 'client/jars').glob('*.jar')), java / 'client-probe.jar']
    jit_pin = json.loads((ROOT / 'client/launcher/jit-warmup-runtime.json').read_text())
    jit_source = runtime / jit_pin['path']
    if sha(jit_source) != jit_pin['sha256']:
        raise ValueError('Tiered warmup source does not match runtime pin')
    classes = work / 'classes'
    shutil.rmtree(classes, ignore_errors=True)
    classes.mkdir()
    subprocess.run([str(jdk / 'bin/javac'), '--release', '25', '-cp', os.pathsep.join(map(str, parent)),
                    '-d', str(classes), str(ROOT / 'client/startup/ClientStartup25.java'), str(jit_source),
                    *map(str, sorted((ROOT / 'client/launcher/java').glob('*.java')))], check=True)
    files = list(classes.rglob('*.class'))
    names = {f.relative_to(classes).as_posix() for f in files}
    jar = java / 'client-probe.jar'
    temporary = jar.with_suffix('.tmp')
    with zipfile.ZipFile(jar) as original, zipfile.ZipFile(temporary, 'w', zipfile.ZIP_DEFLATED) as out:
        for info in original.infolist():
            if info.filename not in names and info.filename not in ('prosperocraft-build.properties', 'prosperocraft-121.txt'):
                out.writestr(info, original.read(info))
        for file in files:
            out.writestr(file.relative_to(classes).as_posix(), file.read_bytes())
        out.writestr('prosperocraft-build.properties', ('app_version='+app_version+'\ntitle_id=PPSA99874\n').encode())
        out.writestr('prosperocraft-121.txt', release121_gate(app_version))
    temporary.replace(jar)
    for file in files:
        destination = java / 'classes' / file.relative_to(classes)
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(file, destination)
    (java / 'classes/prosperocraft-build.properties').write_text('app_version='+app_version+'\ntitle_id=PPSA99874\n')
    (java / 'classes/prosperocraft-121.txt').write_bytes(release121_gate(app_version))
    param = json.loads((app / 'sce_sys/param.json').read_text())
    if not int(param.get('attribute3',0))&0x40:raise ValueError('120Hz title declaration missing')
    param['contentVersion'] = app_version
    param['downloadDataSize'] = 4096
    (app / 'sce_sys/param.json').write_text(json.dumps(param, indent=2) + '\n')
    sdk = runtime / '.tools/native-sdk/ps5-payload-sdk'
    flags = ['-target', 'x86_64-sie-ps5', '-fvisibility-nodllstorageclass=default', '-isysroot', str(sdk),
             '-isystem', str(sdk / 'target/include/c++/v1'), '-isystem', str(sdk / 'target/include'),
             '-march=x86-64', '-mno-avx', '-mno-avx2', '-mno-fma', '-O2', '-fno-stack-protector',
             '-fno-plt', '-femulated-tls', '-ffunction-sections', '-fdata-sections']
    main_obj = work / ('main'+candidate+'.o')
    gc_flags = ['-DPROSPERO_ZGC_SINGLE_OLD_WORKER=1'] if candidate in ('249', '250', '251', '252', '253', '254', '255', '256', '257', '258', '259', '260', '261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else []
    if candidate in ('292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        gc_flags.extend(['-DPROSPERO_LARGE_MOD_HEAP=1', '-DPROSPERO_EXTENDED_NATIVE_DIRECT=1'])
    if candidate in ('294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        gc_flags.append('-DPROSPERO_MOD_MEMORY_PRESSURE=1')
    graphics_flags = ['-DPROSPERO_ZINK_PIPELINE_SHADERS=1'] if candidate in ('252', '253', '254', '255', '256', '257', '258', '259', '260', '261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else []
    if candidate in ('253', '254', '255', '256', '257', '258', '259', '260', '261', '262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        graphics_flags.append('-DPROSPERO_ZINK_SYNC_COMPILE=1')
    if candidate in ('285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        graphics_flags.append('-DPROSPERO_PERSISTENT_SHADER_CACHE=1')
    if candidate in ('303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        graphics_flags.append('-DPROSPERO_HOST_BETA=1')
    if candidate == '297':
        graphics_flags.append('-DPROSPERO_ZINK_ORDER_TRIAL=1')
    if candidate == '298':
        graphics_flags.append('-DPROSPERO_ZINK_BARRIER_TRIAL=1')
    if candidate == '299':
        graphics_flags.append('-DPROSPERO_RADV_HIZ_TRIAL=1')
    if candidate == '254':
        graphics_flags.append('-DPROSPERO_FABRIC261_OBSERVER=1')
    if candidate in ('266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        graphics_flags.append('-DPROSPERO_WORLD2612_OBSERVER=1')
    if candidate == '255':
        graphics_flags.append('-DPROSPERO_SAVE263_OBSERVER=1')
    worker_flags = ['-DPROSPERO_CHUNK_WORKERS_5=1'] if candidate in ('275', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else []
    if candidate in ('347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        worker_flags.append('-DPROSPERO_FABRIC_WORKERS_6=1')
    if candidate == '276':
        worker_flags.append('-DPROSPERO_CHUNK_WORKER_TRIAL=1')
    # Keep the tested 352 native launcher. Java and SFO metadata identify the package.
    native_version = '01.000.352' if candidate in ('354', '355', '356') else app_version
    subprocess.run([str(llvm / 'clang++'), *flags, *gc_flags, *graphics_flags, *worker_flags, '-DPROSPERO_APP_VERSION="'+native_version+'"', '-DPROSPERO_LWJGL333_CLOSURE_RESERVE=' + str(512 if candidate in ('263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else 64), '-std=c++20',
        '-Wall', '-Wextra', '-Werror', '-fno-exceptions', '-fno-rtti',
        *['-I' + str(p) for p in (runtime / 'native/renderer', runtime / 'build/native', runtime / 'src',
          runtime / 'native', work, ROOT / 'client/native', ROOT / 'client/launcher/toolkit/src',
          ROOT / '.tools/PS5_Mesa/include', runtime / 'java25/probe', runtime / 'java25/platform')],
        '-c', str(ROOT / 'client/save_headroom/bootstrap.cpp'), '-o', str(main_obj)], check=True)
    emutls_backend = work / 'emutls-backend.o'
    subprocess.run([str(llvm / 'clang++'), *flags, '-std=c++20',
        '-Wall', '-Wextra', '-Werror', '-fno-exceptions', '-fno-rtti',
        '-I' + str(runtime / '.tools/java25/openjdk/src/hotspot/share'),
        '-c', str(runtime / 'java25/probe/emutls_alloc.cpp'),
        '-o', str(emutls_backend)], check=True)
    storage_fault=work/'storage-fault.o'
    fault_renames=['-Dps5shaderc_fault_'+suffix+'=prospero_storage_fault_'+suffix for suffix in ('begin','end','status','extended_status')]
    subprocess.run([str(llvm/'clang'),*flags,'-fPIC',*fault_renames,'-c',str(ROOT/'client/ports/shaderc/fault.c'),'-o',str(storage_fault)],check=True)
    libraries = work / 'libraries'
    libraries.mkdir(exist_ok=True)
    for row in manifest['files']:
        file = baseline / row['path']
        if file.suffix in ('.a', '.so'):
            destination = libraries / file.name.split('-', 1)[1]
            if not destination.exists():
                os.link(file, destination)
    pie = work / ('client121-'+candidate+'-symbols.elf')
    replacements = {'inputs/062-backend.o': emutls_backend, 'inputs/031-embedded-jvm.o': registry / 'embedded-jvm.o', 'inputs/022-renderer.o':presenter,'inputs/110-graphics-support.o': graphics_object, 'inputs/104-main.o': main_obj, 'inputs/044-embedded-ps5sdl.o': registry/'embedded-ps5sdl.o', 'inputs/032-embedded-java.o': registry / 'embedded-java.o',
                    'inputs/109-builtin-libraries.o': registry / 'builtin-libraries.o'}
    if args.jna_build:
        replacements['inputs/048-embedded-jnidispatch.o'] = registry / 'embedded-jnidispatch.o'
    link = []
    for item in manifest['arguments']:
        if item == '{OUTPUT}':
            link.append(str(pie))
        elif item == '-L{LIBRARY_DIR}':
            link.append('-L' + str(libraries))
        elif item in replacements:
            if item.endswith('-builtin-libraries.o'):
                link.append(str(registry / 'embedded-lwjgl333.o'))
            link.append(str(replacements[item]))
        elif item.startswith('inputs/'):
            link.append(str(baseline / item))
        else:
            link.append(item)
    link.append(str(storage_fault))
    if candidate in ('300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        legacy_upload = work / 'legacy-buffer-upload.o'
        subprocess.run([str(llvm / 'clang'), *flags, '-std=c11', '-Wall', '-Wextra', '-Werror',
                        *(['-DPS5_PROBE_MAPPED_UPLOAD', '-DPS5_CLIENT_UPLOAD_LOG'] if candidate in ('347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else []),
                        '-c', str(ROOT / 'client/ports/zink/legacy_buffer_upload.c'), '-o', str(legacy_upload)],
                       check=True)
        link.extend(['--wrap=clientgpu_ps5zink_get_proc_address', str(legacy_upload)])
    response = work / ('link'+candidate+'.rsp')
    response.write_text('\n'.join(json.dumps(x) for x in link) + '\n')
    subprocess.run([str(args.lld.absolute()), '@' + str(response)], check=True)
    converter = runtime / 'build/native/host/ps5-native-tool'
    elf = work / 'eboot.elf'
    stubs = [baseline / name for name in ('inputs/029-libSceMouse.so', 'inputs/030-libSceAudioIn.so',
                                        'inputs/027-libSceAgc.so', 'inputs/028-libSceAgcDriver.so')]
    subprocess.run([str(converter), 'link', '--in', str(pie), '--out', str(elf), '--stub-dir', str(sdk / 'target/lib'),
        *sum([['--stub', str(p)] for p in stubs], []), '--module-sdk', '0x02000009', '--companion-sdk', '0x08050001', '--file-name', 'eboot.elf'], check=True)
    if args.check_only:
        print(f'PASS{candidate} target compile/link/converter; no signed candidate ZIP')
        return
    subprocess.run([str(converter), 'self', '--sign', '--in', str(elf), '--out', str(app / 'eboot.bin'), '--magic', '0x1D3D154F'], check=True)
    subprocess.run([str(converter), 'self', '--inspect', '--file', str(app / 'eboot.bin')], check=True)
    if candidate in ('342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        shutil.copyfile(ROOT/'notices/Lucide-LICENSE.txt',app/'licenses/Lucide-LICENSE.txt')
    notice = app / 'licenses/LWJGL333-PORT.txt'
    notice.write_text('Matched genuine LWJGL3.3.3+5 PS5 Java platform/dispatch overlay and native JNI group.\n'
        'Upstream: https://github.com/LWJGL/lwjgl3/tree/f0ec1437a6149dae00eaa27c47268e5e4efb129f\n'
        'Port source: https://github.com/mateo-cogeanu/ProsperoCraft/tree/main/client/ports/lwjgl333\n'
        'Original publisher game/library JARs are downloaded, verified and retained intact.\n'
        'Only listed platform/dispatch classes take precedence in the separate333 owner; no game remapping/transformation.\n'
        'Bootstrap integration is GPL-3.0-or-later; LWJGL source/patches BSD-3-Clause; STB individual upstream notices retained.\n')
    (java/'native-presentation-audit.json').write_text(json.dumps({'runtime':presentation_pin,'build':presenter_audit},indent=2)+'\n')
    for name in presentation_pin['source_sha256']:
        destination=java/'native-presentation-source'/name;destination.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(runtime/name,destination)
    storage_sources=('client/launcher/storage_paths.hpp','client/launcher/native_menu.hpp','client/launcher/report-runtime.json','client/ports/shaderc/fault.c','client/ports/openal/startup_boundary.hpp','client/ports/sdl/ps5_startup_boundary.h','client/startup/log4j2-startup.xml','client/startup/file_pressure_report.hpp','client/startup/shader_cache_budget.hpp')
    for name in storage_sources:
        destination=java/'storage-source'/name;destination.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(ROOT/name,destination)
    for name in report_pin['source_sha256']:
        destination=java/'storage-source/runtime'/name;destination.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(runtime/name,destination)
    (java/'storage-path-audit.json').write_text(json.dumps({'runtime':report_pin,'source_sha256':{name:sha(ROOT/name) for name in storage_sources},'fault_object_sha256':sha(storage_fault),'fault_symbols':'prospero_storage_fault_*; original shaderc group remains retained','default':'download0 for reports and temporary files; verified existing shared catalogs are preserved without further migration','console':'NOT TESTED'},indent=2)+'\n')
    shutil.copytree(ROOT/'client/ports/oshi665',java/'oshi665-source',dirs_exist_ok=True)
    source_sdl=java/'sdl-resolution-source';source_sdl.mkdir(exist_ok=True)
    shutil.copyfile(ROOT/'client/ports/mesa/0011-videoout-launcher-resolutions.patch',source_sdl/'0011-videoout-launcher-resolutions.patch')
    for name in ('SDL_ps5video.c','ps5_display_mode.h'):
        shutil.copyfile(ROOT/'client/ports/sdl'/name,source_sdl/name)
    shutil.copytree(ROOT / 'client/ports/lwjgl333', java / 'lwjgl333-source', dirs_exist_ok=True)
    shared_source = java / 'lwjgl333-source/shared-libffi'
    shared_source.mkdir(exist_ok=True)
    shutil.copyfile(ROOT / 'client/ports/libffi/closures_wx.c', shared_source / 'closures_wx.c')
    if candidate in ('319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        from package_java17_workers import install
        install(runtime, app, candidate)
    with zipfile.ZipFile(package, 'w', zipfile.ZIP_DEFLATED) as archive:
        for file in sorted(app.rglob('*')):
            if file.is_file():
                info = zipfile.ZipInfo(file.relative_to(work).as_posix())
                info.external_attr = 0o100777 << 16
                info.compress_type = zipfile.ZIP_DEFLATED
                archive.writestr(info, file.read_bytes())
    record = {'app_version': app_version, 'title_id': 'PPSA99874', 'package_sha256': sha(package),
        'package_bytes': package.stat().st_size, 'baseline_package_sha256': BASE_PACKAGE, 'baseline_relink_sha256': BASE_RELINK,
        'symbols_sha256': sha(pie), 'eboot_sha256': sha(app / 'eboot.bin'), 'runtime': pin,
        'jnaLoaderRuntime': jna_pin if args.jna_build else None,
        'jnaProvider': provider if candidate in ('262', '263', '264', '265', '266', '267', '268', '269', '270', '271', '272', '273', '274', '275', '276', '278', '279', '280', '281', '282', '283', '284', '285', '286', '287', '288', '289', '290', '291', '292', '293', '294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356') else None,
        'parentNativeGroupsRetainedSha256': {n: sha(p) for n, p in old_groups.items() if n not in ('jvm','java','ps5sdl') and not (args.jna_build and n == 'jnidispatch')},
        'javaRuntimeClassesAndImage': 'exact204 modules retained; native libjava handle hook rebuilt',
        'compilerTlsBackendSha256': sha(emutls_backend),
        'compilerTlsSourceSha256': sha(runtime / 'java25/probe/emutls_alloc.cpp'),
        'newGroupSha256': sha(registry / 'embedded-lwjgl333.o'), 'overlaySha256': sha(overlay),
        'source_commit': subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip(),
        'source_tree': 'modified' if subprocess.check_output(['git', 'status', '--porcelain'], text=True).strip() else 'clean',
        'scope': 'Select genuine generational ZGC with PS5 direct-memory physical backing and C2 tier4.',
        'tinyfd_sha256': TINYFD_SHA256, 'jitWarmupRuntime': jit_pin, 'extraMutexRuntime': sync_pin,
        'nativePresenterSha256':sha(presenter),'presentationRuntime':presentation_pin,'graphicsSupportSha256':sha(graphics_object),'newSdlGroupSha256':sha(registry/'embedded-ps5sdl.o'),'oshi665Sha256':sha(os_overlay),
        'console': 'NOT TESTED', 'releaseStore': 'No action'}
    if http_image_audit:
        record['javaRuntimeClassesAndImage'] = 'Target-built java.net.http added to the existing Java 25 module set'
        record['httpModuleImage'] = http_image_audit
        record['scope'] = 'Add OpenJDK java.net.http for mods using HttpClient, including OpSec on Fabric 26.3.'
    if keyboard_mod:
        record['controlifyKeyboardModSha256'] = sha(keyboard_mod)
        record['scope'] = 'Keep Controlify 3.5.3 overlay editors focused and repair fallback Backspace on Fabric 26.3.'
    if args.oshi6410_build:
        record['oshi6410Sha256'] = sha(old_overlay)
        record['publisher121LockSha256'] = sha(ROOT / 'client/1.21.lock.json')
    if candidate == '282':
        record['scope'] = 'Disable per-method compilation logging after the startup warmup for Fabric 26.3.'
    if candidate == '283':
        record['scope'] = 'Capture bounded frame-duration summaries during Fabric 26.3 gameplay.'
    if candidate == '284':
        record['scope'] = 'Sample the render-thread stack during long frames on Fabric 26.3.'
    if candidate == '285':
        record['scope'] = 'Provision Mesa’s persistent shader cache before graphics initialization and retain Fabric 26.3 frame diagnostics.'
    if candidate == '286':
        record['scope'] = 'Start a fresh launcher library when only Mesa’s shader cache exists.'
    if candidate == '287':
        record['scope'] = 'Create local offline profiles and download and launch instances without Microsoft sign-in.'
    if candidate == '288':
        record['scope'] = 'Toggle installed mods without uninstalling, retaining disabled files and dependency intent.'
    if candidate in ('294', '295', '296', '297', '298', '299', '300', '301', '302', '303', '304', '305', '306', '307', '308', '309', '310', '311', '312', '313', '314', '315', '316', '317', '319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        record['scope'] = 'Reduce native ledger scanning and relax GC pressure during large-mod gameplay.'
    if candidate == '297':
        record['scope'] = 'Test ordered Zink submission for intermittent GUI glyph corruption.'
    if candidate == '298':
        record['scope'] = 'Test full Zink memory barriers for intermittent GUI glyph corruption.'
    if candidate == '299':
        record['scope'] = 'Test RADV depth attachments without hierarchical depth for intermittent GUI glyph corruption.'
    if candidate == '300':
        record['scope'] = 'Isolate legacy dynamic vertex uploads from Mesa same-size storage reuse on 1.21 and 1.21.1.'
    if candidate == '301':
        record['scope'] = 'Prevent the reported Vitrail and Sodium conflict on Fabric 26.3.'
    if candidate == '302':
        record['scope'] = 'Restore quiet gameplay compilation logs and bounded slow-frame diagnostics on Fabric 26.3.'
    if candidate == '303':
        record['scope'] = 'Early beta dedicated Vanilla 26.x LAN hosting inside ProsperoCraft.'
    if candidate == '304':
        record['scope'] = 'Scrollable Settings with opt-in Servers, background selection and vibration.'
    if candidate == '305':
        record['scope'] = 'Centered scrollable Settings and a dedicated hosting dashboard before Accounts.'
    if candidate == '306':
        record['scope'] = 'Wider launcher Settings and dedicated hosting with larger controls and a prominent network address.'
    if candidate == '307':
        record['scope'] = 'Servers before Settings; browser server control at /s with QR, console, players, uptime and server.properties editing.'
    if candidate == '308':
        record['scope'] = 'Hold X to confirm stop/delete/uninstall, dimmed tabs while hosting, result toasts, download speed and time left, browser drag and drop.'
    if candidate == '309':
        record['scope'] = 'Keep failed and skipped browser uploads available for retry.'
    if candidate == '310':
        record['scope'] = 'Set a custom seed before creating a Vanilla server world and retain browser upload retries.'
    if candidate == '311':
        record['scope'] = 'Manage separate named Vanilla server instances on PS5 and in the paired browser.'
    if candidate == '312':
        record['scope'] = 'Server instance list and detail redesign on PS5 and in the paired browser manager'
    if candidate in ('319', '320', '321', '322', '323', '324', '325', '326', '327', '328', '329', '330', '331', '332', '333', '334', '335', '336', '337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        record['scope'] = 'Local Vanilla Java 17 instance testing with process replacement and matched LWJGL 3.3.1/3.3.2'
    if candidate == '330':
        record['scope'] = 'Vanilla 1.20.1 availability and upcoming Java 17 versions and loaders'
    if candidate == '329':
        record['scope'] = 'Java 17 native allocation fallback for world generation'
    if candidate == '328':
        record['scope'] = 'Java 17 bounded C2 compilation and reduced code cache reservation'
    if candidate == '327':
        record['scope'] = 'Java 17 early metaspace reservation for world creation'
    if candidate == '326':
        record['scope'] = 'Java 17 bounded profiling locks and nested save directories'
    if candidate == '325':
        record['scope'] = 'Java 17 tiered compilation and frame pacing measurements'
    if candidate == '324':
        record['scope'] = 'Java 17 direct uploads outside full-bright batches'
    if candidate == '323':
        record['scope'] = 'Java 17 world generation heap headroom trial'
    if candidate == '322':
        record['scope'] = 'Java 17 controller service startup and full-bright vertex submission trial'
    if candidate == '321':
        record['scope'] = 'Java 17 launcher cache and instance NIO canonical paths for ZipFS'
    if candidate == '320':
        record['scope'] = 'Verified metadata reuse, Mojang metadata failover and bounded retries with Java 17 Vanilla instances'
    if candidate == '317':
        record['scope'] = 'Import singleplayer Java Edition worlds through the paired browser manager on the existing Java 25 runtime.'
    if candidate == '316':
        record['scope'] = 'Scrollable Modrinth search, grid actions and loader-aware instance settings.'
    if candidate == '315':
        record['scope'] = 'Storage overview, verified cache cleanup, launch failure guidance and rounded content icons.'
    if candidate == '314':
        record['scope'] = 'Scrollable installed content list and grid with local search and mod filters.'
    if candidate == '313':
        record['scope'] = 'Edit Vanilla server settings on PS5 and supply server instance data to the paired browser.'
    if candidate == '296':
        record['scope'] = 'Quiet gameplay JIT logging and sample menu/world frame durations on Vanilla and Fabric 1.21 and 1.21.1.'
    if candidate == '295':
        record['scope'] = 'Apply Controlify screen guide preset on Fabric 1.21 and 1.21.1.'
    if candidate == '293':
        record['scope'] = 'Cover the existing512MiB native budget with32768 mapping slots; retain292 Java/native memory ceilings.'
    if candidate == '292':
        record['scope'] = 'Large-mod memory trial: 3GiB maximum heap, retained 128MiB initial/1.5GiB ZGC soft target, 512MiB native fallback budget.'
    if candidate == '291':
        record['scope'] = 'Restore legacy Unsafe class initialization for Cobblemon bundled GraalJS on Java 25.'
    if candidate == '290':
        record['scope'] = 'Scoped Cobblemon 1.8.4 Java 25 compatibility test using Fabric dependency overrides.'
    elif candidate == '289':
        record['scope'] = 'Stream nested Fabric metadata so large Cobblemon bundled libraries can be scanned with bounded memory.'
    (output / 'build-audit.json').write_text(json.dumps(record, indent=2) + '\n')
    (output / 'SHA256SUMS').write_text(record['package_sha256'] + '  PPSA99874.zip\n')
    shutil.copyfile(pie, output / pie.name)
    print(f'LOCAL{candidate}', package, 'SHA256', record['package_sha256'])


if __name__ == '__main__':
    main()
