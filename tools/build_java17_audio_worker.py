# SPDX-License-Identifier: GPL-3.0-or-later
"""Rebuild only the 331 audio bootstrap using the extracted build 352 relink kit.

Adapted from Shadow1363/MCVR worker.py. All other link inputs stay pinned."""

import argparse
import hashlib
import json
import subprocess as sp
import shutil
from pathlib import Path

p = argparse.ArgumentParser()
for name in ("runtime", "kit", "output", "jdk17"):
    p.add_argument("--" + name, required=True, type=Path)
a = p.parse_args()
rt = a.runtime.resolve()
kit = a.kit.resolve()
w = d = a.output.resolve()
sdk = rt / ".tools/ps5-payload-sdk"
tool = rt / "build/native/host/ps5-native-tool"


def run(*args):
    sp.run(args, check=True)


def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()


assert json.loads((kit / "manifest.json").read_text())["app_version"] == "01.000.352"
d.mkdir(parents=True, exist_ok=True)
(d / "libs").mkdir(exist_ok=True)
for path in (kit / "inputs").iterdir():
    if path.suffix in (".a", ".so"):
        link = d / "libs" / path.name.split("-", 1)[1]
        if not link.exists():
            link.symlink_to(path)
shutil.copyfile(a.jdk17 / "include/jni.h", d / "jni.h")
assert (
    sha(d / "jni.h")
    == "1266aea5b9f5d5db1cb6f8e5c6c43cfa7f80bc4f72d7fe42c6131bb939dc70f4"
)
base = [
    "-target",
    "x86_64-sie-ps5",
    "-fvisibility-nodllstorageclass=default",
    "-isysroot",
    sdk,
    "-isystem",
    sdk / "target/include",
    "-O2",
    "-fno-stack-protector",
    "-femulated-tls",
]
for group in ["331"]:
    data = json.loads((kit / f"worker-{group}.json").read_text())
    main = d / f"main-{group}.o"
    run(
        "clang++",
        "-DJNICALL=",
        "-isystem",
        sdk / "target/include/c++/v1",
        *base,
        "-I",
        d,
        "-I",
        a.jdk17 / "include/darwin",
        "-I",
        rt / "java25/lts/probe",
        "-I",
        rt / "native/renderer",
        "-I",
        rt / "src",
        "-std=c++20",
        "-Wall",
        "-Wextra",
        "-Werror",
        "-fno-plt",
        "-fno-exceptions",
        "-fno-rtti",
        "-ffunction-sections",
        "-fdata-sections",
        f'-DPROSPERO_JAVA17_WORKER="{group}"',
        *(["-DPROSPERO_JAVA17_EARLY_HEAP=1"] if group == "331" else []),
        "-c",
        "client/java17_bootstrap/startup.cpp",
        "-o",
        main,
    )
    (d / "startup.cpp").write_text(
        '#define PROSPERO_JAVA17_EARLY_HEAP 1\n#define PROSPERO_JAVA17_WORKER "331"\n'
        + Path("client/java17_bootstrap/startup.cpp").read_text()
    )
    for modified in [False, True]:
        name = ("java17-" if modified else "control") + group
        pie, elf, out = [d / (name + suffix) for suffix in [".pie", ".elf", ".bin"]]
        args = []
        for x in data["args"]:
            if x == "{OUTPUT}":
                x = pie
            elif x == "-L{LIBRARY_DIR}":
                x = "-L" + str(w / "libs")
            elif x.startswith("inputs/"):
                x = kit / x
            elif x.startswith("worker-inputs/"):
                if modified and x.endswith(f"-main-{group}.o"):
                    x = main
                else:
                    x = kit / x
            args.append(x)
        run("ld.lld", *args)
        run(
            tool,
            "link",
            "--in",
            pie,
            "--out",
            elf,
            "--stub-dir",
            sdk / "target/lib",
            *[
                v
                for lib in (
                    "SceAgc",
                    "SceAgcDriver",
                    "SceMouse",
                    "SceAudioIn",
                    "SceSystemService",
                )
                for v in ("--stub", w / "libs" / ("lib" + lib + ".so"))
            ],
            "--module-sdk",
            "0x02000009",
            "--companion-sdk",
            "0x08050001",
            "--file-name",
            "eboot.elf",
        )
        run(tool, "self", "--sign", "--in", elf, "--out", out, "--magic", "0x1D3D154F")
        run(tool, "self", "--inspect", "--file", out)
        print(name, sha(out), flush=True)
        if not modified:
            assert sha(pie) == data["elf"]
            assert sha(out) == sha(
                rt
                / "dist"
                / ("PPSA99911" if group == "331" else "PPSA99912")
                / "eboot.bin"
            )
        else:
            assert b"OpenAL PS5 backend selected" in out.read_bytes()
            (d / f"worker-{group}-link.json").write_text(
                json.dumps(list(map(str, args)), indent=2)
            )
