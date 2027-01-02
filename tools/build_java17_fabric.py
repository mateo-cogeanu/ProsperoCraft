# SPDX-License-Identifier: GPL-3.0-or-later
"""Adapted from Shadow1363/MCVR worker.py. Use an extracted build 352 relink kit."""
import argparse,hashlib,json,os,subprocess as sp,shutil
from pathlib import Path
p=argparse.ArgumentParser()
for name in ('runtime','kit','output','mixin','jdk17'):
 p.add_argument('--'+name,required=True,type=Path)
a=p.parse_args()
rt=a.runtime.resolve()
kit=a.kit.resolve()
w=d=a.output.resolve()
sdk=rt/'.tools/ps5-payload-sdk'
tool=rt/'build/native/host/ps5-native-tool'
def run(*args):sp.run(args,check=True)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
assert json.loads((kit/'manifest.json').read_text())['app_version']=='01.000.352'
d.mkdir(parents=True,exist_ok=True)
(d/'libs').mkdir(exist_ok=True)
for path in (kit/'inputs').iterdir():
 if path.suffix in ('.a','.so'):
  link=d/'libs'/path.name.split('-',1)[1]
  if not link.exists():link.symlink_to(path)
shutil.copyfile(a.jdk17/'include/jni.h',d/'jni.h')
assert sha(d/"jni.h")=="1266aea5b9f5d5db1cb6f8e5c6c43cfa7f80bc4f72d7fe42c6131bb939dc70f4"
base=["-target","x86_64-sie-ps5","-fvisibility-nodllstorageclass=default","-isysroot",sdk,"-isystem",sdk/"target/include","-O2","-fno-stack-protector","-femulated-tls"]
roots=[root+"/"+name+"/" for root in ("/download0/ProsperoCraft","/data/ProsperoCraft/library") for name in ("cache","instances")]
run("clang",*base,"-std=c11","-DLTS_NIO_ROOTS="+",".join(map(json.dumps,roots)),"-c","client/java17_bootstrap/mcvr_nio_access.c","-o",d/"exists.o")
for group in ["331","332"]:
 data=json.loads((kit/f"worker-{group}.json").read_text())
 main=d/f"main-{group}.o"
 run("clang++","-DJNICALL=","-isystem",sdk/"target/include/c++/v1",*base,"-I",d,"-I",a.jdk17/"include/darwin","-I",rt/"java25/lts/probe","-I",rt/"native/renderer","-I",rt/"src","-std=c++20","-Wall","-Wextra","-Werror","-fno-plt","-fno-exceptions","-fno-rtti","-ffunction-sections","-fdata-sections",f'-DPROSPERO_JAVA17_WORKER="{group}"',*(["-DPROSPERO_JAVA17_EARLY_HEAP=1"] if group=="331" else []),"-c","client/java17_bootstrap/startup.cpp","-o",main)
 for modified in [False,True]:
  name=("java17-" if modified else "control")+group
  pie,elf,out=[d/(name+suffix) for suffix in [".pie",".elf",".bin"]]
  args=[]
  for x in data["args"]:
   if x=="{OUTPUT}":x=pie
   elif x=="-L{LIBRARY_DIR}":x="-L"+str(w/"libs")
   elif x.startswith("inputs/"):x=kit/x
   elif x.startswith("worker-inputs/"):
    if modified and x.endswith(f"-main-{group}.o"):x=main
    elif modified and x.endswith("-embedded-jvm.o"):
     run("llvm-objcopy","--redefine-sym=pthread_create=mcvr_jvm_create",kit/x,d/"jvm-stacks.o")
     x=d/"jvm-stacks.o"
    elif modified and x.endswith("-embedded-nio.o"):
     # Scope descriptor-based existence checks to Java NIO.
     run("llvm-objcopy","--redefine-sym=access=mcvr_nio_access",kit/x,d/"nio.o")
     args.extend([d/"exists.o"])
     x=d/"nio.o"
    else:x=kit/x
   args.append(x)
  if modified:args.extend(["--wrap=_ZN17ReservedHeapSpaceC1EmmmPKc","--wrap=_ZN2os18pd_uncommit_memoryEPcmb"])
  run("ld.lld",*args)
  run(tool,"link","--in",pie,"--out",elf,"--stub-dir",sdk/"target/lib",*[v for lib in ("SceAgc","SceAgcDriver","SceMouse","SceAudioIn","SceSystemService") for v in ("--stub",w/"libs"/("lib"+lib+".so"))],"--module-sdk","0x02000009","--companion-sdk","0x08050001","--file-name","eboot.elf")
  run(tool,"self","--sign","--in",elf,"--out",out,"--magic","0x1D3D154F")
  run(tool,"self","--inspect","--file",out)
  print(name,sha(out),flush=True)
  if not modified:
   assert sha(pie)==data["elf"]
   assert sha(out)==sha(rt/"dist"/("PPSA99911" if group=="331" else "PPSA99912")/"eboot.bin")
  else:
   assert b"OpenAL PS5 ready" in out.read_bytes()
   (d/f"worker-{group}-link.json").write_text(json.dumps(list(map(str,args)),indent=2))
if sha(a.mixin) != "03f0065023bfc3045d71bfb99872451d9ad5a0800a5a0dac34ab8c7d5c134f5d":
 raise ValueError("Expected pinned sponge-mixin 0.17.5+mixin.0.8.7")
src=Path('client/java17_bootstrap')
extra=d/'extra'
extra.mkdir(exist_ok=True)
run('javac','--release','17','-d',d/'classes',src/'HelloLts.java')
run('javac','--release','8','-Xlint:-options','-d',d/'shim',*sorted((src/'fabric-compat').glob('*.java')))
run('jar','cf',extra/'mixin-logging.jar','-C',d/'shim','javax')
mod=src/'mcvr-compat'
run('javac','--release','17','-proc:none','-cp',a.mixin,'-d',d/'compat',mod/'OfflineUpdates.java')
run('jar','cf',extra/'mcvr-java17-compat.jar','-C',d/'compat','mcvr','-C',mod,'fabric.mod.json','-C',mod,'mcvr-java17.mixins.json')
