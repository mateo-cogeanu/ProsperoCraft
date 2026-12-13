import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** One read-only inventory per preview. Only known disposable cache files can be retired. */
final class ProsperoLibraryUsage {
 static final int CLIENTS=0,WORLDS=1,MODS=2,PACKS=3,SHARED=4,TEMP=5,OTHER=6,SERVERS=7;
 final long[] bytes=new long[8];
 private record Candidate(Path path,long size,FileTime modified,Object key){}
 private final List<Candidate> files=new ArrayList<>();
 private final Path cache;
 private final Set<String> used=new HashSet<>();
 long reclaimable;
 private ProsperoLibraryUsage(Path cache){this.cache=cache;}
 static String size(long n){
  if(n<1024)return n+" B";
  int unit=0;double v=n;
  while(v>=1024&&unit<4){v/=1024;unit++;}
  return String.format(Locale.ROOT,"%.1f %s",v,new String[]{"B","KiB","MiB","GiB","TiB"}[unit]);
 }
 private static boolean versionFile(Path rel){
  return rel.getNameCount()==3&&rel.startsWith("versions")&&ProsperoVersions.valid(rel.getName(1).toString());
 }
 private static boolean temporary(Path rel){
  String name=rel.getFileName().toString();
  return (versionFile(rel)&&name.equals("client.jar.part"))||
   (rel.startsWith("libraries")&&name.endsWith(".jar.part"))||
   (rel.startsWith("assets/objects")&&rel.getNameCount()==4&&name.matches("[a-f0-9]{40}\\.part"));
 }
 private boolean disposable(Path rel){
  return temporary(rel)||(versionFile(rel)&&rel.endsWith("client.jar")&&!used.contains(rel.getName(1).toString()));
 }
 private int category(Path rel,int group){
  if(group==SHARED)return temporary(rel)?TEMP:versionFile(rel)?CLIENTS:SHARED;
  if(group==SERVERS)return SERVERS;
  if(rel.getNameCount()<2)return OTHER;
  return switch(rel.getName(0).toString()){
   case "saves"->WORLDS;
   case "mods"->MODS;
   case "shaderpacks","resourcepacks"->PACKS;
   default->OTHER;
  };
 }
 private void count(Path base,int group,BooleanSupplier stop)throws IOException{
  ProsperoStorageRoot.noLinks(base);
  if(!ProsperoStorageRoot.directory(base))return;
  Files.walkFileTree(base,new SimpleFileVisitor<Path>(){
   public FileVisitResult preVisitDirectory(Path dir,BasicFileAttributes a)throws IOException{
    ProsperoInstall.active(stop);return FileVisitResult.CONTINUE;
   }
   public FileVisitResult visitFile(Path file,BasicFileAttributes a)throws IOException{
    ProsperoInstall.active(stop);
    if(!a.isRegularFile())return FileVisitResult.CONTINUE;
    Path rel=base.relativize(file);
    bytes[category(rel,group)]+=a.size();
    if(group==SHARED&&disposable(rel)){
     files.add(new Candidate(file,a.size(),a.lastModifiedTime(),a.fileKey()));
     reclaimable+=a.size();
    }
    return FileVisitResult.CONTINUE;
   }
  });
 }
 static ProsperoLibraryUsage scan(ProsperoLibrary library,Path cache,BooleanSupplier stop)throws IOException{
  var result=new ProsperoLibraryUsage(cache);
  for(var i:library.instances()){
   result.used.add(i.version);
   result.count(library.game(i),OTHER,stop);
  }
  result.count(cache,SHARED,stop);
  result.count(ProsperoDedicatedServer.base(library.root).resolve("servers"),SERVERS,stop);
  return result;
 }
 long clean(ProsperoLibrary library,Path activeCache,BooleanSupplier stop)throws IOException{
  if(!cache.equals(activeCache))throw new IOException("Storage changed. Scan again.");
  for(var i:library.instances())used.add(i.version);
  long removed=0;
  for(var f:files){
   ProsperoInstall.active(stop);
   if(!disposable(cache.relativize(f.path)))continue;
   ProsperoStorageRoot.noLinks(f.path);
   BasicFileAttributes a;
   try{a=Files.readAttributes(f.path,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);}
   catch(NoSuchFileException missing){continue;}
   if(!a.isRegularFile()||a.size()!=f.size||!a.lastModifiedTime().equals(f.modified)||!Objects.equals(a.fileKey(),f.key))continue;
   Files.delete(f.path);removed+=f.size;
  }
  return removed;
 }
}
