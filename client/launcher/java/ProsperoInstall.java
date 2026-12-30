import com.google.gson.*;
import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Publisher metadata -> verified immutable cache. No game transformations or native downloads. */
public final class ProsperoInstall {
 static final String MANIFEST="https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
 interface Source {InputStream open(String url)throws Exception;}
 interface Progress {void update(String text,long completed,long total);}
 record Version(String id,String type,String url,String sha1){}
 record FilePin(String path,String url,String sha1,long size){}
 static final class Receipt {String version,assetIndex,window,renderer;int javaMajor;Integer runtimeJavaMajor;ArrayList<FilePin> files=new ArrayList<>();ArrayList<String> classpath=new ArrayList<>();}
 private final Path root;private final Source source;
 ProsperoInstall(Path root){this(root,ProsperoInstall::network);}
 ProsperoInstall(Path root,Source source){this.root=root;this.source=source;}
 static void safeUrl(String url)throws IOException {
  URI uri;try{uri=URI.create(url);}catch(RuntimeException e){throw new IOException("Invalid publisher URL");}
  if(!"https".equals(uri.getScheme())||uri.getUserInfo()!=null||uri.getPort()!=-1||!Set.of("piston-meta.mojang.com","piston-data.mojang.com","libraries.minecraft.net","resources.download.minecraft.net","launchermeta.mojang.com","launcher.mojang.com").contains(uri.getHost()))throw new IOException("Untrusted publisher URL");
 }
 interface Connection {HttpsURLConnection open(URL url)throws Exception;}
 static InputStream network(String url)throws Exception {return network(url,u->(HttpsURLConnection)u.openConnection());}
 static InputStream network(String url,Connection connection)throws Exception {
  safeUrl(url);HttpsURLConnection c=connection.open(URI.create(url).toURL());c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setRequestProperty("User-Agent",ProsperoBuild.USER_AGENT);
  try{int status=c.getResponseCode();if(status!=200)throw new HttpFailure(status);return responseBody(c);}catch(Exception error){c.disconnect();throw error;}
 }
 // A completed GET may return its socket to the JDK keep-alive pool. Explicit
 // disconnect is reserved for refused, truncated, failed or cancelled bodies.
 static InputStream responseBody(HttpsURLConnection connection)throws IOException {
  InputStream input=connection.getInputStream();long length=connection.getContentLengthLong();
  return new FilterInputStream(input){long received;boolean ended,failed,closed;
   private int count(int n){if(n<0)ended=true;else received+=n;return n;}
   public int read()throws IOException{try{int b=in.read();count(b<0?-1:1);return b;}catch(IOException error){failed=true;throw error;}}
   public int read(byte[] bytes,int offset,int count)throws IOException{try{return count(in.read(bytes,offset,count));}catch(IOException error){failed=true;throw error;}}
   public void close()throws IOException{if(closed)return;closed=true;boolean reusable=!failed&&ended&&(length<0||received==length);
    if(!reusable)connection.disconnect();
    try{super.close();}catch(IOException error){connection.disconnect();throw error;}
   }
  };
 }
 static void active(BooleanSupplier cancelled)throws IOException {if(Thread.currentThread().isInterrupted()||cancelled.getAsBoolean())throw new IOException("Download cancelled. Verified files are kept for retry.");}
 static Path relative(Path base,String path)throws IOException {
  if(path==null||path.isEmpty()||path.indexOf('\\')>=0||path.indexOf('\0')>=0)throw new IOException("Invalid cache path");
  Path result=base.resolve(path).normalize();if(!result.startsWith(base.normalize())||Path.of(path).isAbsolute()||Arrays.asList(path.split("/")).contains(".."))throw new IOException("Unsafe cache path");return result;
 }
 static String hash(Path path)throws Exception {var digest=MessageDigest.getInstance("SHA-1");try(var in=Files.newInputStream(path)){byte[] chunk=new byte[65536];for(int n;(n=in.read(chunk))!=-1;)digest.update(chunk,0,n);}return HexFormat.of().formatHex(digest.digest());}
 static void save(Path path,String text)throws IOException {Files.createDirectories(path.getParent());Path temp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(temp,text,StandardCharsets.UTF_8);Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
 static JsonObject object(byte[] bytes)throws IOException {try{return JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();}catch(RuntimeException e){throw new IOException("Invalid publisher metadata");}}
 private static final class HttpFailure extends IOException {
  final int status;
  HttpFailure(int status){super("Publisher download HTTP "+status);this.status=status;}
 }
 private interface Fetch<T>{T read(String address)throws Exception;}
 private static String alternate(String url){
  String primary="https://piston-meta.mojang.com/";
  if(url.startsWith(primary))return "https://launchermeta.mojang.com/"+url.substring(primary.length());
  return url;
 }
 private static <T> T retry(String url,BooleanSupplier cancelled,Fetch<T> fetch)throws Exception{
  String address=url;
  for(int attempt=1;;attempt++){
   active(cancelled);
   try{return fetch.read(address);}
   catch(IOException failure){
    active(cancelled);
    boolean dns=failure instanceof UnknownHostException;
    boolean timeout=failure instanceof SocketTimeoutException;
    boolean temporary=dns||timeout||failure instanceof SocketException||failure instanceof EOFException||
      failure instanceof HttpFailure http&&(http.status==408||http.status==429||http.status>=500&&http.status<=599);
    if(!temporary)throw failure;
    String host=URI.create(address).getHost();
    System.err.println("PS5_DOWNLOAD host="+host+" attempt="+attempt+" error="+failure.getClass().getSimpleName());
    if(attempt>=3||(dns&&attempt>=2&&alternate(url).equals(url))){
     String message=dns?"DNS lookup failed for "+host+". Check your PS5 network and DNS settings.":
       timeout?"Connection to "+host+" timed out. Retry the download.":
       failure instanceof HttpFailure?"Publisher service unavailable. Try again later.":
       "Could not reach "+host+". Check your connection and retry.";
     throw new IOException(message,failure);
    }
    String next=attempt==1?alternate(url):url;
    // The target JDK caches failed lookups for ten seconds. Switch hosts first.
    int delay=dns?(attempt==1&&!next.equals(address)?0:10250):attempt*500;
    for(int left=delay;left>0;left-=100){
     active(cancelled);
     try{Thread.sleep(Math.min(100,left));}
     catch(InterruptedException stopped){Thread.currentThread().interrupt();throw new IOException("Download cancelled.",stopped);}
    }
    address=next;
   }
  }
 }
 byte[] json(String url,BooleanSupplier cancelled)throws Exception {
  safeUrl(url);
  return retry(url,cancelled,address->{
   try(var in=source.open(address)){
    byte[] bytes=in.readNBytes(2*1024*1024+1);
    if(bytes.length>2*1024*1024)throw new IOException("Publisher metadata too large");
    active(cancelled);return bytes;
   }
  });
 }
 List<Version> catalog(boolean snapshots,BooleanSupplier cancelled)throws Exception {
  Path path=root.resolve("catalog.json");
  byte[] bytes;
  List<Version> result;
  try{
   bytes=json(MANIFEST,cancelled);
   result=versions(bytes,snapshots);
   if(result.isEmpty())throw new IOException("Publisher returned an empty version list");
  }catch(IOException|RuntimeException failure){
   active(cancelled);
   try{
    result=versions(cached(path),snapshots);
    if(!result.isEmpty())return result;
   }catch(IOException|RuntimeException ignored){}
   throw failure;
  }
  ProsperoDownloads.noLinks(path);ProsperoDownloads.noLinks(path.resolveSibling("catalog.json.tmp"));
  save(path,new String(bytes,StandardCharsets.UTF_8));
  return result;
 }
 private List<Version> versions(byte[] bytes,boolean snapshots)throws Exception {
  ArrayList<Version> versions=new ArrayList<>();
  for(JsonElement item:object(bytes).getAsJsonArray("versions")){JsonObject row=item.getAsJsonObject();String id=row.get("id").getAsString(),type=row.get("type").getAsString();
   if(ProsperoVersions.catalog(id,type,snapshots)){String url=row.get("url").getAsString(),sha=row.get("sha1").getAsString();safeUrl(url);if(!sha.matches("[a-f0-9]{40}"))throw new IOException("Invalid metadata hash");versions.add(new Version(id,type,url,sha));}}
  versions.sort(java.util.Comparator.comparingInt(v->ProsperoVersions.java17(v.id())?2:ProsperoVersions.release121(v.id())?1:0));
  return List.copyOf(versions);
 }
 private void obtain(FilePin pin,BooleanSupplier cancelled)throws Exception {obtain(pin,cancelled,false);}
 private void obtain(FilePin pin,BooleanSupplier cancelled,boolean offline)throws Exception {obtain(pin,cancelled,offline,n->{});}
 void obtain(FilePin pin,BooleanSupplier cancelled,boolean offline,java.util.function.LongConsumer transferred)throws Exception {
  if(!pin.sha1.matches("[a-f0-9]{40}")||pin.size<0||pin.size>1024L*1024*1024)throw new IOException("Invalid publisher file pin");
  safeUrl(pin.url);Path path=relative(root,pin.path);ProsperoDownloads.noLinks(path);active(cancelled);
  if(Files.isRegularFile(path)&&Files.size(path)==pin.size&&hash(path).equals(pin.sha1))return;
  if(offline)throw new IOException("Required cache files are missing or damaged. Connect online to refresh this instance.");
  Files.createDirectories(path.getParent());Path temp=path.resolveSibling(path.getFileName()+".part");ProsperoDownloads.noLinks(temp);
  long[] reported={0};
  retry(pin.url,cancelled,address->{
   try{
    var digest=MessageDigest.getInstance("SHA-1");long count=0;
    try(var in=source.open(address);var out=Files.newOutputStream(temp)){
     byte[] bytes=new byte[65536];
     for(int n;(n=in.read(bytes))!=-1;){
      active(cancelled);count+=n;
      if(count>pin.size)throw new IOException("Download exceeds publisher size");
      digest.update(bytes,0,n);out.write(bytes,0,n);
      long visible=Math.min(count,Math.max(0,pin.size-1));
      if(visible>reported[0]){transferred.accept(visible-reported[0]);reported[0]=visible;}
     }
    }
    if(count<pin.size)throw new EOFException("Incomplete publisher download");
    if(!HexFormat.of().formatHex(digest.digest()).equals(pin.sha1))throw new IOException("Publisher checksum mismatch. Retry the download.");
    active(cancelled);Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);return true;
   }finally{Files.deleteIfExists(temp);}
  });
 }
 private static FilePin pin(String path,JsonObject data){return new FilePin(path,data.get("url").getAsString(),data.get("sha1").getAsString(),data.get("size").getAsLong());}
 static boolean allowed(JsonObject lib){
  if(!lib.has("rules"))return true;boolean allowed=false;
  for(var item:lib.getAsJsonArray("rules")){var rule=item.getAsJsonObject();boolean matches=!rule.has("features");if(rule.has("os")){var os=rule.getAsJsonObject("os");if(os.has("name"))matches&=os.get("name").getAsString().equals("linux");if(os.has("arch"))matches&=os.get("arch").getAsString().matches("x86_64|amd64");if(os.has("version"))matches=false;}if(matches)allowed=rule.get("action").getAsString().equals("allow");}return allowed;
 }
 Receipt install(Version version,int workers,Progress progress,BooleanSupplier cancelled)throws Exception {return install(version,workers,progress,cancelled,false,false);}
 private byte[] cached(Path path)throws IOException {
  ProsperoDownloads.noLinks(path);if(Files.size(path)>2*1024*1024)throw new IOException("Cached metadata too large");return Files.readAllBytes(path);
 }
 Receipt refresh(String id,int workers,Progress progress,BooleanSupplier cancelled,boolean offline)throws Exception {
  if(!ProsperoVersions.valid(id))throw new IOException("Invalid version");
  active(cancelled);progress.update("Rebuilding launch cache",0,1);Version selected=null;
  try{selected=versions(cached(root.resolve("catalog.json")),true).stream().filter(v->v.id.equals(id)).findFirst().orElse(null);}catch(IOException|RuntimeException invalid){active(cancelled);}
  if(selected==null){if(offline)throw new IOException("Cached publisher metadata is unavailable. Connect online to refresh this instance.");selected=catalog(true,cancelled).stream().filter(v->v.id.equals(id)).findFirst().orElseThrow(()->new IOException("This version is not in the publisher catalog"));}
  return install(selected,workers,progress,cancelled,true,offline);
 }
 Receipt ensure(String id,int workers,Progress progress,BooleanSupplier cancelled,boolean offline)throws Exception {
  active(cancelled);
  try{Receipt r=receipt(id);verify(r);return r;}catch(IOException|RuntimeException invalid){active(cancelled);}
  return refresh(id,workers,progress,cancelled,offline);
 }
 private Receipt install(Version version,int workers,Progress progress,BooleanSupplier cancelled,boolean quick,boolean offline)throws Exception {
  if(!ProsperoVersions.valid(version.id))throw new IOException("Invalid supported-family instance version");
  byte[] metadata=null;
  Path metadataPath=relative(root,"versions/"+version.id+"/metadata.json");
  try{byte[] local=cached(metadataPath);if(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(local)).equals(version.sha1))metadata=local;}catch(IOException|RuntimeException unavailable){active(cancelled);}
  boolean fetched=metadata==null;
  if(fetched){if(offline)throw new IOException("Cached version metadata is unavailable. Connect online to refresh this instance.");metadata=json(version.url,cancelled);}
  if(!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(metadata)).equals(version.sha1))throw new IOException("Version metadata checksum mismatch");
  JsonObject meta=object(metadata);if(!version.id.equals(meta.get("id").getAsString()))throw new IOException("Version metadata identity mismatch");
  int javaMajor=meta.getAsJsonObject("javaVersion").get("majorVersion").getAsInt();if((ProsperoVersions.java17(version.id)&&javaMajor!=17)||(ProsperoVersions.release121(version.id)&&javaMajor!=21)||(ProsperoVersions.release264(version.id)&&javaMajor!=25)||javaMajor<8||javaMajor>100)throw new IOException("Invalid publisher Java requirement");
  if(!"net.minecraft.client.main.Main".equals(meta.get("mainClass").getAsString()))throw new IOException("Unsupported client entry point");
  if(fetched){
   active(cancelled);
   ProsperoDownloads.noLinks(metadataPath);
   ProsperoDownloads.noLinks(metadataPath.resolveSibling("metadata.json.tmp"));
   save(metadataPath,new String(metadata,StandardCharsets.UTF_8));
  }
  Receipt receipt=new Receipt();receipt.javaMajor=javaMajor;if(ProsperoVersions.java17(version.id))receipt.runtimeJavaMajor=17;if(ProsperoVersions.release121(version.id))receipt.runtimeJavaMajor=Runtime.version().feature();receipt.version=version.id;receipt.assetIndex=meta.getAsJsonObject("assetIndex").get("id").getAsString();receipt.window="GLFW";receipt.renderer=(ProsperoVersions.java17(version.id)||ProsperoVersions.release121(version.id)||(ProsperoGraphics.enabled()&&ProsperoGraphics.release261(version.id)))?"ZINK":"VULKAN";
  String client="versions/"+version.id+"/client.jar";receipt.files.add(pin(client,meta.getAsJsonObject("downloads").getAsJsonObject("client")));receipt.classpath.add(client);
  for(var item:meta.getAsJsonArray("libraries")){JsonObject lib=item.getAsJsonObject();String name=lib.get("name").getAsString();if(name.contains(":natives-")||(name.startsWith("io.netty:netty-transport-native-")&&name.split(":").length>3)||!allowed(lib))continue;
   if(ProsperoVersions.java17(version.id)){
    if(lib.has("natives"))continue;
    FilePin override=ProsperoJava17.override(version.id,name);
    if(override!=null){receipt.files.add(override);receipt.classpath.add(override.path);continue;}
   }
   if(name.startsWith("org.lwjgl:lwjgl-sdl:"))receipt.window="SDL";
   JsonObject downloads=lib.getAsJsonObject("downloads");if(downloads==null||!downloads.has("artifact"))continue;JsonObject artifact=downloads.getAsJsonObject("artifact");String path="libraries/"+artifact.get("path").getAsString();relative(root,path);receipt.files.add(pin(path,artifact));receipt.classpath.add(path);
  }
  if(ProsperoVersions.release264(version.id)&&(!"SDL".equals(receipt.window)||receipt.classpath.stream().noneMatch(ProsperoLauncher::residentJnaPath)))
   throw new IOException("Unsupported 26.4 native libraries");
  JsonObject index=meta.getAsJsonObject("assetIndex");FilePin indexPin=pin("assets/indexes/"+receipt.assetIndex+".json",index);receipt.files.add(indexPin);
  progress.update("Reading asset list",0,1);obtain(indexPin,cancelled,offline);JsonObject objects=object(Files.readAllBytes(relative(root,indexPin.path))).getAsJsonObject("objects");Set<String> unique=new HashSet<>();
  for(var entry:objects.entrySet()){JsonObject row=entry.getValue().getAsJsonObject();String sha=row.get("hash").getAsString();if(!sha.matches("[a-f0-9]{40}"))throw new IOException("Invalid asset hash");if(unique.add(sha))receipt.files.add(new FilePin("assets/objects/"+sha.substring(0,2)+"/"+sha,"https://resources.download.minecraft.net/"+sha.substring(0,2)+"/"+sha,sha,row.get("size").getAsLong()));}
  if(quick){
   long checked=0;ArrayList<FilePin> pending=new ArrayList<>();Set<Path> checkedParents=new HashSet<>();Set<String> required=new HashSet<>(receipt.classpath);required.add(indexPin.path);
   for(FilePin file:receipt.files){
    active(cancelled);Path path=relative(root,file.path);
    if(checkedParents.add(path.getParent()))ProsperoDownloads.noLinks(path.getParent());
    java.nio.file.attribute.BasicFileAttributes attributes=null;
    try{attributes=Files.readAttributes(path,java.nio.file.attribute.BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);}catch(NoSuchFileException missing){}
    if(attributes!=null&&attributes.isSymbolicLink())throw new IOException("Linked cache is unavailable");
    // Launch code and index always receive checksum verification. Large immutable
    // assets get a presence/size check here; Full repair hashes every asset too.
    if(required.contains(file.path)||attributes==null||!attributes.isRegularFile()||attributes.size()!=file.size){
     pending.add(file);
    }
    progress.update("Checking cached files",++checked,receipt.files.size()*2L);
   }
   obtainAll(pending,workers,progress,cancelled,offline,true,receipt.files.size()*2L-pending.size(),receipt.files.size()*2L,"Verifying and repairing launch files");
   active(cancelled);
   save(root.resolve("versions/"+version.id+"/receipt.json"),new Gson().toJson(receipt));return receipt;
  }
  long total=receipt.files.stream().mapToLong(FilePin::size).sum();
  obtainAll(receipt.files,workers,progress,cancelled,false,false,0,total,"Preparing Minecraft "+version.id);
  active(cancelled);save(root.resolve("versions/"+version.id+"/receipt.json"),new Gson().toJson(receipt));progress.update("Ready to play",total,total);return receipt;
 }
 private void obtainAll(List<FilePin> files,int workers,Progress progress,BooleanSupplier cancelled,boolean offline,boolean fileUnits,long initial,long total,String phase)throws Exception {
  var completed=new java.util.concurrent.atomic.AtomicLong(initial);long[] lastUpdate={0};
  java.util.function.LongConsumer advance=bytes->{synchronized(completed){long done=completed.addAndGet(bytes),now=System.nanoTime();if(done==total||now-lastUpdate[0]>=100_000_000L){progress.update(phase,done,total);lastUpdate[0]=now;}}};
  ExecutorService pool=Executors.newFixedThreadPool(Math.max(1,Math.min(workers,6)),task->{Thread t=new Thread(task,"ProsperoCraft download");t.setDaemon(true);return t;});ArrayList<Future<?>> jobs=new ArrayList<>();
  try{
   for(FilePin file:files)jobs.add(pool.submit(()->{long[] staged={0};try{
    obtain(file,cancelled,offline,bytes->{if(!fileUnits){staged[0]+=bytes;advance.accept(bytes);}});
    advance.accept(fileUnits?1:file.size-staged[0]);
   }catch(Exception error){throw new CompletionException(error);}}));
   for(var job:jobs){active(cancelled);try{job.get();}catch(ExecutionException error){Throwable cause=error.getCause();if(cause instanceof CompletionException&&cause.getCause()!=null)cause=cause.getCause();if(cause instanceof Exception checked)throw checked;throw error;}}
  }finally{for(var job:jobs)job.cancel(true);pool.shutdownNow();if(!pool.awaitTermination(25,TimeUnit.SECONDS))throw new IOException("Downloads are still stopping; reopen before retrying");}
 }
 Receipt receipt(String version)throws Exception {if(!ProsperoVersions.valid(version))throw new IOException("Invalid version");Receipt r=new Gson().fromJson(new String(cached(root.resolve("versions/"+version+"/receipt.json")),StandardCharsets.UTF_8),Receipt.class);if(r==null||!version.equals(r.version))throw new IOException("Launch cache needs refresh");return r;}
 void verify(Receipt receipt)throws Exception {
  if(receipt==null||receipt.classpath==null||receipt.classpath.isEmpty()||receipt.classpath.size()>512||receipt.files==null||receipt.files.size()>100000||receipt.assetIndex==null||!receipt.assetIndex.matches("[A-Za-z0-9_.-]{1,100}"))throw new IOException("Install this instance first");
  if(ProsperoVersions.java17(receipt.version)&&ProsperoJava17.needsLibraryRefresh(receipt))
   throw new IOException("Java 17 libraries need refresh");
  for(String entry:receipt.classpath){FilePin pin=receipt.files.stream().filter(f->f.path.equals(entry)).findFirst().orElseThrow(()->new IOException("Unverified class path"));Path path=relative(root,entry);ProsperoDownloads.noLinks(path);if(!Files.isRegularFile(path)||Files.size(path)!=pin.size||!hash(path).equals(pin.sha1))throw new IOException("Instance files need repair. Select Repair download.");}
  String indexPath="assets/indexes/"+receipt.assetIndex+".json";FilePin index=receipt.files.stream().filter(f->f.path.equals(indexPath)).findFirst().orElseThrow(()->new IOException("Missing asset index pin"));Path path=relative(root,indexPath);ProsperoDownloads.noLinks(path);
  if(!Files.isRegularFile(path)||Files.size(path)!=index.size||!hash(path).equals(index.sha1))throw new IOException("Asset index needs repair download");
 }
 static String hardwarePort(Receipt receipt){if(ProsperoVersions.release121(receipt.version)&&receipt.classpath.stream().anyMatch(p->p.endsWith("/oshi-core-6.4.10.jar")))return "oshi-6.4.10-ps5-platform.jar";if(receipt.classpath.stream().anyMatch(p->p.endsWith("/oshi-core-6.6.5.jar")))return "oshi-6.6.5-ps5-platform.jar";if(receipt.classpath.stream().anyMatch(p->p.endsWith("/oshi-core-6.9.0.jar")))return "oshi-6.9.0-ps5-platform.jar";if(receipt.classpath.stream().anyMatch(p->p.endsWith("/oshi-common-7.7.2.jar")))return "oshi-7.7.2-ps5-provider.jar";return null;}
 java.net.URLClassLoader loader(Receipt receipt)throws Exception {verify(receipt);ArrayList<URL> urls=new ArrayList<>();String port=hardwarePort(receipt);if(port!=null){Path hardware=Path.of("/app0/assets/java25/ports/"+port);if(ProsperoVersions.release121(receipt.version)&&!Files.isRegularFile(hardware))throw new IOException("Matched OSHI provider missing; update ProsperoCraft");if(Files.isRegularFile(hardware))urls.add(hardware.toUri().toURL());}if(ProsperoVersions.release121(receipt.version)){
   if(!Prospero121.RELEASES.contains(receipt.version)||receipt.javaMajor!=21||!"GLFW".equals(receipt.window)||!"ZINK".equals(receipt.renderer))throw new IOException("Unknown1.21 native generation");
   long count=receipt.classpath.stream().filter(p->p.contains("/org/lwjgl/")).count();
   if(count!=8||receipt.classpath.stream().filter(p->p.contains("/org/lwjgl/")).anyMatch(p->!p.endsWith("-3.3.3.jar")))throw new IOException("1.21requires matched LWJGL3.3.3 inputs");
   Path overlay=Path.of(System.getProperty("ps5.lwjgl333.overlay","/app0/assets/java25/ports/lwjgl-3.3.3-ps5-overlay.jar"));
   if(!Files.isRegularFile(overlay))throw new IOException("Matched LWJGL3.3.3 overlay missing; update ProsperoCraft");
   urls.add(overlay.toUri().toURL());
  }else if(ProsperoGraphics.glfw(receipt.version)&&"GLFW".equals(receipt.window)){Path binding=Path.of(System.getProperty("ps5.glfw.binding","/app0/assets/java25/ports/lwjgl-glfw-3.4.1-ps5-callback343.jar"));if(!Files.isRegularFile(binding))throw new IOException("GLFW callback binding missing from app; update ProsperoCraft.");urls.add(binding.toUri().toURL());}for(String file:receipt.classpath)urls.add(relative(root,file).toUri().toURL());return new ProsperoGameLoader(urls.toArray(URL[]::new),ProsperoInstall.class.getClassLoader(),ProsperoVersions.release121(receipt.version));}
}
