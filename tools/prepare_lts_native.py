#!/usr/bin/env python3
"""Check an LTS game's PS5 resident native groups without making an installable title."""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys

from build_lwjgl333 import sha
from host_toolchain import ROOT
from package_java17_bootstrap import (graphics_options, scope_lwjgl_allocator,
                                      scope_openal_filebuf, stage_openal_iostream)


def check_openal_paths(llvm, elf):
    """Check the final call chain that trapped on the PS5 in probe 052."""
    normalize = 'ps5openal_sdk__ZNKSt3__14__fs10filesystem4path16lexically_normalEv'

    def calls(name):
        text = subprocess.check_output([llvm / 'llvm-objdump', '-d', '--disassemble-symbols=' + name,
                                        elf], text=True)
        return {line.split('<')[-1].split('>')[0] for line in text.splitlines()
                if 'callq' in line and '<' in line}

    config = calls('_Z12ReadALConfigv')
    paths = calls(normalize)
    if (normalize not in config or not {'ps5openal__Znwm', 'ps5openal__ZdlPv'} <= paths
            or {'_Znwm', '_ZdlPv', '_Znam', '_ZdaPv'} & (config | paths)):
        raise ValueError('OpenAL configuration path escaped its paired allocation operators')


def link_check(runtime, llvm, sdk, work, major, native_tool, layout, stubs, target, group):
    """Dry link with the reviewed 052 section layout. Do not sign or install a title."""
    if sha(layout) != '6223fdc677b88f5d52c9c4889cdf12534e73d40c0925f1fe21b93f7b2dee1260':
        raise ValueError('Expected the audited 052 probe.ld layout')
    spec = importlib.util.spec_from_file_location('lts_tls', runtime / 'tools/java_compiler_tls.py')
    tls = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(tls)
    native = native_tool.UPSTREAM / 'tooling/native'
    env = dict(os.environ, LLVM_CONFIG=str(llvm / 'llvm-config'))
    libs = sdk / 'target/lib'
    libc = work / 'native-libc.a'
    shutil.copyfile(libs / 'libc.a', libc)
    subprocess.run([llvm / 'llvm-ar', 'd', libc, 'mman.o'], check=True)
    share = runtime / f'.tools/java{major}/openjdk/src/hotspot/share'
    backend = tls.stage_compiler_tls(runtime, work, llvm, sdk, libc, share, java17=True)
    objects = []
    for source in (runtime / 'native/renderer/demo_renderer.cpp', native / 'app_crt.cpp',
                   native / 'app_cpp_runtime.cpp'):
        obj = work / (source.stem + '.o')
        native_tool.compile_unit(llvm, source, obj, [], env)
        objects.append(obj)
    fault = work / 'fault.o'
    subprocess.run([llvm / 'clang', '-target', 'x86_64-sie-ps5', '-std=c11', '-O2', '-fPIC',
                    '-femulated-tls', '-fno-stack-protector', '-fvisibility-nodllstorageclass=default',
                    '-isysroot', sdk, '-isystem', sdk / 'target/include', '-DPS5_SHADERC_MAX_REPORTS=16',
                    '-DPS5_SHADERC_PROBE_STACK=1', f'-DPS5_SHADERC_FAULT_LOG="/download0/mc120-java{major}-fault.log"',
                    '-c', ROOT / 'client/ports/shaderc/fault.c', '-o', fault], check=True)
    elf = work / 'check.elf'
    subprocess.run(['bash', sdk / 'bin/prospero-lld', '-T', layout, '--eh-frame-hdr', '--version-script',
                    native / 'app-symbols.map', '-e', '_start', '-o', elf, *objects,
                    '--defsym=__cxa_thread_atexit_impl=clientgpu_ps5___cxa_thread_atexit_impl',
                    '--defsym=collector_func_load=0', '--defsym=kernel_mprotect=0', '-L' + str(libs),
                    target, fault, backend, '--wrap=pthread_create', '--wrap=pthread_join', libc,
                    *[libs / name for name in ('libpthread.a', 'libc++.a', 'libc++abi.a', 'libunwind.a')],
                    '--as-needed', libs / 'libSceSystemService.so', *stubs, *sorted(libs.glob('*.so'))],
                   env=env, check=True)
    text = subprocess.check_output([llvm / 'llvm-nm', '--defined-only', elf], text=True)
    definitions = {line.split()[-1] for line in text.splitlines() if line.strip()}
    required = {'JNI_CreateJavaVM', 'JVM_PS5AllocateNativeScratch', 'JVM_PS5ReleaseNativeScratch',
                '__wrap_pthread_create', '__wrap_pthread_join', 'ps5openal__Znam', 'ps5openal__ZdaPv',
                'ps5openal__Znwm', 'ps5openal__ZdlPv',
                'ps5openal_sdk__ZNKSt3__14__fs10filesystem4path16lexically_normalEv',
                'Java_prosperocraft_' + group + '_Bootstrap_nativeInterfaceSize'}
    if required - definitions:
        raise ValueError(f'Incomplete target link: {sorted(required - definitions)}')
    check_openal_paths(llvm, elf)
    return sha(elf)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('runtime-workspace', 'llvm-home', 'lld', 'binding', 'work-dir', 'ffi-core', 'image-dir'):
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--graphics-input', action='append', default=[])
    parser.add_argument('--link-layout', type=Path, help='Also dry-link the ELF using the 052 probe.ld')
    args = parser.parse_args()
    runtime = args.runtime_workspace.resolve()
    sdk = runtime / '.tools/native-sdk/ps5-payload-sdk'
    llvm = args.llvm_home.resolve()
    linker = args.lld.absolute()
    work = args.work_dir.resolve()
    image = args.image_dir.resolve()
    binding = args.binding.resolve()
    native = json.loads((binding / 'ps5/audit.json').read_text())
    major = {'3.3.1': 17, '3.3.2': 17, '3.3.3': 21}[native['version']]
    group = 'lwjgl' + native['version'].replace('.', '')
    audit = json.loads((image.parent / 'image-audit.json').read_text())
    required = {'java.base','java.xml','java.prefs','java.datatransfer','java.desktop','java.logging',
                'java.management','jdk.management','jdk.unsupported','jdk.zipfs'}
    if (audit['major'] != major or native['jniRuntimeMajor'] != major or
            audit['classImageSha256'] != sha(image / 'lib/modules') or
            set(audit['modules']) != required or native['closureReserveCount'] != 512):
        raise ValueError('Incompatible game image, JNI generation or callback capacity')
    work.mkdir(parents=True, exist_ok=False)
    options = graphics_options(args.graphics_input, work, llvm, runtime, sdk)
    spec = importlib.util.spec_from_file_location('lts_native', runtime / 'tools/package_native.py')
    native_tool = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(native_tool)
    headers = runtime / f'.tools/java{major}/openjdk/build/ps5-bootstrap/support/modules_include/java.base'
    probe = runtime / ('java25/lts/probe' if major == 17 else 'java25/lts/probe21')
    entry = work / 'startup.o'
    native_tool.compile_unit(llvm / 'bin', ROOT / 'client/java17_bootstrap/startup.cpp', entry,
                             [headers, headers / 'freebsd', probe], os.environ)
    if f'/app0/assets/java{major}/lib/modules'.encode() not in entry.read_bytes():
        raise ValueError('Startup compiled for the wrong class image')
    inputs = [entry, args.ffi_core.resolve(), stage_openal_iostream(work, llvm, sdk),
              scope_openal_filebuf(work, llvm, sdk)]
    binding_object = scope_lwjgl_allocator(binding, work, llvm, linker)
    resident = work / 'resident'
    command = [sys.executable, runtime / 'tools/java_lts_resident.py', '--major', str(major),
               '--management', '--llvm-home', llvm, '--lld', linker, '--output-dir', resident,
               '--library', f'{group}={binding_object}']
    stubs = []
    for flag, value in zip(options[::2], options[1::2], strict=True):
        if flag == '--library':
            command.extend([flag, value])
        elif flag == '--import-stub':
            stubs.append(value)
        elif flag == '--link-object':
            inputs.append(Path(value))
    subprocess.run(command, check=True)
    objects = json.loads((resident / 'link-inputs.json').read_text())
    target = work / 'game-groups.o'
    subprocess.run([linker, '-r', *objects, *inputs, '-o', target], check=True)

    def symbols(kind):
        result = subprocess.check_output([llvm / 'bin/llvm-nm', kind, '--extern-only', target], text=True)
        return {line.split()[-1] for line in result.splitlines() if line.strip()}

    defined = symbols('--defined-only')
    undefined = symbols('--undefined-only')
    expected = {'JNI_CreateJavaVM', 'glfwInit', 'alcOpenDevice', 'client_wsi_videoout_prepare',
                'ps5openal__Znam', 'ps5openal__ZdaPv',
                'ps5openal__Znwm', 'ps5openal__ZdlPv',
                'ps5openal_sdk__ZNKSt3__14__fs10filesystem4path16lexically_normalEv',
                *('Java_prosperocraft_' + group + '_Bootstrap_' + method for method in
                  ['beginShutdown', 'nativeInterfaceSize', 'nativeGetVersion'])}
    expected.update(('JVM_PS5AllocateNativeScratch', 'JVM_PS5ReleaseNativeScratch'))
    jimage = subprocess.check_output([llvm / 'bin/llvm-nm', '--undefined-only',
                                      resident / 'embedded-jimage.o'], text=True)
    imports = {line.split()[-1] for line in jimage.splitlines() if line.strip()}
    if imports & {'_Znam', '_ZdaPv'} or not {'JVM_PS5AllocateNativeScratch', 'JVM_PS5ReleaseNativeScratch'} <= imports:
        raise ValueError('Class image allocation and release must use paired runtime scratch')
    if 'JVM_PS5SetExceptionTraceEnabled' in undefined:
        raise ValueError('Startup requested a missing VM trace extension')
    if expected - defined:
        raise ValueError(f'Missing game symbols: {sorted(expected - defined)}')
    unresolved = sorted(s for s in undefined if s.startswith(('clientgpu___wrap_', 'ps5openal_', 'ps5_lwjgl')))
    if unresolved:
        raise ValueError(f'Unresolved allocation or binding imports: {unresolved}')
    record = {'major': major, 'binding': group, 'image': audit['classImageSha256'],
              'target': sha(target), 'inputHashes': {p.name: sha(p) for p in inputs},
              'pendingExternals': sorted(undefined), 'scope': 'Relocatable groups only. No final SDK link or console test.'}
    if args.link_layout:
        record['dryLinkSha256'] = link_check(runtime, llvm / 'bin', sdk, work, major, native_tool,
                                            args.link_layout.resolve(), stubs, target, group)
        record['scope'] = 'SDK dry link only. No signing, package or console test.'
    (work / 'game-groups.json').write_text(json.dumps(record, indent=2) + '\n')
    print(f"PASS Java {major} {group} {record['scope']}")


if __name__ == '__main__':
    main()
