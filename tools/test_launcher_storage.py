#!/usr/bin/env python3
"""Check explicit app-storage reservation and honest OS-write error handling."""
from pathlib import Path
from host_toolchain import java_home, launcher_classpath
import json,tempfile,subprocess
ROOT=Path(__file__).resolve().parents[1];jdk=java_home()
cp=launcher_classpath()
param=json.loads((ROOT/'client/startup/param.json').read_text());assert param['downloadDataSize']==4096 and param['titleId']=='PPSA99874'
source=r'''
import java.nio.file.*;import java.io.*;import java.lang.reflect.*;
public class StorageCheck {
 static void check(boolean value,String name){if(!value)throw new AssertionError(name);}
 static Path file(Path root,String path)throws Exception{
  Path result=root.resolve(path);Files.createDirectories(result.getParent());return Files.writeString(result,"KEEP");
 }
 static String[] idle(ProsperoLauncher m)throws Exception{
  for(int n=0;n<500;n++){var state=m.tick(0);if(!state[64].equals("BUSY"))return state;Thread.sleep(5);}
  throw new AssertionError("storage worker timed out");
 }
 static void usageAndReports(Path root)throws Exception{
  var lib=new ProsperoLibrary(root);lib.settings().showIntro=false;lib.save();
  var i=lib.add("Test","26.3",1);var game=lib.game(i);var cache=root.resolve("cache");
  var world=file(game,"saves/Test/client.jar.part");var mod=file(game,"mods/m.jar");
  var server=file(root,"servers/example/world/level.dat");var pack=file(game,"shaderpacks/test.zip");
  var active=file(cache,"versions/26.3/client.jar");var shared=file(cache,"libraries/test.jar");
  var unused=file(cache,"versions/1.21.1/client.jar");var partial=file(cache,"libraries/old.jar.part");
  var changed=file(cache,"libraries/changed.jar.part");var unknown=file(cache,"versions/1.21.1/notes.txt");
  Files.createSymbolicLink(cache.resolve("libraries/linked.jar.part"),world);
  var plan=ProsperoLibraryUsage.scan(lib,cache,()->false);
  check(plan.reclaimable==12&&plan.bytes[1]==4&&plan.bytes[2]==4&&plan.bytes[3]==4&&plan.bytes[7]==4,"inventory");
  Files.writeString(changed,"new contents");
  lib.add("New","1.21.1",2);
  check(plan.clean(lib,cache,()->false)==4&&!Files.exists(partial)&&Files.exists(changed)&&Files.exists(unused),"changed file or live version");
  Files.delete(changed);
  var orphan=file(cache,"versions/1.21.2/client.jar");
  var m=new ProsperoLauncher(new ProsperoAuth(),root,null);
  m.tick(0x10000000|(0<<20)|0x8000|1);
  m.tick(0x10000000|(2<<20)|(3<<16)|0x8000|10);
  var state=idle(m);
  check(state[11].equals("18")&&state[84].equals("4 B"),"preview "+state[11]+" "+state[84]);
  m.tick(0x20);m.tick(0x4000);m.tick(0x2000);check(Files.exists(orphan),"cancel cleanup");
  m.tick(0x20);m.tick(0x4000);m.tick(0x20);m.tick(0x4000);
  check(idle(m)[82].equals("EMPTY")&&!Files.exists(orphan),"confirm cleanup");
  for(var f:java.util.List.of(world,mod,pack,server,active,shared,unknown,unused))check(Files.readString(f).equals("KEEP"),"protected file");
  var reports=root.resolve("reports");var log=file(reports,"mc-client/logs/latest.log");
  ProsperoFailure.record(reports,i.id,"PS5_MAIN_SESSION test");
  Files.writeString(log,"PS5_MAIN_SESSION old\n/FATAL] java.lang.OutOfMemoryError\n");
  check(ProsperoFailure.read(reports)==null,"stale log");
  Files.writeString(log,"PS5_MAIN_SESSION test\n/FATAL] java.lang.OutOfMemoryError secret-value\n");
  var r=ProsperoFailure.read(reports);
  check(r.instance().equals(i.id)&&r.reason()==ProsperoFailure.Reason.MEMORY&&!r.toString().contains("secret-value"),"private report");
  check(ProsperoFailure.classify("Vitrail Sodium MixinDefaultChunkRenderer")==ProsperoFailure.Reason.SHADERS,"shader mixin");
  check(ProsperoFailure.classify("Vitrail Sodium")==ProsperoFailure.Reason.UNKNOWN,"unrelated mod list");
  check(ProsperoFailure.classify("Incompatible mods found!")==ProsperoFailure.Reason.MODS,"fabric");
  check(ProsperoFailure.classify("No space left on device")==ProsperoFailure.Reason.SPACE,"full");
  check(ProsperoFailure.classify("Failed to create window:")==ProsperoFailure.Reason.GRAPHICS,"window");
  check(ProsperoFailure.classify("/cache/versions/1.21/receipt.json")==ProsperoFailure.Reason.FILES,"receipt");
  Files.writeString(log.resolveSibling("previous-1.log"),"PS5_MAIN_SESSION test\n");
  Files.writeString(log,"/FATAL] Incompatible mods found!\n");
  check(ProsperoFailure.read(reports).reason()==ProsperoFailure.Reason.MODS,"rotated log");
  Files.writeString(log,"PS5_MAIN_SESSION later\n/FATAL] Incompatible mods found!\n");
  check(ProsperoFailure.read(reports)==null,"later session");
  ProsperoFailure.clear(reports);check(ProsperoFailure.read(reports)==null,"clean exit");
 }
 public static void main(String[]args)throws Exception {
  usageAndReports(Path.of(args[0]).resolve("inventory"));
  var friendly=ProsperoLauncher.class.getDeclaredMethod("friendly",Exception.class);friendly.setAccessible(true);
  String[] reasons={"No space left on device","Disk quota exceeded","Permission denied","Read-only filesystem","Unclassified"};String[] codes={"ENOSPC","QUOTA","ACCESS","READ_ONLY","IO"};
  for(int i=0;i<reasons.length;i++){var error=new FileSystemException("/download0/ProsperoCraft/cache/public-file",null,reasons[i]);if(!ProsperoStorage.code(error).equals(codes[i]))throw new AssertionError("wrong category");String message=(String)friendly.invoke(null,error);if(i<2&&(!message.contains("App storage")||!message.contains("loader metadata")||message.contains("4GiB")))throw new AssertionError("misleading full-console error");}
  var generic=new IOException("No space left on device");if(!ProsperoStorage.code(generic).equals("ENOSPC"))throw new AssertionError();
  Path folder=Path.of(args[0]);var library=new ProsperoLibrary(folder);var instance=library.add("Keep this world","26.3",1);Files.writeString(library.game(instance).resolve("world-bytes"),"KEEP");
  var model=new ProsperoLauncher(new ProsperoAuth(),folder,null);if(!model.tick(0)[13].equals("2")||!model.tick(0)[32].equals("Keep this world")||!Files.readString(library.game(instance).resolve("world-bytes")).equals("KEEP"))throw new AssertionError("library/world mutated");
  if(!model.tick(0)[67].contains(folder.toString()))throw new AssertionError("actual path hidden");
  // Shared storage is proven through real Java operations before copy/switch.
  Path migration=folder.resolve("migration"),legacy=migration.resolve("download/ProsperoCraft"),shared=migration.resolve("data/ProsperoCraft");Files.createDirectories(shared.getParent());
  var original=new ProsperoLibrary(legacy);var kept=original.add("Migration world","26.3",3);Files.writeString(original.game(kept).resolve("world.txt"),"ORIGINAL WORLD");var account=new ProsperoAccountStore(legacy);account.save("fixture-refresh");String libraryBytes=Files.readString(legacy.resolve("library.json"));
  Path cached=legacy.resolve("cache/versions/26.3/client.jar"),index=legacy.resolve("cache/assets/indexes/fixture.json");Files.createDirectories(cached.getParent());Files.createDirectories(index.getParent());Files.writeString(cached,"PINNED HOST FIXTURE");Files.writeString(index,"{}");var receipt=new ProsperoInstall.Receipt();receipt.version="26.3";receipt.assetIndex="fixture";receipt.classpath.add("versions/26.3/client.jar");receipt.files.add(new ProsperoInstall.FilePin("versions/26.3/client.jar","https://piston-data.mojang.com/fixture",ProsperoInstall.hash(cached),Files.size(cached)));receipt.files.add(new ProsperoInstall.FilePin("assets/indexes/fixture.json","https://piston-data.mojang.com/index",ProsperoInstall.hash(index),Files.size(index)));Files.writeString(cached.getParent().resolve("receipt.json"),new com.google.gson.Gson().toJson(receipt));
  var failed=ProsperoStorageRoot.select(legacy,shared,ProsperoStorageRoot::probe,(from,to)->{Files.writeString(to,"partial");throw new IOException("No space left on device");});
  if(!failed.root().equals(legacy)||Files.exists(shared)||!Files.readString(legacy.resolve("library.json")).equals(libraryBytes)||!Files.readString(original.game(kept).resolve("world.txt")).equals("ORIGINAL WORLD"))throw new AssertionError("failed migration changed active data");
  var chosen=ProsperoStorageRoot.select(legacy,shared,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy);if(!chosen.root().equals(shared))throw new AssertionError("did not switch after verified resume");
  var movedInstaller=new ProsperoInstall(shared.resolve("cache"));movedInstaller.verify(movedInstaller.receipt("26.3"));
  var migrated=new ProsperoLibrary(shared);if(!migrated.instances().get(0).id.equals(kept.id)||!Files.readString(migrated.game(migrated.instances().get(0)).resolve("world.txt")).equals("ORIGINAL WORLD")||!new ProsperoAccountStore(shared).load().equals("fixture-refresh")||!Files.readString(legacy.resolve("library.json")).equals(libraryBytes)||!account.load().equals("fixture-refresh"))throw new AssertionError("migration lost instance/account/original");
  if(!ProsperoStorageRoot.select(legacy,shared,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(shared))throw new AssertionError("shared root not sticky");
  Path unavailableBackup=legacy.resolveSibling("legacy-offline");Files.move(legacy,unavailableBackup);Files.writeString(legacy,"fallback unavailable");if(!ProsperoStorageRoot.select(legacy,shared,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(shared))throw new AssertionError("primary required legacy access");Files.delete(legacy);Files.move(unavailableBackup,legacy);
  var unavailable=ProsperoStorageRoot.select(legacy,shared,p->{throw new AccessDeniedException("fixture");},ProsperoStorageRoot::copy);if(!unavailable.root().equals(legacy)||unavailable.notice().isEmpty())throw new AssertionError("missing explicit access fallback");
  String sharedMetadata=Files.readString(shared.resolve("library.json"));Files.writeString(shared.resolve("library.json"),"broken");var badShared=ProsperoStorageRoot.select(legacy,shared,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy);if(!badShared.root().equals(legacy)||!Files.readString(shared.resolve("library.json")).equals("broken"))throw new AssertionError("load failure did not preserve/fall back");Files.writeString(shared.resolve("library.json"),sharedMetadata);
  if(Files.exists(legacy.resolve(ProsperoStorageRoot.POINTER)))throw new AssertionError("wrote legacy selection marker");
  Path fresh=folder.resolve("fresh"),freshShared=fresh.resolve("data/ProsperoCraft"),freshLegacy=fresh.resolve("download/ProsperoCraft");Files.createDirectories(freshShared.getParent());if(!ProsperoStorageRoot.select(freshLegacy,freshShared,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(freshShared)||Files.exists(freshLegacy))throw new AssertionError("fresh install used fixed container for bulk");
  Path blocked=folder.resolve("blocked");try{ProsperoStorageRoot.select(blocked.resolve("old"),blocked.resolve("new"),p->{throw new AccessDeniedException("fixture");},ProsperoStorageRoot::copy);throw new AssertionError();}catch(IOException expected){}if(Files.exists(blocked))throw new AssertionError("created alternate empty library on access refusal");
  Path linkCase=folder.resolve("link-case"),linkLegacy=linkCase.resolve("download/ProsperoCraft"),linkShared=linkCase.resolve("data/ProsperoCraft");Files.createDirectories(linkShared.getParent());new ProsperoLibrary(linkLegacy);Path outside=linkCase.resolve("outside");Files.writeString(outside,"UNCHANGED");Files.createSymbolicLink(linkLegacy.resolve("unexpected"),outside);if(!ProsperoStorageRoot.select(linkLegacy,linkShared,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(linkLegacy)||!Files.readString(outside).equals("UNCHANGED"))throw new AssertionError("followed migration link");
  Path mutation=folder.resolve("mutation"),mutationOld=mutation.resolve("download/ProsperoCraft"),mutationNew=mutation.resolve("data/ProsperoCraft");Files.createDirectories(mutationNew.getParent());new ProsperoLibrary(mutationOld);Files.writeString(mutationOld.resolve("change.txt"),"BEFORE");var changed=ProsperoStorageRoot.select(mutationOld,mutationNew,ProsperoStorageRoot::probe,(from,to)->{ProsperoStorageRoot.copy(from,to);if(from.getFileName().toString().equals("change.txt"))Files.writeString(from,"AFTER CHANGE");});if(!changed.root().equals(mutationOld)||Files.exists(mutationNew))throw new AssertionError("committed changing source");
  Path foreign=folder.resolve("foreign"),foreignOld=foreign.resolve("download/ProsperoCraft"),foreignNew=foreign.resolve("data/ProsperoCraft");Files.createDirectories(foreignNew.getParent());new ProsperoLibrary(foreignOld);Path foreignStage=foreignNew.resolveSibling(".ProsperoCraft-migration");Files.createDirectory(foreignStage);Files.writeString(foreignStage.resolve("unowned"),"KEEP");if(!ProsperoStorageRoot.select(foreignOld,foreignNew,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(foreignOld)||!Files.readString(foreignStage.resolve("unowned")).equals("KEEP"))throw new AssertionError("modified foreign staging tree");
  Path conflict=folder.resolve("conflict"),conflictOld=conflict.resolve("download/ProsperoCraft"),conflictNew=conflict.resolve("data/ProsperoCraft");new ProsperoLibrary(conflictOld).add("Old world","26.3",1);new ProsperoLibrary(conflictNew).add("Separate world","26.3",1);if(!ProsperoStorageRoot.select(conflictOld,conflictNew,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(conflictOld))throw new AssertionError("conflict did not fall back");if(!new ProsperoLibrary(conflictOld).instances().get(0).name.equals("Old world")||!new ProsperoLibrary(conflictNew).instances().get(0).name.equals("Separate world"))throw new AssertionError("conflicting library was modified");
  // Simulate failure after READY but before the directory rename, then retry.
  Path commitCase=folder.resolve("commit-case"),commitOld=commitCase.resolve("download/ProsperoCraft"),commitNew=commitCase.resolve("data/ProsperoCraft");Files.createDirectories(commitNew.getParent());new ProsperoLibrary(commitOld);var count=new java.util.concurrent.atomic.AtomicInteger();var notCommitted=ProsperoStorageRoot.select(commitOld,commitNew,ProsperoStorageRoot::probe,(from,to)->{ProsperoStorageRoot.copy(from,to);if(count.incrementAndGet()==1){Files.createDirectory(commitNew);Files.writeString(commitNew.resolve("race"),"KEEP");}});if(!notCommitted.root().equals(commitOld)||!Files.readString(commitNew.resolve("race")).equals("KEEP"))throw new AssertionError("commit raced overwrite");Files.delete(commitNew.resolve("race"));if(!ProsperoStorageRoot.select(commitOld,commitNew,ProsperoStorageRoot::probe,ProsperoStorageRoot::copy).root().equals(commitNew))throw new AssertionError("verified commit retry failed");
  Path paused=folder.resolve("paused"),old=paused.resolve("download/ProsperoCraft"),next=paused.resolve("data/ProsperoCraft");
  Files.createDirectories(next.getParent());new ProsperoLibrary(old).add("Paused world","26.3",1);
  Files.createFile(old.resolve("empty"));
  long units;
  try(var tree=Files.walk(old)){
   units=0;
   for(Path file:tree.filter(Files::isRegularFile).toList())units+=Files.size(file)+1;
  }
  final long expectedUnits=units;
  var phases=new java.util.ArrayList<String>();
  var finished=new java.util.HashSet<String>();
  var pause=ProsperoStorageRoot.select(old,next,ProsperoStorageRoot::probe,null,(phase,done,total)->{
   if(done<0||total<done)throw new AssertionError("invalid progress");
   if((phase.equals("Moving your library")||phase.equals("Verifying your library"))&&total!=expectedUnits)throw new AssertionError("incorrect scan total");
   if(total>0&&done==total)finished.add(phase);
   phases.add(phase);return !phase.equals("Verifying your library");
  });
  if(!phases.contains("Scanning your library")||!finished.contains("Moving your library")||!phases.contains("Moving your library")||!phases.contains("Verifying your library")||
      !pause.root().equals(old)||!pause.notice().contains("paused")||Files.exists(next))
   throw new AssertionError("pausing did not keep the verified original library active");
  if(!ProsperoStorageRoot.select(old,next,ProsperoStorageRoot::probe,null,(phase,done,total)->{if(total>0&&done==total)finished.add(phase);return true;}).root().equals(next)||
      !finished.contains("Verifying your library")||
      !new ProsperoLibrary(next).instances().getFirst().name.equals("Paused world")||
      !Files.isRegularFile(old.resolve("library.json")))throw new AssertionError("resume lost library data");
  Path incremental=folder.resolve("incremental"),legacyUnit=incremental.resolve("legacy"),primaryUnit=incremental.resolve("data/library");
  Files.createDirectories(primaryUnit.getParent());
  var legacyModel=new ProsperoLibrary(legacyUnit);
  var first=legacyModel.add("Playing now","26.3",1);
  var second=legacyModel.add("Move later","26.3",2);
  Files.writeString(legacyModel.game(first).resolve("world"),"original");
  Files.writeString(legacyModel.game(first).resolve("removed"),"gone on next copy");
  Files.writeString(legacyModel.game(second).resolve("world"),"second");
  Files.writeString(legacyUnit.resolve("unrelated.txt"),"keep");
  Files.createDirectories(legacyUnit.resolve("cache"));
  Files.writeString(legacyUnit.resolve("cache/verified-asset"),"cache bytes");
  var selection=ProsperoMigration.open(legacyUnit,primaryUnit);
  var incrementalModel=new ProsperoLibrary(selection.root(),selection.legacy());
  var active=incrementalModel.instances().getFirst();
  if(!incrementalModel.game(active).equals(legacyModel.game(first))||
      Files.exists(primaryUnit.resolve("instances"))||Files.exists(primaryUnit.resolve("cache")))
   throw new AssertionError("catalog startup moved bulk content");
  Path src=incrementalModel.game(active).getParent(),dst=ProsperoLibrary.instanceDir(primaryUnit,active);
  Path partialRoot=primaryUnit.resolve(".prospero-staged");
  try{
   ProsperoMigration.stage(src,dst,partialRoot,(phase,done,total)->!phase.equals("Verifying your library"));
   throw new AssertionError("pause ignored");
  }catch(IOException expected){}
  if(Files.exists(dst)||!incrementalModel.game(active).equals(src.resolve("game")))
   throw new AssertionError("a partial copy became playable");
  Files.writeString(incrementalModel.game(active).resolve("world"),"saved after playing");
  Files.delete(incrementalModel.game(active).resolve("removed"));
  var created=incrementalModel.add("New instance","26.3",3);
  if(!incrementalModel.game(created).startsWith(primaryUnit))throw new AssertionError("new instance used legacy");
  var launcher=new ProsperoLauncher(new ProsperoAuth(),selection.root(),null,()->{},selection.legacy());
  long until=System.nanoTime()+10_000_000_000L;
  while(Files.exists(legacyUnit.resolve("library.json"))&&System.nanoTime()<until){
   launcher.tick(0);
   Thread.sleep(10);
  }
  var reopened=ProsperoMigration.open(legacyUnit,primaryUnit);
  var afterMigration=new ProsperoLibrary(reopened.root(),reopened.legacy());
  if(!Files.readString(afterMigration.game(afterMigration.instances().getFirst()).resolve("world")).equals("saved after playing")||
      Files.exists(dst.resolve("game/removed"))||Files.exists(src)||Files.exists(legacyUnit.resolve("cache"))||
      Files.exists(legacyUnit.resolve("library.json"))||!Files.readString(legacyUnit.resolve("unrelated.txt")).equals("keep")||
      !Files.readString(primaryUnit.resolve("cache/verified-asset")).equals("cache bytes"))
   throw new AssertionError("incremental publish, shared cache or scoped cleanup failed");
  if(!afterMigration.game(afterMigration.instances().get(1)).startsWith(primaryUnit))
   throw new AssertionError("second instance did not move independently");
  var unmoved=ProsperoStorageRoot.rollback(freshLegacy.resolveSibling("other"),freshShared);
  if(!unmoved.root().equals(freshLegacy.resolveSibling("other")))throw new AssertionError("empty shared root took precedence");
  Path cacheOnly=folder.resolve("cache-only-legacy");
  Path shaderCache=cacheOnly.resolve(".cache/mesa_shader_cache/fixture");
  Files.createDirectories(shaderCache.getParent());
  Files.writeString(shaderCache,"compiled shader");
  Path absentShared=folder.resolve("absent-shared");
  var freshFromCache=ProsperoStorageRoot.rollback(cacheOnly,absentShared);
  var newLibrary=new ProsperoLibrary(freshFromCache.root(),freshFromCache.legacy());
  if(!freshFromCache.root().equals(cacheOnly)||!newLibrary.instances().isEmpty()
      ||!Files.isRegularFile(cacheOnly.resolve("library.json"))||!Files.readString(shaderCache).equals("compiled shader"))
   throw new AssertionError("cache-only startup did not initialize the local library");
  new ProsperoLibrary(ProsperoStorageRoot.rollback(cacheOnly,absentShared).root());
  Files.writeString(cacheOnly.resolve("library.json"),"{bad");
  try{ProsperoStorageRoot.rollback(cacheOnly,absentShared);throw new AssertionError("accepted malformed metadata");}
  catch(IOException expected){}
  if(!Files.readString(cacheOnly.resolve("library.json")).equals("{bad"))throw new AssertionError("overwrote malformed metadata");
  Files.delete(cacheOnly.resolve("library.json"));
  Path orphan=cacheOnly.resolve("instances/world/data");
  Files.createDirectories(orphan.getParent());
  Files.writeString(orphan,"preserve");
  try{ProsperoStorageRoot.rollback(cacheOnly,absentShared);throw new AssertionError("accepted uncatalogued world data");}
  catch(IOException expected){}
  if(!Files.readString(orphan).equals("preserve"))throw new AssertionError("modified uncatalogued world data");
  var rolled=ProsperoStorageRoot.rollback(legacyUnit,primaryUnit);
  if(!rolled.root().equals(primaryUnit)||!rolled.legacy().equals(legacyUnit))
   throw new AssertionError("rollback hid an already-migrated catalog");
  if(!ProsperoStorageRoot.rollback(legacy,shared).root().equals(shared))
   throw new AssertionError("rollback reopened a stale fully-migrated catalog");
  System.setProperty("ps5.launcher.root",folder.resolve("explicit").toString());try{if(!ProsperoStorageRoot.current().root().equals(folder.resolve("explicit")))throw new AssertionError("explicit root ignored");}finally{System.clearProperty("ps5.launcher.root");}

  System.out.println("PASS shared-root proof/verified-readable-fallback/no-legacy-writes/copy-resume/account+world verification/symlink+source-change refusal;4096MiBmanifest/same title, typed ENOSPC/quota/access/read-only categories and app-local full message, unchanged library/world path and visible data root; no invented free-space or console resize claim");
 }
}
'''
with tempfile.TemporaryDirectory(prefix='prospero-storage-')as folder:
 w=Path(folder).resolve();(w/'StorageCheck.java').write_text(source)
 subprocess.run([str(jdk/'bin/javac'),'--release','25','-cp',cp,'-d',str(w),*[str(p)for p in (ROOT/'client/launcher/java').glob('*.java')],str(w/'StorageCheck.java')],check=True)
 subprocess.run([str(jdk/'bin/java'),'-cp',str(w)+':'+cp,'StorageCheck',str(w/'test')],check=True,timeout=30)
