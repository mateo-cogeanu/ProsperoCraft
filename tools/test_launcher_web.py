#!/usr/bin/env python3
"""Real socket/parser, authorization, staging, archive and launcher lifecycle checks."""
from pathlib import Path
from host_toolchain import java_home, launcher_classpath
import subprocess,tempfile
from generate_theme_tokens import outputs
from generate_web_icons import generated
assert (Path(__file__).resolve().parents[1]/"client/launcher/java/ProsperoWebIcons.java").read_text()==generated()
ROOT=Path(__file__).resolve().parents[1]
for path,expected in outputs().items():assert path.read_text()==expected, 'Regenerate shared theme tokens'
source=r'''
import java.nio.file.*;import java.net.*;import java.net.http.*;import java.io.*;import java.util.*;import java.util.concurrent.atomic.*;import java.util.zip.*;import com.google.gson.*;
public class WebCheck {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 static class Owner implements ProsperoWeb.Owner {volatile boolean locked,busy;String selected="";public String selectedInstance(){return selected;}int changed;public Object snapshot(){return Map.of("instances",List.of(),"theme",ProsperoTheme.web(2));}public void begin()throws Exception{if(locked||busy)throw new ProsperoWeb.Refused(409,"Locked");busy=true;}public void end(boolean c){busy=false;if(c)changed++;}}
 record Reply(int code,String body,String cookie,String location){}
 static Reply request(ProsperoWeb web,String method,String path,String headers,byte[] body)throws Exception {
  try(Socket s=new Socket("127.0.0.1",web.port())){s.setSoTimeout(6000);var out=s.getOutputStream();String host="127.0.0.1:"+web.port();out.write((method+" "+path+" HTTP/1.1\r\nHost: "+host+"\r\nOrigin: http://"+host+"\r\nX-Prospero-Request: 1\r\nContent-Length: "+body.length+"\r\n"+headers+"\r\n").getBytes());out.write(body);out.flush();String response=new String(s.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);String cookie="",location="";for(String line:response.split("\r\n"))if(line.startsWith("Location: "))location=line.substring(10);else if(line.startsWith("Set-Cookie: "))cookie=line.substring(12).split(";")[0];return new Reply(Integer.parseInt(response.split(" ")[1]),response.substring(response.indexOf("\r\n\r\n")+4),cookie,location);}
 }
 static byte[] zip(String entry)throws Exception{var out=new ByteArrayOutputStream();try(var zip=new ZipOutputStream(out)){zip.putNextEntry(new ZipEntry(entry));zip.write("{}".getBytes());zip.closeEntry();}return out.toByteArray();}
 static byte[] world(String prefix,String...extras)throws Exception{
  var bytes=new ByteArrayOutputStream();
  try(var zip=new ZipOutputStream(bytes)){
   zip.putNextEntry(new ZipEntry(prefix+"level.dat"));
   var gzip=new GZIPOutputStream(zip);var level=new DataOutputStream(gzip);
   level.writeByte(10);level.writeUTF("");level.writeByte(10);level.writeUTF("Data");
   level.writeByte(8);level.writeUTF("LevelName");level.writeUTF("Café 🌲");level.writeShort(0);gzip.finish();zip.closeEntry();
   for(String path:List.of(prefix+"region/r.0.0.mca",prefix+"DIM-1/region/r.0.0.mca",prefix+"session.lock","__MACOSX/._level.dat")){
    zip.putNextEntry(new ZipEntry(path));zip.write(new byte[]{1,2,3});zip.closeEntry();
   }
   for(String path:extras){zip.putNextEntry(new ZipEntry(path));zip.write(7);zip.closeEntry();}
  }
  return bytes.toByteArray();
 }
 static void largePack(Path path)throws Exception {
  byte[] block=new byte[65536];Arrays.fill(block,(byte)37);long size=129L*1024*1024;var crc=new CRC32();for(long n=0;n<size;n+=block.length)crc.update(block,0,(int)Math.min(block.length,size-n));
  try(var zip=new ZipOutputStream(Files.newOutputStream(path))){for(String name:List.of("pack.mcmeta","shaders/test.fsh")){zip.putNextEntry(new ZipEntry(name));zip.write("{}".getBytes());zip.closeEntry();}var entry=new ZipEntry("assets/test/payload.bin");entry.setMethod(ZipEntry.STORED);entry.setSize(size);entry.setCompressedSize(size);entry.setCrc(crc.getValue());zip.putNextEntry(entry);for(long n=0;n<size;n+=block.length)zip.write(block,0,(int)Math.min(block.length,size-n));zip.closeEntry();}
 }
 static int stream(ProsperoWeb web,String route,String auth,Path file)throws Exception {
  try(Socket socket=new Socket("127.0.0.1",web.port())){socket.setSoTimeout(15000);String host="127.0.0.1:"+web.port();var out=socket.getOutputStream();out.write(("PUT "+route+" HTTP/1.1\r\nHost: "+host+"\r\nOrigin: http://"+host+"\r\nX-Prospero-Request: 1\r\nContent-Length: "+Files.size(file)+"\r\n"+auth+"\r\n").getBytes());try(var in=Files.newInputStream(file)){in.transferTo(out);}out.flush();return Integer.parseInt(new String(socket.getInputStream().readAllBytes()).split(" ")[1]);}
 }
 static void sparseZip64(Path path,long offset)throws Exception {
  byte[] original=zip("pack.mcmeta");int end=original.length-22,oldOffset=(int)ProsperoWeb.u32(original,end+16),size=(int)ProsperoWeb.u32(original,end+12);long record=offset+size;
  var fixed=java.nio.ByteBuffer.allocate(56).order(java.nio.ByteOrder.LITTLE_ENDIAN);fixed.putInt(0x06064b50).putLong(44).putShort((short)45).putShort((short)45).putInt(0).putInt(0).putLong(1).putLong(1).putLong(size).putLong(offset);
  var locator=java.nio.ByteBuffer.allocate(20).order(java.nio.ByteOrder.LITTLE_ENDIAN);locator.putInt(0x07064b50).putInt(0).putLong(record).putInt(1);
  byte[] eocd=Arrays.copyOfRange(original,end,original.length);Arrays.fill(eocd,8,20,(byte)255);
  try(var file=new RandomAccessFile(path.toFile(),"rw")){file.write(original,0,oldOffset);file.seek(offset);file.write(original,oldOffset,size);file.write(fixed.array());file.write(locator.array());file.write(eocd);}
 }
 static void waitReady(ProsperoWeb web)throws Exception {for(int i=0;i<100&&web.status().addresses().isEmpty();i++)Thread.sleep(10);ok(!web.status().addresses().isEmpty());}
 static void set(Object o,String key,Object value)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,value);var cached=o.getClass().getDeclaredField("cached");cached.setAccessible(true);cached.set(o,null);}
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]);var lib=new ProsperoLibrary(root);var item=lib.add("Web instance","26.3",1,"fabric");var other=lib.add("Other","26.2",2);var owner=new Owner();owner.selected=item.id;var clock=new AtomicLong(System.currentTimeMillis());var addresses=new AtomicReference<>(List.of("127.0.0.1"));
  var web=new ProsperoWeb(lib,owner,0,addresses::get,clock::get);waitReady(web);String host="127.0.0.1:"+web.port();
  String firstCode=web.pairing();ok(firstCode.matches("[A-Z2-9]{3}-[A-Z2-9]{3}")&&firstCode.matches(".*[2-9].*")&&firstCode.matches(".*[A-Z].*"));
  ok(ProsperoWeb.normalizeCode("a2e-34e").equals("A2E34E"));ok(ProsperoWeb.normalizeCode("a2e34e").equals("A2E34E"));ok(ProsperoWeb.normalizeCode("a2e--34e").isEmpty());ok(ProsperoWeb.normalizeCode("").isEmpty());
  var shortLink=request(web,"GET","/i","",new byte[0]);ok(shortLink.code==302&&shortLink.location.equals("/instance/"+item.id));owner.selected=UUID.randomUUID().toString();ok(request(web,"GET","/i","",new byte[0]).code==404);owner.selected=item.id;
  ok(request(web,"GET","/instance/"+item.id,"",new byte[0]).code==200);ok(request(web,"GET","/api","",new byte[0]).code==401);
  ok(request(web,"POST","/pair","X-Pair-Code: wrong\r\n",new byte[0]).code==401);
  Reply pair=request(web,"POST","/pair","X-Pair-Code: "+web.pairing().replace("-","").toLowerCase(Locale.ROOT)+"\r\n",new byte[0]);ok(pair.code==200&&!pair.cookie.isEmpty());String auth="Cookie: "+pair.cookie+"\r\n";
  ok(request(web,"GET","/api",auth,new byte[0]).code==200);ok(request(web,"GET","/icon/1","",new byte[0]).code==200);ok(request(web,"GET","/icon/99","",new byte[0]).code==404);
  Path reports=Files.createDirectories(root.resolve("reports"));
  System.setProperty("ps5.report.root",reports.toString());
  Path logs=Files.createDirectories(reports.resolve("mc-client/logs"));
  var logSession=new ProsperoSession(logs);
  ProsperoFailure.record(reports,item.id,logSession.sessionMarker());
  Files.writeString(logs.resolve("previous-1.log"),"earlier session\n"+logSession.sessionMarker()+"\nstart\n");
  Files.writeString(logs.resolve("latest.log"),"accessToken=private\n[CHAT] hello\nfinish\n");
  ok(request(web,"GET","/minecraft.log","",new byte[0]).code==401);
  owner.selected=other.id;
  ok(request(web,"GET","/minecraft.log",auth,new byte[0]).code==404);
  owner.selected=item.id;
  var exported=request(web,"GET","/minecraft.log",auth,new byte[0]);
  ok(exported.code==200&&exported.body.strip().equals("start\nfinish"));
  ProsperoFailure.clear(reports);
  ok(request(web,"GET","/minecraft.log",auth,new byte[0]).code==404);
  System.clearProperty("ps5.report.root");
  String base="/content/"+item.id+"/";
  ok(request(web,"GET",base+"mods/list",auth,new byte[0]).body.equals("[]"));
  String worlds=base+"worlds/",vanilla="/content/"+other.id+"/worlds/";
  Path saves=lib.game(item).resolve("saves"),save=saves.resolve("Home");
  ok(request(web,"PUT",worlds+"Home.zip","",world("")).code==401);
  ok(request(web,"PUT",worlds+"Home.zip",auth,world("Café/")).code==200);
  ok(request(web,"PUT",vanilla+"Home.zip",auth,world("")).code==200);
  ok(Files.exists(lib.game(other).resolve("saves/Home/level.dat")));
  ok(Files.size(save.resolve("DIM-1/region/r.0.0.mca"))==3&&!Files.exists(save.resolve("session.lock"))&&!Files.exists(save.resolve("__MACOSX")));
  ok(ProsperoDestinations.read(lib.game(item)).stream().anyMatch(e->e.name().equals("Café 🌲")));
  ok(request(web,"GET",worlds+"list",auth,new byte[0]).body.equals("[{\"name\":\"Home\"}]"));
  Files.writeString(save.resolve("region/r.0.0.mca"),"keep");
  ok(request(web,"PUT",worlds+"Home.zip",auth,world("")).code==409);
  ok(request(web,"DELETE",worlds+"Home.zip",auth+"X-Confirm-Delete: yes\r\n",new byte[0]).code==405);
  ok(Files.readString(save.resolve("region/r.0.0.mca")).equals("keep"));
  byte[] damaged=world("");int central=(int)ProsperoWeb.u32(damaged,damaged.length-6);damaged[central+16]^=1;
  for(byte[] bad:List.of(zip("level.dat"),zip("db/CURRENT"),world("","../escape"),world("","/escape"),world("","x\\y"),world("","other/level.dat"),world("folder/","file"),damaged)){
   ok(request(web,"PUT",worlds+"Bad.zip",auth,bad).code==400);
   ok(!Files.exists(saves.resolve("Bad"))&&!owner.busy);
  }
  String progressAuth=auth+"X-World-Progress: 1\r\n";
  var events=request(web,"PUT",worlds+"Streamed.zip",progressAuth,world("Folder/"));
  ok(events.code==200&&!events.cookie.isEmpty());
  var lines=events.body.lines().map(l->JsonParser.parseString(l).getAsJsonObject()).toList();
  ok(lines.getFirst().get("phase").getAsString().equals("checking"));
  ok(lines.get(1).get("phase").getAsString().equals("extracting")&&lines.get(1).get("done").getAsLong()==0);
  var lastBytes=lines.get(lines.size()-3);
  ok(lastBytes.get("done").getAsLong()==lastBytes.get("total").getAsLong());
  ok(lines.get(lines.size()-2).get("phase").getAsString().equals("verifying"));
  ok(lines.getLast().has("result")&&web.transfer()==null);
  var rejected=request(web,"PUT",worlds+"Broken.zip",progressAuth,damaged);
  ok(rejected.body.contains("\"error\"")&&!rejected.body.contains("\"result\"")&&!Files.exists(saves.resolve("Broken")));
  var sample=new ProsperoWeb.Transfer("test.zip","Uploading",1048576,3145728,1048576,System.nanoTime());
  ok(sample.permille()==333&&sample.timing().contains("1.0 MiB/s")&&sample.timing().endsWith("2s left"));
  Path staged=Files.write(root.resolve("cancel.zip"),world(""));
  var steps=new AtomicInteger();
  try{ProsperoWorldImport.install(staged,saves.resolve("Abort"),()->steps.incrementAndGet()<9);throw new AssertionError();}
  catch(ProsperoWeb.Refused expected){ok(expected.status==408);}
  try(var paths=Files.walk(lib.game(item))){ok(paths.noneMatch(p->p.getFileName().toString().startsWith(".prospero-")));}
  ok(!Files.exists(saves.resolve("Abort")));
  for(String kind:List.of("mods","resources","shaders","litematica","worldedit")){
   String name=kind.equals("mods")?"mod.jar":kind.equals("litematica")?"build.litematic":kind.equals("worldedit")?"build.schem":"pack.zip";
   byte[] body=kind.equals("mods")?zip("fabric.mod.json"):kind.equals("resources")?zip("pack.mcmeta"):kind.equals("shaders")?zip("shaders/test.fsh"):new byte[]{10,0,0,0};
   var reply=request(web,"PUT",base+kind+"/"+name,auth,body);ok(reply.code==200);ok(Files.exists(lib.game(item).resolve(ProsperoWeb.DESTINATIONS.get(kind)).resolve(name)));
   ok(request(web,"PUT",base+kind+"/"+name,auth,body).code==409);ok(request(web,"GET",base+kind+"/list",auth,new byte[0]).body.contains(name));
   ok(request(web,"DELETE",base+kind+"/"+name,auth,new byte[0]).code==400);ok(request(web,"DELETE",base+kind+"/"+name,auth+"X-Confirm-Delete: yes\r\n",new byte[0]).code==200);
  }
  ok(request(web,"PUT",base+"mods/with%20space%2B.jar",auth,zip("fabric.mod.json")).code==200);
  ok(request(web,"PUT",base+"mods/fake.jar",auth,"not a jar".getBytes()).code==400);
  ok(request(web,"PUT",base+"resources/wrong.zip",auth,zip("bad")).code==400);
  ok(request(web,"PUT",base+"resources/evil.zip",auth,zip("../escape")).code==400);
  ok(request(web,"PUT",base+"mods/%2e%2e%2fescape.jar",auth,zip("fabric.mod.json")).code==400);
  ok(request(web,"PUT","/content/00000000-0000-0000-0000-000000000000/mods/file.jar",auth,zip("fabric.mod.json")).code==404);
  ok(request(web,"PUT",base+"arbitrary/file.jar",auth,zip("fabric.mod.json")).code==400);
  owner.locked=true;ok(request(web,"PUT",base+"mods/locked.jar",auth,zip("fabric.mod.json")).code==409);owner.locked=false;
  Path outside=root.resolve("outside");Files.createDirectory(outside);Files.createSymbolicLink(lib.game(item).resolve("shaderpacks/link.zip"),outside);ok(request(web,"DELETE",base+"shaders/link.zip",auth+"X-Confirm-Delete: yes\r\n",new byte[0]).code==400);
  // Actual uploads larger than the previous cap with a heap smaller than one file.
  ok(ProsperoWeb.MAX_UPLOAD==17179869184L&&ProsperoWeb.UPLOAD_MS==1800000L&&ProsperoWeb.UPLOAD_IDLE_MS==30000);
  ok(ProsperoWebPage.HTML.contains("Up to 16 GiB per file")&&ProsperoWebPage.HTML.contains("f.size>17179869184")&&ProsperoWebPage.HTML.contains("Math.ceil(f.size/524288)*1000+300000")&&!ProsperoWebPage.HTML.contains("@@UPLOAD_"));
  Path big=root.resolve("large.zip");largePack(big);ok(Files.size(big)>134217728L);
  for(String kind:List.of("resources","shaders")){ok(stream(web,base+kind+"/large.zip",auth,big)==200);Path installed=lib.game(item).resolve(ProsperoWeb.DESTINATIONS.get(kind)).resolve("large.zip");ok(Files.mismatch(big,installed)==-1);Files.delete(installed);}Files.delete(big);
  Path dense=root.resolve("dense.zip");try(var zip=new ZipOutputStream(Files.newOutputStream(dense))){zip.putNextEntry(new ZipEntry("pack.mcmeta"));zip.write("{}".getBytes());zip.closeEntry();for(int i=0;i<9000;i++){zip.putNextEntry(new ZipEntry("assets/test/"+i));zip.closeEntry();}}
  ProsperoWeb.inspect(dense,"resources");try{ProsperoWeb.inspect(dense,"mods");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==400);}Files.delete(dense);
  ok(ProsperoWeb.uploadMillis(10L*1024*1024*1024)==20_780_000L&&ProsperoWeb.uploadMillis(ProsperoWeb.MAX_UPLOAD)==33_068_000L);
  // Sparse data exercises genuine long file/directory offsets without filling host disks.
  Path sparse=root.resolve("sparse.zip");sparseZip64(sparse,10L*1024*1024*1024);ok(Files.size(sparse)>10L*1024*1024*1024);ProsperoWeb.inspect(sparse,"resources");
  try(var zip=new ZipFile(sparse.toFile());var data=zip.getInputStream(zip.getEntry("pack.mcmeta"))){ok(new String(data.readAllBytes()).equals("{}"));}
  long record; // record offset read from the locator below
  try(var file=new RandomAccessFile(sparse.toFile(),"rw")){byte[] location=new byte[20];file.seek(file.length()-42);file.readFully(location);record=ProsperoWeb.u64(location,8);
   for(int control=0;control<5;control++){long at=control==0?record+20:control==1?record+32:control==2?record+40:control==3?record+55:file.length()-34;file.seek(at);int before=file.read();file.seek(at);file.write(control==0?1:255);try{ProsperoWeb.inspect(sparse,"resources");throw new AssertionError("accepted malformed ZIP64 "+control);}catch(ProsperoWeb.Refused expected){ok(expected.status==400);}file.seek(at);file.write(before);}
  }
  // Max-length archive comment puts the ZIP64 locator outside the tail buffer.
  try(var file=new RandomAccessFile(sparse.toFile(),"rw")){long end=file.length()-22;file.seek(end+20);file.write(255);file.write(255);file.seek(end+22);file.write(new byte[65535]);}ProsperoWeb.inspect(sparse,"resources");Files.delete(sparse);
  Path many=root.resolve("many.zip");try(var zip=new ZipOutputStream(Files.newOutputStream(many))){zip.putNextEntry(new ZipEntry("pack.mcmeta"));zip.write("{}".getBytes());zip.closeEntry();for(int i=0;i<65536;i++){zip.putNextEntry(new ZipEntry("assets/test/"+i));zip.closeEntry();}}ProsperoWeb.inspect(many,"resources");Files.delete(many);
  // Refuse ZIP64 sentinel counts and oversized directory metadata before ZipFile allocation.
  for(int control=0;control<2;control++){byte[] bad=zip("pack.mcmeta");int end=bad.length-22;if(control==0){bad[end+8]=bad[end+9]=bad[end+10]=bad[end+11]=(byte)255;}else{int directory=16*1024*1024+1;for(int i=0;i<4;i++)bad[end+12+i]=(byte)(directory>>>(8*i));}ok(request(web,"PUT",base+"resources/bounded"+control+".zip",auth,bad).code==400);ok(!Files.exists(lib.game(item).resolve("resourcepacks/bounded"+control+".zip")));}
  // Oversized/ambiguous HTTP requests are refused before any body is consumed.
  try(Socket s=new Socket("127.0.0.1",web.port())){s.getOutputStream().write(("PUT "+base+"mods/huge.jar HTTP/1.1\r\nHost: "+host+"\r\nContent-Length: 17179869185\r\n\r\n").getBytes());ok(new String(s.getInputStream().readAllBytes()).startsWith("HTTP/1.1 413"));}
  try(Socket s=new Socket("127.0.0.1",web.port())){s.getOutputStream().write(("POST /pair HTTP/1.1\r\nHost: "+host+"\r\nOrigin: http://evil.invalid\r\nX-Prospero-Request: 1\r\n\r\n").getBytes());ok(new String(s.getInputStream().readAllBytes()).startsWith("HTTP/1.1 403"));}
  try(Socket s=new Socket("127.0.0.1",web.port())){s.getOutputStream().write(("PUT "+base+"mods/interrupted.jar HTTP/1.1\r\nHost: "+host+"\r\nOrigin: http://"+host+"\r\nX-Prospero-Request: 1\r\nContent-Length: 10737418240\r\n"+auth+"\r\nshort").getBytes());s.shutdownOutput();String response=new String(s.getInputStream().readAllBytes());ok(response.startsWith("HTTP/1.1 400")&&response.contains("Upload interrupted"));}
  ok(!owner.busy&&!Files.exists(lib.game(item).resolve("mods/interrupted.jar")));try(var files=Files.walk(lib.game(item))){ok(files.noneMatch(p->p.toString().endsWith(".part")));}
  clock.addAndGet(ProsperoWeb.SESSION_MS+1);ok(!web.pairing().equals(firstCode));ok(request(web,"POST","/pair","X-Pair-Code: "+firstCode+"\r\n",new byte[0]).code==401);ok(request(web,"GET","/api",auth,new byte[0]).code==401);
  pair=request(web,"POST","/pair","X-Pair-Code: "+web.pairing()+"\r\n",new byte[0]);ok(pair.code==200);auth="Cookie: "+pair.cookie+"\r\n";
  ok(request(web,"POST","/revoke",auth,new byte[0]).code==200);ok(request(web,"GET","/api",auth,new byte[0]).code==401);
  addresses.set(List.of());clock.addAndGet(4000);request(web,"GET","/",auth,new byte[0]);Thread.sleep(1100);ok(web.status().addresses().isEmpty());web.close();ok(web.stopped());
  var full=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),clock::get,p->new OutputStream(){public void write(int b)throws IOException{throw new IOException("No space left on device");}});waitReady(full);
  var fullPair=request(full,"POST","/pair","X-Pair-Code: "+full.pairing()+"\r\n",new byte[0]);var fullReply=request(full,"PUT",base+"mods/full.jar","Cookie: "+fullPair.cookie+"\r\n",zip("fabric.mod.json"));ok(fullReply.code==500&&fullReply.body.contains("Storage is full"));ok(!owner.busy&&!Files.exists(lib.game(item).resolve("mods/full.jar")));try(var paths=Files.walk(lib.game(item))){ok(paths.noneMatch(p->p.toString().endsWith(".part")));}full.close();ok(full.stopped());
  // A slow world upload crosses both pairing/session deadlines. Allow extraction to
  // finish beyond the original upload deadline, then list the save without pairing again.
  var elapsed=new AtomicLong(clock.get());
  var unpacking=new AtomicBoolean();
  var largeWorld=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),
    ()->unpacking.get()?elapsed.getAndAdd(100):elapsed.get(),
    p->new FilterOutputStream(Files.newOutputStream(p)){
     public void close()throws IOException{
      super.close();elapsed.addAndGet(ProsperoWeb.UPLOAD_MS-250);unpacking.set(true);
     }
    });
  waitReady(largeWorld);
  String initialCode=largeWorld.pairing();
  var login=request(largeWorld,"POST","/pair","X-Pair-Code: "+initialCode+"\r\n",new byte[0]);
  String worldCookie="Cookie: "+login.cookie+"\r\n";
  var imported=request(largeWorld,"PUT",worlds+"LongUpload.zip",worldCookie,world(""));
  unpacking.set(false);
  ok(imported.code==200&&imported.cookie.equals(login.cookie)&&!imported.cookie.isEmpty());
  ok(elapsed.get()>clock.get()+ProsperoWeb.UPLOAD_MS&&!largeWorld.pairing().equals(initialCode));
  var listing=request(largeWorld,"GET",worlds+"list",worldCookie,new byte[0]);
  ok(listing.code==200&&listing.body.contains("LongUpload"));
  elapsed.addAndGet(ProsperoWeb.SESSION_MS+1);
  ok(request(largeWorld,"GET",worlds+"list",worldCookie,new byte[0]).code==401);
  largeWorld.close();
  // Inject elapsed time at the real streaming sink, without waiting minutes.
  var firstWrite=new AtomicBoolean();var expireTransfer=new AtomicBoolean();
  var slow=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),clock::get,p->{var file=Files.newOutputStream(p);return new FilterOutputStream(file){public void write(byte[] b,int off,int len)throws IOException{ok(len<=65536);if(firstWrite.compareAndSet(false,true))clock.addAndGet(expireTransfer.get()?ProsperoWeb.UPLOAD_MS+1:180_000);out.write(b,off,len);}};});waitReady(slow);
  String slowAuth="Cookie: "+request(slow,"POST","/pair","X-Pair-Code: "+slow.pairing()+"\r\n",new byte[0]).cookie+"\r\n";
  ok(request(slow,"PUT",base+"resources/slow.zip",slowAuth,zip("pack.mcmeta")).code==200);ok(Files.exists(lib.game(item).resolve("resourcepacks/slow.zip")));
  firstWrite.set(false);expireTransfer.set(true);ok(request(slow,"PUT",base+"resources/expired.zip",slowAuth,zip("pack.mcmeta")).code==408);ok(!Files.exists(lib.game(item).resolve("resourcepacks/expired.zip"))&&!owner.busy);try(var paths=Files.walk(lib.game(item))){ok(paths.noneMatch(p->p.toString().endsWith(".part")));}slow.close();ok(slow.stopped());
  for(int n=0;n<4;n++){var again=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),clock::get);waitReady(again);again.close();ok(again.stopped());}
  var limited=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),clock::get);waitReady(limited);for(int i=0;i<5;i++)ok(request(limited,"POST","/pair","X-Pair-Code: WRONG2\r\n",new byte[0]).code==401);ok(request(limited,"POST","/pair","X-Pair-Code: "+limited.pairing()+"\r\n",new byte[0]).code==429);clock.addAndGet(60_001);ok(request(limited,"POST","/pair","X-Pair-Code: "+limited.pairing()+"\r\n",new byte[0]).code==200);limited.close();ok(limited.stopped());
  // Servers-tab service: /s page, authenticated status/actions, content refused, instance service refuses server routes.
  var actions=new ArrayList<String>();
  var serverOwner=new Owner(){public Object server(){return Map.of("state","SELECT","version","26.3");}public void serverAction(String action,String version,boolean eula)throws Exception{if(action.equals("start")&&!eula)throw new ProsperoWeb.Refused(409,"Read and accept the Minecraft EULA first");actions.add(action+":"+version+":"+eula);}};
  var hosting=new ProsperoWeb(lib,serverOwner,0,()->List.of("127.0.0.1"),clock::get);waitReady(hosting);
  ok(request(hosting,"GET","/s","",new byte[0]).code==200&&request(hosting,"GET","/s","",new byte[0]).body.contains("srv-instance-list"));ok(request(hosting,"GET","/server","",new byte[0]).code==401);ok(request(hosting,"POST","/server/stop","",new byte[0]).code==401);
  String hostAuth="Cookie: "+request(hosting,"POST","/pair","X-Pair-Code: "+hosting.pairing()+"\r\n",new byte[0]).cookie+"\r\n";
  ok(request(hosting,"GET","/server",hostAuth,new byte[0]).body.contains("SELECT"));
  ok(request(hosting,"POST","/server/select",hostAuth+"X-Server-Version: 26.2\r\n",new byte[0]).code==200);
  ok(request(hosting,"POST","/server/start",hostAuth+"X-Server-Version: 26.3\r\n",new byte[0]).code==409);
  ok(request(hosting,"POST","/server/start",hostAuth+"X-Server-Version: 26.3\r\nX-Accept-Eula: yes\r\n",new byte[0]).code==200);
  ok(request(hosting,"POST","/server/start",hostAuth+"X-Server-Version: ../x\r\n",new byte[0]).code==400);
  ok(request(hosting,"POST","/server/explode",hostAuth,new byte[0]).code==404);ok(request(hosting,"POST","/server/stop",hostAuth,"x".getBytes()).code==400);
  ok(request(hosting,"POST","/server/stop","Cookie: prospero=forged\r\n",new byte[0]).code==401);
  try(Socket s=new Socket("127.0.0.1",hosting.port())){String h="127.0.0.1:"+hosting.port();s.getOutputStream().write(("POST /server/stop HTTP/1.1\r\nHost: "+h+"\r\nOrigin: http://evil.invalid\r\nX-Prospero-Request: 1\r\n"+hostAuth+"\r\n").getBytes());ok(new String(s.getInputStream().readAllBytes()).startsWith("HTTP/1.1 403"));}
  ok(actions.equals(List.of("select:26.2:false","start:26.3:true")));hosting.close();ok(hosting.stopped());
  // Console/command/settings bodies through the real parser; bounded UTF-8 bodies only.
  var requests=new ArrayList<String>();
  var bodyOwner=new Owner(){public Object server(){return Map.of("state","RUNNING");}public void serverRequest(String action,String body){requests.add(action+"="+body);}};
  var bodies=new ProsperoWeb(lib,bodyOwner,0,()->List.of("127.0.0.1"),clock::get);waitReady(bodies);String bodyAuth="Cookie: "+request(bodies,"POST","/pair","X-Pair-Code: "+bodies.pairing()+"\r\n",new byte[0]).cookie+"\r\n";
  ok(request(bodies,"POST","/server/command",bodyAuth,"say héllo".getBytes(java.nio.charset.StandardCharsets.UTF_8)).code==200);
  ok(request(bodies,"POST","/server/settings",bodyAuth,"{\"motd\":\"x\"}".getBytes()).code==200);
  ok(request(bodies,"POST","/server/command",bodyAuth,new byte[0]).code==400&&request(bodies,"POST","/server/command",bodyAuth,new byte[4097]).code==400);
  ok(request(bodies,"POST","/server/command",bodyAuth,new byte[]{(byte)0xff,(byte)0xfe}).code==400);ok(request(bodies,"POST","/server/command","",new byte[]{'x'}).code==401);
  ok(requests.equals(List.of("command=say héllo","settings={\"motd\":\"x\"}")));bodies.close();ok(bodies.stopped());
  // Command allowlist, settings validation/persistence and console/player tracking.
  for(String good:List.of("say hi all","/list","op Steve","whitelist add Alex_2","kick Steve griefing","time set day","weather clear","save-all","difficulty hard"))ProsperoDedicatedServer.validCommand(good);
  for(String bad:List.of("stop","op Steve; stop","say","execute run stop","op Way_Too_Long_Player_Name","say hi\nstop","gamemode creative Steve","whitelist add Bad-Name",""))try{ProsperoDedicatedServer.validCommand(bad);throw new AssertionError(bad);}catch(IllegalArgumentException expected){}
  Path serverHome=root.resolve("servers/test");ok(ProsperoDedicatedServer.settings(serverHome).get("max-players").equals("8"));
  ProsperoDedicatedServer.saveSettings(serverHome,Map.of("motd","Friends ✓","max-players","12","difficulty","hard","pvp","false","white-list","true"));
  var saved=ProsperoDedicatedServer.settings(serverHome);ok(saved.get("motd").equals("Friends ✓")&&saved.get("max-players").equals("12")&&saved.get("difficulty").equals("hard")&&saved.get("pvp").equals("false")&&saved.get("white-list").equals("true")&&saved.get("view-distance").equals("6"));
  ok(Files.readString(serverHome.resolve("server.properties")).contains("enable-rcon=false"));
  for(var bad:List.of(Map.of("max-players","0"),Map.of("max-players","21"),Map.of("difficulty","impossible"),Map.of("view-distance","40"),Map.of("motd","§cred"),Map.of("motd","a\nb"),Map.of("server-port","1"),Map.of("online-mode","false")))try{ProsperoDedicatedServer.saveSettings(serverHome,bad);throw new AssertionError(bad.toString());}catch(IllegalArgumentException expected){}
  ok(ProsperoDedicatedServer.settings(serverHome).equals(saved));
  Path seedHome=root.resolve("servers/seed-test");
  ok(ProsperoDedicatedServer.canSetSeed(seedHome)&&ProsperoDedicatedServer.settings(seedHome).get("level-seed").isEmpty());
  for(String seed:List.of("-9223372036854775808","9223372036854775807","Café = friends","","Final seed")){
   ProsperoDedicatedServer.saveSettings(seedHome,Map.of("level-seed",seed));
   ok(ProsperoDedicatedServer.settings(seedHome).get("level-seed").equals(seed));
  }
  for(String bad:List.of("two\nlines","\tcontrol","x".repeat(129)))try{
   ProsperoDedicatedServer.saveSettings(seedHome,Map.of("level-seed",bad));throw new AssertionError();
  }catch(IllegalArgumentException expected){}
  Path level=seedHome.resolve("world/level.dat");Files.createDirectories(level.getParent());Files.writeString(level,"existing world");
  ok(!ProsperoDedicatedServer.canSetSeed(seedHome));
  try{ProsperoDedicatedServer.saveSettings(seedHome,Map.of("level-seed","different","motd","also blocked"));throw new AssertionError();}catch(IllegalStateException expected){}
  ok(ProsperoDedicatedServer.settings(seedHome).get("level-seed").equals("Final seed")&&Files.readString(level).equals("existing world"));
  ProsperoDedicatedServer.saveSettings(seedHome,Map.of("motd","Still editable"));
  ok(ProsperoDedicatedServer.settings(seedHome).get("motd").equals("Still editable"));
  Path legacy=root.resolve("servers/legacy");Files.createDirectories(legacy);Files.write(legacy.resolve("server.properties"),"motd=Café\n".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));ok(ProsperoDedicatedServer.settings(legacy).get("motd").equals("Café"));
  var session=new ProsperoDedicatedServer.Session(serverHome,ProsperoDedicatedServer.RELEASES.get(0));
  for(int n=0;n<60;n++)session.observe("[00:00:00] [Server thread/INFO]: line "+n);ok(session.console().size()==50&&session.console().get(0).endsWith("line 10")&&session.consoleSerial()==60);
  session.observe("[00:00:01] [Server thread/INFO]: Steve joined the game");session.observe("[00:00:01] [Server thread/INFO]: Alex joined the game");session.observe("[00:00:02] [Server thread/INFO]: <Steve> Mallory joined the game");session.observe("[00:00:03] [Server thread/INFO]: Steve left the game");
  ok(session.players().equals(List.of("Alex")));session.observe("x".repeat(5000));ok(session.console().getLast().length()==303);
  try{session.command("list");throw new AssertionError();}catch(IllegalStateException expected){}
  ok(ProsperoLauncher.rateText(4.2*1048576,8L*4404019).equals("  ·  4.2 MB/s  ·  8 s left")&&ProsperoLauncher.rateText(1048576,600L*1048576).equals("  ·  1.0 MB/s  ·  10 min left")&&ProsperoLauncher.rateText(1048576,3599L*1048576+3600L*1048576).endsWith("1 h 59 min left")&&ProsperoLauncher.rateText(1000,1<<20).isEmpty()&&ProsperoLauncher.rateText(1048576,0).isEmpty());
  ok(ProsperoLauncher.uptime(30).equals("under a minute")&&ProsperoLauncher.uptime(125).equals("2m")&&ProsperoLauncher.uptime(4320).equals("1h 12m"));
  var instanceOnly=new ProsperoWeb(lib,owner,0,()->List.of("127.0.0.1"),clock::get);waitReady(instanceOnly);String instanceAuth="Cookie: "+request(instanceOnly,"POST","/pair","X-Pair-Code: "+instanceOnly.pairing()+"\r\n",new byte[0]).cookie+"\r\n";
  ok(request(instanceOnly,"GET","/server",instanceAuth,new byte[0]).code==409&&request(instanceOnly,"POST","/server/start",instanceAuth+"X-Accept-Eula: yes\r\n",new byte[0]).code==409);instanceOnly.close();ok(instanceOnly.stopped());
  // Real launcher screen owns service and blocks mutation when leaving/launching.
  lib.settings().showIntro=false;lib.save();var launcher=new ProsperoLauncher(new ProsperoAuth(),root,url->{throw new AssertionError();});launcher.tick(0x4000);launcher.tick(0x10008000|4<<20|3<<16|1);launcher.tick(0x10008000|5<<20|3<<16|8);ok(launcher.tick(0)[11].equals("15"));launcher.tick(0x2000);ok(launcher.tick(0)[11].equals("5"));launcher.tick(0x20);ok(launcher.tick(0)[15].equals("8"));launcher.tick(0x10);ok(launcher.tick(0)[15].equals("4"));launcher.tick(0x20);ok(launcher.tick(0)[15].equals("7"));launcher.tick(0x40);ok(launcher.tick(0)[15].equals("8"));launcher.tick(0x40);ok(launcher.tick(0)[15].equals("5"));launcher.tick(0x20);ok(launcher.tick(0)[15].equals("6"));launcher.tick(0x10);ok(launcher.tick(0)[15].equals("8"));
  // Launcher owns Servers-tab browser control only while that tab (or its version picker) is shown.
  System.setProperty("ps5.launcher.web.port","0");launcher.tick(0x2000);
  var libraryField=ProsperoLauncher.class.getDeclaredField("library");libraryField.setAccessible(true);((ProsperoLibrary)libraryField.get(launcher)).settings().serverBeta=true;
  var webField=ProsperoLauncher.class.getDeclaredField("web");webField.setAccessible(true);var serverWebField=ProsperoLauncher.class.getDeclaredField("serverWeb");serverWebField.setAccessible(true);
  set(launcher,"tab",3);set(launcher,"page",16);launcher.tick(0);ok(webField.get(launcher)!=null&&(boolean)serverWebField.get(launcher));Object first=webField.get(launcher);
  launcher.tick(0x10008000|16<<20|3<<16|80);ok(launcher.tick(0)[11].equals("10")&&webField.get(launcher)==first);launcher.tick(0x2000);ok(launcher.tick(0)[11].equals("16")&&webField.get(launcher)==first);
  var served=(ProsperoWeb)first;var ownerField=ProsperoWeb.class.getDeclaredField("owner");ownerField.setAccessible(true);var launcherOwner=(ProsperoWeb.Owner)ownerField.get(served);
  ok(new Gson().toJson(launcherOwner.server()).contains("\"state\":\"SELECT\""));
  for(String[] refused:new String[][]{{"stop","26.3","no"},{"return","26.3","no"},{"cancel","26.3","no"},{"start","0.0","yes"},{"jump","26.3","no"}})try{launcherOwner.serverAction(refused[0],refused[1],refused[2].equals("yes"));throw new AssertionError(refused[0]);}catch(ProsperoWeb.Refused expected){}
  try{launcherOwner.begin();throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==409);}
  try{launcherOwner.serverRequest("command","list");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==409);}
  try{launcherOwner.serverRequest("settings","{\"difficulty\":\"impossible\"}");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==400);}
  try{launcherOwner.serverRequest("settings","not json");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==400);}
  launcherOwner.serverRequest("settings","{\"max-players\":\"4\",\"gamemode\":\"creative\"}");var after=(Map<?,?>)((Map<?,?>)launcherOwner.server()).get("settings");ok(after.get("max-players").equals("4")&&after.get("gamemode").equals("creative"));
  launcherOwner.serverAction("select","26.2",false);
  var selected=(Map<?,?>)launcherOwner.server();ok(selected.get("version").equals("26.2")&&selected.get("seedEditable").equals(true));
  try{launcherOwner.serverRequest("settings","{\"version\":\"26.3\",\"level-seed\":\"wrong world\"}");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==409);}
  launcherOwner.serverRequest("settings","{\"version\":\"26.2\",\"level-seed\":\"-12345\"}");
  selected=(Map<?,?>)launcherOwner.server();ok(((Map<?,?>)selected.get("settings")).get("level-seed").equals("-12345"));
  launcherOwner.serverAction("select","26.3",false);
  selected=(Map<?,?>)launcherOwner.server();ok(((Map<?,?>)selected.get("settings")).get("level-seed").equals(""));
  var serverLibrary=(ProsperoLibrary)libraryField.get(launcher);
  Path oldHome=ProsperoDedicatedServer.home(root,ProsperoDedicatedServer.release("26.3"));
  Files.createDirectories(oldHome.resolve("world"));Files.writeString(oldHome.resolve("world/level.dat"),"legacy world");
  ok(serverLibrary.serverInstances().stream().anyMatch(i->i.id().equals("26.3")));
  launcherOwner.serverRequest("create-instance","{\"name\":\"Survival\",\"version\":\"26.3\"}");
  var survival=serverLibrary.selectedServer();Path survivalHome=ProsperoDedicatedServer.home(root,survival);
  launcherOwner.serverRequest("settings","{\"instance\":\""+survival.id()+"\",\"level-seed\":\"12345\"}");
  launcherOwner.serverRequest("create-instance","{\"name\":\"Creative\",\"version\":\"26.3\"}");
  var creative=serverLibrary.selectedServer();Path creativeHome=ProsperoDedicatedServer.home(root,creative);
  ok(!survivalHome.equals(creativeHome)&&!survivalHome.equals(oldHome)&&ProsperoDedicatedServer.settings(creativeHome).get("level-seed").isEmpty());
  try{launcherOwner.serverRequest("settings","{\"instance\":\""+survival.id()+"\",\"motd\":\"wrong instance\"}");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==409);}
  launcherOwner.serverRequest("rename-instance","{\"id\":\""+creative.id()+"\",\"name\":\"Creative Builds\"}");
  var reopenedServerLibrary=new ProsperoLibrary(root);
  ok(reopenedServerLibrary.selectedServer().id().equals(creative.id())&&reopenedServerLibrary.selectedServer().name().equals("Creative Builds"));
  ok(reopenedServerLibrary.serverInstances().stream().anyMatch(i->i.equals(survival)&&ProsperoDedicatedServer.home(root,i).equals(survivalHome)));
  ok(ProsperoDedicatedServer.settings(survivalHome).get("level-seed").equals("12345")&&Files.readString(oldHome.resolve("world/level.dat")).equals("legacy world"));
  launcher.tick(0x10008000|16<<20|3<<16|80);ok(launcher.tick(0)[11].equals("10"));
  launcher.tick(0x4000);ok(launcher.tick(0)[11].equals("6")&&launcher.tick(0)[106].equals("Server instance name"));
  launcher.tick(0x8000);ok(launcher.tick(0)[11].equals("16")&&serverLibrary.serverInstances().size()>=4);
  launcherOwner.serverRequest("select-instance","{\"id\":\""+survival.id()+"\"}");
  var focus=launcher.tick(0);
  ok(focus[32].equals("Survival")&&focus[90].equals("Survival")&&focus[93].equals("0"));
  var browserState=(Map<?,?>)launcherOwner.server();
  ok(browserState.get("name").equals("Survival")&&browserState.get("instance").equals(survival.id())
     &&((List<?>)browserState.get("instances")).size()>=4&&browserState.get("instancesEditable").equals(true));
  var launcherHttp=new ProsperoWeb(serverLibrary,launcherOwner,0,()->List.of("127.0.0.1"),clock::get);
  try{
   waitReady(launcherHttp);
   var paired=request(launcherHttp,"POST","/pair","X-Pair-Code: "+launcherHttp.pairing()+"\r\n",new byte[0]);ok(paired.code==200);
   var payload=request(launcherHttp,"GET","/server","Cookie: "+paired.cookie+"\r\n",new byte[0]);
   ok(payload.code==200&&payload.body.contains(survival.id())&&payload.body.contains("Creative Builds"));
  }finally{launcherHttp.close();}
  launcher.tick(0x20);ok(launcher.tick(0)[15].equals("81"));
  launcher.tick(0x40);ok(launcher.tick(0)[15].equals("82"));
  launcher.tick(0x4000);ok(launcher.tick(0)[11].equals("17")&&webField.get(launcher)==first);
  var editing=(Map<?,?>)launcherOwner.server();ok(editing.get("settingsOnConsole").equals(true)&&editing.get("settingsEditable").equals(false));
  try{launcherOwner.serverRequest("settings","{\"difficulty\":\"hard\"}");throw new AssertionError();}
  catch(ProsperoWeb.Refused expected){ok(expected.status==409);}
  launcher.tick(0x40);launcher.tick(0x40);ok(launcher.tick(0)[34].equals("World seed")&&launcher.tick(0)[44].equals("12345"));
  launcher.tick(0x4000);ok(launcher.tick(0)[11].equals("6")&&launcher.tick(0)[106].equals("World seed"));
  launcher.tick(0x8);
  String seed="Seed "+"x".repeat(123);
  for(char c:seed.toCharArray())launcher.tick(0x30000000|c);
  launcher.tick(0x30000000|'z');
  ok(launcher.tick(0)[29].equals(seed));
  launcher.tick(0x20000001);ok(launcher.tick(0)[11].equals("17")&&ProsperoDedicatedServer.settings(survivalHome).get("level-seed").equals(seed));
  launcher.tick(0x40);launcher.tick(0x4000);ok(launcher.tick(0)[82].equals("Game mode")&&launcher.tick(0)[93].equals("12"));
  launcher.tick(0x10008000|10<<20|3<<16|1);ok(launcher.tick(0)[45].equals("Creative"));
  launcher.tick(0x20);launcher.tick(0x4000);ok(launcher.tick(0)[82].equals("View distance")&&launcher.tick(0)[85].equals("3"));
  launcher.tick(0x10008000|10<<20|3<<16|5);ok(launcher.tick(0)[50].equals("8"));
  launcher.tick(0x10);launcher.tick(0x4000);ok(launcher.tick(0)[49].equals("Off"));
  ok(ProsperoDedicatedServer.settings(survivalHome).get("pvp").equals("false")&&ProsperoDedicatedServer.settings(creativeHome).get("pvp").equals("true"));
  launcher.tick(0x2000);
  Files.createDirectories(survivalHome.resolve("world"));
  launcher.tick(0x4000);
  launcher.tick(0x10008000|17<<20|3<<16|2);
  ok(launcher.tick(0)[11].equals("17")&&launcher.tick(0)[54].equals("LOCKED")
      &&ProsperoDedicatedServer.settings(survivalHome).get("level-seed").equals(seed));
  launcher.tick(0x2000);ok(launcher.tick(0)[15].equals("82")&&webField.get(launcher)==first);
  ok(((Map<?,?>)launcherOwner.server()).get("settingsEditable").equals(true));
  launcher.tick(0x80);launcher.tick(0x80);ok(launcher.tick(0)[15].equals("0"));
  launcher.tick(0x10);ok(launcher.tick(0)[15].equals("80"));
  launcher.tick(0x40);launcher.tick(0x40);ok(launcher.tick(0)[15].equals("1")&&launcher.tick(0)[90].equals("Survival"));
  launcher.tick(0x4000);ok(launcher.tick(0)[90].equals("Creative Builds"));
  for(int n=0;n<6;n++)serverLibrary.addServer("Test server "+n,"26.3");
  launcher.tick(0x10008000|16<<20|3<<16|0);
  for(int n=0;n<5;n++)launcher.tick(0x40);
  ok(launcher.tick(0)[91].equals("1")&&launcher.tick(0)[15].equals("5")&&launcher.tick(0)[90].equals("Survival"));
  launcher.tick(0x10008000|16<<20|3<<16|81);
  ok(launcher.tick(0)[83].equals("EULA"));launcher.tick(0x2000);
  var hostedField=ProsperoLauncher.class.getDeclaredField("hosted");hostedField.setAccessible(true);var fakeHosted=new ProsperoDedicatedServer.Session(root.resolve("servers/test"),ProsperoDedicatedServer.RELEASES.get(0));hostedField.set(launcher,fakeHosted);
  fakeHosted.status=ProsperoDedicatedServer.Session.Status.RUNNING;set(launcher,"page",16);ok(launcher.tick(0)[7].equals("Hold X  Save and stop")&&launcher.tick(0)[88].startsWith("Online  ·  0 / 8 players"));
  try{launcherOwner.serverRequest("select-instance","{\"id\":\""+survival.id()+"\"}");throw new AssertionError();}catch(ProsperoWeb.Refused expected){ok(expected.status==409);}
  fakeHosted.status=ProsperoDedicatedServer.Session.Status.STOPPED;set(launcher,"page",16);ok(launcher.tick(0)[7].equals("X  Return to launcher")&&launcher.tick(0)[88].isEmpty());hostedField.set(launcher,null);set(launcher,"page",16);
  launcher.tick(0x400);ok(!launcher.tick(0)[11].equals("16")&&webField.get(launcher)==null);ok(served.stopped());
  System.out.println("PASS16GiB policy/10GiB sparse ZIP64 offsets/65537entries/malformed64bit metadata;129MiB resource+shader streaming with64MiB heap, dense pack directory, injected slow/deadline cleanup; real bounded HTTP/pair/session expiry/revoke/origin/traversal/formats/duplicates/staging/disconnect/locks/network changes/restarts/launcher lifecycle; shared themes current");
 }
}
'''
with tempfile.TemporaryDirectory(prefix='prospero-web-') as td:
    w=Path(td).resolve();(w/'WebCheck.java').write_text(source);cp=launcher_classpath();jdk=java_home()
    subprocess.run([str(jdk/'bin/javac'),'--release','25','-cp',cp,'-d',str(w),*[str(p) for p in (ROOT/'client/launcher/java').glob('*.java')],str(w/'WebCheck.java')],check=True)
    (w/'prosperocraft-build.properties').write_text('app_version=01.000.306\ntitle_id=PPSA99874\n')
    subprocess.run([str(jdk/'bin/java'),'-Xmx64m','-cp',str(w)+':'+cp,'WebCheck',str(w/'data')],check=True,timeout=60)
