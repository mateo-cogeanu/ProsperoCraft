"""Verified publisher and native binding inputs shared by LTS game probes."""
from concurrent.futures import ThreadPoolExecutor
import json
import shutil

from build_lwjgl333 import sha
from host_toolchain import ROOT
from prepare_client_261 import allowed, artifact_path, verified
from prepare_client_121 import validate_metadata as validate_121
from verify_client_120 import validate_metadata as validate_120


def clients():
    return [(row, validate) for series, validate in [('1.20', validate_120), ('1.21', validate_121)]
            for row in json.loads((ROOT / f'client/{series}.lock.json').read_text())['versions']]


def client_inputs(row, validate, cache, offline):
    version = row['id']
    meta = validate(row, verified(row['metadata'], cache / (version + '.json'), offline=offline))
    inputs = [(row['client'], cache / (version + '-client.jar'))]
    for lib in meta['libraries']:
        name = lib['name']
        if not allowed(lib) or ':natives-' in name or (
                version != '1.20' and name.startswith('io.netty:netty-transport-native-') and len(name.split(':')) > 3):
            continue
        pin = lib.get('downloads', {}).get('artifact')
        if pin:
            inputs.append((pin, cache / 'libraries' / artifact_path(pin['path'])))

    def verify(pair):
        verified(*pair, offline=offline)

    with ThreadPoolExecutor(max_workers=5) as pool:
        list(pool.map(verify, inputs))
    return meta, [path for _, path in inputs]


def stage_client(row, validate, cache, binding, output, *, offline=True):
    meta, jars = client_inputs(row, validate, cache, offline)
    version = row['lwjgl'][0].split(':')[-1]
    group = 'lwjgl' + version.replace('.', '')
    port = ROOT / 'client/ports' / group
    audit = json.loads((binding / 'java-audit.json').read_text())
    native = json.loads((binding / 'ps5/audit.json').read_text())
    overlay = binding / f'lwjgl-{version}-ps5-overlay.jar'
    originals = {p.name: sha(p) for p in jars if p.name.startswith('lwjgl-')}
    if (audit['version'] != version or native['version'] != version or
            audit['outputSha256'] != sha(overlay) or native['jniRuntimeMajor'] != row['javaMajor'] or
            native['outputSha256'] != sha(binding / 'ps5' / (group + '.o')) or
            native['nativePatchSha256'] != sha(port / '0002-ps5-native-ownership.patch') or
            audit['patchSha256'] != sha(port / '0001-ps5-java-dispatch.patch') or
            any(sha(port / n) != h for n,h in audit['localSourceSha256'].items()) or
            originals != audit['originalJarsSha256'] or len(originals) != len(row['lwjgl'])):
        raise ValueError(f"Expected matching Java {row['javaMajor']} and {group} audits")
    output.mkdir(parents=True, exist_ok=False)
    shutil.copy2(overlay, output / f'000-{group}-ps5-overlay.jar')
    for i, path in enumerate(jars, 1):
        shutil.copy2(path, output / (f'{i:03d}-' + path.name))
    names = [p.name for p in sorted(output.glob('*.jar'))]
    (output / 'classpath.list').write_text(''.join(n + '\n' for n in names), encoding='utf-8')
    (output / 'asset-index.txt').write_text(meta['assetIndex']['id'] + '\n', encoding='ascii')
    return {p.name: sha(p) for p in sorted(output.iterdir()) if p.is_file()}
