# SPDX-License-Identifier: GPL-3.0-or-later
"""Build the Java-only Fabric payload. Use the original build 352 signed workers."""
import argparse
import hashlib
from pathlib import Path
from subprocess import run as invoke


def run(*args):
    invoke(args, check=True)


parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--output', type=Path, required=True)
parser.add_argument('--mixin', type=Path, required=True)
a = parser.parse_args()
d = a.output
if hashlib.sha256(a.mixin.read_bytes()).hexdigest() != "03f0065023bfc3045d71bfb99872451d9ad5a0800a5a0dac34ab8c7d5c134f5d":
    raise ValueError("Expected pinned sponge-mixin 0.17.5+mixin.0.8.7")
src=Path('client/java17_bootstrap')
extra=d/'extra'
extra.mkdir(parents=True, exist_ok=True)
run('javac','--release','17','-d',d/'classes',src/'HelloLts.java')
run('javac','--release','8','-Xlint:-options','-d',d/'shim',*sorted((src/'fabric-compat').glob('*.java')))
run('jar','cf',extra/'mixin-logging.jar','-C',d/'shim','javax')
mod=src/'mcvr-compat'
run('javac','--release','17','-proc:none','-cp',a.mixin,'-d',d/'compat',mod/'OfflineUpdates.java')
run('jar','cf',extra/'mcvr-java17-compat.jar','-C',d/'compat','mcvr','-C',mod,'fabric.mod.json','-C',mod,'mcvr-java17.mixins.json')
