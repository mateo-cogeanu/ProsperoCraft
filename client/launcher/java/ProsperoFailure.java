import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Only fixed explanations cross the UI boundary. Never display log lines, paths or credentials. */
final class ProsperoFailure {
 enum Reason {
  SPACE("Minecraft ran out of storage","Open Settings > Storage to review unused downloads. Free space before saving again."),
  MEMORY("Minecraft ran out of memory","Try a shorter render distance or a smaller resource pack, then restart Minecraft."),
  SHADERS("Vitrail and Sodium may conflict","Check both versions in Installed mods. Try disabling Vitrail before launching again."),
  MODS("Fabric could not load the mod set","Check mod versions and required dependencies. Disable recently added mods one at a time."),
  GRAPHICS("Graphics initialization failed","Try disabling shaders and graphics mods, then check the instance's video settings."),
  FILES("A game download needs repair","Select Repair download for this instance. Your worlds and mods stay in place."),
  UNKNOWN("Minecraft stopped unexpectedly","The report did not identify a cause. Save the launcher logs before trying again.");
  final String title,action;
  Reason(String title,String action){this.title=title;this.action=action;}
 }
 record Report(String instance,Reason reason){}
 static Reason classify(String text){
  String t=text.toLowerCase(Locale.ROOT);
  if(t.contains("no space left on device")||t.contains("disk quota exceeded")||t.contains("enospc"))return Reason.SPACE;
  if(t.contains("java.lang.outofmemoryerror")||t.contains("gc overhead limit exceeded"))return Reason.MEMORY;
  if(t.contains("vitrail")&&t.contains("sodium")&&(t.contains("mixindefaultchunkrenderer")||t.contains("incompatible with sodium")||t.contains("requires version")&&t.contains("of mod 'sodium'")))return Reason.SHADERS;
  if(t.contains("incompatible mods found")||t.contains("modresolutionexception")||t.contains("mixinapplyerror")||t.contains("mixintransformererror")||t.contains("incompatible mod set"))return Reason.MODS;
  if(t.contains("failed to create window")||t.contains("vk_error_initialization_failed")||t.contains("failed to initialize opengl"))return Reason.GRAPHICS;
  if(t.contains("/versions/")&&(t.endsWith("/receipt.json")||t.endsWith("/client.jar")||t.contains("/client.jar: no such file")))return Reason.FILES;
  return Reason.UNKNOWN;
 }
 private static Path file(Path root){return root.resolve("last-client-session.txt");}
 static void record(Path root,String instance,String token){
  try{
   Path path=file(root);
   ProsperoStorageRoot.noLinks(path);ProsperoStorageRoot.noLinks(path.resolveSibling(path.getFileName()+".tmp"));
   ProsperoInstall.save(path,instance+"\n"+token);
  }catch(Exception ignored){} // Reporting must not block launch or shutdown.
 }
 static void clear(Path root){
  try{ProsperoStorageRoot.noLinks(file(root));Files.deleteIfExists(file(root));}catch(Exception ignored){}
 }
 static Reason exception(Throwable failure){
  for(int n=0;n<8&&failure!=null;n++,failure=failure.getCause()){
   Reason reason=classify(failure.getClass().getName()+" "+failure.getMessage());
   if(reason!=Reason.UNKNOWN)return reason;
  }
  return Reason.UNKNOWN;
 }
 // Only return the retained launch for the instance selected on the console.
 // Never export unrelated sessions, absolute paths supplied by the browser or a raw log archive.
 static String sessionLog(Path root,String instance)throws java.io.IOException{
  Path path=file(root);ProsperoStorageRoot.noLinks(path);
  if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)||Files.size(path)>160)return null;
  String[] data=Files.readString(path).split("\n");
  if(data.length!=2||!instance.equals(data[0])||!data[1].matches("PS5_MAIN_SESSION [a-f0-9-]{36}"))return null;
  StringBuilder tail=new StringBuilder();
  boolean active=false;
  for(String name:List.of("previous-1.log","previous-2.log","latest.log")){
   Path log=root.resolve("mc-client/logs").resolve(name);
   ProsperoStorageRoot.noLinks(log);
   if(!Files.isRegularFile(log,LinkOption.NOFOLLOW_LINKS))continue;
   if(Files.size(log)>8*1024*1024)return null;
   try(var reader=Files.newBufferedReader(log,StandardCharsets.UTF_8)){
    String line;
    while((line=reader.readLine())!=null){
     if(line.startsWith("PS5_MAIN_SESSION ")){
      active=line.equals(data[1]);tail.setLength(0);continue;
     }
     if(!active||line.length()>8192)continue;
     String lower=line.toLowerCase(Locale.ROOT);
     if(lower.contains("token")||lower.contains("authorization")||lower.contains("password")
       ||lower.contains("[chat]")||lower.contains("setting user:")||lower.contains("session id")
       ||lower.contains("access key")||lower.contains("device code"))continue;
     if(tail.length()>512*1024)tail.delete(0,tail.indexOf("\n",128*1024)+1);
     tail.append(line).append('\n');
    }
   }
  }
  return tail.isEmpty()?null:tail.toString();
 }
 static Report read(Path root){
  try{
   Path path=file(root);ProsperoStorageRoot.noLinks(path);
   if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)||Files.size(path)>160)return null;
   String[] data=Files.readString(path).split("\n");
   if(data.length!=2)return null;
   if(!data[1].startsWith("PS5_MAIN_SESSION "))return new Report(data[0],Reason.valueOf(data[1]));
   // Use the same rotation order and session boundary as the shutdown audit.
   var evidence=new ProsperoSession.Evidence();
   Reason reason=Reason.UNKNOWN;
   for(String name:List.of("previous-1.log","previous-2.log","latest.log")){
    Path log=root.resolve("mc-client/logs").resolve(name);
    ProsperoStorageRoot.noLinks(log);
    if(!Files.isRegularFile(log,LinkOption.NOFOLLOW_LINKS))continue;
    if(Files.size(log)>8*1024*1024)return null;
    try(var reader=Files.newBufferedReader(log,StandardCharsets.UTF_8)){
     String line;
     while((line=reader.readLine())!=null){
      if(line.startsWith("PS5_MAIN_SESSION ")){
       evidence=new ProsperoSession.Evidence();reason=Reason.UNKNOWN;
      }
      evidence.line(line,data[1]);
      if(!evidence.current)continue;
      Reason match=classify(line);
      if(match!=Reason.UNKNOWN&&(reason==Reason.UNKNOWN||reason==Reason.MODS))reason=match;
     }
    }
   }
   return evidence.current&&evidence.failed?new Report(data[0],reason):null;
  }catch(Exception unavailable){return null;}
 }
}
