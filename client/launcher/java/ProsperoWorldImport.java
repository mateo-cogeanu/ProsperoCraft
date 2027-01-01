/* SPDX-License-Identifier: GPL-3.0-or-later */
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.zip.*;

/** A paired upload may create one new singleplayer save. Never merge with a live save. */
final class ProsperoWorldImport {
 private static void check(boolean valid,String message)throws IOException {
  ProsperoWeb.require(valid,400,message);
 }
 private static void active(BooleanSupplier running)throws IOException {
  ProsperoWeb.require(running.getAsBoolean(),408,"World import interrupted. Retry from the manager.");
 }
 private static boolean ignored(String name){
  return name.startsWith("__MACOSX/") || name.endsWith("/.DS_Store") || name.equals(".DS_Store")
   || name.substring(name.lastIndexOf('/')+1).startsWith("._");
 }
 interface Progress {void update(long written,long total)throws IOException;}
 private record Layout(String prefix,long bytes){}
 private static Layout root(ZipFile zip,BooleanSupplier running)throws IOException {
  String prefix=null;
  long remaining=ProsperoWeb.MAX_UPLOAD;
  for(var entries=zip.entries();entries.hasMoreElements();){
   active(running);
   var entry=entries.nextElement();
   String name=entry.getName();
   check(!name.isEmpty()&&name.length()<=512&&!name.contains("\\")&&!name.contains(":")
    &&!name.contains("//")&&!name.startsWith("/")&&name.chars().noneMatch(Character::isISOControl),"Unsafe world path");
   String[] parts=name.split("/");
   check(parts.length<=48,"World path is too deep");
   for(String part:parts)check(!part.equals(".")&&!part.equals(".."),"Unsafe world path");
   check(entry.getSize()>=0&&entry.getCrc()>=0,"Missing ZIP file information");
   remaining-=entry.getSize();
   ProsperoWeb.require(remaining>=0,413,"Unpacked world exceeds "+ProsperoWeb.UPLOAD_LABEL);
   if(ignored(name)||entry.isDirectory())continue;
   if(parts[parts.length-1].equals("level.dat")){
    check(prefix==null&&parts.length<=2,"Zip just one world folder containing level.dat");
    prefix=name.substring(0,name.length()-"level.dat".length());
   }
  }
  check(prefix!=null,"Missing level.dat. Zip one Minecraft Java Edition world folder.");
  // Count every file except the root session lock and ignored metadata.
  long total=0;
  for(var entries=zip.entries();entries.hasMoreElements();){
   active(running);
   var entry=entries.nextElement();
   if(!entry.isDirectory()&&!ignored(entry.getName())&&!entry.getName().equals(prefix+"session.lock"))total+=entry.getSize();
  }
  return new Layout(prefix,total);
 }
 static void install(Path archive,Path target,BooleanSupplier running)throws IOException {
  install(archive,target,running,(written,total)->{});
 }
 static void install(Path archive,Path target,BooleanSupplier running,Progress progress)throws IOException {
  long count=ProsperoWeb.directory(archive,"worlds");
  Path saves=target.getParent();
  Path work=Files.createTempDirectory(saves.getParent(),".prospero-import-");
  boolean installed=false;
  try{
   try(var zip=new ZipFile(archive.toFile())){
    check(zip.size()==count,"Invalid world ZIP directory");
    Layout layout=root(zip,running);
    String prefix=layout.prefix();
    long written=0;
    progress.update(0,layout.bytes());
    byte[] buffer=new byte[65536];
    for(var entries=zip.entries();entries.hasMoreElements();){
     active(running);
     var entry=entries.nextElement();
     String name=entry.getName();
     if(ignored(name)||entry.isDirectory())continue;
     check(name.startsWith(prefix),"Zip only the world folder, without unrelated files");
     String relative=name.substring(prefix.length());
     if(relative.equals("session.lock"))continue;
     Path file=work.resolve(relative).normalize();
     check(file.startsWith(work)&&!file.equals(work),"Unsafe world path");
     Files.createDirectories(file.getParent());
     CRC32 crc=new CRC32();
     long left=entry.getSize();
     try(var in=zip.getInputStream(entry);var out=Files.newOutputStream(file,StandardOpenOption.CREATE_NEW)){
      for(int n;(n=in.read(buffer))!=-1;){
       active(running);
       left-=n;
       check(left>=0,"Invalid world entry size");
       crc.update(buffer,0,n);
       out.write(buffer,0,n);
       written+=n;progress.update(written,layout.bytes());
      }
     }
     check(left==0&&crc.getValue()==entry.getCrc(),"Damaged world ZIP. Make a fresh copy.");
    }
   }catch(ZipException|EOFException|IllegalArgumentException|FileAlreadyExistsException bad){
    throw new ProsperoWeb.Refused(400,"Unreadable world ZIP or conflicting paths");
   }
   progress.update(0,0); // validating level.dat and publishing the save
   Object level;
   try{level=ProsperoDestinations.nbt(work.resolve("level.dat"));}
   catch(IOException bad){throw new ProsperoWeb.Refused(400,"Cannot read Java Edition level.dat");}
   check(level instanceof Map<?,?> m&&m.get("Data") instanceof Map<?,?> data
    &&data.get("LevelName") instanceof String,"Expected a Java Edition world in level.dat");
   active(running);
   ProsperoWeb.noLink(saves);
   ProsperoWeb.require(!Files.exists(target,LinkOption.NOFOLLOW_LINKS),409,"World already exists. Rename the ZIP to import another copy.");
   Files.move(work,target);
   installed=true;
  }finally{
   if(!installed)Files.walkFileTree(work,new SimpleFileVisitor<Path>(){
    public FileVisitResult visitFile(Path file,BasicFileAttributes attrs)throws IOException{
     Files.delete(file);return FileVisitResult.CONTINUE;
    }
    public FileVisitResult postVisitDirectory(Path dir,IOException error)throws IOException{
     if(error!=null)throw error;
     Files.delete(dir);return FileVisitResult.CONTINUE;
    }
   });
  }
 }
}
