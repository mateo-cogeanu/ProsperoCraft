#!/usr/bin/env python3
"""Offline consumer startup through the original Minecraft argument gate, on host VMs."""
import argparse
from pathlib import Path
import subprocess
import sys
import tempfile

from host_toolchain import ROOT
from lts_client_inputs import clients, stage_client


def run(args, row, validate):
    major = row['javaMajor']
    version = row['id']
    group = 'lwjgl' + row['lwjgl'][0].split(':')[-1].replace('.', '')
    runtime = args.runtime_workspace.resolve()
    with tempfile.TemporaryDirectory(prefix='prospero-lts-game-') as name:
        work = Path(name)
        folder = work / 'publisher'
        stage_client(row, validate, args.cache_dir.resolve(), getattr(args, group).resolve(), folder)
        options = [f'-Dps5.mc{major}.hostEntryOnly=true', f'-Dps5.mc{major}.testRoot={work}',
                   f'-Dps5.mc{major}.jars={folder}', '-Xverify:all',
                   '--limit-modules=java.base,java.xml,java.prefs,java.datatransfer,java.desktop,java.logging,java.management,jdk.management,jdk.unsupported,jdk.zipfs']
        command = [sys.executable, runtime / 'tools/test_java_lts_startup.py',
                   '--major', str(major), '--boot-jdk', getattr(args, f'java{major}_home').resolve(),
                   '--llvm-home', args.llvm_home.resolve(), '--probe-dir', ROOT / 'client/java17_bootstrap',
                   '--register-stage', '--output-dir', work / 'test',
                   *['--vm-option=' + item for item in options]]
        result = subprocess.run(command, cwd=work, text=True, capture_output=True, timeout=90)
        log = work / f'mc120-java{major}-stages.log'
        stages = log.read_text() if log.exists() else ''
        required = ('Verified vanilla resource roots and blit shader through ZipFS',
                    'Actual management/native RuntimeMXBean identity passed',
                    f'Verified Minecraft {version} Java {major} LWJGL ',
                    'Default JCE and JSSE initialization passed',
                    f'Original Minecraft {version} parser reached required accessToken/version gate')
        if result.returncode or any(marker not in stages for marker in required):
            raise RuntimeError(f'{version} startup failed\n{stages[-1800:]}\n{result.stderr[-1800:]}')
        print(f'PASS {version} Java {major} {group} consumer, TLS, original parser and VM shutdown', flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('runtime-workspace', 'llvm-home', 'java17-home', 'java21-home', 'cache-dir',
                 'lwjgl331', 'lwjgl332', 'lwjgl333'):
        parser.add_argument('--' + name, type=Path, required=True)
    rows = clients()
    parser.add_argument('--version', action='append', choices=[r['id'] for r, _ in rows])
    args = parser.parse_args()
    for row, validate in rows:
        if not args.version or row['id'] in args.version:
            run(args, row, validate)


if __name__ == '__main__':
    main()
