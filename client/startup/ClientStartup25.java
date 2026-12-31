import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.MemoryUtil;

/** Invokes the original client entry point; no game class replacement/hooks. */
public final class ClientStartup25 {
 public static native void checkpoint(String text);
 public static native void nativeSnapshot(long elapsedMillis,int phase);
 public static native boolean launcherMenu();
 private static native boolean libraryProgress(String phase,long done,long total);
 public static native String[] cpuInformation();
 public static native boolean cleanSystemExit(boolean arm);
 private static boolean normalQuit=false;
 public static boolean normalQuit(){return normalQuit;}
 private static String java17Ticket;
 public static String serverBoot(){return java17Ticket!=null?java17Ticket:ProsperoLauncher.serverBoot();}
 public static boolean gamePreflight()throws Exception{return ProsperoLauncher.verifySelected();}
 public static String[] launcherTick(int buttons){return ProsperoLauncher.nativeTick(buttons);}
 private static void stage(String text){checkpoint("MC Startup083: "+text);}
 static boolean installCpuInformation(String[] values){
  if(values==null||values.length!=8||values[0]==null||values[0].isBlank()||values[0].length()>95||!values[0].chars().allMatch(c->c>=32&&c<=126)||values[1]==null||!values[1].matches("[A-Za-z0-9 ]{1,12}")||values[2]==null||!values[2].matches("[A-Fa-f0-9]{8}"))return false;
  if(values[7]==null||!(values[7].equals("CPUID")||values[7].equals("kernel.hw.ncpu")))return false;
  try{int count=Integer.parseInt(values[6]);if(count<1||count>4096)return false;for(int n=3;n<=5;n++)if(values[n]==null||!values[n].matches("[0-9]{1,4}"))return false;
   String[] keys={"brand","vendor","signature","family","model","stepping","logical","source"};for(int n=0;n<8;n++)System.setProperty("ps5.cpu."+keys[n],values[n]);System.setProperty("oshi.ps5","true");return true;
  }catch(RuntimeException invalid){return false;}
 }
 static void prepareCpuInformation(){try{if(installCpuInformation(cpuInformation()))System.err.println("PS5_CPU identity=READY logical="+System.getProperty("ps5.cpu.logical")+" source="+System.getProperty("ps5.cpu.source"));else System.err.println("PS5_CPU identity=UNAVAILABLE");}catch(Throwable unavailable){System.err.println("PS5_CPU identity=UNAVAILABLE reason="+unavailable.getClass().getSimpleName());}}
 public static String[] launchArguments(Path work,Path assets){
  String name="PS5Probe",uuid=UUID.nameUUIDFromBytes(("OfflinePlayer:"+name).getBytes(StandardCharsets.UTF_8)).toString();
  return new String[]{"--demo","--disableMultiplayer","--disableChat","--username",name,"--uuid",uuid,"--accessToken","0","--version","26.3","--versionType","release","--gameDir",work.toString(),"--assetsDir",assets.toString(),"--assetIndex","34","--graphicsBackend","vulkan","--width","1920","--height","1080"};
 }
 public static void prepareWork(Path work)throws IOException{
  Files.createDirectories(work);Files.createDirectories(work.resolve("native-cache"));Files.createDirectories(work.resolve("resourcepacks"));
  Path options=work.resolve("options.txt");
  if(!Files.exists(options))Files.writeString(options,"soundCategory_master:0.0\nsoundCategory_music:0.0\ninactivityFpsLimit:\"minimized\"\n",StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
  else {
   String original=Files.readString(options,StandardCharsets.UTF_8);
   String desired=original.replaceAll("(?m)^inactivityFpsLimit:[^\\r\\n]*","inactivityFpsLimit:\"minimized\"");
   if(desired.equals(original)&&!original.lines().anyMatch(line->line.startsWith("inactivityFpsLimit:")))
    desired=original+(original.isEmpty()||original.endsWith("\n")?"":"\n")+"inactivityFpsLimit:\"minimized\"\n";
   if(!desired.equals(original)) {
    Path backup=work.resolve("options.before-menu063.txt");
    if(!Files.exists(backup))Files.copy(options,backup);
    Path temporary=work.resolve("options.menu063.tmp");
    Files.writeString(temporary,desired,StandardCharsets.UTF_8);
    Files.move(temporary,options,StandardCopyOption.REPLACE_EXISTING);
   }
  }
 }
 public static boolean startupObserverEnabled(){return Boolean.getBoolean("ps5.startupObserver");}
 public static String configurationSummary(Path work)throws IOException{
  StringBuilder result=new StringBuilder("PS5_OPTIONS_BEFORE_MAIN");
  String text=Files.readString(work.resolve("options.txt"),StandardCharsets.UTF_8);
  for(String key:new String[]{"version","graphicsPreset","renderDistance","simulationDistance"}){
   String value=text.lines().filter(line->line.startsWith(key+":")).map(line->line.substring(key.length()+1)).findFirst().orElse("<missing>");
   result.append(" ").append(key).append("=").append(value.substring(0,Math.min(value.length(),64)));
  }
  result.append(" migration070=").append(Files.exists(work.resolve("distances-enabled-070.txt")));
  result.append(" distancePolicy=preserve-existing/no-new-cap");return result.toString();
 }
 public static void prepareDistances(Path work)throws IOException{
  Path marker=work.resolve("distances-enabled-070.txt");if(Files.exists(marker))return;
  Path options=work.resolve("options.txt");String original=Files.readString(options,StandardCharsets.UTF_8),desired=original;
  for(String key:new String[]{"renderDistance","simulationDistance"}){
   int limit=key.equals("renderDistance")?6:5;
   var pattern=java.util.regex.Pattern.compile("(?m)^"+key+":([0-9]+)(?=\r?$)");
   var matcher=pattern.matcher(desired);StringBuffer changed=new StringBuffer();boolean found=false;
   while(matcher.find()){
    found=true;String value=matcher.group(1);boolean above;
    try{above=Integer.parseInt(value)>limit;}catch(NumberFormatException error){above=true;}
    matcher.appendReplacement(changed,java.util.regex.Matcher.quoteReplacement(above?key+":"+limit:matcher.group()));
   }
   matcher.appendTail(changed);desired=changed.toString();
   if(!found && !desired.lines().anyMatch(line->line.startsWith(key+":")))desired+=(desired.endsWith("\n")?"":"\n")+key+":"+limit+"\n";
  }
  if(!desired.equals(original)){
   Path backup=work.resolve("options.before-distances070.txt");if(!Files.exists(backup))Files.copy(options,backup);
   Path temporary=work.resolve("options.distances070.tmp");Files.writeString(temporary,desired,StandardCharsets.UTF_8);
   Files.move(temporary,options,StandardCopyOption.REPLACE_EXISTING);
  }
  Files.writeString(marker,"070:initial view<=6/simulation<=5;backup options.before-distances070.txt. Later user edits preserved.\n",StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
 }
 public static void prepareAudio(Path work)throws IOException{
  Path marker=work.resolve("audio-enabled-067.txt");if(Files.exists(marker))return;
  Path options=work.resolve("options.txt");String original=Files.readString(options,StandardCharsets.UTF_8);
  String desired=original.replaceAll("(?m)^soundCategory_master:0(?:\\.0+)?$","soundCategory_master:0.5")
   .replaceAll("(?m)^soundCategory_music:0(?:\\.0+)?$","soundCategory_music:0.25");
  if(!original.lines().anyMatch(line->line.startsWith("soundCategory_master:")))desired+=(desired.endsWith("\n")?"":"\n")+"soundCategory_master:0.5\n";
  if(!original.lines().anyMatch(line->line.startsWith("soundCategory_music:")))desired+=(desired.endsWith("\n")?"":"\n")+"soundCategory_music:0.25\n";
  // Remove only the obsolete project null-backend device selection,if persisted.
  desired=desired.replaceAll("(?m)^soundDevice:\"No Output\"$","soundDevice:\"\"");
  if(!desired.equals(original)){
   Path backup=work.resolve("options.before-audio067.txt");if(!Files.exists(backup))Files.copy(options,backup);
   Path temporary=work.resolve("options.audio067.tmp");Files.writeString(temporary,desired,StandardCharsets.UTF_8);
   Files.move(temporary,options,StandardCopyOption.REPLACE_EXISTING);
  }
  Files.writeString(marker,"AudioOut speaker candidate067:legacy zero master/music unmuted once;backup options.before-audio067.txt. Later user volume changes preserved.\n",StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
 }
 /** Real LWJGL system allocator,including paired grow/free and alignment. */
 public static String verifyNativeAllocation(){
  var allocator=MemoryUtil.getAllocator();long[] pointers=new long[3];long aligned=0,zeroed=0;int bytes=4*1024*1024;
  try{
   for(int i=0;i<pointers.length;i++){
    pointers[i]=allocator.malloc(bytes);if(pointers[i]==0)throw new OutOfMemoryError("LWJGL native preflight4MiB allocation"+i);
    MemoryUtil.memSet(pointers[i],0x35+i,bytes);
   }
   long grown=allocator.realloc(pointers[0],bytes*2L);if(grown==0)throw new OutOfMemoryError("LWJGL native preflight grow8MiB");pointers[0]=grown;
   for(int i=0;i<pointers.length;i++)for(int offset=0;offset<bytes;offset+=4096)if(MemoryUtil.memGetByte(pointers[i]+offset)!=(byte)(0x35+i))throw new AssertionError("Native allocation/grow contents");
   if(MemoryUtil.memGetByte(grown+bytes-1)!=0x35)throw new AssertionError("Native grow tail");MemoryUtil.memSet(grown+bytes,0x6a,bytes);if(MemoryUtil.memGetByte(grown+bytes*2L-1)!=0x6a)throw new AssertionError("Native grown extent");
   zeroed=allocator.calloc(1,65536);if(zeroed==0)throw new OutOfMemoryError("Native calloc");for(int i=0;i<65536;i++)if(MemoryUtil.memGetByte(zeroed+i)!=0)throw new AssertionError("Native calloc zeroing");
   aligned=allocator.aligned_alloc(4096,bytes);if(aligned==0||(aligned&4095)!=0)throw new AssertionError("Native4096 alignment");MemoryUtil.memSet(aligned,0x5c,bytes);if(MemoryUtil.memGetByte(aligned+bytes-1)!=0x5c)throw new AssertionError("Native aligned extent");
  }finally{if(aligned!=0)allocator.aligned_free(aligned);if(zeroed!=0)allocator.free(zeroed);for(long pointer:pointers)if(pointer!=0)allocator.free(pointer);}
  return "PASS real LWJGL system allocator:3x4MiB,grow8MiB/preserved pages,new extent,calloc64KiB zeroes,4096-aligned4MiB and paired cleanup";
 }
 /** Diagnostic only: one daemon, finite sampling, no changes to game threads. */
 static final class StartupObserver implements AutoCloseable {
  private final PrintStream console;
  private final Thread owner,worker;
  private final int samples;
  private final long intervalMillis,laterIntervalMillis;
  private final long startedNanos=System.nanoTime();
  private volatile boolean running=true;
  private boolean nativeSampling=true;
  StartupObserver(PrintStream console,int samples,long intervalMillis){this(console,samples,intervalMillis,intervalMillis);}
  StartupObserver(PrintStream console,int samples,long intervalMillis,long laterIntervalMillis){
   this.console=console;this.samples=samples;this.intervalMillis=intervalMillis;this.laterIntervalMillis=laterIntervalMillis;owner=Thread.currentThread();
   worker=new Thread(null,this::run,"PS5 startup observer",256*1024,false);worker.setDaemon(true);
  }
  long intervalAfter(int sample){
   if(sample>=180)return laterIntervalMillis;
   if(sample>=90&&sample<170)return Math.max(1,intervalMillis/4);
   return intervalMillis;
  }
  static boolean isLanguageApply(StackTraceElement[] frames){
   boolean language=false,reload=false,mainLoop=false;
   if(frames!=null)for(var frame:frames){
    if(frame.getClassName().equals("net.minecraft.locale.Language")&&frame.getMethodName().equals("loadFromJson"))language=true;
    if(frame.getClassName().equals("net.minecraft.client.resources.language.LanguageManager")&&frame.getMethodName().equals("onResourceManagerReload"))reload=true;
    if(frame.getClassName().equals("net.minecraft.client.Minecraft")&&frame.getMethodName().equals("runTick"))mainLoop=true;
   }
   return language&&reload&&mainLoop;
  }
  // One bounded burst on this same daemon,triggered by an observed original
  // language-apply stack. No game calls/hooks,extra thread or native query loop.
  void captureMainTransitions(int count,long pauseMillis)throws InterruptedException{
   StackTraceElement[] previous=null;int previousSample=0;
   synchronized(console){if(running)console.println("PS5 MAIN TRANSITION BEGIN samples="+count+" intervalMs="+pauseMillis);}
   for(int sample=1;running&&sample<=count;sample++){
    var frames=owner.getStackTrace();Runtime heap=Runtime.getRuntime();
    boolean unchanged=java.util.Arrays.equals(previous,frames);
    StringBuilder text=new StringBuilder(4096);
    text.append("PS5 MAIN TRANSITION ").append(sample).append(" elapsedMs=").append((System.nanoTime()-startedNanos)/1_000_000).append(" heapUsed=").append(heap.totalMemory()-heap.freeMemory()).append(" state=").append(owner.getState()).append(" frames=").append(frames.length).append('\n');
    if(unchanged)text.append("  unchangedFromTransition=").append(previousSample).append('\n');
    else{
     for(int frame=0;frame<Math.min(frames.length,64);frame++)text.append("  at ").append(frames[frame]).append('\n');
     if(frames.length>64)text.append("  [frame limit64]\n");
     previous=frames;previousSample=sample;
    }
    text.append("PS5 END MAIN TRANSITION ").append(sample).append('\n');
    synchronized(console){if(running){console.print(text);console.flush();}}
    if(sample<count)Thread.sleep(pauseMillis);
   }
   synchronized(console){if(running)console.println("PS5 MAIN TRANSITION COMPLETE;bounded diagnostic only");}
  }
  private void observeNative(int phase){
   synchronized(console){
    if(!running||!nativeSampling)return;
    try{nativeSnapshot((System.nanoTime()-startedNanos)/1_000_000,phase);}
    catch(Throwable unavailable){nativeSampling=false;console.println("PS5 native observer unavailable;Java snapshots continue: "+unavailable);}
   }
  }
  void start(){worker.start();}
  private void run(){
   try{
    boolean transitionCaptured=false;
    for(int sample=1;running&&sample<=samples;sample++){
     observeNative(0);
     var traces=Thread.getAllStackTraces();
     var threads=new java.util.ArrayList<>(traces.keySet());
     // Always include the invoking Main/render thread before bounded other threads.
     threads.sort(java.util.Comparator.<Thread>comparingInt(t->t==owner?0:t.getName().startsWith("Worker-Main")?1:2).thenComparingLong(Thread::threadId));
     Runtime heap=Runtime.getRuntime();StringBuilder text=new StringBuilder(8192);
     text.append("PS5 STARTUP SNAPSHOT ").append(sample).append(" elapsedMs=").append((System.nanoTime()-startedNanos)/1_000_000).append(" heapUsed=").append(heap.totalMemory()-heap.freeMemory()).append(" heapCommitted=").append(heap.totalMemory()).append(" heapMax=").append(heap.maxMemory()).append(" threads=").append(threads.size()).append('\n');
     int count=0;
     for(Thread thread:threads){
      if(thread==worker)continue;
      if(count++==32){text.append("  [thread limit32]\n");break;}
      text.append("THREAD ").append(thread.threadId()).append(' ').append(thread.getName()).append(" state=").append(thread.getState()).append(thread==owner?" MAIN":"").append('\n');
      StackTraceElement[] frames=traces.get(thread);
      for(int frame=0;frame<Math.min(frames.length,64);frame++)text.append("  at ").append(frames[frame]).append('\n');
      if(frames.length>64)text.append("  [frame limit64]\n");
     }
     text.append("PS5 END SNAPSHOT ").append(sample).append('\n');
     synchronized(console){if(running){console.print(text);console.flush();}}
     observeNative(1);
     if(samples>=170&&!transitionCaptured&&isLanguageApply(traces.get(owner))){transitionCaptured=true;captureMainTransitions(500,10);}
     if(sample<samples)Thread.sleep(intervalAfter(sample));
    }
   }catch(InterruptedException stopped){Thread.currentThread().interrupt();}
   catch(Throwable failure){synchronized(console){if(running)console.println("PS5 startup observer stopped: "+failure);}}
   finally{synchronized(console){if(running)console.println("PS5 startup observer completed;bounded diagnostic only");}running=false;}
  }
  public void close(){synchronized(console){running=false;}worker.interrupt();}
 }
 static void configureControlifyNative(){
  // The original FFM backend's supported path option uses libraryLookup(path),
  // avoiding loaderLookup's class-loader-wide first matching SDL export.
  String path="/app0/assets/java25/lib/libSDL3.so";
  System.setProperty("dev.isxander.sdl.library",path);
  // Controlify's 1.21 LTS branch uses JNA and reads its own path option.
  if(ProsperoLauncher.selected121Fabric())System.setProperty("controlify.debug.sdl_natives_override",path);
 }
 static void verifyControlifyLookup()throws Exception{
  String path=System.getProperty("dev.isxander.sdl.library");
  try(var arena=java.lang.foreign.Arena.ofConfined()){
   var lookup=java.lang.foreign.SymbolLookup.libraryLookup(Path.of(path),arena);
   String[] events={"PollEvent","SetEventFilter","GetEventFilter"};
   for(String name:events){
    long actual=lookup.find("SDL_"+name).orElseThrow().address();
    long expected=lookup.find("prospero_controlify_"+name).orElseThrow().address();
    if(actual!=expected)throw new IllegalStateException("Controlify resident event lookup is not scoped");
   }
   if(ProsperoLauncher.selected121Controlify()){
    stage("PS5_CONTROLIFY_JNA phase=BOOTSTRAP");
    var jna=ProsperoControlifyJna.open(ProsperoLauncher.gameLoader(),path);
    stage("PS5_CONTROLIFY_JNA phase=SDL_RESIDENT_OPEN");
    for(String name:events)
     if(jna.address("SDL_"+name)!=lookup.find("SDL_"+name).orElseThrow().address())
      throw new IllegalStateException("Controlify JNA event lookup is not scoped");
    int version=jna.version();
    if(version<3000000||version>=4000000)throw new IllegalStateException("Unexpected Controlify SDL version");
    stage("PS5_CONTROLIFY_JNA phase=SDL_VERIFIED version="+version+" verified_events=3");
   }
  }
 }
 static void configureJna(boolean resident){
  System.setProperty("jna.nosys",resident?"false":"true");
  if(resident){System.setProperty("jna.boot.library.name","jnidispatch");System.setProperty("jna.noclasspath","true");System.setProperty("jna.nounpack","true");}
 }
 static void quietCompilerLog() {
  String path=System.getProperty("ps5.probe.jitLog");
  if(path==null)return;
  try {
   var server=java.lang.management.ManagementFactory.getPlatformMBeanServer();
   var command=new javax.management.ObjectName("com.sun.management:type=DiagnosticCommand");
   String[] options={"output=file="+path,"what=jit+compilation=off"};
   Object result=server.invoke(command,"vmLog",new Object[]{options},new String[]{String[].class.getName()});
   stage("PS5_JIT gameplay compilation logging "+("".equals(result)?"OFF":"UNCONFIRMED"));
  } catch(javax.management.JMException|RuntimeException failure) {
   stage("PS5_JIT gameplay compilation logging unchanged, reason="+failure.getClass().getSimpleName());
  }
 }
 // Sample Minecraft's existing frame-duration ring on its owner thread.
 // The monitor writes the summaries, keeping file I/O off the render thread.
 static final class FrameObserver implements AutoCloseable {
  private final PrintStream console;
  private final Thread worker;

  private final Layout layout;

  private record Layout(String client, String loop, String instance, String overlayGetter,
                        String overlay, String buffer, String samples, String start, String size) {
   static final Layout NAMED = new Layout("net.minecraft.client.Minecraft", "run", "getInstance",
       "getDebugOverlay", "net.minecraft.client.gui.components.DebugScreenOverlay",
       "frameTimeLogger", "samples", "start", "size");
   static final Layout VANILLA_121 = new Layout("fgo", "f", "Q", "aN", "fiu", "r", "d", "e", "f");
   static final Layout FABRIC_121 = new Layout("net.minecraft.class_310", "method_1514", "method_1551",
       "method_53526", "net.minecraft.class_340", "field_45992", "field_48814", "field_48815", "field_48816");
  }

  FrameObserver(Thread owner, PrintStream console, boolean legacy, boolean fabric) {
   this.console=console;
   layout = legacy ? (fabric ? Layout.FABRIC_121 : Layout.VANILLA_121) : Layout.NAMED;
   ClassLoader parent=owner.getContextClassLoader();
   worker=Thread.ofPlatform().daemon().name("Prospero frame timing").unstarted(()->run(owner,parent));
  }
  void start(){worker.start();}
  private void run(Thread owner,ClassLoader parent) {
   try {
    var vm=java.lang.management.ManagementFactory.getRuntimeMXBean();
    long deadline=System.nanoTime()+900_000_000_000L;
    // Wait for the original client loop. Loading its classes earlier could
    // interfere with Fabric transformation or the client's initialization.
    while(System.nanoTime()<deadline&&!java.util.Arrays.stream(owner.getStackTrace())
        .anyMatch(frame->frame.getClassName().equals(layout.client())&&frame.getMethodName().equals(layout.loop()))) {
     Thread.sleep(1000);
    }
    ClassLoader game=owner.getContextClassLoader();
    if((game==parent&&layout!=Layout.VANILLA_121)||System.nanoTime()>=deadline)return;

    Class<?> minecraft=Class.forName(layout.client(),false,game);
    Class<?> overlay=Class.forName(layout.overlay(),false,game);
    Method instance=minecraft.getMethod(layout.instance());
    Method getOverlay=minecraft.getMethod(layout.overlayGetter());
    Method execute=minecraft.getMethod("execute",Runnable.class);
    Field level=layout==Layout.NAMED?minecraft.getField("level"):null;
    Field frameLogger=accessibleField(overlay,layout.buffer());
    Class<?> logger=frameLogger.getType();
    Field samples=accessibleField(logger,layout.samples());
    Field start=accessibleField(logger,layout.start());
    Field size=accessibleField(logger,layout.size());
    Object runningClient=instance.invoke(null);
    if(runningClient==null)return;
    FrameStallProbe stalls=("01.000.284".equals(ProsperoBuild.VERSION)||"01.000.285".equals(ProsperoBuild.VERSION)
        ||"01.000.286".equals(ProsperoBuild.VERSION)||"01.000.287".equals(ProsperoBuild.VERSION)||"01.000.288".equals(ProsperoBuild.VERSION)
        ||(("01.000.302".equals(ProsperoBuild.VERSION)||"01.000.303".equals(ProsperoBuild.VERSION)||"01.000.304".equals(ProsperoBuild.VERSION)||"01.000.305".equals(ProsperoBuild.VERSION)||"01.000.306".equals(ProsperoBuild.VERSION)||"01.000.307".equals(ProsperoBuild.VERSION)||"01.000.308".equals(ProsperoBuild.VERSION)||"01.000.309".equals(ProsperoBuild.VERSION)||"01.000.310".equals(ProsperoBuild.VERSION)||"01.000.311".equals(ProsperoBuild.VERSION)||"01.000.312".equals(ProsperoBuild.VERSION)||"01.000.313".equals(ProsperoBuild.VERSION)||"01.000.314".equals(ProsperoBuild.VERSION)||"01.000.315".equals(ProsperoBuild.VERSION)||"01.000.316".equals(ProsperoBuild.VERSION)||"01.000.317".equals(ProsperoBuild.VERSION))&&layout==Layout.NAMED))
        ?new FrameStallProbe(minecraft,game,runningClient,owner,console):null;
    for(int count=0;count<300&&System.nanoTime()<deadline;count++) {
     var result=new java.util.concurrent.CompletableFuture<String>();
     execute.invoke(runningClient,(Runnable)()->{
      if(result.isCancelled())return;
      try {
       if(level!=null&&level.get(runningClient)==null){result.complete("");return;}
       Object buffer=frameLogger.get(getOverlay.invoke(runningClient));
       long[][] ring=(long[][])samples.get(buffer);
       int first=start.getInt(buffer),length=size.getInt(buffer);
       long max=0,sum=0;
       int over33=0,over50=0;
       for(int i=0;i<length;i++) {
        long ns=ring[(first+i)%ring.length][0];
        max=Math.max(max,ns);sum+=ns;
        if(ns>=33_333_334)over33++;
        if(ns>=50_000_000)over50++;
       }
       result.complete("PS5_FRAME uptimeMs="+vm.getUptime()+" frames="+length
           +" windowMs="+sum/1_000_000+" maxUs="+max/1_000+" over33ms="+over33+" over50ms="+over50);
      }catch(ReflectiveOperationException|RuntimeException failure){result.completeExceptionally(failure);}
     });
     boolean inWorld=false;
     try {
      String report=result.get(4,java.util.concurrent.TimeUnit.SECONDS);
      inWorld=!report.isEmpty();
      if(inWorld)console.println(report);
     }catch(java.util.concurrent.TimeoutException stalled) {
      result.cancel(false);
      console.println("PS5_FRAME render task timeout uptimeMs="+vm.getUptime());
      if (layout != Layout.NAMED) {
       var stack = owner.getStackTrace();
       for (int frame = 0; frame < Math.min(stack.length, 12); frame++)
        console.println("  at " + stack[frame]);
      }
     }
     if(stalls!=null&&inWorld)stalls.poll(vm);
     else Thread.sleep(layout==Layout.NAMED?1000:2000);
    }
   }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
   catch(ReflectiveOperationException|java.util.concurrent.ExecutionException|RuntimeException unavailable) {
    console.println("PS5_FRAME unavailable reason="+unavailable.getClass().getSimpleName());
   }
  }
  private static Field accessibleField(Class<?> owner,String name)throws ReflectiveOperationException {
   Field field=owner.getDeclaredField(name);
   field.setAccessible(true);
   return field;
  }
  @Override public void close(){worker.interrupt();}
 }
 // The completed-frame clock is sampled without changing Minecraft's frame loop.
 static final class FrameStallProbe {
  private final java.lang.invoke.VarHandle frameClock;
  private final Method nanoTime;
  private final Object client;
  private final Thread renderThread;
  private final PrintStream console;
  private long previousSample;
  private int remaining=48;

  FrameStallProbe(Class<?> minecraft,ClassLoader game,Object client,Thread owner,PrintStream console)
      throws ReflectiveOperationException {
   var lookup=java.lang.invoke.MethodHandles.privateLookupIn(minecraft,java.lang.invoke.MethodHandles.lookup());
   frameClock=lookup.findVarHandle(minecraft,"lastNanoTime",long.class);
   nanoTime=Class.forName("net.minecraft.util.Util",false,game).getMethod("getNanos");
   this.client=client;
   renderThread=owner;
   this.console=console;
  }
  void poll(java.lang.management.RuntimeMXBean vm)throws ReflectiveOperationException,InterruptedException {
   if(remaining==0){Thread.sleep(1000);return;}
   long end=System.nanoTime()+1_000_000_000L;
   do {
    Thread.sleep(10);
    long completed=(long)frameClock.getOpaque(client);
    if(completed==0||completed==previousSample)continue;
    long age=(long)nanoTime.invoke(null)-completed;
    if(age<40_000_000)continue;
    long uptime=vm.getUptime();
    StackTraceElement[] stack=renderThread.getStackTrace();
    // The thread can finish the stalled frame while its stack is requested.
    if((long)frameClock.getOpaque(client)!=completed||stack.length==0)continue;
    previousSample=completed;
    remaining--;
    StringBuilder text=new StringBuilder("PS5_FRAME_STALL uptimeMs=").append(uptime)
        .append(" frameAgeUs=").append(age/1000);
    for(int i=0;i<Math.min(stack.length,12);i++) {
     text.append(i==0?" stack=":" <- ").append(stack[i].getClassName())
         .append('.').append(stack[i].getMethodName());
    }
    console.println(text);
   }while(System.nanoTime()<end&&remaining>0);
  }
 }
 private static void startupSample(String phase){
  try{
   Runtime vm=Runtime.getRuntime();
   stage("PS5_STARTUP_SAMPLE phase="+phase+" estimatedThreads="+Thread.activeCount()
       +" heapUsedMiB="+((vm.totalMemory()-vm.freeMemory())>>20)+" heapCommittedMiB="+(vm.totalMemory()>>20));
  }catch(Throwable unavailable){ /* Never block the original game or its shutdown. */ }
 }
 public static void main(String[] args)throws Throwable{
  boolean showLibraryProgress="1".equals(System.getenv("PROSPERO_LIBRARY_PROGRESS"));
  if(showLibraryProgress)libraryProgress("Opening startup reports",0,0);
  PrintStream previousOut=System.out,previousErr=System.err;
  Path reports=Path.of(java.util.Objects.requireNonNullElse(System.getenv("PROSPERO_DIAGNOSTIC_ROOT"),"/download0"));
  System.setProperty("ps5.report.root",reports.toString());
  PrintStream console=new PrintStream(new FileOutputStream(reports.resolve("java25-exceptions.log").toFile(),false),true,StandardCharsets.UTF_8);
  System.setOut(console);System.setErr(console);
  String clientInstance=null;
  StartupObserver observer=null;
  try{
   stage("Opening ProsperoCraft launcher; account credentials remain in memory");
   String[] selectedArguments=ProsperoLauncher.run(ClientStartup25::launcherMenu,
       showLibraryProgress?ClientStartup25::libraryProgress:ProsperoStorageRoot.SILENT);
   if(ProsperoLauncher.serverBeta()&&ProsperoLauncher.serverHandoff()){
    normalQuit=true;return;
   }
   clientInstance=ProsperoLauncher.selectedInstanceId();
   ProsperoFailure.clear(reports);
   java17Ticket=ProsperoLauncher.java17Launch(selectedArguments);
   if(java17Ticket!=null){stage("Starting selected Java 17 Vanilla instance");normalQuit=true;return;}
   stage("Launcher display closed; handing off to original Minecraft Main");
   if(!gamePreflight())throw new IllegalStateException("Original artifact preflight failed; inspect startup logs");
   stage("PS5_LAUNCH phase=PREPARE_INSTANCE");
   Path work=ProsperoLauncher.selectedWork();prepareWork(work);prepareAudio(work);
   try{console.println("PS5_CONTROLIFY_KEYBOARD "+ProsperoLauncher.prepareControlifyKeyboard());}
   catch(IOException|RuntimeException failure){console.println("PS5_CONTROLIFY_KEYBOARD SKIPPED reason="+failure.getClass().getSimpleName());}
   stage("PS5_LAUNCH phase=INSTANCE_READY");
   console.println(configurationSummary(work));
   System.setProperty("user.dir",work.toString());System.setProperty("user.home",work.toString());System.setProperty("java.io.tmpdir",work.resolve("native-cache").toString());
   for(String key:new String[]{"jna.tmpdir","io.netty.native.workdir"})System.setProperty(key,work.resolve("native-cache").toString());
   configureJna(ProsperoLauncher.selectedResidentJna());
   configureControlifyNative();verifyControlifyLookup();console.println("PS5_CONTROLIFY_LOOKUP handle_scoped=SDL3 verified_events=3");
   prepareCpuInformation();ProsperoNetwork.check();
   if(Boolean.getBoolean("ps5.managementExtensions")){
    Class<?> type=Class.forName("com.sun.management.HotSpotDiagnosticMXBean");
    Object bean=java.lang.management.ManagementFactory.getPlatformMXBean(type.asSubclass(java.lang.management.PlatformManagedObject.class));
    if(bean==null)throw new IllegalStateException("Diagnostic MXBean missing");
    Object option=type.getMethod("getVMOption",String.class).invoke(bean,"UseFMA");
    Object value=option.getClass().getMethod("getValue").invoke(option);
    if(!"true".equals(value)&&!"false".equals(value))throw new IllegalStateException("Diagnostic flag value invalid");
    stage("PS5_MANAGEMENT genuine diagnostic UseFMA="+value);
   }
   if(ProsperoLauncher.configureSelectedSodiumLwjglTest())stage("PS5_SODIUM experimental LWJGL version check opt-out; real3.4.3 retained; compatibility pending");
   stage("PS5_LAUNCH phase=CONFIGURE_BINDINGS");
   Configuration.OPENGL_CONTEXT_API.set("OSMesa");Configuration.OPENGL_OSMESA_LIBRARY_NAME.set(System.mapLibraryName("ps5clientgl"));
   Configuration.SPVC_LIBRARY_NAME.set(System.mapLibraryName("ps5spvc"));
   Configuration.MEMORY_ALLOCATOR.set("system");Configuration.OPENAL_LIBRARY_NAME.set(System.mapLibraryName("ps5openal"));Configuration.SDL_LIBRARY_NAME.set(System.mapLibraryName("ps5sdl"));Configuration.VULKAN_LIBRARY_NAME.set(System.mapLibraryName("ps5clientgpu"));Configuration.SHADERC_LIBRARY_NAME.set(System.mapLibraryName("ps5shaderc"));Configuration.SHARED_LIBRARY_EXTRACT_PATH.set(work.resolve("native-cache").toString());
   stage("configure validated036 SPIRV-Cross,035 VMA,033 FreeType,031 STB and029 real OSMesa/OpenGL plus026 libffi/OpenAL and resident SDL/Vulkan/shaderc;other native bindings remain incomplete");
   ProsperoBindings.verify(MemoryUtil.class.getClassLoader());stage("PS5_BINDINGS packaged OpenAL classes share parent owner");
   System.loadLibrary("ps5clientgpu");System.loadLibrary("ps5clientgl");System.loadLibrary("ps5shaderc");System.loadLibrary("ps5sdl");System.loadLibrary("ps5openal");
   org.lwjgl.sdl.SDLHints.SDL_SetHint("PS5_CONTROLLER_BINDINGS",ProsperoLauncher.controllerBindings());
   org.lwjgl.sdl.SDLHints.SDL_SetHint("PS5_INPUT_EXTRAS",ProsperoLauncher.inputExtras());
   boolean controls=org.lwjgl.sdl.SDLHints.SDL_SetHint("PS5_TEMPORARY_CONTROLS",System.getProperty("ps5.temporaryControls","1"));
   stage("Temporary SDL controls hint="+org.lwjgl.sdl.SDLHints.SDL_GetHint("PS5_TEMPORARY_CONTROLS")+" accepted="+controls+";D-pad/left stick=menu arrows,X=select,Circle=back,Triangle=Tab,Square=Backspace;gamepad subsystem hands off to future mods");
   if(ProsperoLauncher.selectedZink()){
    String size=ProsperoLauncher.selectedRenderSize();
    if(!org.lwjgl.sdl.SDLHints.SDL_SetHint("PS5_RENDER_SIZE",size))throw new IllegalStateException("Selected Zink resolution hint refused");
    stage("PS5_ZINK selected render size="+size+" source=launcher-setting");
    System.setProperty("ps5.opengl.provider","zink");
    if(ProsperoLauncher.selectedLegacy121()){
     if(!org.lwjgl.sdl.SDLHints.SDL_SetHint("PS5_LEGACY_GUI_VERTEX_UPLOAD","1"))
      throw new IllegalStateException("Legacy Zink upload hint refused");
     stage("PS5_ZINK legacy immediate vertex upload policy requested");
    }
   }
   else System.clearProperty("ps5.opengl.provider");
   if(ProsperoLauncher.selected121()){
    Class<?> matched=Class.forName("prosperocraft.lwjgl333.Bootstrap",true,ProsperoLauncher.gameLoader());
    matched.getMethod("configure").invoke(null);
    if(ProsperoLauncher.warmFabricAudio()){
     ClassLoader owner=ProsperoLauncher.gameLoader();
     Class<?> alc=Class.forName("org.lwjgl.openal.ALC10",false,owner);
     if(alc.getClassLoader()!=owner)throw new LinkageError("Expected matched LWJGL 3.3.3 audio owner");
     ProsperoBindings.warmAudio(alc,ClientStartup25::stage);
    }
    stage("PS5_LWJGL333 matched original3.3.3 bindings and isolated native group configured; Vanilla or Fabric");
   }else if(ProsperoLauncher.selectedGlfw()){
    Configuration.GLFW_LIBRARY_NAME.set(System.mapLibraryName("ps5glfw"));System.loadLibrary("ps5glfw");
    ClassLoader game=ProsperoLauncher.gameLoader();
    Class<?> glfw=Class.forName("org.lwjgl.glfw.GLFW",true,game);
    glfw.getMethod("glfwInitHint",int.class,int.class).invoke(null,0x00050003,0x00060005);
    // Do not initialize LWJGL VK here: original26.2Main calls VK.create().
    try(var provider=new org.lwjgl.system.ps5.PS5Library("libps5clientgpu.so")){
     long address=provider.getFunctionAddress("vkGetInstanceProcAddr");
     if(address==0)throw new UnsatisfiedLinkError("Resident Vulkan loader entry is missing");
     var library=(org.lwjgl.system.SharedLibrary)glfw.getMethod("getLibrary").invoke(null);
     long configure=library.getFunctionAddress("glfwInitVulkanLoader");
     if(configure==0)throw new UnsatisfiedLinkError("GLFW Vulkan loader configuration is missing");
     org.lwjgl.system.JNI.invokePV(address,configure);
    }
    stage(ProsperoLauncher.selectedZink()?"26.1 Vanilla Zink development: genuine GLFW, canonical resident GL resolver; original Main/JAR unchanged":"26.2 genuine GLFW with SDL PS5 backend; resident Vulkan loader configured; original game JAR unchanged");
   }
   stage("Menu inactivity FPS policy=minimized;other options retained,original backed up when migrated");
   if(Boolean.getBoolean("ps5.client.tieredParallel")){
    stage("Guarded tiered warmup: checking actual level 4 compilation before original Main");
    ps5probe.JitWarmup25.checkTiered();
    stage("PASS current-run C2 level 4 kernel compiled and verified");
   }else{
    stage("Guarded C1 warmup: checking actual level 1 compilation before original Main");
    ps5probe.JitWarmup25.check();
    stage("PASS current-run C1 level 1 kernel compiled and verified");
   }
   stage(verifyNativeAllocation());
   Runtime heap=Runtime.getRuntime();stage("heap maxMiB="+(heap.maxMemory()/1048576)+" committedMiB="+(heap.totalMemory()/1048576)+" usedMiB="+((heap.totalMemory()-heap.freeMemory())/1048576));
   Thread.currentThread().setContextClassLoader(ProsperoLauncher.gameLoader());
   if(ProsperoLauncher.quietGameplayCompilerLog())quietCompilerLog();
   ProsperoLauncher.configureGameLaunch();
   Class<?> main=Class.forName(ProsperoLauncher.gameMain(),false,ProsperoLauncher.gameLoader());Method method=main.getMethod("main",String[].class);
   stage(ProsperoLauncher.launchIdentity());
   stage("ENTER "+ProsperoLauncher.gameMain()+"; selected loader, PS5 gameplay validation pending");
   console.println("Original selected Minecraft Main entry;launcher-selected mode. Credentials are not logged.");
   if(startupObserverEnabled()||ProsperoLauncher.observeSelectedDiagnostics()){
    try{observer=new StartupObserver(console,48,5000);observer.start();}
    catch(Throwable unavailable){console.println("PS5 startup observer unavailable;continuing original Main: "+unavailable);observer=null;}
   }else console.println("PS5 startup observer disabled for performance run;enable ps5.startupObserver explicitly for stack sampling");
   ProsperoSession session=new ProsperoSession(reports.resolve("mc-client/logs"),ProsperoLauncher.selectedShutdownAccessors(),ProsperoLauncher.selected121Fabric());
   ProsperoFailure.record(reports,clientInstance,session.sessionMarker());
   Thread gameThread=Thread.currentThread();
   boolean legacyFrameTiming = ProsperoLauncher.observeLegacy121Frames() && !ProsperoLauncher.warmFabricAudio();
   try(FrameObserver frames=(legacyFrameTiming || ProsperoLauncher.observeFabric263Stalls())
       ?new FrameObserver(gameThread, console, legacyFrameTiming, ProsperoLauncher.selected121Fabric()):null;
       ProsperoExit exit=cleanSystemExit(false)?new ProsperoExit(
     ()->{
      if(ProsperoLauncher.conservativeStartup())startupSample("shutdown");
      session.awaitCleanReturn(gameThread.getContextClassLoader(),2000,ClientStartup25::stage);
     },
     ()->{if(!cleanSystemExit(true))throw new IllegalStateException("Clean exit unavailable");ProsperoFailure.clear(reports);},console,ClientStartup25::stage):null){
    if(exit!=null)stage("PS5_SESSION SYSTEM_EXIT_OBSERVER_REGISTERED");
    if(frames!=null)frames.start();
    if(ProsperoLauncher.conservativeStartup())startupSample("enter");
    try{method.invoke(null,(Object)selectedArguments);}
    finally{if(ProsperoLauncher.conservativeStartup())startupSample("return-or-throw");}
   }
   catch(InvocationTargetException failure){throw failure.getCause();}
   stage("Original Main returned;this alone does not establish menu or gameplay success");
   session.verifyCleanReturn(ProsperoLauncher.runningGameLoader());
   ProsperoFailure.clear(reports);
   normalQuit=true;
   stage("PS5_SESSION CLEAN_QUIT; original SDL/window/renderer/audio shutdown complete; replacing process before library/relaunch");
  }catch(Throwable failure){
   if(clientInstance!=null)try{
    var reason=ProsperoFailure.exception(failure);
    var logged=ProsperoFailure.read(reports);
    if(reason==ProsperoFailure.Reason.UNKNOWN&&logged!=null&&clientInstance.equals(logged.instance()))reason=logged.reason();
    ProsperoFailure.record(reports,clientInstance,reason.name());
   }catch(Throwable ignored){}
   failure.printStackTrace(console);stage("Original startup stopped: "+failure);throw failure;
  }
  finally{if(observer!=null)observer.close();console.flush();System.setOut(previousOut);System.setErr(previousErr);console.close();}
 }
}
