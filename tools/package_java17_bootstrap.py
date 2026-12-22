#!/usr/bin/env python3
"""Package a separate local-only original Minecraft1.20/Java17 bootstrap test.

Official publisher inputs stay local. No account, menu/world, release or Store action.
"""
import argparse
import json
from pathlib import Path
import shutil
import subprocess
import sys

from host_toolchain import ROOT, java_home
from prepare_client_261 import verified
from lts_client_inputs import clients, stage_client
from verify_client_120 import prepare_assets
from build_lwjgl333 import sha


def scope_openal_paths(openal, work, llvm, sdk):
    """Keep SDK path temporaries and returned strings on OpenAL's heap."""
    tools = llvm / 'bin'
    archive = sdk / 'target/lib/libc++.a'
    scalar = {'_Znwm', '_ZdlPv'}
    array = {'_Znam', '_ZdaPv'}
    functions = set()
    objects = []

    def symbols(path, flag):
        output = subprocess.check_output([tools / 'llvm-nm', '-g', flag, path], text=True)
        return [(cols[-2], cols[-1]) for line in output.splitlines() if (cols := line.split())]

    def imports(path):
        return {name for _, name in symbols(path, '--undefined-only')}

    # A path can allocate in operations.cpp, grow in string.cpp and be
    # destroyed in OpenAL. Redirect both ends without replacing libc++ for
    # the JVM or the launcher. Keep shared RTTI and exception identities.
    for unit in ('path', 'operations', 'string'):
        obj = work / f'openal-sdk-{unit}.o'
        with obj.open('xb') as out:
            subprocess.run([tools / 'llvm-ar', 'p', archive, unit + '.cpp.o'], stdout=out, check=True)
        allocations = {s for s in imports(obj) if s.startswith(('_Zn', '_Zd'))}
        if allocations != (scalar | array if unit == 'operations' else scalar):
            raise ValueError(f'Review SDK {unit} allocation and release calls')
        functions.update(name for kind, name in symbols(obj, '--defined-only') if kind in ('T', 'W'))
        objects.append(obj)

    normalize = '_ZNKSt3__14__fs10filesystem4path16lexically_normalEv'
    required = {s for s in imports(openal) if 'filesystem' in s or s.startswith('_ZNSt3__112basic_stringI')}
    if normalize not in required or not required <= functions:
        raise ValueError('Review OpenAL SDK path and string dependencies')
    names = work / 'openal-sdk-symbols.txt'
    names.write_text(''.join(f'{name} ps5openal_sdk_{name}\n' for name in sorted(functions)) +
                     ''.join(f'{name} ps5openal_{name}\n' for name in sorted(scalar | array)))
    result = []
    for obj in [openal, *objects]:
        target = work / (obj.stem + '-private.o')
        subprocess.run([tools / 'llvm-objcopy', '--redefine-syms=' + str(names), obj, target], check=True)
        if imports(target) & (functions | scalar | array):
            raise ValueError(f'Unscoped OpenAL dependency in {obj.name}')
        result.append(target)
    return result


def graphics_options(bindings, work, llvm, runtime, sdk, *, legacy_upload=False):
    pins = json.loads((ROOT / 'client/java17_bootstrap/graphics-pins.json').read_text())
    inputs = {}
    for binding in bindings:
        name, sep, path = binding.partition('=')
        if not sep or name not in pins or name in inputs:
            raise ValueError('Expected one path for each pinned graphics input')
        file = Path(path).resolve(strict=True)
        if sha(file) != pins[name]:
            raise ValueError('Graphics input differs from the reviewed build: ' + name)
        inputs[name] = file
    if set(inputs) != set(pins):
        raise ValueError('Missing pinned graphics inputs: ' + ', '.join(sorted(set(pins) - set(inputs))))

    # This LTS application has no Java 25 process-wide allocator/thread wrappers.
    renames = work / 'graphics-imports.txt'
    symbols = ('calloc', 'free', 'malloc', 'pthread_create', 'pthread_join', 'realloc')
    renames.write_text(''.join(f'__real_{name} {name}\n' for name in symbols))
    if legacy_upload:
        # Keep the LTS linker unchanged. Give the build 300 adapter the public
        # resolver name and rename only the pinned driver's definition.
        resolver = 'clientgpu_ps5zink_get_proc_address'
        with renames.open('a') as names:
            names.write(f'{resolver} __real_{resolver}\n')
        adapter = work / 'legacy-buffer-upload.o'
        subprocess.run([llvm / 'bin/clang', '-target', 'x86_64-sie-ps5',
                        '-std=c11', '-O2', '-fPIC', '-fno-stack-protector',
                        '-fvisibility-nodllstorageclass=default', '-isysroot', sdk,
                        '-isystem', sdk / 'target/include', f'-D__wrap_{resolver}={resolver}',
                        '-DPS5_PROBE_MAPPED_UPLOAD', '-c', ROOT / 'client/ports/zink/legacy_buffer_upload.c',
                        '-o', adapter], check=True)
    graphics = work / 'graphics-support.o'
    subprocess.run([str(llvm / 'bin/llvm-objcopy'), '--redefine-syms=' + str(renames),
                    str(inputs['graphics']), str(graphics)], check=True)
    graphics, graphics_operators = scope_cpp_allocator(graphics, 'graphics', work, llvm, runtime, sdk)
    options = ['--staged-constructors', 'client_gpu=.data.rel.ro.clientgpu.init_array',
               '--staged-constructors', 'client_openal=.data.rel.ro.clientopenal.init_array',
               '--thread-atexit-provider', 'clientgpu_ps5___cxa_thread_atexit_impl',
               '--link-object', str(graphics), '--link-object', str(graphics_operators),
               '--link-object', str(inputs['sdl'])]
    if legacy_upload:
        options += ['--link-object', str(adapter)]
    for group in ('ps5clientgpu', 'ps5glfw', 'ps5zink'):
        options += ['--library', f'{group}={inputs[group]}']
    openal, operators = scope_cpp_allocator(inputs['ps5openal'], 'openal', work, llvm, runtime, sdk)
    openal, *helpers = scope_openal_paths(openal, work, llvm, sdk)
    for helper in helpers:
        options += ['--link-object', str(helper)]
    options += ['--library', f'ps5openal={openal}', '--link-object', str(operators)]
    for name, path in inputs.items():
        if name.endswith('.so'):
            options += ['--import-stub', str(path)]
    return options


def scope_cpp_allocator(original, group, work, llvm, runtime, sdk):
    """Keep scalar, array, aligned and nothrow new/delete within a native group."""
    llvm_bin = llvm / 'bin'
    source = runtime / '.tools/native-app/tooling/native/app_cpp_runtime.cpp'
    compiled = work / f'{group}-operators-original.o'
    subprocess.run([
        str(llvm_bin / 'clang++'), '-target', 'x86_64-sie-ps5',
        '-fvisibility-nodllstorageclass=default', '-isysroot', str(sdk),
        '-isystem', str(sdk / 'target/include/c++/v1'),
        '-isystem', str(sdk / 'target/include'), '-std=c++20', '-O2',
        '-fno-exceptions', '-fno-rtti', '-fno-builtin', '-fno-stack-protector',
        '-fno-plt', '-march=x86-64',
        '-Dmalloc=clientgpu___wrap_malloc', '-Dfree=clientgpu___wrap_free',
        '-Dposix_memalign=clientgpu___wrap_posix_memalign',
        '-c', str(source), '-o', str(compiled),
    ], check=True)
    nm = str(llvm_bin / 'llvm-nm')
    def allocation_symbols(flag, path):
        symbols = subprocess.check_output([nm, flag, '--extern-only', str(path)], text=True)
        return {line.split()[-1] for line in symbols.splitlines()
                if line.split() and line.split()[-1].startswith(('_Zn', '_Zd'))}

    defined = allocation_symbols('--defined-only', compiled)
    required = allocation_symbols('--undefined-only', original) | allocation_symbols('--defined-only', original)
    if not {'_Znwm', '_ZdlPvm'} <= defined or not required or not required <= defined:
        raise ValueError(f'{group} allocation ABI changed; review paired new/delete')
    prefix = f'ps5{group}_'
    renames = work / f'{group}-operator-symbols.txt'
    renames.write_text(''.join(f'{name} {prefix}{name}\n'
                               for name in sorted(defined | {'ps5ObserveOwnedAllocation'})))
    objcopy = str(llvm_bin / 'llvm-objcopy')
    scoped = work / f'{group}-scoped.o'
    operators = work / f'{group}-operators.o'
    for before, after in ((original, scoped), (compiled, operators)):
        subprocess.run([objcopy, '--redefine-syms=' + str(renames), str(before), str(after)],
                       check=True)
    for flag in ('--undefined-only', '--defined-only'):
        if allocation_symbols(flag, scoped):
            raise ValueError(f'An allocation symbol in {group} still uses the process C++ ABI')
    return scoped, operators


def stage_openal_iostream(work, llvm, sdk):
    # OpenAL pulls the SDK's iostream object into the link. Keep its original
    # priority-100 initializer in the explicit OpenAL range, ahead of OpenAL.
    original = work / 'iostream-original.o'
    with original.open('wb') as output:
        subprocess.run([str(llvm / 'bin/llvm-ar'), 'p', str(sdk / 'target/lib/libc++.a'),
                        'iostream.cpp.o'], stdout=output, check=True)
    sections = subprocess.check_output([str(llvm / 'bin/llvm-readelf'), '-SW', str(original)],
                                       text=True)
    if ' .ctors.65435 ' not in sections:
        raise ValueError('Review the SDK iostream constructor before staging it')
    staged = work / 'iostream-openal.o'
    subprocess.run([str(llvm / 'bin/llvm-objcopy'), '--rename-section',
                    '.ctors.65435=.data.rel.ro.clientopenal.init_array.00100.ctors',
                    str(original), str(staged)], check=True)
    return staged


def scope_openal_filebuf(work, llvm, sdk):
    """Use OpenAL's array allocator for the SDK file buffer it instantiates."""
    llvm_bin = llvm / 'bin'
    original = work / 'ios-instantiations-original.o'
    with original.open('wb') as output:
        subprocess.run([str(llvm_bin / 'llvm-ar'), 'p', str(sdk / 'target/lib/libc++.a'),
                        'ios.instantiations.cpp.o'], stdout=output, check=True)
    symbols = {'_Znam', '_ZdaPv'}
    relocation_dump = subprocess.check_output([str(llvm_bin / 'llvm-objdump'), '-r', str(original)],
                                              text=True)
    seen = set()
    section = ''
    for line in relocation_dump.splitlines():
        if line.startswith('RELOCATION RECORDS FOR '):
            section = line
        columns = line.split()
        if len(columns) != 3 or not columns[1].startswith('R_X86_64_'):
            continue
        symbol = columns[2].split('-')[0].split('+')[0]
        if symbol not in symbols:
            continue
        if not section.startswith('RELOCATION RECORDS FOR [.text._ZNSt3__113basic_filebuf'):
            raise ValueError(f'SDK array ownership changed in {section}')
        seen.add(symbol)
    if seen != symbols:
        raise ValueError('Missing reviewed SDK file buffer allocation pair')
    scoped = work / 'ios-instantiations-openal.o'
    subprocess.run([str(llvm_bin / 'llvm-objcopy'),
                    *(f'--redefine-sym={name}=ps5openal_{name}' for name in sorted(symbols)),
                    str(original), str(scoped)], check=True)
    return scoped


def scope_lwjgl_allocator(binding, work, llvm, linker):
    """Route LWJGL allocation and release through one allocator on this probe."""
    native = binding / 'ps5'
    audit = json.loads((native / 'audit.json').read_text())
    memory_api = {'malloc', 'calloc', 'realloc', 'free', 'posix_memalign'}
    units = {
        'org_lwjgl_system_MemoryAccessJNI.c.o': memory_api,
        'org_lwjgl_system_libc_LibCStdlib.c.o': memory_api,
        'org_lwjgl_system_ThreadLocalUtil.c.o': {'malloc', 'free'},
        'common_tools.c.o': {'calloc', 'free'},
        'org_lwjgl_stb_STBVorbis.c.o': {'malloc', 'realloc', 'free'},
    }
    pins = audit['objectsSha256']
    if not units.keys() <= pins.keys():
        raise ValueError('Missing reviewed LWJGL allocation units')

    def undefined(path):
        output = subprocess.check_output(
            [str(llvm / 'bin/llvm-nm'), '--undefined-only', str(path)], text=True)
        return {line.split()[-1] for line in output.splitlines() if line.strip()}

    inputs = []
    originals = []
    for name, digest in pins.items():
        if Path(name).name != name or not name.endswith('.c.o'):
            raise ValueError('Invalid audited LWJGL object name: ' + name)
        original = native / name
        if sha(original) != digest:
            raise ValueError('LWJGL object differs from its audit: ' + name)
        originals.append(original)
        imports = undefined(original)
        allocations = imports & memory_api
        if allocations != units.get(name, set()):
            raise ValueError('Review changed allocation imports in ' + name)
        if not allocations:
            inputs.append(original)
            continue
        renames = {symbol: 'clientgpu___wrap_' + symbol for symbol in sorted(allocations)}
        scoped = work / name
        subprocess.run([str(llvm / 'bin/llvm-objcopy'),
                        *('--redefine-sym=' + symbol + '=' + target for symbol, target in renames.items()),
                        str(original), str(scoped)], check=True)
        if undefined(scoped) != ((imports - allocations) | set(renames.values())):
            raise ValueError('Incomplete LWJGL allocation rebinding: ' + name)
        inputs.append(scoped)

    generation = {'3.3.1': 'lwjgl331', '3.3.2': 'lwjgl332', '3.3.3': 'lwjgl333'}[audit['version']]
    original_group = work / (generation + '-original.o')
    subprocess.run([str(linker), '-r', *map(str, originals), '-o', str(original_group)], check=True)
    if sha(original_group) != audit['outputSha256']:
        raise ValueError('Reviewed LWJGL inputs do not reconstruct the original group')
    output = work / (generation + '-scoped.o')
    subprocess.run([str(linker), '-r', *map(str, inputs), '-o', str(output)], check=True)
    imports = undefined(output)
    if imports & memory_api or not {'clientgpu___wrap_' + sym for sym in memory_api} <= imports:
        raise ValueError('LWJGL allocator ownership mismatch after linking')
    return output


def stage_demo_assets(row, validate, cache, assets, output):
    metadata = validate(row, verified(row['metadata'], cache / (row['id'] + '.json'), offline=True))
    if (output / 'asset-index.txt').read_text().strip() != metadata['assetIndex']['id']:
        raise ValueError('Asset index does not match staged client')
    count = prepare_assets(metadata, assets, offline=True, objects=True)
    index = assets / 'indexes' / (metadata['assetIndex']['id'] + '.json')
    game_assets = output / 'game-assets'
    target_index = game_assets / 'indexes' / index.name
    target_index.parent.mkdir(parents=True)
    shutil.copyfile(index, target_index)
    objects = {entry['hash'] for entry in json.loads(index.read_bytes())['objects'].values()}
    for digest in sorted(objects):
        relative = Path('objects') / digest[:2] / digest
        target = game_assets / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(assets / relative, target)
    shutil.copyfile(ROOT / 'client/java17_bootstrap/log4j2-demo.xml', output / 'log4j2-demo.xml')
    return {'indexSha256': sha(target_index), 'verifiedObjects': count}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    choices = {row['id']: (row, validate) for row, validate in clients()}
    p.add_argument('--version', choices=choices, default='1.20', help='Other versions require --prepare-only')
    p.add_argument('--binding', '--lwjgl331-build', type=Path, required=True)
    for name in ('runtime-workspace', 'llvm-home', 'lld', 'ffi-core', 'image-dir'):
        p.add_argument('--' + name, type=Path)
    for name in ('java-home', 'cache-dir', 'work-dir'):
        p.add_argument('--' + name, type=Path, required=True)
    p.add_argument('--graphics-input', action='append', default=[], metavar='NAME=PATH')
    p.add_argument('--offline', action='store_true')
    p.add_argument('--game-assets', type=Path, help='Verified original Minecraft asset tree')
    p.add_argument('--launcher-worker', action='store_true', help='Stage a signed Java 17 process for the instance launcher')
    p.add_argument('--prepare-only', action='store_true')
    a = p.parse_args()
    row, validate = choices[a.version]
    if a.launcher_worker and (a.version not in ('1.20','1.20.2') or a.prepare_only or a.game_assets):
        p.error('Worker requires the 1.20 or 1.20.2 binding profile and no bundled assets')
    if not a.launcher_worker and not a.prepare_only and (row['id'], row['javaMajor']) != ('1.20', 17):
        p.error('Only the original 1.20 Java 17 probe has a reviewed installable package')
    if not a.prepare_only and not all((a.runtime_workspace, a.llvm_home, a.lld, a.ffi_core, a.image_dir)):
        p.error('Packaging requires --runtime-workspace, --llvm-home, --lld, --ffi-core and --image-dir')
    if not a.launcher_worker and not a.prepare_only and not a.game_assets:
        p.error('--game-assets is required to package the demo test')
    jdk = java_home(a.java_home, required_major=row['javaMajor'])
    work = a.work_dir.resolve()
    if work.exists():
        raise FileExistsError('Preserve existing candidate work; select a fresh directory')
    work.mkdir(parents=True)
    inputs = stage_client(row, validate, a.cache_dir.resolve(), a.binding.resolve(),
                          work / 'publisher', offline=a.offline)
    audit = {'gameJarModified': False, 'scope': 'Local-only original ' + a.version + ' demo test',
             'version': a.version, 'javaMajor': row['javaMajor'],
             'filesSha256': inputs}
    if a.game_assets:
        audit['demoAssets'] = stage_demo_assets(row, validate, a.cache_dir.resolve(),
                                                a.game_assets.resolve(), work / 'publisher')
    (work / 'publisher-audit.json').write_text(json.dumps(audit, indent=2) + '\n')
    if a.prepare_only:
        return
    runtime = a.runtime_workspace.resolve()
    sdk = runtime / '.tools/native-sdk/ps5-payload-sdk'
    graphics = graphics_options(a.graphics_input, work, a.llvm_home.resolve(), runtime, sdk, legacy_upload=True)
    iostream = stage_openal_iostream(work, a.llvm_home.resolve(), sdk)
    filebuf = scope_openal_filebuf(work, a.llvm_home.resolve(), sdk)
    lwjgl = scope_lwjgl_allocator(a.binding.resolve(), work, a.llvm_home.resolve(), a.lld.absolute())
    fault = work / 'startup-fault.o'
    subprocess.run([str(a.llvm_home.resolve() / 'bin/clang'), '-target','x86_64-sie-ps5',
        '-std=c11','-O2','-fPIC','-femulated-tls','-fno-stack-protector',
        '-fvisibility-nodllstorageclass=default','-isysroot',str(sdk),'-isystem',str(sdk / 'target/include'),
        '-DPS5_SHADERC_MAX_REPORTS=16', '-DPS5_SHADERC_PROBE_STACK=1',
        '-DPS5_SHADERC_FAULT_LOG="/download0/mc120-java17-fault.log"',
        '-c',str(ROOT / 'client/ports/shaderc/fault.c'),'-o',str(fault)], check=True)
    probe = ROOT / 'client/java17_bootstrap'
    extras = work / 'publisher'
    group = '332' if a.version == '1.20.2' else '331'
    if a.launcher_worker:
        probe = work / 'consumer'
        shutil.copytree(ROOT / 'client/java17_bootstrap', probe)
        for header in ('ports/zink/submit_policy.hpp', 'startup/shader_cache_budget.hpp'):
            (work / header).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(ROOT / 'client' / header, work / header)
        entry = probe / 'startup.cpp'
        heap_policy = '#define PROSPERO_JAVA17_EARLY_HEAP 1\n' if group == '331' else ''
        entry.write_text(heap_policy + f'#define PROSPERO_JAVA17_WORKER "{group}"\n' + entry.read_text())
        # Separate staging identities prevent replacing an existing standalone probe.
        param = probe / 'param.json'
        identity = '99907' if group == '331' else '99908'
        param.write_text(param.read_text().replace('99878', identity).replace('01.000.070', '01.000.335'))
        extras = work / 'worker-assets'
        extras.mkdir()
        shutil.copyfile(probe / 'log4j2-demo.xml', extras / 'log4j2-demo.xml')
        shutil.copyfile(work / 'publisher' / f'000-lwjgl{group}-ps5-overlay.jar', extras / f'lwjgl{group}.jar')
    subprocess.run([sys.executable, str(runtime / 'tools/package_java_lts_probe.py'),
        '--major','17','--probe-dir',str(probe),
        '--extra-assets',str(extras),'--management','--imageio','--compiler-tls',
        *(['--nio-root', '/download0/ProsperoCraft/cache', '--nio-root', '/data/ProsperoCraft/library/cache',
           '--nio-root', '/download0/ProsperoCraft/instances', '--nio-root', '/data/ProsperoCraft/library/instances']
          if a.launcher_worker else []),
        '--library',f'lwjgl{group}=' + str(lwjgl),
        '--link-object',str(a.ffi_core.resolve()),'--link-object',str(fault),
        '--link-object',str(iostream),'--link-object',str(filebuf),'--llvm-home',str(a.llvm_home.resolve()),
        '--lld',str(a.lld.absolute()),'--boot-jdk',str(jdk),'--image-dir',str(a.image_dir.resolve()),
        '--import-stub',str(sdk / 'target/lib/libSceSystemService.so'),
        '--work-dir',str(work / 'package'), *graphics], check=True)


if __name__ == '__main__':
    main()
