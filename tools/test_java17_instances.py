#!/usr/bin/env python3
"""Offline test of packaged Java 25 to 17 transfer, publisher entry and LWJGL linkage."""
import argparse
from pathlib import Path
import subprocess
import tempfile

from audit_client_261 import RESOLVE_JAVA, jar_info
from host_toolchain import ROOT, java_home


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--fabric', action='store_true', help='Fetch real Fabric profiles and verify the Java 17 handoff')
    for key in ('app', 'cache', 'java17-home', 'java25-home'):
        parser.add_argument('--' + key, type=Path, required=True)
    args = parser.parse_args()
    cache = args.cache.resolve()
    assets = args.app.resolve() / 'assets'
    launcher, worker = assets / 'java25', assets / 'java17'
    java17 = java_home(args.java17_home, required_major=17) / 'bin'
    java25 = java_home(args.java25_home, required_major=25) / 'bin'
    # Match the packaged image so desktop-only modules cannot mask linkage failures.
    image = subprocess.check_output([java17 / 'jimage', 'list', worker / 'lib/modules'], text=True)
    modules = ','.join(line.split()[1] for line in image.splitlines() if line.startswith('Module: '))
    if not modules:
        raise ValueError('Missing Java 17 module inventory')
    fixtures = ROOT / 'tests/fixtures'
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp).resolve()
        for jdk, name, libraries, options in [
            (java25, 'Java17LaunchCheck', [launcher / 'classes', launcher / 'client-probe.jar',
               cache / 'libraries/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar'], [cache, work, *(['fabric'] if args.fabric else [])]),
            (java17, 'Java17ReceiveCheck', [worker / 'classes'], [work, cache, worker / 'extra'])
        ]:
            cp = ':'.join(map(str, [work, *libraries]))
            subprocess.run([jdk / 'javac', '-cp', cp, '-d', work, fixtures / (name + '.java')], check=True)
            limits = ['--limit-modules', modules] if jdk == java17 else []
            subprocess.run([jdk / 'java', *limits, '-cp', cp, name, *options], cwd=work, check=True)
        (work / 'Resolve261.java').write_text(RESOLVE_JAVA)
        subprocess.run([java17 / 'javac', work / 'Resolve261.java'], check=True)
        for group, versions in [('331', ['1.18', '1.18.1', '1.18.2', '1.19', '1.19.1', '1.19.2',
                                        '1.19.3', '1.19.4', '1.20', '1.20.1']),
                                ('332', ['1.20.2', '1.20.3', '1.20.4'])]:
            refs = set()
            for version in versions:
                refs.update(jar_info(cache / (version + '-client.jar'))[0])
            (work / 'refs').write_text('\n'.join('\t'.join(x) for x in sorted(refs)))
            jars = [work, worker / 'extra' / ('lwjgl' + group + '.jar'),
                    *(cache / 'libraries/org/lwjgl').glob('*/3.3.' + group[-1] + '/*.jar')]
            subprocess.run([java17 / 'java', '-cp', ':'.join(map(str, jars)),
                            'Resolve261', work / 'refs'], check=True)


if __name__ == '__main__':
    main()
