#!/usr/bin/env python3
"""Compare Controlify's embedded FFM downcalls with the scoped SDL3 registry."""
import argparse
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile


def downcalls(mod):
    with zipfile.ZipFile(mod) as archive, tempfile.TemporaryDirectory() as tmp:
        backend, = [name for name in archive.namelist()
                    if Path(name).name.startswith('sdl-backend-ffm-') and name.endswith('.jar')]
        jar = Path(tmp) / 'backend.jar'
        jar.write_bytes(archive.read(backend))
        with zipfile.ZipFile(jar) as embedded:
            classes = [name[:-6].replace('/', '.') for name in embedded.namelist()
                       if name.endswith('.class') and not name.startswith('META-INF/')]
        dump = subprocess.check_output(['javap', '-c', '-p', '-classpath', str(jar), *classes], text=True)
    names = set()
    symbol = None
    for line in dump.splitlines():
        if match := re.search(r'// String (SDL_\w+)$', line):
            symbol = match[1]
        if 'SdlFfmNative.downcall:' in line:
            if not symbol:
                raise ValueError(f'Unresolved downcall in {mod}')
            names.add(symbol)
            symbol = None
    if 'SDL_OpenGamepad' not in names:
        raise ValueError(f'Unexpected FFM format in {mod}')
    return names


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('registry', type=Path)
    parser.add_argument('mods', type=Path, nargs='+')
    args = parser.parse_args()
    source = args.registry.read_text()
    alias = re.search(r'\{"libSDL3\.so", (symbols_alias_\d+),', source)[1]
    table = source.split('static const Symbol ' + alias + '[]={', 1)[1].split('\n};', 1)[0]
    exports = set(re.findall(r'\{"(SDL_\w+)",', table))
    for mod in args.mods:
        names = downcalls(mod)
        if missing := names - exports:
            raise SystemExit(f'{mod.name} missing {sorted(missing)}')
        print(f'{mod.name} resolved {len(names)} SDL3 downcall names')


if __name__ == '__main__':
    main()
