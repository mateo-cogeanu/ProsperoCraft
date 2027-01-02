/* SPDX-License-Identifier: GPL-3.0-or-later */
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.security.CodeSource;
import java.security.cert.Certificate;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Original-game bootstrap only; no authentication, game replacement or rendering. */
public final class HelloLts extends URLClassLoader {
 // Native workers define only HelloLts before the game class path exists.
 // Keep the Fabric Mixin adapter here so verification needs only JDK classes.
 static { registerAsParallelCapable(); }
 private HelloLts(URL[] urls){super(urls,ClassLoader.getPlatformClassLoader());}
 @Override protected Class<?> findClass(String name)throws ClassNotFoundException{
  String config="org.spongepowered.asm.mixin.transformer.MixinConfig";
  if(!name.equals(config)&&!name.startsWith(config+"$")&&!name.equals("org.spongepowered.asm.mixin.refmap.ReferenceMapper"))
   return super.findClass(name);
  URL resource=findResource(name.replace('.','/')+".class");
  if(resource==null)throw new ClassNotFoundException(name);
  try{
   JarURLConnection conn=(JarURLConnection)resource.openConnection();
   URL jar=conn.getJarFileURL();
   if(!jar.getPath().contains("/sponge-mixin-"))return super.findClass(name);
   try(InputStream stream=conn.getInputStream()){
    byte[] code=redirectGson(stream);
    return defineClass(name,code,0,code.length,new CodeSource(jar,(Certificate[])null));
   }
  }catch(IOException failed){throw new ClassNotFoundException(name,failed);}
 }
 // Change just the shaded type descriptors in memory. Preserve the verified JAR on disk.
 private static byte[] redirectGson(InputStream raw)throws IOException{
  var in=new DataInputStream(raw);
  var bytes=new ByteArrayOutputStream();
  var out=new DataOutputStream(bytes);
  out.writeLong(in.readLong());
  int count=in.readUnsignedShort();out.writeShort(count);
  for(int i=1;i<count;i++){
   int tag=in.readUnsignedByte();out.writeByte(tag);
   switch(tag){
    case 1 -> out.writeUTF(in.readUTF().replace("org/spongepowered/include/com/google/gson/","com/google/gson/"));
    case 3,4,9,10,11,12,17,18 -> out.writeInt(in.readInt());
    case 5,6 -> {out.writeLong(in.readLong());i++;}
    case 7,8,16,19,20 -> out.writeShort(in.readUnsignedShort());
    case 15 -> {out.writeByte(in.readUnsignedByte());out.writeShort(in.readUnsignedShort());}
    default -> throw new IOException("Unexpected Mixin constant tag "+tag);
   }
  }
  in.transferTo(out);
  return bytes.toByteArray();
 }

 private static native void nativeStage(int value);
 private static native int nativeMultiply(int a,int b);
 private static PrintWriter log;
 private static String gameVersion, group, assetIndex;
 // Set once by the launcher worker before run(). No account data in argv or JVM options.
 private static String launchKey;
 private static String[] gameArgs;
 private static boolean fabric;
 private static final String KNOT="net.fabricmc.loader.impl.launch.knot.KnotClient";
 private static URL[] withFabric(URL[] vanilla,java.io.DataInputStream in)throws Exception{
  if(!"fabric".equals(in.readUTF())||!java.util.Set.of("1.18","1.20.1","1.20.4").contains(gameVersion))
   throw new java.io.IOException("Invalid Fabric launch");
  int count=in.readUnsignedShort();
  if(count<2||count>64)throw new java.io.IOException("Invalid Fabric library count");
  // Keep the packaged binding and original client in slots zero and one.
  var result=new java.util.ArrayList<URL>();
  result.add(vanilla[0]);result.add(vanilla[1]);
  result.add(Path.of("/app0/assets/java17/extra/mixin-logging.jar").toUri().toURL());
  var artifacts=new java.util.HashSet<Path>();
  Path cache=Path.of(vanilla[1].toURI()).getParent().getParent().getParent();
  Path root=cache.resolve("fabric/libraries");
  for(int i=0;i<count;i++){
   Path jar=Path.of(in.readUTF()).normalize();
   if(!jar.startsWith(root)||jar.getNameCount()<root.getNameCount()+3||!jar.toString().endsWith(".jar"))
    throw new java.io.IOException("Invalid Fabric path");
   artifacts.add(cache.resolve("libraries").resolve(root.relativize(jar.getParent().getParent())));
   result.add(jar.toUri().toURL());
  }
  for(int i=2;i<vanilla.length;i++)
   if(!artifacts.contains(Path.of(vanilla[i].toURI()).getParent().getParent()))result.add(vanilla[i]);
  return result.toArray(URL[]::new);
 }
 private static void configureFabric(URL[] urls)throws Exception{
  var entries=new java.util.LinkedHashSet<String>();
  var system=new java.util.LinkedHashSet<String>();
  for(URL url:urls){
   Path path=Path.of(url.toURI());
   String file=path.getFileName().toString();
   entries.add(path.toString());
   if(url==urls[0]||file.equals("mixin-logging.jar")||file.startsWith("lwjgl-")||file.startsWith("jna-")||file.startsWith("oshi-"))
    system.add(path.toString());
  }
  System.setProperty("java.class.path",String.join(java.io.File.pathSeparator,entries));
  System.setProperty("fabric.systemLibraries",String.join(java.io.File.pathSeparator,system));
  System.setProperty("fabric.gameJarPath.client",Path.of(urls[1].toURI()).toString());
  System.setProperty("fabric.gameVersion",gameVersion);
  System.setProperty("fabric.noGui","true");
  if("1.20.1".equals(gameVersion)&&ModuleLayer.boot().findModule("java.net.http").isEmpty()){
   Path compat=Path.of(urls[0].toURI()).resolveSibling("mcvr-java17-compat.jar");
   if(!Files.isRegularFile(compat))throw new java.io.IOException("Missing Java 17 compatibility JAR");
   String extra=System.getProperty("fabric.addMods","");
   String additions=extra.isEmpty()?compat.toString():extra+java.io.File.pathSeparator+compat;
   System.setProperty("fabric.addMods",additions);
  }
 }
 private static URL[] readLaunch(Path path,String ticket)throws Exception {
  byte[] key=java.util.HexFormat.of().parseHex(ticket.substring(4));
  byte[] encoded;
  try(var stream=Files.newInputStream(path,java.nio.file.LinkOption.NOFOLLOW_LINKS)){
   encoded=stream.readNBytes(131073);
  }
  if(encoded.length>131072||encoded.length<28)throw new java.io.IOException("Invalid launch packet");
  var cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
  cipher.init(javax.crypto.Cipher.DECRYPT_MODE,new javax.crypto.spec.SecretKeySpec(key,"AES"),
              new javax.crypto.spec.GCMParameterSpec(128,encoded,0,12));
  java.util.Arrays.fill(key,(byte)0);
  byte[] plain=cipher.doFinal(encoded,12,encoded.length-12);
  Files.delete(path);
  try(var in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(plain))){
   gameVersion=in.readUTF();
   group=switch(gameVersion){
    case "1.18","1.18.1","1.18.2","1.19","1.19.1","1.19.2","1.19.3","1.19.4","1.20","1.20.1" -> "331";
    case "1.20.2","1.20.3","1.20.4" -> "332";
    default -> throw new java.io.IOException("Unknown Java 17 release");
   };
   if(major!=17||!ticket.startsWith(group+"-"))throw new java.io.IOException("Binding mismatch");
   int count=in.readUnsignedShort();
   if(count<8||count>128)throw new java.io.IOException("Invalid classpath");
   URL[] urls=new URL[count+1];
   urls[0]=Path.of("/app0/assets/java17/extra/lwjgl"+group+".jar").toUri().toURL();
   for(int i=1;i<=count;i++)urls[i]=Path.of(in.readUTF()).toUri().toURL();
   int argc=in.readUnsignedShort();
   if(argc<2||argc>64)throw new java.io.IOException("Invalid launch options");
   gameArgs=new String[argc];
   for(int i=0;i<argc;i++)gameArgs[i]=in.readUTF();
   fabric=in.available()>0;
   if(fabric)urls=withFabric(urls,in);
   if(in.read()!=-1)throw new java.io.IOException("Unexpected launch data");
   assetIndex=option("--assetIndex");
   if(!gameVersion.equals(option("--version")))throw new java.io.IOException("Game release mismatch");
   return urls;
  }finally{java.util.Arrays.fill(plain,(byte)0);}
 }
 private static String option(String key){
  for(int i=0;i+1<gameArgs.length;i++)if(key.equals(gameArgs[i]))return gameArgs[i+1];
  throw new IllegalArgumentException("Missing "+key);
 }
 private static final int major=Runtime.version().feature();

 // The verified publisher manifest, not the user's saved instance, selects the binding.
 private static void profile(java.util.List<String> names) {
  String jar=names.get(1);
  if(!jar.startsWith("001-")||!jar.endsWith("-client.jar")||jar.length()<=15)
   throw new IllegalArgumentException("Expected original client in classpath slot 1");
  gameVersion=jar.substring(4,jar.length()-11);
  group=switch(gameVersion) {
   case "1.20","1.20.1" -> "331";
   case "1.20.2","1.20.3","1.20.4" -> "332";
   case "1.20.5","1.20.6" -> "333";
   default -> {
    if(!gameVersion.matches("1[.]21([.]([1-9]|10|11))?"))throw new IllegalArgumentException("Unsupported LTS client");
    yield "333";
   }
  };
  if(major!=(group.equals("333")?21:17)||!names.get(0).equals("000-lwjgl"+group+"-ps5-overlay.jar"))
   throw new LinkageError("Game, runtime and binding generation mismatch");
 }

 private static void stage(String value) { log.println(value); log.flush(); }

 private static void checkGlfwCallback(ClassLoader loader, Class<?> memory) throws Exception {
  stage("Allocating a real LWJGL"+group+" GLFW error callback");
  var output = new ByteArrayOutputStream();
  try (var stream = new PrintStream(output, false, java.nio.charset.StandardCharsets.UTF_8)) {
   Class<?> glfwCallback = loader.loadClass("org.lwjgl.glfw.GLFWErrorCallback");
   Object callback = glfwCallback.getMethod("createPrint", PrintStream.class).invoke(null, stream);
   try (AutoCloseable owned = (AutoCloseable) callback) {
    long trampoline = (long) glfwCallback.getMethod("address").invoke(callback);
    if (trampoline == 0) throw new AssertionError("GLFW callback returned a null trampoline");
    Class<?> glfw = loader.loadClass("org.lwjgl.glfw.GLFW");
    var setErrorCallback = glfw.getMethod("glfwSetErrorCallback",
        loader.loadClass("org.lwjgl.glfw.GLFWErrorCallbackI"));
    stage("Installing the Java GLFW error callback");
    try {
     if (setErrorCallback.invoke(null, callback) != null) {
      throw new AssertionError("GLFW callback was already installed at Java handoff");
     }
     stage("Invoking the GLFW callback through the native trampoline");
     String marker = "PS5 GLFW callback check";
     ByteBuffer description = (ByteBuffer) memory.getMethod("memUTF8", CharSequence.class)
         .invoke(null, marker);
     try {
      long pointer = (long) memory.getMethod("memAddress", ByteBuffer.class).invoke(null, description);
      Class<?> jni = loader.loadClass("org.lwjgl.system.JNI");
      jni.getMethod("invokePV", int.class, long.class, long.class)
          .invoke(null, 0x00010001, pointer, trampoline);
      if (!output.toString(java.nio.charset.StandardCharsets.UTF_8).contains(marker)) {
       throw new AssertionError("GLFW callback did not receive the test description");
      }
     } finally {
      memory.getMethod("memFree", java.nio.Buffer.class).invoke(null, description);
     }
    } finally {
     stage("Unregistering the Java GLFW error callback");
     setErrorCallback.invoke(null, (Object) null);
    }
    stage("Releasing the GLFW callback after native invocation");
   }
  }
  stage("Actual LWJGL"+group+" GLFW callback round trip passed");
 }

 // Only report bounded code locations. Exception messages and source paths stay out of the log.
 private static void reportFailure(String phase, Throwable failure) {
  for (int depth = 0; failure != null && depth < 5; depth++) {
   String type = failure.getClass().getName();
   if (type.length() <= 160)
    stage(phase + " failure depth " + depth + " type: " + type);
   if (failure instanceof OutOfMemoryError) {
    String message = failure.getMessage();
    if (message == null) message = "";
    String reason = switch (message) {
     case "Java heap space", "Java heap space: failed retryable allocation",
          "Java heap space: failed reallocation of scalar replaced objects" -> "Java heap space";
     case "C heap space" -> "C heap space";
     case "" -> "No detail";
     case "GC overhead limit exceeded" -> "GC overhead limit";
     case "Metaspace" -> "Metaspace";
     case "Compressed class space" -> "Compressed class space";
     case "Requested array size exceeds VM limit" -> "Array size limit";
     case "unable to create native thread: possibly out of memory or process/resource limits reached" -> "Native thread allocation";
     default -> {
      if (message.startsWith("Cannot reserve ") && message.contains("direct buffer memory"))
       yield "Direct buffer memory";
      if (message.startsWith("(class: "))
       yield "Legacy verifier context";
      yield "Unclassified";
     }
    };
    Runtime runtime = Runtime.getRuntime();
    stage("Memory failure: " + reason + "; Java heap used=" +
        (runtime.totalMemory() - runtime.freeMemory()) + " committed=" +
        runtime.totalMemory() + " max=" + runtime.maxMemory());
   }
   StackTraceElement[] frames = failure.getStackTrace();
   for (int i = 0; i < Math.min(frames.length, 8); i++) {
    StackTraceElement frame = frames[i];
    String owner = frame.getClassName();
    String method = frame.getMethodName();
    if (owner.matches("[A-Za-z0-9_.$]{1,160}") && method.matches("[A-Za-z0-9_$<>]{1,80}"))
     stage(phase + " failure depth " + depth + " frame " + i + ": " + owner + "." + method
         + " line " + frame.getLineNumber());
   }
   failure = failure.getCause();
  }
 }
 private static void checkTlsProviders() throws Exception {
  try {
   stage("Initializing the default JCE cipher provider");
   javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
   stage("Initializing the default JSSE context");
   javax.net.ssl.SSLContext.getDefault();
   stage("Default JCE and JSSE initialization passed");
  } catch (Throwable failure) {
   try {
    reportFailure("TLS provider", failure);
   } catch (Throwable diagnosticFailure) {
    // Keep the original failure pending even if reporting runs out of memory.
   }
   throw failure;
  }
 }
 // Vanilla finds its built-in resource roots through Paths.get(jar:...).
 // Keep the URI mount alive until Main returns so that lookup uses this same provider.
 private static java.nio.file.FileSystem mountClient(URL client) throws Exception {
  try {
   stage("Resolving built-in resource JAR");
   Path jar=Path.of(client.toURI()).toRealPath();
   var uri=java.net.URI.create("jar:"+jar.toUri());
   stage("Mounting built-in resource JAR through ZipFS");
   return java.nio.file.FileSystems.newFileSystem(uri,java.util.Map.of());
  } catch(Exception | LinkageError failure) {
   reportFailure("Mount client JAR",failure);
   throw failure;
  }
 }

 private static void checkResources(ClassLoader loader,java.nio.file.FileSystem mount) throws Exception {
  try {
   for(String root:new String[]{"assets","data"}) {
    URL marker=loader.getResource(root+"/.mcassetsroot");
    if(marker==null)throw new java.io.FileNotFoundException(root+"/.mcassetsroot");
    Path path=Path.of(marker.toURI());
    if(path.getFileSystem()!=mount || !Files.isRegularFile(path))
     throw new java.io.IOException("Wrong resource root: "+marker);
    if(root.equals("assets")) {
     Path core=path.getParent().resolve("minecraft/shaders/core");
     String suffix=gameVersion.startsWith("1.20")?"json":"fsh";
     if(Files.readString(core.resolve("blit_screen."+suffix)).isBlank())
      throw new java.io.IOException("Empty blit shader");
    }
   }
   stage("Verified vanilla resource roots and blit shader through ZipFS");
  } catch(Exception | LinkageError failure) {
   reportFailure("Read vanilla resources",failure);
   throw failure;
  }
 }

 private static void sampleWorldThreads(PrintWriter out,Thread startup) {
  int count=0;
  var traces=Thread.getAllStackTraces();
  int io=0, workers=0, netty=0, fork=0, chunk=0, kotlin=0;
  int waitingMain=0, waitingIo=0, server=0, sound=0;
  for(Thread t:traces.keySet()){
   String n=t.getName();
   if(n.equals("Server thread"))server=t.getState().ordinal()+1;
   if(n.startsWith("Sound engine"))sound++;
   if(n.startsWith("Worker-Main")||n.startsWith("IO-Worker")){
    for(var frame:traces.get(t)){
     if(frame.getClassName().equals("java.util.concurrent.CompletableFuture") &&
        (frame.getMethodName().equals("waitingGet")||frame.getMethodName().equals("timedGet"))){
      if(n.startsWith("Worker-Main"))waitingMain++;else waitingIo++;
      break;
     }
    }
   }
   if(n.startsWith("IO-Worker"))io++;
   else if(n.startsWith("Worker-"))workers++;
   else if(n.startsWith("Netty"))netty++;
   else if(n.startsWith("ForkJoinPool"))fork++;
   else if(n.startsWith("Chunk Render"))chunk++;
   else if(n.startsWith("DefaultDispatcher"))kotlin++;
  }
  out.println("Waits "+waitingMain+" "+waitingIo+" "+server+" "+sound);
  out.println("Pools "+traces.size()+" "+io+" "+workers+" "+netty+" "+fork+" "+chunk+" "+kotlin);
  for(var entry:traces.entrySet()) {
   Thread thread=entry.getKey();
   String name=thread==startup?"Render thread":thread.getName();
   if(!(name.equals("Server thread") || name.equals("Render thread") ||
        name.startsWith("Worker-") || name.startsWith("IO-Worker") ||
        name.startsWith("ForkJoinPool") || name.startsWith("Netty")))continue;
   out.println(name+" "+thread.getState());
   StackTraceElement[] frames=entry.getValue();
   for(int i=0;i<Math.min(24,frames.length);i++)out.println("  "+frames[i]);
   if(++count>=32)break;
  }
  out.flush();
 }

 private static Thread watchWorld(Path root) {
  Thread startup=Thread.currentThread();
  Thread observer=new Thread(()->{
   try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(root.resolve("mc120-java17-threads.log")))) {
    long start=System.nanoTime();
    out.println("Processors="+Runtime.getRuntime().availableProcessors()+" max.bg.threads="+System.getProperty("max.bg.threads"));
    out.flush();
    for(int i=0;i<(fabric?140:24);i++) {
     Thread.sleep(fabric?(i<120?1000:15000):(i==0?60000:15000));
     out.println("Snapshot ms="+(System.nanoTime()-start)/1000000);
     sampleWorldThreads(out,startup);
     if(out.checkError())break;
    }
   } catch(InterruptedException stopped) {
    Thread.currentThread().interrupt();
   } catch(Throwable failure) {
    stage("World thread observer unavailable: "+failure);
   }
  },"World diagnostics");
  observer.setDaemon(true);
  observer.start();
  return observer;
 }

 private static void launchDemo(ClassLoader loader, Path root, Path assets) throws Exception {
  if(gameArgs!=null)assets=Path.of(option("--assetsDir"));
  Path game = gameArgs!=null?Path.of(option("--gameDir")):Files.createDirectories(root.resolve(gameVersion.equals("1.20")?"mc120-demo":"mc"+gameVersion+"-demo"));
  if(gameArgs!=null){
   Files.createDirectories(game);
   Path temp=Files.createDirectories(game.resolve("native-cache"));
   System.setProperty("user.dir",game.toString());
   System.setProperty("user.home",game.toString());
   System.setProperty("java.io.tmpdir",temp.toString());
   System.setProperty("io.netty.native.workdir",temp.toString());
   System.setProperty("jna.tmpdir",temp.toString());
  }
  if (!Files.isRegularFile(assets.resolve("indexes/"+assetIndex+".json")))
   throw new IllegalStateException("Verified game asset index missing");

  if(major==17) {
   // Read only. Minecraft owns save creation, locking and link validation.
   for(Path dir:new Path[]{game,game.resolve("saves"),game.resolve("saves/Demo_World")}) {
    try {
     var attrs=Files.readAttributes(dir,java.nio.file.attribute.BasicFileAttributes.class,
                                   java.nio.file.LinkOption.NOFOLLOW_LINKS);
     stage("No-follow metadata "+dir.getFileName()+" directory="+attrs.isDirectory());
     if(!attrs.isDirectory())break;
    } catch(java.nio.file.NoSuchFileException absent) {
     stage("No-follow metadata "+dir.getFileName()+" absent");
     break;
    } catch(java.io.IOException failure) {
     stage("No-follow metadata "+dir.getFileName()+" failed "+failure);
     break;
    }
   }
  }
  String[] args = gameArgs!=null?gameArgs:new String[]{
   "--demo", "--disableMultiplayer", "--disableChat",
   "--username", "Player", "--uuid", "00000000-0000-0000-0000-000000000000",
   "--accessToken", "0", "--version", gameVersion, "--versionType", "release",
   "--gameDir", game.toString(), "--assetsDir", assets.toString(), "--assetIndex", assetIndex,
   "--width", "1280", "--height", "720"
  };
  // Keep the plain path. The file URI makes Log4j call File.getCanonicalFile
  // on the PS5 package mount and abort during Main initialization.
  System.setProperty("log4j.configurationFile", (gameArgs!=null?Path.of("/app0/assets/java17/extra/log4j2-demo.xml"):assets.resolveSibling("log4j2-demo.xml")).toString());
  System.setProperty("java.awt.headless", "true");
  PrintStream previousOut=System.out, previousErr=System.err, console=null;
  Thread observer=null;
  if(major==17) {
   // Save fallback console output separately from the optional Log4j file.
   try {
    console=new PrintStream(Files.newOutputStream(root.resolve("mc120-java17-console.log")),true);
    System.setOut(console);
    System.setErr(console);
   } catch(java.io.IOException unavailable) { stage("Console log unavailable: "+unavailable); }
   try { observer=watchWorld(root); }
   catch(Throwable failure) { stage("Cannot start world observer: "+failure); }
  }
  stage("Java 17 max MiB "+Runtime.getRuntime().maxMemory()/1048576L);
  stage("Invoking original Minecraft "+gameVersion+(gameArgs==null?" demo":fabric?" Fabric instance":" Vanilla instance"));
  try {
   if(fabric){
    configureFabric(((URLClassLoader)loader).getURLs());
    stage("Fabric KnotClient selected");
    Path cache=Path.of(option("--gameDir")).resolve(".fabric");
    stage(Files.exists(cache.resolve("remappedJars"))&&Files.exists(cache.resolve("processedMods"))
          ?"Fabric cache visible":"Fabric cache missing");
    // Check the same ZipFS lifecycle that TinyRemapper needs, without
    // modifying its output or sharing paths or exception text in the report.
    Path probe=null;
    try{
     probe=Files.createTempDirectory(cache.resolve("remappedJars"),"mcvr-check-");
     Path file=probe.resolve("check.jar.tmp");
     try(var zip=java.nio.file.FileSystems.newFileSystem(file,java.util.Map.of("create","true"))){
      stage(zip.isReadOnly()?"Fabric ZipFS read only":"Fabric ZipFS writable");
      if(!zip.isReadOnly())Files.writeString(zip.getPath("/probe"),"ok");
     }
     try(var zip=java.nio.file.FileSystems.newFileSystem(file)){
      if(Files.exists(zip.getPath("/probe"))&&"ok".equals(Files.readString(zip.getPath("/probe"))))
       stage("Fabric ZipFS round trip passed");
     }
    }catch(Exception problem){stage("Fabric ZipFS check failed");}
    finally{
     if(probe!=null)try{Files.deleteIfExists(probe.resolve("check.jar.tmp"));Files.deleteIfExists(probe);}
     catch(Exception ignored){stage("Fabric ZipFS cleanup failed");}
    }
    Path client=Path.of(System.getProperty("fabric.gameJarPath.client"));
    stage(Files.exists(client)?"Fabric client visible":"Fabric client missing");
    boolean visible=true;
    for(URL entry:((URLClassLoader)loader).getURLs())
     if(!Files.exists(Path.of(entry.toURI())))visible=false;
    stage(visible?"Fabric classpath visible":"Fabric classpath incomplete");
   }
   Class<?> main = Class.forName(fabric?KNOT:"net.minecraft.client.main.Main", true, loader);
   if(fabric)stage("Fabric KnotClient initialized");
   nativeStage(14);
   main.getMethod("main", String[].class).invoke(null, (Object) args);
  } catch (Throwable failure) {
   try {
    reportFailure("Main", failure);
   } catch (Throwable diagnosticFailure) {
    // Keep the original failure pending even if reporting runs out of memory.
   }
   throw failure;
  } finally {
   if(observer!=null)observer.interrupt();
   if(console!=null) {
    System.setOut(previousOut);
    System.setErr(previousErr);
    console.close();
   }
  }
  stage("Original Minecraft Main returned");
 }

 public static int run() throws Exception {
  nativeStage(0);
  nativeStage(1);
  if(major!=17&&major!=21)throw new AssertionError("Java 17 or 21 required");
  String prefix="ps5.mc"+major+".";
  Path root=Path.of(System.getProperty(prefix+"testRoot","/download0"));
  nativeStage(2);
  try(PrintWriter output=new PrintWriter(Files.newBufferedWriter(root.resolve("mc120-java"+major+"-stages.log")))) {
   log=output;nativeStage(3);
        if (nativeMultiply(6, 7) != 42) throw new AssertionError("JNI arguments/result");
        long value = 0;
        for (int i = 0; i < 10000; i++) value += i;
        if (value != 49995000L) throw new AssertionError("Java arithmetic");
        if (!"PS5 \u03c0 \ud83c\udfae".equals(new String("PS5 \u03c0 \ud83c\udfae".toCharArray())))
            throw new AssertionError("UTF16 string");
        if (StrictMath.sin(0) != 0 || StrictMath.cos(0) != 1 || StrictMath.sqrt(144) != 12)
            throw new AssertionError("Original StrictMath natives");
        try {
            Integer.parseInt("expected exception");
            throw new AssertionError("Exception missing");
        } catch (NumberFormatException expected) { }
        final int[] worker = {0};
        Thread thread = new Thread(() -> worker[0] = nativeMultiply(17, 3), "Java"+major+" probe worker");
        nativeStage(15);
        thread.start();
        nativeStage(16);
        thread.join(5000);
        if (thread.isAlive() || worker[0] != 51) throw new AssertionError("Java thread/JNI");

   nativeStage(4);
   String firstStage="Java"+major+" real runtime; modules: desktop beans, XML, logging, management, unsupported";
   nativeStage(17);
   log.println(firstStage);
   nativeStage(18);
   log.flush();
   if(log.checkError())throw new java.io.IOException("Initial stage log write failed");
   nativeStage(19);
   Class.forName("java.beans.PropertyChangeEvent");Class.forName("javax.xml.parsers.DocumentBuilderFactory");
   Class.forName("sun.misc.Unsafe");
   nativeStage(5);
   if(ManagementFactory.getRuntimeMXBean().getVmName().isBlank())throw new AssertionError("VM management identity");
   nativeStage(6);
   stage("Actual management/native RuntimeMXBean identity passed");
   nativeStage(10);
   Path folder=Path.of(System.getProperty(prefix+"jars","/app0/assets/java"+major+"/extra"));
   URL[] urls;
   if(launchKey!=null){
    urls=readLaunch(root.resolve("prospero-java17.launch"),launchKey);
    launchKey=null;
   }else{
   java.util.List<String> names=Files.readAllLines(folder.resolve("classpath.list"));
   if(names.size()<2||names.size()>128)throw new AssertionError("Invalid verified classpath count");
   java.util.HashSet<String> unique=new java.util.HashSet<>();
   urls=new URL[names.size()];
   for(int i=0;i<names.size();i++){
    String name=names.get(i);
    if(!name.matches("[0-9]{3}-[A-Za-z0-9_.-]+\\.jar")||!unique.add(name))
     throw new AssertionError("Invalid verified classpath entry");
    urls[i]=new URL("file","",folder.toAbsolutePath().toString()+"/"+name);
   }
   profile(names);
   assetIndex=Files.readString(folder.resolve("asset-index.txt")).strip();
   if(!assetIndex.matches("[0-9]{1,6}"))throw new IllegalArgumentException("Invalid asset index");
   }
   nativeStage(11);
   // One coherent owner for the complete old binding, overlay and original game.
   nativeStage(12);
   try(URLClassLoader loader=fabric?new HelloLts(urls):new URLClassLoader(urls,ClassLoader.getPlatformClassLoader());
       var mount=mountClient(urls[1])) {
    checkResources(loader,mount);
    // Knot remaps the game JAR and manages its own ZipFS lifecycle.
    if(fabric)mount.close();
    nativeStage(13);
    ClassLoader previous=Thread.currentThread().getContextClassLoader();
    Thread.currentThread().setContextClassLoader(loader);
    try {
    Class<?> bootstrap=Class.forName("prosperocraft.lwjgl"+group+".Bootstrap",false,loader);
    String expected=group.equals("331")?"3.3.1 build 7":group.equals("332")?"3.3.2+13":"3.3.3+5";
    if(!expected.equals(loader.loadClass("org.lwjgl.Version").getMethod("getVersion").invoke(null)))
     throw new LinkageError("Publisher LWJGL version mismatch");
    stage("Verified Minecraft "+gameVersion+" Java "+major+" LWJGL "+expected);
    if(!Boolean.getBoolean(prefix+"hostEntryOnly")) {
     nativeStage(7);
     stage("Initialize truthful PS5 LWJGL"+group+" with Java"+major+" JNI table");
     bootstrap.getMethod("configure").invoke(null);
     Class<?> memory=loader.loadClass("org.lwjgl.system.MemoryUtil");
     ByteBuffer buffer=(ByteBuffer)memory.getMethod("memAlloc",int.class).invoke(null,32);
     try { buffer.putLong(0,0x123456789abcdefL);if(buffer.getLong(0)!=0x123456789abcdefL)throw new AssertionError("Native memory roundtrip"); }
     finally { memory.getMethod("memFree",java.nio.Buffer.class).invoke(null,buffer); }
     nativeStage(8);
     stage("Actual"+group+" native allocation/read/write/free passed");
     checkGlfwCallback(loader, memory);
     stage("Preparing the LWJGL"+group+" JNI table on the future render thread");
     Class<?> threadLocal = loader.loadClass("org.lwjgl.system.ThreadLocalUtil");
     var setupEnvData = threadLocal.getMethod("setupEnvData");
     long tableOwner = (long) setupEnvData.invoke(null);
     if (tableOwner == 0 || (long) setupEnvData.invoke(null) != tableOwner)
      throw new AssertionError("LWJGL"+group+" JNI table ownership check failed");
     stage("LWJGL"+group+" JNI table ownership check passed");
    } else stage("HOST ONLY: native PS5 binding skipped explicitly");
    nativeStage(9);
    if (Boolean.getBoolean(prefix+"hostEntryOnly")) {
     checkTlsProviders();
     stage("Invoke unchanged Minecraft "+gameVersion+" Main with no auth/game arguments");
     try {
      Class<?> main = Class.forName("net.minecraft.client.main.Main", true, loader);
      nativeStage(14);
      main.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
      throw new AssertionError("Original argument gate unexpectedly returned");
     } catch (InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause == null || !cause.getClass().getName().equals("joptsimple.MissingRequiredOptionsException")
          || cause.getMessage()==null || !cause.getMessage().contains("accessToken") || !cause.getMessage().contains("version")) {
       reportFailure("Main", invocation);
       throw invocation;
      }
      stage("Original Minecraft "+gameVersion+" parser reached required accessToken/version gate, as intended");
     } catch (ReflectiveOperationException | LinkageError failure) {
      reportFailure("Main", failure);
      throw failure;
     }
    } else {
     checkTlsProviders();
     launchDemo(loader, root, folder.resolve("game-assets"));
    }
    } finally { Thread.currentThread().setContextClassLoader(previous); }
   }
   return major;
  }
 }
}
