#!/usr/bin/env python3
"""Exercise original client argument parsing on host JDKs. No game, account or console launch."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile

from lts_client_inputs import client_inputs, clients


def check(row, validate, java, cache, offline):
    version = row['id']
    meta, jars = client_inputs(row, validate, cache, offline)
    # Missing required arguments stop before the game can open a window or use an account.
    with tempfile.TemporaryDirectory(prefix='prospero-lts-') as work:
        result = subprocess.run([java, '-Xverify:all', '-Xmx256m', '-cp',
                                 os.pathsep.join(str(path) for path in jars), meta['mainClass']],
                                cwd=work, capture_output=True, text=True, timeout=45)
    if (result.returncode != 1 or 'joptsimple.MissingRequiredOptionsException' not in result.stderr
            or 'accessToken' not in result.stderr or 'version' not in result.stderr):
        raise RuntimeError(f'{version} unexpected entry result {result.returncode}: {result.stderr[-1200:]}')
    print(f"{version} Java {row['javaMajor']} {row['lwjgl'][0]} verified {len(jars)} JARs, reached argument parser", flush=True)


def main():
    rows = clients()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cache-dir', required=True, type=Path)
    parser.add_argument('--java17-home', required=True, type=Path)
    parser.add_argument('--java21-home', required=True, type=Path)
    parser.add_argument('--version', action='append', choices=[row['id'] for row, _ in rows])
    parser.add_argument('--fetch-deps', action='store_true')
    args = parser.parse_args()
    runtimes = {17: args.java17_home.resolve(), 21: args.java21_home.resolve()}
    for major, home in runtimes.items():
        release = subprocess.check_output([home / 'bin/java', '--version'], text=True)
        if release.split()[1].split('.')[0] != str(major):
            parser.error(f'Expected Java {major} at {home}')
    for row, validate in rows:
        if not args.version or row['id'] in args.version:
            check(row, validate, runtimes[row['javaMajor']] / 'bin/java',
                  args.cache_dir.resolve(), not args.fetch_deps)


if __name__ == '__main__':
    main()
