"""Bundle only the signed Java 17 workers, port files and shared runtime."""
import hashlib
import json
from pathlib import Path
import shutil
import subprocess


def install(runtime, app, candidate):
    records = {}
    titles = ('PPSA99885', 'PPSA99886') if candidate == '321' else ('PPSA99883', 'PPSA99884')
    if candidate == '322':
        titles = ('PPSA99887', 'PPSA99888')
    if candidate == '323':
        titles = ('PPSA99889', 'PPSA99890')
    if candidate == '324':
        titles = ('PPSA99891', 'PPSA99892')
    if candidate == '325':
        titles = ('PPSA99893', 'PPSA99894')
    if candidate == '326':
        titles = ('PPSA99895', 'PPSA99896')
    if candidate == '327':
        titles = ('PPSA99897', 'PPSA99898')
    if candidate == '328':
        titles = ('PPSA99899', 'PPSA99900')
    if candidate == '329':
        titles = ('PPSA99901', 'PPSA99902')
    if candidate in ('330', '331', '332', '333'):
        titles = ('PPSA99903', 'PPSA99904')
    if candidate == '334':
        titles = ('PPSA99905', 'PPSA99906')
    if candidate == '335':
        titles = ('PPSA99907', 'PPSA99906')
    if candidate == '336':
        titles = ('PPSA99909', 'PPSA99910')
    if candidate in ('337', '338', '339', '340', '341', '342', '343', '344', '345', '346', '347', '348', '349', '350', '351', '352', '353', '354', '355', '356'):
        titles = ('PPSA99911', 'PPSA99912')
    for group, title in zip(('331', '332'), titles):
        source = runtime / 'dist' / title
        worker = source / 'eboot.bin'
        fabric = Path('build/workers' + candidate)
        if candidate in ('353', '354') or (candidate == '356' and group == '331'):
            worker = fabric / f'java17-{group}.bin'
        if (source / 'sce_module/libc.prx').read_bytes() != (app / 'sce_module/libc.prx').read_bytes():
            raise ValueError('Different native C library in Java 17 worker')
        subprocess.run([runtime / 'build/native/host/ps5-native-tool', 'self', '--inspect', '--file', worker], check=True)
        files = {f'java17-{group}.bin': worker}
        for base in ('assets/java17', 'licenses'):
            for path in (source / base).rglob('*'):
                if not path.is_file():
                    continue
                dest = path.relative_to(source).as_posix()
                if base == 'licenses':
                    dest = 'licenses/java17/' + path.name
                if dest.endswith('.jar') and dest != f'assets/java17/extra/lwjgl{group}.jar':
                    raise ValueError('Unexpected bundled library')
                dest = dest.replace('/consumer-probe/', f'/consumer-{group}/')
                files[dest] = path
        if candidate in ('353', '354', '355', '356'):
            for item in ('classes/HelloLts.class', 'extra/mixin-logging.jar', 'extra/mcvr-java17-compat.jar'):
                files['assets/java17/' + item] = fabric / item
        if candidate == '356' and group == '331':
            files['assets/java17/port-source/consumer-331/startup.cpp'] = fabric / 'startup.cpp'
        for dest, path in files.items():
            sha = hashlib.sha256(path.read_bytes()).hexdigest()
            if dest in records and records[dest] != sha:
                raise ValueError('Java 17 workers disagree on ' + dest)
            records[dest] = sha
            (app / dest).parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, app / dest)
    (app.parent / 'java17-workers.json').write_text(json.dumps(records, indent=2)+'\n')


def verify(archive, work):
    records = json.loads((work / 'java17-workers.json').read_text())
    for name in ('java17-331.bin', 'java17-332.bin', 'assets/java17/classes/HelloLts.class',
                 'assets/java17/extra/lwjgl331.jar', 'assets/java17/extra/lwjgl332.jar',
                 'assets/java17/lib/modules', 'assets/java17/lib/libawt.so', 'assets/java17/lib/liblcms.so'):
        if name not in records:
            raise ValueError('Missing Java 17 file ' + name)
    for name, digest in records.items():
        if hashlib.sha256(archive.read('PPSA99874/' + name)).hexdigest() != digest:
            raise ValueError('Java 17 archive mismatch ' + name)
    return {'PPSA99874/' + name for name in records}
