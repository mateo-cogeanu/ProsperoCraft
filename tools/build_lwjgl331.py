#!/usr/bin/env python3
"""Build the isolated, genuine LWJGL 3.3.1 or 3.3.2 group for Vanilla 1.20–1.20.4."""
import argparse
import json
from pathlib import Path

from host_toolchain import ROOT, java_home
from build_lwjgl333 import build_java, build_native


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--binding', choices=('3.3.1','3.3.2'), default='3.3.1')
    parser.add_argument('--publisher-cache', required=True, type=Path)
    parser.add_argument('--cache-dir', type=Path)
    parser.add_argument('--output-dir', type=Path)
    parser.add_argument('--runtime-major', type=int, choices=(17,21,25), default=25)
    parser.add_argument('--java-home', type=Path)
    parser.add_argument('--runtime-workspace', type=Path)
    parser.add_argument('--ffi-include', type=Path)
    parser.add_argument('--ffi-library', type=Path)
    parser.add_argument('--cc')
    parser.add_argument('--lld')
    parser.add_argument('--part', choices=('java', 'native', 'all'), default='all')
    parser.add_argument('--host', action='store_true')
    parser.add_argument('--closure-reserve-count', type=int, choices=(64, 512), default=512)
    parser.add_argument('--fetch-deps', action='store_true')
    args = parser.parse_args()
    group = 'lwjgl' + args.binding.replace('.', '')
    if group == 'lwjgl332' and args.runtime_major != 17:
        parser.error('LWJGL 3.3.2 requires --runtime-major 17 for its JNI table layout')
    port = ROOT / 'client/ports' / group
    pin = json.loads((port / 'sources.json').read_text())
    rows = json.loads((ROOT / 'client/1.20.lock.json').read_text())['versions']
    versions = ('1.20', '1.20.1') if group == 'lwjgl331' else ('1.20.2', '1.20.3', '1.20.4')
    selected = [row for row in rows if row['id'] in versions]
    if (tuple(row['id'] for row in selected) != versions or pin['version'] != args.binding or
            pin['residentGroup'] != group or any(row['javaMajor'] != 17 or len(row['lwjgl']) != 7
            or any(not name.endswith(':' + args.binding) for name in row['lwjgl']) for row in selected)):
        raise ValueError('Unexpected 1.20 binding generation')
    row = selected[0]
    cache = (args.cache_dir or ROOT / '.tools' / group).resolve()
    work = (args.output_dir or ROOT / 'build' / group).resolve()
    cache.mkdir(parents=True, exist_ok=True)
    work.mkdir(parents=True, exist_ok=True)
    jdk = java_home(args.java_home, required_major=args.runtime_major)
    if args.part in ('java', 'all'):
        build_java(args, pin, jdk, cache, work, port=port, publisher_row=row)
    if args.part in ('native', 'all'):
        if args.ffi_include is None:
            parser.error('--ffi-include is required for native building')
        build_native(args, pin, jdk, cache, work, port=port)


if __name__ == '__main__':
    main()
