import java.nio.file.*;
import java.util.*;

/** Controller model. Native UI is independent; downloads and authentication use workers. */
public final class ProsperoLauncher {
 static final int FIELD_COUNT=135;
 private static final int SETTINGS_CONTROLS=6,SETTINGS_ROWS=11,SETTINGS_VISIBLE=6;
 private int settingsFirst;
 private boolean physicalEditing=false,desktopDispatch=false;
 private ProsperoWeb web;private boolean webMutating;private int webAddress;private long webStateAt;private String webError="Stopped";private boolean serverWeb;private long serverWebRetry;
 private int feedbackSerial;private String feedbackCue="";
 private void feedback(String cue){feedbackCue=cue;feedbackSerial=feedbackSerial==Integer.MAX_VALUE?1:feedbackSerial+1;cached=null;}
 static final String[] THEMES=ProsperoTheme.NAMES;
 static final String[] BACKGROUNDS={"Gradient","Aurora","Grid","Stars","Waves","Bokeh","Phosphor","Paper","Dots","Vista"};
 interface Menu {boolean show();}
 interface Microphone {void prepare()throws java.io.IOException;}
 private final Microphone microphone;
 private static ProsperoLauncher current;
 private String draftServerVersion;
 private boolean serverConsent;
 private String serverBoot="",serverMessage="";
 private boolean serverPreparing;
 private ProsperoDedicatedServer.Session hosted;
 private final ProsperoAuth auth;private final ProsperoLibrary library;private ProsperoInstall installer;
 private ProsperoFabric fabric;private final ProsperoModrinth modrinth=new ProsperoModrinth();
 private ProsperoModrinth.Local pendingUninstall;private int uninstallReturnRow;private int bindingIndex=8;private int shadowScale=100;private boolean contentInstalled;private String activeContentIcon="";private List<ProsperoModrinth.Local> localContent=List.of();private final Map<String,String> contentIcons=new HashMap<>();
 private int draftLoader=0,contentOffset=0,contentTotal=0;private String contentQuery="";private ProsperoModrinth.Kind contentKind=ProsperoModrinth.Kind.MOD;private List<ProsperoModrinth.Hit> contentHits=List.of();private List<ProsperoModrinth.Selection> contentQueue=List.of();
 private int dropdownKind,dropdownChoice,dropdownReturn,dropdownRow;
 private int selected=0,page=0,tab=0,row=0,generation=0,versionChoice=0,draftIcon=1,key=0,keyboardReturn=1;
 private boolean launchPrepared=false,awaitingTutorial=false;
 private boolean top=false,busy=false,launch=false,lowercase=false,customName=false;private String task="",message="",code="",uri="",draftName="",keyboard="",originalText="";
 private List<ProsperoInstall.Version> versions=List.of();private ProsperoLibrary.Instance detail;
 private int guideReturn=0,guideTab=0,guideSection=0;private boolean guideTop=false;private ProsperoOfflineAccount offlineAccount;private boolean offlineLaunch;private String localLaunchName="";
 private String fabricLoaderVersion="";private String avatar="";private final ProsperoAccountStore accounts;
 private ProsperoAuth.Session session;private Thread worker;private long completed,total,lastProgress;private String[] cached;
 private Path cacheRoot;
 private final ProsperoInstall.Source installSource;
 private Thread migrationWorker;
 private long migrationEpoch, migrationAfter;
 private boolean migrationClosed, migrationFinished;
 private final Set<String> migrationFailed=new HashSet<>();
 private String migratingId="", migrationStatus="";
 private ProsperoInstall.Receipt receipt;private java.net.URLClassLoader loader;
 ProsperoLauncher(ProsperoAuth auth)throws Exception{this(auth,ProsperoStorageRoot.current());}
 private ProsperoLauncher(ProsperoAuth auth,ProsperoStorageRoot.Selection storage)throws Exception{this(auth,storage.root(),null,()->ProsperoMicrophone.enable(true),storage.legacy());message=storage.notice();}
 ProsperoLauncher(ProsperoAuth auth,Path root,ProsperoInstall.Source source)throws Exception{this(auth,root,source,()->ProsperoMicrophone.enable(true));}
 ProsperoLauncher(ProsperoAuth auth,Path root,ProsperoInstall.Source source,Microphone microphone)throws Exception{
  this(auth,root,source,microphone,null);
 }
 ProsperoLauncher(ProsperoAuth auth,Path root,ProsperoInstall.Source source,Microphone microphone,Path legacy)throws Exception{
  this.microphone=Objects.requireNonNull(microphone);this.auth=auth;installSource=source;
  library=new ProsperoLibrary(root,legacy);accounts=new ProsperoAccountStore(root);
  offlineAccount=ProsperoOfflineAccount.load(root,System.currentTimeMillis());
  cacheRoot=root.resolve("cache");
  if(legacy!=null){
   Path original=legacy.resolve("cache");
   ProsperoStorageRoot.noLinks(original);
   if(ProsperoStorageRoot.directory(original)&&!ProsperoMigration.published(original,cacheRoot))cacheRoot=original;
  }
  fabric=new ProsperoFabric(cacheRoot);
  installer=source==null?new ProsperoInstall(cacheRoot):new ProsperoInstall(cacheRoot,source);if(library.settings().showIntro&&!Boolean.getBoolean("ps5.launcher.resume")){page=7;row=1;}if(ProsperoChannel.tempGameTest()&&!localProfileSelected()&&accounts.exists())restoreAccount();}
 static String[] run(Menu menu,ProsperoStorageRoot.Progress progress)throws Exception {
  var storage=ProsperoStorageRoot.current(progress);
  progress.update("Loading instances and settings",0,0);
  var auth=new ProsperoAuth();
  current=new ProsperoLauncher(auth,storage);
  current.migrationClosed=true;
  var reportRoot=System.getProperty("ps5.report.root");
  if(reportRoot!=null)current.lastFailure=ProsperoFailure.read(Path.of(reportRoot));
  String serving=System.getenv("PROSPERO_SERVER_VERSION");
  if(serverBeta()&&serving!=null){
   var release=ProsperoDedicatedServer.release(serving);
   String id=System.getenv("PROSPERO_SERVER_INSTANCE");
   var profile=current.library.selectServer(id==null?serving:id,true);
   if(!profile.version().equals(serving))throw new java.io.IOException("Server instance version does not match the launch request");
   current.tab=3;current.page=16;
   current.focusSelectedServer();
   current.hosted=new ProsperoDedicatedServer.Session(current.serverHome(),release);
   current.hosted.start();
  }
  try{if(!menu.show()){current.cancel();throw new IllegalStateException("Launcher display handoff failed;game not started");}}finally{synchronized(current){current.migrationClosed=true;current.stopWeb();}}
  synchronized(current){if(!current.launch)throw new IllegalStateException("No launch selected");}
  if(current.hosted!=null||!current.serverBoot.isEmpty())return new String[0];
  return current.arguments(null,null);
 }
 static boolean serverBeta(){return "01.000.303".equals(ProsperoBuild.VERSION)||"01.000.304".equals(ProsperoBuild.VERSION)||"01.000.305".equals(ProsperoBuild.VERSION)||"01.000.306".equals(ProsperoBuild.VERSION)||"01.000.307".equals(ProsperoBuild.VERSION)||"01.000.308".equals(ProsperoBuild.VERSION)||"01.000.309".equals(ProsperoBuild.VERSION)||"01.000.310".equals(ProsperoBuild.VERSION)||"01.000.311".equals(ProsperoBuild.VERSION)||"01.000.312".equals(ProsperoBuild.VERSION)||"01.000.313".equals(ProsperoBuild.VERSION)||"01.000.314".equals(ProsperoBuild.VERSION)||"01.000.315".equals(ProsperoBuild.VERSION)||"01.000.316".equals(ProsperoBuild.VERSION)||"01.000.317".equals(ProsperoBuild.VERSION)||("01.000.319".equals(ProsperoBuild.VERSION)||"01.000.320".equals(ProsperoBuild.VERSION)||"01.000.321".equals(ProsperoBuild.VERSION)||"01.000.322".equals(ProsperoBuild.VERSION)||"01.000.323".equals(ProsperoBuild.VERSION)||"01.000.324".equals(ProsperoBuild.VERSION)||"01.000.325".equals(ProsperoBuild.VERSION)||"01.000.326".equals(ProsperoBuild.VERSION)||"01.000.327".equals(ProsperoBuild.VERSION)||"01.000.328".equals(ProsperoBuild.VERSION)||"01.000.329".equals(ProsperoBuild.VERSION)||"01.000.330".equals(ProsperoBuild.VERSION)||"01.000.331".equals(ProsperoBuild.VERSION)||"01.000.332".equals(ProsperoBuild.VERSION)||"01.000.333".equals(ProsperoBuild.VERSION)||"01.000.334".equals(ProsperoBuild.VERSION)||"01.000.335".equals(ProsperoBuild.VERSION)||"01.000.336".equals(ProsperoBuild.VERSION)||"01.000.337".equals(ProsperoBuild.VERSION)||"01.000.338".equals(ProsperoBuild.VERSION)||"01.000.339".equals(ProsperoBuild.VERSION)||"01.000.340".equals(ProsperoBuild.VERSION)||"01.000.341".equals(ProsperoBuild.VERSION)||"01.000.342".equals(ProsperoBuild.VERSION)||"01.000.343".equals(ProsperoBuild.VERSION)||"01.000.344".equals(ProsperoBuild.VERSION)||"01.000.345".equals(ProsperoBuild.VERSION)||"01.000.346".equals(ProsperoBuild.VERSION)||"01.000.347".equals(ProsperoBuild.VERSION)||"01.000.348".equals(ProsperoBuild.VERSION)||"01.000.349".equals(ProsperoBuild.VERSION)||"01.000.350".equals(ProsperoBuild.VERSION)||"01.000.351".equals(ProsperoBuild.VERSION)||"01.000.352".equals(ProsperoBuild.VERSION)||"01.000.353".equals(ProsperoBuild.VERSION)||"01.000.354".equals(ProsperoBuild.VERSION));}
 private boolean serverTabVisible(){return serverBeta()&&(library.settings().serverBeta||hosted!=null||"01.000.303".equals(ProsperoBuild.VERSION));}
 static String selectedInstanceId(){return current.detail.id;}
 private ProsperoFailure.Report lastFailure;
 private static final int STORAGE_PAGE=18;
 private ProsperoLibraryUsage usage;
 private boolean confirmingCleanup;
 private void storageScan(boolean clean){
  var preview=usage;
  usage=null;confirmingCleanup=false;row=0;
  completed=0;total=1;
  message=clean?"Removing unused downloads…":"Measuring storage…";
  runTask("STORAGE",attempt->{
   long removed=clean?preview.clean(library,cacheRoot,()->cancelled(attempt)):0;
   var result=ProsperoLibraryUsage.scan(library,cacheRoot,()->cancelled(attempt));
   synchronized(this){
    if(cancelled(attempt))return;
    usage=result;message=clean?"Removed "+ProsperoLibraryUsage.size(removed)+" of unused downloads.":"";
    if(clean)feedback("success");
    cached=null;
   }
  });
 }
 private void storageInput(int b){
  if((b&0x2000)!=0){
   if(busy){cancel();message="Storage scan stopped.";}
   if(confirmingCleanup){confirmingCleanup=false;row=0;}
   else{usage=null;page=2;row=10;message="";}
   return;
  }
  if(busy)return;
  boolean available=usage!=null&&usage.reclaimable>0;
  if((b&0x90)!=0)row=0;
  if((b&0x60)!=0&&available)row=1;
  if((b&0x4000)==0)return;
  if(row==0){
   if(confirmingCleanup)confirmingCleanup=false;
   else storageScan(false);
  }else if(available){
   if(confirmingCleanup)storageScan(true);
   else{confirmingCleanup=true;row=0;message="";}
  }
 }
 private void settingsInput(int direction,boolean confirm)throws Exception {
  var settings=library.settings();
  switch(row){
   case 0->{if(confirm)dropdown(3,settings.resolution);return;}
   case 1->{if(confirm){dropdown(4,settings.workers-1);return;}settings.workers=Math.clamp(settings.workers+direction,1,6);}
   case 2->settings.reducedMotion=!settings.reducedMotion;
   case 3->{settings.snapshots=!settings.snapshots;versions=List.of();}
   case 4->settings.serverBeta=!settings.serverBeta;
   case 5->settings.showIntro=!settings.showIntro;
   case SETTINGS_CONTROLS->{if(confirm){page=13;row=0;listFirst=0;}return;}
   case 7->{if(confirm)dropdown(8,settings.theme);return;}
   case 8->{if(confirm)dropdown(5,settings.background-1);return;}
   case 9->settings.vibration=!settings.vibration;
   case 10->{if(confirm&&!busy){page=STORAGE_PAGE;storageScan(false);}return;}
   default->{return;}
  }
  library.save();
 }
 static boolean serverHandoff(){return current.hosted!=null||!current.serverBoot.isEmpty();}
 static String serverBoot(){return current.serverBoot;}
 private Path serverHome(){return ProsperoDedicatedServer.home(ProsperoDedicatedServer.base(library.root),library.selectedServer());}
 private static final int SERVER_NEW=80,SERVER_START=81,SERVER_SETTINGS=82,SERVER_ROWS=5;
 private int serverFirst,serverListFocus;
 private void focusServer(int index){
  row=serverListFocus=index;
  serverFirst=Math.max(0,Math.min(serverFirst,Math.max(0,library.serverInstances().size()-SERVER_ROWS)));
  if(index<serverFirst)serverFirst=index;
  if(index>=serverFirst+SERVER_ROWS)serverFirst=index-SERVER_ROWS+1;
 }
 private void focusSelectedServer(){
  focusServer(Math.max(0,library.serverInstances().indexOf(library.selectedServer())));
 }
 private void serverInput(int buttons)throws Exception {
  if(serverPreparing){
   if((buttons&0x2000)!=0){cancel();serverMessage="Server setup cancelled.";}
   return;
  }
  if(hosted!=null){
   if((buttons&0x4000)!=0){
    if(hosted.finished())launch=true;
    else hosted.requestStop();
   }
   return;
  }
  if(serverConsent){
   if((buttons&0x2000)!=0)serverConsent=false;
   else if((buttons&0x4000)!=0){serverConsent=false;prepareServer(true);}
   return;
  }
  if((buttons&0x2000)!=0){selectTab(0);return;}
  var profiles=library.serverInstances();
  if((buttons&0x20)!=0){
   if(row<SERVER_START)row=SERVER_START;
   else if(row==SERVER_START)row=SERVER_SETTINGS;
  }
  if((buttons&0x80)!=0){
   if(row==SERVER_SETTINGS)row=SERVER_START;
   else if(row==SERVER_START)focusServer(Math.min(serverListFocus,profiles.size()-1));
  }
  if((buttons&0x10)!=0){
   if(row==SERVER_SETTINGS)row=SERVER_START;
   else if(row==0)row=SERVER_NEW;
   else if(row>0&&row<SERVER_NEW)focusServer(row-1);
  }
  if((buttons&0x40)!=0){
   if(row==SERVER_START)row=SERVER_SETTINGS;
   else if(row==SERVER_NEW)focusServer(0);
   else if(row<profiles.size()-1)focusServer(row+1);
  }
  if((buttons&0x4000)!=0){
   if(row<profiles.size()){
    focusServer(row);
    if(!profiles.get(row).id().equals(library.selectedServer().id())){
     library.selectServer(profiles.get(row).id(),false);serverMessage="";
    }
    return;
   }
   if(row==SERVER_NEW){dropdown(11,0);return;}
   if(row==SERVER_SETTINGS){openServerSettings();return;}
   if(row!=SERVER_START)return;
   if(busy){serverMessage="Wait for the current launcher task to finish.";return;}
   serverMessage="";
   if(!ProsperoDedicatedServer.accepted(serverHome()))serverConsent=true;
   else prepareServer(false);
  }
 }
 private static final int SERVER_SETTINGS_PAGE=17,SERVER_SETTING_PICKER=12,SERVER_SETTINGS_COLUMN=5;
 private enum ServerSetting {
  NAME("Instance name","",40), MOTD("Server list name","motd",59), SEED("World seed","level-seed",128),
  MODE("Game mode","gamemode","survival","creative","adventure","spectator"),
  DIFFICULTY("Difficulty","difficulty","peaceful","easy","normal","hard"),
  PLAYERS("Max players","max-players",1,20), WHITELIST("Whitelist only","white-list"),
  PVP("PvP","pvp"), VIEW("View distance","view-distance",3,12),
  SIMULATION("Simulation distance","simulation-distance",3,12);
  final String label,key;
  final int textLimit;
  final List<String> options;
  ServerSetting(String label,String key,int textLimit,List<String> options){
   this.label=label;this.key=key;this.textLimit=textLimit;this.options=options;
  }
  ServerSetting(String label,String key,int textLimit){this(label,key,textLimit,List.of());}
  ServerSetting(String label,String key,String... options){this(label,key,0,List.of(options));}
  ServerSetting(String label,String key,int min,int max){
   this(label,key,0,java.util.stream.IntStream.rangeClosed(min,max).mapToObj(Integer::toString).toList());
  }
 }
 private static final ServerSetting[] SERVER_SETTING_ROWS=ServerSetting.values();
 private Map<String,String> consoleServerSettings=Map.of();
 private boolean consoleSeedEditable;
 private boolean serverSettingsOpen(){
  return page==SERVER_SETTINGS_PAGE||(page==6&&keyboardReturn==SERVER_SETTINGS_PAGE)||
      (page==10&&dropdownReturn==SERVER_SETTINGS_PAGE);
 }
 private void openServerSettings()throws java.io.IOException {
  var home=serverHome();
  consoleServerSettings=ProsperoDedicatedServer.settings(home);
  consoleSeedEditable=ProsperoDedicatedServer.canSetSeed(home);
  page=SERVER_SETTINGS_PAGE;row=0;
 }
 private void saveServerSetting(ServerSetting setting,String value)throws Exception {
  if(value.equals(serverSettingValue(setting)))return;
  if(setting==ServerSetting.NAME)library.renameServer(value);
  else{
   ProsperoDedicatedServer.saveSettings(serverHome(),Map.of(setting.key,value));
   consoleServerSettings=new LinkedHashMap<>(consoleServerSettings);
   consoleServerSettings.put(setting.key,value.strip());
  }
  message=setting==ServerSetting.NAME?"Instance renamed.":"Saved. Applies the next time the server starts.";
  feedback("success");
 }
 private String serverSettingValue(ServerSetting setting){
  return setting==ServerSetting.NAME?library.selectedServer().name():consoleServerSettings.get(setting.key);
 }
 private void serverSettingsInput(int buttons)throws Exception {
  if((buttons&0x2000)!=0){page=16;focusSelectedServer();row=SERVER_SETTINGS;return;}
  if((buttons&0x80)!=0&&row>=SERVER_SETTINGS_COLUMN)row-=SERVER_SETTINGS_COLUMN;
  if((buttons&0x20)!=0&&row<SERVER_SETTINGS_COLUMN)row+=SERVER_SETTINGS_COLUMN;
  if((buttons&0x10)!=0&&row%SERVER_SETTINGS_COLUMN>0)row--;
  if((buttons&0x40)!=0&&row%SERVER_SETTINGS_COLUMN<SERVER_SETTINGS_COLUMN-1)row++;
  if((buttons&0x4000)==0)return;
  var setting=SERVER_SETTING_ROWS[row];
  if(setting==ServerSetting.SEED&&!consoleSeedEditable)return;
  String value=serverSettingValue(setting);
  if(setting.textLimit>0){beginName(SERVER_SETTINGS_PAGE);keyboard=value;originalText=value;}
  else if(setting.options.isEmpty())saveServerSetting(setting,Boolean.toString(!Boolean.parseBoolean(value)));
  else dropdown(SERVER_SETTING_PICKER,Math.max(0,setting.options.indexOf(
      Character.isDigit(value.charAt(0))?Integer.toString(Integer.parseInt(value)):value)));
 }
 private static String serverOptionLabel(String value){
  return Character.isLetter(value.charAt(0))?Character.toUpperCase(value.charAt(0))+value.substring(1):value;
 }
 private void prepareServer(boolean consent)throws Exception {
  Path home=serverHome();
  var server=library.selectedServer();
  var release=ProsperoDedicatedServer.release(server.version());
  String boot=server.legacy()?server.version():server.version()+":"+server.id();
  completed=0;total=release.size();serverPreparing=true;
  serverMessage="Checking server files";
  runTask("HOST",attempt->{
   try{
    ProsperoDedicatedServer.prepare(home,release,consent,installSource,(text,done,size)->{
     synchronized(this){if(!cancelled(attempt)){serverMessage=text;completed=done;total=size;cached=null;}}
    },()->cancelled(attempt));
    synchronized(this){if(!cancelled(attempt)){serverBoot=boot;launch=true;cached=null;}}
   }catch(Exception failure){
    synchronized(this){if(!cancelled(attempt))serverMessage=friendly(failure);}
    throw failure;
   }
  });
 }
 static String prepareControlifyKeyboard()throws java.io.IOException{return ProsperoControlifyKeyboard.prepare(selectedWork(),current.detail.version,current.detail.loader,
     Path.of("/app0/assets/java25/ports/prosperocraft-controlify-keyboard.jar"));}
 static String selectedRenderSize(){int[]size=ProsperoLibrary.RESOLUTIONS[current.library.settings().resolution];return size[0]+"x"+size[1];}
 static Path selectedWork(){return current.library.game(current.detail);}
 static String inputExtras(){return ProsperoInput.hint(current.library.settings().inputExtras);}
 private String bindingLabel(int index){
  var settings=library.settings();
  return switch(index){
   case 0->"Restore default controller bindings";
   case 1->"Menu keyboard  :  "+ProsperoInput.KEYBOARD.get(settings.inputExtras[0]);
   case 2,3->(index==2?"Left":"Right")+" touchpad click  :  "+ProsperoInput.label(settings.inputExtras[index-1]);
   case 4,5->(index==4?"Left":"Right")+" touchpad double-click  :  "+ProsperoInput.label(settings.inputExtras[index-1]);
   default->ProsperoInput.ACTIONS[index+2]+"  :  "+ProsperoInput.label(settings.controllerKeys[index+2]);
  };
 }
 private void editBinding()throws Exception{
  var settings=library.settings();
  if(row==0){
   var keys=settings.controllerKeys;var extra=settings.inputExtras;
   settings.controllerKeys=ProsperoInput.DEFAULT.clone();settings.inputExtras=new int[5];
   try{library.save();}catch(Exception failed){settings.controllerKeys=keys;settings.inputExtras=extra;throw failed;}
   message="Default controller bindings restored.";
  }else if(row==1)dropdown(13,settings.inputExtras[0]);
  else{
   bindingIndex=row<6?row-1:row+2;
   int key=(row<6?settings.inputExtras:settings.controllerKeys)[bindingIndex];
   dropdown(7,Math.max(0,ProsperoInput.CODES.indexOf(key)));
  }
 }
 static String controllerBindings(){return ProsperoInput.hint(current.library.settings().controllerKeys);}
 static ClassLoader gameLoader(){return current.loader;}
 static String launchIdentity(){
  var instance=current.detail;
  String identity="PS5_LAUNCH game="+instance.version+" loader="+instance.loader+" window="+current.receipt.window+" development_test="+developmentTest(instance.version,instance.loader);
  if("fabric".equals(instance.loader))identity+=" fabric_loader="+current.fabricLoaderVersion;
  if(conservativeStartup()||("fabric".equals(instance.loader)&&ProsperoFabric.sixWorkerTrial(instance.version)))
   identity+=" processors="+Runtime.getRuntime().availableProcessors()+" worker_cap="+Integer.getInteger("max.bg.threads",5);
  return identity;
 }
 static boolean observeSelectedDiagnostics(){
  var instance=current.detail;
  return observeDiagnostics(instance.version,instance.loader);
 }
 static boolean observeDiagnostics(String version,String loader){
  return (("26.1.2".equals(version)||"1.21.4".equals(version)||"1.21.2".equals(version))&&"fabric".equals(loader)&&Boolean.getBoolean("ps5.world2612Observer"))||
    ("26.3".equals(version)&&Boolean.getBoolean("ps5.save263Observer"))||
    ("26.1".equals(version)&&"fabric".equals(loader)&&Boolean.getBoolean("ps5.fabric261Observer"));
 }
 static boolean selected121(){return current.receipt!=null&&ProsperoVersions.release121(current.receipt.version);}
 static boolean warmFabricAudio(){
  return ProsperoBindings.warmAudioFor(current.detail.version,current.detail.loader);
 }
 static boolean selected121Fabric(){return selected121()&&"fabric".equals(current.detail.loader);}
 static boolean selected121Controlify()throws Exception{
  return selected121Fabric()&&current.modrinth.hasControlify(selectedWork());
 }
 static String[] selectedShutdownAccessors()throws java.io.IOException{return selected121()?Prospero121.shutdownAccessors(current.receipt.version):null;}
 static String gameMain(){return "fabric".equals(current.detail.loader)?ProsperoFabric.MAIN:"net.minecraft.client.main.Main";}
 static ClassLoader runningGameLoader(){return "fabric".equals(current.detail.loader)?Thread.currentThread().getContextClassLoader():gameLoader();}
 static boolean observeLegacy121Frames(){
  if (!"01.000.296".equals(ProsperoBuild.VERSION) && !"01.000.297".equals(ProsperoBuild.VERSION) &&
      !"01.000.298".equals(ProsperoBuild.VERSION) && !"01.000.299".equals(ProsperoBuild.VERSION) &&
      !"01.000.300".equals(ProsperoBuild.VERSION) && !"01.000.301".equals(ProsperoBuild.VERSION) &&
      !"01.000.302".equals(ProsperoBuild.VERSION) && !"01.000.303".equals(ProsperoBuild.VERSION) &&
      !"01.000.304".equals(ProsperoBuild.VERSION)&&!"01.000.305".equals(ProsperoBuild.VERSION)&&!"01.000.306".equals(ProsperoBuild.VERSION)&&!"01.000.307".equals(ProsperoBuild.VERSION)&&!"01.000.308".equals(ProsperoBuild.VERSION)&&!"01.000.309".equals(ProsperoBuild.VERSION)&&!"01.000.310".equals(ProsperoBuild.VERSION)&&!"01.000.311".equals(ProsperoBuild.VERSION)&&!"01.000.312".equals(ProsperoBuild.VERSION)&&!"01.000.313".equals(ProsperoBuild.VERSION)&&!"01.000.314".equals(ProsperoBuild.VERSION)&&!"01.000.315".equals(ProsperoBuild.VERSION)&&!"01.000.316".equals(ProsperoBuild.VERSION)&&!"01.000.317".equals(ProsperoBuild.VERSION)&&!("01.000.319".equals(ProsperoBuild.VERSION)||"01.000.320".equals(ProsperoBuild.VERSION)||"01.000.321".equals(ProsperoBuild.VERSION)||"01.000.322".equals(ProsperoBuild.VERSION)||"01.000.323".equals(ProsperoBuild.VERSION)||"01.000.324".equals(ProsperoBuild.VERSION)||"01.000.325".equals(ProsperoBuild.VERSION)||"01.000.326".equals(ProsperoBuild.VERSION)||"01.000.327".equals(ProsperoBuild.VERSION)||"01.000.328".equals(ProsperoBuild.VERSION)||"01.000.329".equals(ProsperoBuild.VERSION)||"01.000.330".equals(ProsperoBuild.VERSION)||"01.000.331".equals(ProsperoBuild.VERSION)||"01.000.332".equals(ProsperoBuild.VERSION)||"01.000.333".equals(ProsperoBuild.VERSION)||"01.000.334".equals(ProsperoBuild.VERSION)||"01.000.335".equals(ProsperoBuild.VERSION)||"01.000.336".equals(ProsperoBuild.VERSION)||"01.000.337".equals(ProsperoBuild.VERSION)||"01.000.338".equals(ProsperoBuild.VERSION)||"01.000.339".equals(ProsperoBuild.VERSION)||"01.000.340".equals(ProsperoBuild.VERSION)||"01.000.341".equals(ProsperoBuild.VERSION)||"01.000.342".equals(ProsperoBuild.VERSION)||"01.000.343".equals(ProsperoBuild.VERSION)||"01.000.344".equals(ProsperoBuild.VERSION)||"01.000.345".equals(ProsperoBuild.VERSION)||"01.000.346".equals(ProsperoBuild.VERSION)||"01.000.347".equals(ProsperoBuild.VERSION)||"01.000.348".equals(ProsperoBuild.VERSION)||"01.000.349".equals(ProsperoBuild.VERSION)||"01.000.350".equals(ProsperoBuild.VERSION)||"01.000.351".equals(ProsperoBuild.VERSION)||"01.000.352".equals(ProsperoBuild.VERSION)||"01.000.353".equals(ProsperoBuild.VERSION)||"01.000.354".equals(ProsperoBuild.VERSION))) return false;
  return selectedLegacy121();
 }
 static boolean selectedLegacy121(){
  String version = current.detail.version;
  return "1.21".equals(version) || "1.21.1".equals(version);
 }
 static boolean quietGameplayCompilerLog(){
  if (observeLegacy121Frames()) return true;
  return ("01.000.282".equals(ProsperoBuild.VERSION)||"01.000.283".equals(ProsperoBuild.VERSION)
      ||"01.000.284".equals(ProsperoBuild.VERSION)||"01.000.285".equals(ProsperoBuild.VERSION)
        ||"01.000.286".equals(ProsperoBuild.VERSION)||"01.000.287".equals(ProsperoBuild.VERSION)||"01.000.288".equals(ProsperoBuild.VERSION)
        ||"01.000.302".equals(ProsperoBuild.VERSION)||"01.000.303".equals(ProsperoBuild.VERSION)||"01.000.304".equals(ProsperoBuild.VERSION)||"01.000.305".equals(ProsperoBuild.VERSION)||"01.000.306".equals(ProsperoBuild.VERSION)||"01.000.307".equals(ProsperoBuild.VERSION)||"01.000.308".equals(ProsperoBuild.VERSION)||"01.000.309".equals(ProsperoBuild.VERSION)||"01.000.310".equals(ProsperoBuild.VERSION)||"01.000.311".equals(ProsperoBuild.VERSION)||"01.000.312".equals(ProsperoBuild.VERSION)||"01.000.313".equals(ProsperoBuild.VERSION)||"01.000.314".equals(ProsperoBuild.VERSION)||"01.000.315".equals(ProsperoBuild.VERSION)||"01.000.316".equals(ProsperoBuild.VERSION)||"01.000.317".equals(ProsperoBuild.VERSION)||("01.000.319".equals(ProsperoBuild.VERSION)||"01.000.320".equals(ProsperoBuild.VERSION)||"01.000.321".equals(ProsperoBuild.VERSION)||"01.000.322".equals(ProsperoBuild.VERSION)||"01.000.323".equals(ProsperoBuild.VERSION)||"01.000.324".equals(ProsperoBuild.VERSION)||"01.000.325".equals(ProsperoBuild.VERSION)||"01.000.326".equals(ProsperoBuild.VERSION)||"01.000.327".equals(ProsperoBuild.VERSION)||"01.000.328".equals(ProsperoBuild.VERSION)||"01.000.329".equals(ProsperoBuild.VERSION)||"01.000.330".equals(ProsperoBuild.VERSION)||"01.000.331".equals(ProsperoBuild.VERSION)||"01.000.332".equals(ProsperoBuild.VERSION)||"01.000.333".equals(ProsperoBuild.VERSION)||"01.000.334".equals(ProsperoBuild.VERSION)||"01.000.335".equals(ProsperoBuild.VERSION)||"01.000.336".equals(ProsperoBuild.VERSION)||"01.000.337".equals(ProsperoBuild.VERSION)||"01.000.338".equals(ProsperoBuild.VERSION)||"01.000.339".equals(ProsperoBuild.VERSION)||"01.000.340".equals(ProsperoBuild.VERSION)||"01.000.341".equals(ProsperoBuild.VERSION)||"01.000.342".equals(ProsperoBuild.VERSION)||"01.000.343".equals(ProsperoBuild.VERSION)||"01.000.344".equals(ProsperoBuild.VERSION)||"01.000.345".equals(ProsperoBuild.VERSION)||"01.000.346".equals(ProsperoBuild.VERSION)||"01.000.347".equals(ProsperoBuild.VERSION)||"01.000.348".equals(ProsperoBuild.VERSION)||"01.000.349".equals(ProsperoBuild.VERSION)||"01.000.350".equals(ProsperoBuild.VERSION)||"01.000.351".equals(ProsperoBuild.VERSION)||"01.000.352".equals(ProsperoBuild.VERSION)||"01.000.353".equals(ProsperoBuild.VERSION)||"01.000.354".equals(ProsperoBuild.VERSION)))
      &&"26.3".equals(current.detail.version)&&"fabric".equals(current.detail.loader);
 }
 static boolean observeFabric263Stalls(){
  return !observeLegacy121Frames() && quietGameplayCompilerLog() && !"01.000.282".equals(ProsperoBuild.VERSION);
 }
 static boolean conservativeStartup(){
  return "01.000.349".equals(ProsperoBuild.VERSION)&&"1.21.11".equals(current.detail.version);
 }
 static void configureGameLaunch(){
  if("fabric".equals(current.detail.loader))ProsperoFabric.configure(current.loader,current.cacheRoot.resolve("versions/"+current.detail.version+"/client.jar"),current.detail.version);
  // Apply after the Fabric override, before either game entry point initializes.
  if(conservativeStartup())System.setProperty("max.bg.threads","3");
 }
 static boolean residentJnaPath(String path){
  return path.endsWith("/jna-5.19.1.jar")||path.endsWith("/jna-5.19.1-mojang.jar");
 }
 static boolean selectedResidentJna(){return current.receipt!=null&&(selected121()||current.receipt.classpath.stream().anyMatch(ProsperoLauncher::residentJnaPath));}
 static boolean verifySelected()throws Exception{current.installer.verify(current.receipt);return true;}
 public static String[] nativeTick(int buttons){return current.tick(buttons);}
 synchronized void cancel(){generation++;code="";uri="";if(worker!=null&&worker.isAlive()){worker.interrupt();busy=true;task="STOPPING";}else{busy=false;task="";}cached=null;}
 private void runTask(String kind,Job job){if(busy){message="A task is running. Circle cancels it.";return;}busy=true;task=kind;migrationEpoch++;int attempt=++generation;worker=new Thread(()->{try{job.run(attempt);}catch(Exception failure){synchronized(this){if(generation==attempt){message=failure instanceof ProsperoAuth.Failure?failure.getMessage():friendly(failure);feedback("error");System.err.println("PS5_LAUNCHER task="+kind+" result=FAILED storageCode="+(failure instanceof java.io.IOException io?ProsperoStorage.code(io):"NONE"));}}}finally{synchronized(this){if(generation==attempt||worker==Thread.currentThread()){busy=false;task="";if(kind.equals("HOST"))serverPreparing=false;code="";uri="";cached=null;}}}},"ProsperoCraft "+kind);worker.setDaemon(true);worker.start();}
 interface Job{void run(int attempt)throws Exception;}
 private static String friendly(Exception error){
  var reason=ProsperoFailure.exception(error);
  if(reason!=ProsperoFailure.Reason.UNKNOWN&&reason!=ProsperoFailure.Reason.SPACE)return reason.title+". "+reason.action;
  if(error instanceof java.io.IOException io&&java.util.Set.of("ENOSPC","QUOTA").contains(ProsperoStorage.code(io)))return "App storage is full. Free space in this app, or refresh the loader metadata and relaunch to apply its storage request.";if(error instanceof IllegalArgumentException)return "Use1-40 letters, numbers, spaces or ._()!+-";if(error instanceof java.io.IOException)return error.getMessage()==null?"Storage or download error. Retry when ready.":error.getMessage();return "This action could not finish. Your worlds are kept. Try again.";}
 private synchronized boolean cancelled(int attempt){return attempt!=generation;}
 private String defaultName(String version){String base=(draftLoader==1?"Fabric ":"Vanilla ")+version;if(base.length()>34)base=base.substring(0,34);String name=base;int n=2;var existing=library.instances().stream().map(i->i.name).toList();while(existing.contains(name))name=base+" ("+(n++)+")";return name;}
 private void catalog(){message="Getting available Minecraft versions";runTask("CATALOG",attempt->{var result=installer.catalog(library.settings().snapshots,()->cancelled(attempt));synchronized(this){if(!cancelled(attempt)){versions=result;versionChoice=0;if(draftName.isEmpty()&&!versions.isEmpty())draftName=defaultName(versions.get(0).id());message="Choose a version, name and icon.";cached=null;}}});}
 private ProsperoAuth.View accountView(int attempt){return new ProsperoAuth.View(){public void stage(String text){synchronized(ProsperoLauncher.this){if(!cancelled(attempt)){message=text;cached=null;}}}public void code(String value,String address){synchronized(ProsperoLauncher.this){if(!cancelled(attempt)){code=value;uri=address;cached=null;}}}};}
 private void acceptAccount(ProsperoAuth.Session result,int attempt)throws Exception {acceptAccount(result,attempt,true);}
 private void acceptAccount(ProsperoAuth.Session result,int attempt,boolean interactive)throws Exception {
  synchronized(this){if(cancelled(attempt))return;if(interactive&&localProfileSelected())library.localProfile(library.settings().localPlayer,false);session=result;avatar="";if(interactive&&page!=7)selectTab(0);code="";uri="";message="Connected. Owned Minecraft Java is ready to play.";feedback("success");cached=null;try{accounts.save(auth.refreshCredential(result));}catch(Exception storage){message="Connected. Account could not be saved on this console.";}}
  String face="";try{face=ProsperoAvatar.fetch(auth.skin(result));if(face.isEmpty()&&auth.skin(result).isEmpty())face=ProsperoAvatar.defaultFace(library.root,result.id);}catch(Exception unavailable){}
  synchronized(this){if(!cancelled(attempt)&&session==result){avatar=face;cached=null;}}
 }
 private boolean localProfileSelected(){return ProsperoChannel.tempGameTest()&&library.settings().localProfile;}
 private void editLocalProfile(){
  keyboardReturn=3;page=6;keyboard=library.settings().localPlayer;originalText=keyboard;key=0;
 }
 private void chooseLocalProfile()throws Exception {
  if(library.settings().localPlayer.isEmpty()){editLocalProfile();return;}
  library.localProfile(library.settings().localPlayer,true);
  message="Offline profile selected. Singleplayer and offline-mode servers are available.";
 }
 private void microsoftAccount()throws Exception {
  if(localProfileSelected()){
   if(session==null||!session.valid(System.currentTimeMillis())){signIn();return;}
   library.localProfile(library.settings().localPlayer,false);
   message="Microsoft account selected.";return;
  }
  if(session==null){signIn();return;}
  cancel();session=null;avatar="";accounts.clear();message="Signed out. Saved account removed from this console.";
 }
 private void restoreAccount(){runTask("ACCOUNT",attempt->{String refresh;try{refresh=accounts.load();}catch(ProsperoAccountStore.SignInRequired changedApp){synchronized(this){if(!cancelled(attempt)){message=changedApp.getMessage();cached=null;}}return;}if(refresh.isEmpty())return;try{acceptAccount(auth.resume(refresh,accountView(attempt),()->cancelled(attempt)),attempt,false);}catch(ProsperoAuth.Failure failure){if(failure.code.equals("DECLINED")||failure.code.equals("REGISTRATION"))accounts.clear();throw failure;}});}
 private void signIn(){if(busy)return;message="Connecting to Microsoft";runTask("AUTH",attempt->acceptAccount(auth.signIn(accountView(attempt),()->cancelled(attempt)),attempt));}

 private void install(boolean play){if(detail==null||busy)return;var instance=detail;message="Preparing "+instance.version;completed=0;total=1;runTask("DOWNLOAD",attempt->{
  ProsperoInstall.Version version=versions.stream().filter(v->v.id().equals(instance.version)).findFirst().orElse(null);
  if(version==null)version=installer.catalog(true,()->cancelled(attempt)).stream().filter(v->v.id().equals(instance.version)).findFirst().orElseThrow(()->new java.io.IOException("This version is not in the publisher catalog"));
  var installed=installer.install(version,library.settings().workers,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){completed=done;total=size;long now=System.currentTimeMillis();if(now-lastProgress>100||done==size){message=text;lastProgress=now;cached=null;}}}},()->cancelled(attempt));
  if("fabric".equals(instance.loader))fabric.install(instance.version,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;cached=null;}}},()->cancelled(attempt));
  installDefaultContent(instance,attempt);
  if(play)repairDependencies(instance,attempt,false);
  synchronized(this){if(!cancelled(attempt)){library.ready(instance,true);if(session!=null&&avatar.isEmpty()&&auth.skin(session).isEmpty())try{avatar=ProsperoAvatar.defaultFace(library.root,session.id);}catch(Exception ignored){}message="Download complete. Ready for your next world.";feedback("success");if(play)prepareLaunch(instance,installed);cached=null;}}
 });}
 private ProsperoInstall.Progress refreshProgress(int attempt){return (text,done,size)->{synchronized(this){if(!cancelled(attempt)){task="REFRESH";message=text;completed=done;total=size;cached=null;}}};}
 private void ensureFabricCache(ProsperoLibrary.Instance instance,int attempt,boolean offline)throws Exception {
  if(!"fabric".equals(instance.loader))return;
  try{fabric.verify(fabric.read(instance.version));}catch(java.io.IOException|RuntimeException invalid){
   ProsperoInstall.active(()->cancelled(attempt));if(offline)throw new java.io.IOException("Fabric cache needs repair. Connect online and select Repair download.");
   fabric.install(instance.version,refreshProgress(attempt),()->cancelled(attempt));
  }
 }
 private void refreshCache(){if(detail==null||busy)return;var instance=detail;completed=0;total=1;
  runTask("REFRESH",attempt->{var installed=installer.refresh(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),false);
   ensureFabricCache(instance,attempt,false);
   synchronized(this){if(!cancelled(attempt)){library.ready(instance,true);message="Launch cache refreshed. Worlds and mods kept.";feedback("success");cached=null;}}
  });
 }
 private void duplicateInstance(){
  if(detail==null||busy)return;var original=detail;
  runTask("DUPLICATE",attempt->{var copy=library.duplicate(original,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}},()->cancelled(attempt));
   synchronized(this){if(!cancelled(attempt)){detail=copy;selected=library.instances().indexOf(copy);page=4;row=0;top=false;message="Created "+copy.name;feedback("success");cached=null;}}
  });
 }
 private void installDefaultContent(ProsperoLibrary.Instance instance,int attempt)throws Exception {
  if(ProsperoVersions.java17(instance.version)||!instance.defaultContentPending||ProsperoModrinth.defaultMods(instance.loader).isEmpty())return;
  try(var checker=fabric.dependencies(instance.version)){
   modrinth.installDefaults(library.game(instance),instance.version,instance.loader,checker,(text,done,size)->{
    synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}
   },()->cancelled(attempt));
  }
  ProsperoInstall.active(()->cancelled(attempt));library.defaultContentInstalled(instance);
 }
 private void repairDependencies(ProsperoLibrary.Instance instance,int attempt,boolean offline)throws Exception {
  if(!"fabric".equals(instance.loader))return;
  var game=library.game(instance);
  ProsperoDependencies.verifyGraphics(modrinth.local(game,ProsperoModrinth.Kind.MOD).stream().filter(file->!file.disabled()).map(file->game.resolve("mods").resolve(file.filename())).toList(),ProsperoVersions.java17(instance.version)||ProsperoGraphics.zink(instance.version,instance.loader),instance.version);
  try(var checker=fabric.dependencies(instance.version)){modrinth.repair(library.game(instance),instance.version,instance.loader,checker,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}},()->cancelled(attempt),offline);}
 }
 private void prepareLaunch(ProsperoLibrary.Instance instance,ProsperoInstall.Receipt installed)throws Exception {prepareLaunch(instance,installed,false);}
 private void prepareLaunch(ProsperoLibrary.Instance instance,ProsperoInstall.Receipt installed,boolean offline)throws Exception {
  if(offline&&(!ProsperoChannel.offline()||offlineAccount==null||!offlineAccount.valid(System.currentTimeMillis())))throw new java.io.IOException("Offline profile expired. Verify your account again on your computer.");
  if(ProsperoChannel.tempGameTest()&&!offline&&!localProfileSelected()&&(session==null||!session.valid(System.currentTimeMillis())))throw new java.io.IOException("Sign in with an owning Microsoft account before playing the full game.");
  if(installed.javaMajor>Runtime.version().feature())throw new java.io.IOException("This instance requires Java "+installed.javaMajor+"; this app includes Java "+Runtime.version().feature());
  boolean java17=ProsperoVersions.java17(instance.version);
  if(!launchable(instance.version,instance.loader)||!java17&&!("SDL".equals(installed.window)||(ProsperoGraphics.glfw(instance.version)&&"GLFW".equals(installed.window)))){message="Coming soon for this version. Downloads are kept.";return;}

  if("fabric".equals(instance.loader)){var work=library.game(instance);ProsperoDependencies.prepareJavaCompatibility(modrinth.local(work,ProsperoModrinth.Kind.MOD).stream().filter(file->!file.disabled()).map(file->work.resolve("mods").resolve(file.filename())).toList(),work,instance.version);}
  if (ProsperoControlifyGuidePreset.applies(instance.version, instance.loader)) {
   Path work = library.game(instance);
   if (modrinth.hasControlify(work)) {
    try { ProsperoControlifyGuidePreset.prepare(work); }
    catch (java.io.IOException failure) { System.err.println("Controlify screen guide preset could not be saved."); }
   }
  }
  microphone.prepare(); // Automatic system input; physical controller/system mute remains authoritative.
  installer.verify(installed);receipt=installed;if(java17)ProsperoJava17.binding(installed);loader=java17?null:installer.loader(installed);if("fabric".equals(instance.loader)){var f=fabric.read(instance.version);if(java17)fabric.verify(f);else loader=fabric.loader(f,loader);fabricLoaderVersion=f.loader;}detail=instance;offlineLaunch=offline;localLaunchName=localProfileSelected()?library.settings().localPlayer:"";launchPrepared=true;launch=!awaitingTutorial;message="Starting "+instance.name;
 }
 static boolean supported(String version){return ProsperoVersions.java17(version)||"26.2".equals(version)||"26.3".equals(version)||ProsperoVersions.release264(version)||snapshot(version)||Prospero121.supported(version,"vanilla");}
 static boolean supported(String version,String loader){
  if(ProsperoVersions.release264(version))return "vanilla".equals(loader)||"fabric".equals(loader);
  if(ProsperoVersions.java17(version))return "vanilla".equals(loader)||("fabric".equals(loader)&&ProsperoFabric.java17Supported(version));
  return ProsperoVersions.release121(version)?Prospero121.supported(version,loader):supported(version);}
 static boolean experimental(String version,String loader){
  if(ProsperoVersions.release264(version))return "fabric".equals(loader);
  if(ProsperoVersions.java17(version))return "fabric".equals(loader)?ProsperoFabric.java17Supported(version):"vanilla".equals(loader)&&!"1.20.1".equals(version);
  return Prospero121.experimental(version,loader);
 }
 private String releaseBadge(String version){
  return experimental(version,draftLoader==1&&(!ProsperoVersions.java17(version)||ProsperoFabric.java17Supported(version))?"fabric":"vanilla")?"  [Experimental]":"";
 }
 static String java17Launch(String[] args)throws Exception{
  if(current.receipt==null||!ProsperoVersions.java17(current.receipt.version))return null;
  String version=current.receipt.version;
  if(!supported(version,current.detail.loader))throw new java.io.IOException("Unsupported Java 17 loader");
  List<String> libraries="fabric".equals(current.detail.loader)?current.fabric.java17Libraries(version):List.of();
  if(!libraries.isEmpty())ProsperoFabric.prepareJava17Cache(current.library.game(current.detail),version);
  Path launch=Path.of("/download0/prospero-java17.launch");
  ProsperoJava17.saveHeap(launch.resolveSibling("prospero-java17.heap"),current.library.settings().java17Memory);
  return ProsperoJava17.prepare(launch,current.cacheRoot,current.receipt,args,libraries);
 }
 static boolean developmentTest(String version,String loader){
  if(ProsperoVersions.java17(version))return false;
  return ProsperoGraphics.zink(version,loader)&&!Prospero121.supported(version,loader);}
 static boolean launchable(String version,String loader){return supported(version,loader)||developmentTest(version,loader);}
 private boolean draftJava17(){return !versions.isEmpty()&&ProsperoVersions.java17(versions.get(versionChoice).id());}
 private void selectVanilla17(){if(draftJava17()&&!ProsperoFabric.java17Supported(versions.get(versionChoice).id()))draftLoader=0;}
 private boolean draftSupported(String version){
  // Unavailable Fabric versions switch the draft back to Vanilla.
  return launchable(version,draftLoader==1&&(!ProsperoVersions.java17(version)||ProsperoFabric.java17Supported(version))?"fabric":"vanilla");
 }
 private List<String> loaderChoices(){
  if(!draftJava17())return List.of("Vanilla",fabricLabel(),"NeoForge  [Coming soon]");
  String soon="  [Coming soon]";
  String version=versions.get(versionChoice).id();
  return List.of(experimental(version,"vanilla")?"Vanilla  [Experimental]":"Vanilla",
                 ProsperoFabric.java17Supported(version)?fabricLabel():"Fabric"+soon,"NeoForge"+soon,"Forge"+soon);
 }
 private String fabricLabel(){
  return !versions.isEmpty()&&experimental(versions.get(versionChoice).id(),"fabric")?"Fabric  [Experimental]":"Fabric";
 }
 static boolean selectedZink(){return current.receipt!=null&&ProsperoGraphics.zink(current.receipt.version,current.detail.loader);}
 static boolean configureSelectedSodiumLwjglTest(){return current.receipt!=null&&ProsperoGraphics.configureSodiumLwjglTest(current.receipt.version,current.detail.loader);}
 static boolean selectedGlfw(){return current.receipt!=null&&ProsperoGraphics.glfw(current.receipt.version)&&"GLFW".equals(current.receipt.window);}
 static boolean snapshot(String version){return java.util.Set.of("26.4-snapshot-1","26.4-snapshot-2","26.4-snapshot-3","26.4-snapshot-4","26.4-snapshot-5","26.4-snapshot-6").contains(version==null?"":version);}
 private void play(){if(detail==null||busy)return;if(!launchable(detail.version,detail.loader)){message="26.2".equals(detail.version)&&"fabric".equals(detail.loader)?"Fabric for Minecraft 26.2 is coming soon. Your downloads and worlds are kept.":ProsperoGraphics.release261(detail.version)?"26.1 Zink development testing is unavailable in this build. Downloads and worlds are kept.":"Coming soon for this version. Downloads and worlds are kept.";feedback("error");return;}if(ProsperoChannel.tempGameTest()&&!localProfileSelected()&&(session==null||!session.valid(System.currentTimeMillis()))){page=3;tab=2;top=false;row=0;signIn();return;}awaitingTutorial=ProsperoChannel.tempGameTest()&&library.settings().showControls;if(awaitingTutorial){page=11;row=1;top=false;launchPrepared=false;}if(!detail.ready){install(true);return;}var instance=detail;runTask("VERIFY",attempt->{var installed=installer.ensure(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),false);ensureFabricCache(instance,attempt,false);synchronized(this){if(!cancelled(attempt)){task="VERIFY";completed=0;total=1;cached=null;}}installDefaultContent(instance,attempt);repairDependencies(instance,attempt,false);synchronized(this){if(!cancelled(attempt))prepareLaunch(instance,installed);}});}
 private void playOffline(){
  if(detail==null||busy)return;
  if(!ProsperoChannel.offline()){message="This is the Demo branch.";return;}
  offlineAccount=ProsperoOfflineAccount.load(library.root,System.currentTimeMillis());
  if(offlineAccount==null){message="A verified offline profile is required. Export it from your computer.";return;}
  if(!launchable(detail.version,detail.loader)||!detail.ready){message="Download a supported instance before playing offline.";return;}
  var instance=detail;runTask("VERIFY",attempt->{var installed=installer.ensure(instance.version,library.settings().workers,refreshProgress(attempt),()->cancelled(attempt),true);ensureFabricCache(instance,attempt,true);synchronized(this){if(!cancelled(attempt)){task="VERIFY";completed=0;total=1;cached=null;}}repairDependencies(instance,attempt,true);synchronized(this){if(!cancelled(attempt))prepareLaunch(instance,installed,true);}});
 }
 static int keyboardMove(int selected,int direction){
  if(selected<0||selected>=45)throw new IllegalArgumentException("Invalid keyboard selection");
  int row=selected/10,col=selected%10;
  if(direction==1||direction==-1){int count=row==4?5:10;return row*10+Math.floorMod(col+direction,count);}
  if(direction==-10)return row==4?31+2*col:row==0?40+col/2:selected-10;
  if(direction==10)return row==3?40+col/2:row==4?1+2*col:selected+10;
  throw new IllegalArgumentException("Invalid keyboard direction");
 }
 private void beginName(int back){keyboardReturn=back;page=6;keyboard=back==12?(contentInstalled?installedQuery:contentQuery):back==5?detail.name:draftName;originalText=keyboard;key=0;}
 private void beginServerName(String name){beginName(16);keyboard=name;originalText=name;}
 private int keyboardLimit(){
  return keyboardReturn==SERVER_SETTINGS_PAGE?SERVER_SETTING_ROWS[row].textLimit:keyboardReturn==3?16:40;
 }
 private void keyboard(int buttons)throws Exception {
  if((buttons&0x80)!=0)key=keyboardMove(key,-1);if((buttons&0x20)!=0)key=keyboardMove(key,1);
  if((buttons&0x10)!=0)key=keyboardMove(key,-10);if((buttons&0x40)!=0)key=keyboardMove(key,10);
  if((buttons&0x4000)!=0&&key>=40){int[]actions={0x1000,0x200,0x100,0x2000,0x8000};buttons=(buttons&~0x4000)|actions[key-40];}

  final String chars=lowercase?"1234567890qwertyuiopasdfghjkl_zxcvbnm .-":"1234567890QWERTYUIOPASDFGHJKL_ZXCVBNM .-";
  if((buttons&0x100)!=0)lowercase=!lowercase;
  if((buttons&0x200)!=0&&keyboard.length()<keyboardLimit())keyboard+=" ";
  if((buttons&0x8)!=0)keyboard="";

  if((buttons&0x4000)!=0&&keyboard.length()<keyboardLimit())keyboard+=chars.charAt(key);
  if((buttons&0x1000)!=0&&!keyboard.isEmpty())keyboard=keyboard.substring(0,keyboard.length()-1);
  if((buttons&0x8000)!=0){if(keyboardReturn==3){library.localProfile(keyboard,true);message="Offline profile saved. You can download and play without Microsoft sign-in.";}else if(keyboardReturn==12){if(contentInstalled){installedQuery=keyboard.strip();filterInstalled(0);}else{contentQuery=keyboard.strip();contentTotal=0;contentOffset=0;contentHits=List.of();hitStart=0;browse();}}else if(keyboardReturn==5)library.rename(detail,keyboard);else if(keyboardReturn==16){
   library.addServer(keyboard,draftServerVersion);
   serverMessage="Server instance created.";focusSelectedServer();
  }else if(keyboardReturn==SERVER_SETTINGS_PAGE){
   saveServerSetting(SERVER_SETTING_ROWS[row],keyboard);
  }else{draftName=ProsperoLibrary.clean(keyboard);customName=true;}page=keyboardReturn;}
  if((buttons&0x2000)!=0){keyboard=originalText;page=keyboardReturn;}
 }
 private void openWeb()throws Exception {
  if(busy||webMutating)throw new java.io.IOException("Wait for the current operation before opening local management");
  stopWeb();page=15;webAddress=0;webError="Starting";
  try{final String selectedInstance=detail.id;web=new ProsperoWeb(library,new ProsperoWeb.Owner(){
   public String selectedInstance(){return selectedInstance;}
   public Object snapshot(){synchronized(ProsperoLauncher.this){return Map.of("instances",library.instances().stream().map(i->Map.of("id",i.id,"name",i.name,"version",i.version,"loader",i.loader,"icon",i.icon)).toList(),"theme",ProsperoTheme.web(library.settings().theme));}}
   public void begin()throws Exception{synchronized(ProsperoLauncher.this){if(page!=15||busy||launch||webMutating)throw new ProsperoWeb.Refused(409,"Instance content is locked by the launcher or game");webMutating=true;cached=null;}}
   public void end(boolean changed){synchronized(ProsperoLauncher.this){webMutating=false;if(changed){localContent=List.of();message="Browser content updated. Reopen Installed to refresh.";}cached=null;}}
  },Integer.getInteger("ps5.launcher.web.port",8092));}catch(java.io.IOException unavailable){webError="Unavailable: port binding failed. Close and reopen to retry.";}
  cached=null;
 }
 private void stopWeb(){if(web!=null){web.close();web=null;}serverWeb=false;cached=null;}
 private boolean serverWebScope(){return serverTabVisible()&&(page==16||(page==10&&dropdownReturn==16)||(page==6&&keyboardReturn==16)||serverSettingsOpen());}
 /** Servers-tab browser control: same bounded service and pairing, server routes only, no content mutation. */
 private void serverWebLifecycle(){
  boolean scope=serverWebScope();
  if(web!=null&&(serverWeb?!scope:page!=15)){stopWeb();serverWebRetry=0;}
  if(!scope){if(web==null)serverWebRetry=0;return;}
  if(web!=null||System.currentTimeMillis()<serverWebRetry)return;
  webAddress=0;webError="Starting";serverWebRetry=System.currentTimeMillis()+5000;
  try{web=new ProsperoWeb(library,new ProsperoWeb.Owner(){
   public Object snapshot(){synchronized(ProsperoLauncher.this){return Map.of("instances",List.of(),"mode","server","theme",ProsperoTheme.web(library.settings().theme));}}
   public void begin()throws Exception{throw new ProsperoWeb.Refused(409,"Instance content is managed from Instance settings on your PS5");}
   public void end(boolean changed){}
   public Object server(){synchronized(ProsperoLauncher.this){return serverSnapshot();}}
   public void serverAction(String action,String version,boolean acceptEula)throws Exception{synchronized(ProsperoLauncher.this){remoteServer(action,version,acceptEula);}}
   public void serverRequest(String action,String body)throws Exception{synchronized(ProsperoLauncher.this){remoteServerRequest(action,body);}}
  },Integer.getInteger("ps5.launcher.web.port",8092));serverWeb=true;}
  catch(java.io.IOException unavailable){webError="Browser control unavailable: port in use";}
  cached=null;
 }
 private Map<String,Object> serverSnapshot(){
  var profile=library.selectedServer();
  var release=ProsperoDedicatedServer.RELEASES.stream().filter(r->r.version().equals(profile.version())).findFirst().orElseThrow();Path home=serverHome();
  String state=serverPreparing?"PREPARING":hosted!=null?hosted.status.name():"SELECT";
  var result=new LinkedHashMap<String,Object>();
  result.put("instance",profile.id());
  result.put("name",profile.name());
  result.put("instances",library.serverInstances().stream()
      .map(item->Map.of("id",item.id(),"name",item.name(),"version",item.version())).toList());
  result.put("instancesEditable",page==16&&hosted==null&&!serverPreparing&&!serverConsent);
  result.put("settingsOnConsole",serverSettingsOpen());
  result.put("state",state);result.put("version",release.version());
  result.put("versions",ProsperoDedicatedServer.RELEASES.stream().map(ProsperoDedicatedServer.Release::version).toList());
  result.put("address",hosted==null?"":hosted.address());
  result.put("world",Files.isRegularFile(home.resolve("world").resolve("level.dat"),LinkOption.NOFOLLOW_LINKS)?"Existing world":"New world");
  try{result.put("eula",ProsperoDedicatedServer.accepted(home));}catch(java.io.IOException unreadable){result.put("eula",false);}
  result.put("download",Files.isRegularFile(home.resolve("server.jar"),LinkOption.NOFOLLOW_LINKS)?"Stored locally":Math.round(release.size()/1048576.0)+" MB download");
  result.put("message",serverMessage);
  result.put("progress",serverPreparing&&total>0?Math.min(1000,completed*1000/total):0);
  result.put("players",hosted==null?List.of():hosted.players());
  result.put("maxPlayers",hosted==null?0:hosted.maxPlayers());
  result.put("uptime",hosted==null?0:hosted.uptimeSeconds());
  result.put("console",hosted==null?List.of():hosted.console());
  result.put("consoleSerial",hosted==null?0:hosted.consoleSerial());
  try{result.put("settings",ProsperoDedicatedServer.settings(home));}catch(java.io.IOException unreadable){result.put("settings",Map.of());}
  result.put("seedEditable",ProsperoDedicatedServer.canSetSeed(home));
  result.put("settingsEditable",!serverSettingsOpen()&&!serverPreparing&&(hosted==null||hosted.finished()));
  return result;
 }
 private void remoteServerRequest(String action,String body)throws Exception {
  try{
   if(action.equals("command")){
    if(hosted==null)throw new ProsperoWeb.Refused(409,"Commands are available while the server is online");
    hosted.command(body);
   }else if(Set.of("create-instance","select-instance","rename-instance").contains(action)){
    if(page!=16||serverPreparing||serverConsent||hosted!=null)throw new ProsperoWeb.Refused(409,"Finish the current server action first");
    var fields=serverFields(body);
    switch(action){
     case "create-instance"->library.addServer(fields.get("name"),fields.get("version"));
     case "select-instance"->library.selectServer(fields.get("id"),false);
     case "rename-instance"->{checkServerInstance(fields.get("id"));library.renameServer(fields.get("name"));}
    }
    focusSelectedServer();serverMessage="";
   }else if(action.equals("settings")){
    if(serverSettingsOpen())throw new ProsperoWeb.Refused(409,"Server settings are open on your PS5");
    if(serverPreparing||(hosted!=null&&!hosted.finished()))throw new ProsperoWeb.Refused(409,"Stop the server before changing its settings");
    var changes=serverFields(body);
    String instance=changes.remove("instance"),version=changes.remove("version");
    if(instance!=null)checkServerInstance(instance);
    if(version!=null&&!library.selectedServer().version().equals(version))
     throw new ProsperoWeb.Refused(409,"Server version changed. Check the settings and try again.");
    ProsperoDedicatedServer.saveSettings(serverHome(),changes);
    serverMessage="Server settings saved. They apply the next time the server starts.";
   }else throw new ProsperoWeb.Refused(404,"Unknown server action");
  }catch(ProsperoWeb.Refused refused){throw refused;}
  catch(com.google.gson.JsonParseException invalid){throw new ProsperoWeb.Refused(400,"Invalid settings");}
  catch(IllegalArgumentException rejected){throw new ProsperoWeb.Refused(400,rejected.getMessage());}
  catch(IllegalStateException rejected){throw new ProsperoWeb.Refused(409,rejected.getMessage());}
  catch(java.io.IOException failed){throw new ProsperoWeb.Refused(500,"Server settings could not be saved. Check storage and retry.");}
  cached=null;
 }
 private static Map<String,String> serverFields(String body)throws ProsperoWeb.Refused {
  var fields=new LinkedHashMap<String,String>();
  var json=com.google.gson.JsonParser.parseString(body);
  if(!json.isJsonObject())throw new ProsperoWeb.Refused(400,"Invalid settings");
  for(var e:json.getAsJsonObject().entrySet()){
   if(!e.getValue().isJsonPrimitive())throw new ProsperoWeb.Refused(400,"Invalid settings");
   fields.put(e.getKey(),e.getValue().getAsString());
  }
  return fields;
 }
 private void checkServerInstance(String id)throws ProsperoWeb.Refused {
  if(!library.selectedServer().id().equals(id))
   throw new ProsperoWeb.Refused(409,"Server instance changed. Check the settings and try again.");
 }
 static String uptime(long seconds){long h=seconds/3600,m=seconds%3600/60;return h>0?h+"h "+m+"m":m>0?m+"m":"under a minute";}
 private void remoteServer(String action,String version,boolean acceptEula)throws Exception {
  if(launch||serverPreparing&&!action.equals("cancel"))throw new ProsperoWeb.Refused(409,"Server transition in progress");
  switch(action){
   case "restart"->{
    if(page!=16||busy||hosted==null||hosted.status!=ProsperoDedicatedServer.Session.Status.STOPPED)
     throw new ProsperoWeb.Refused(409,"Wait for the server to save and stop before restarting");
    checkServerInstance(version);
    if(!ProsperoDedicatedServer.accepted(serverHome()))throw new ProsperoWeb.Refused(409,"Return to the launcher to review the Minecraft EULA");
    prepareServer(false);
   }
   case "select","start"->{
    if(hosted!=null||serverPreparing)throw new ProsperoWeb.Refused(409,"The server is already starting or running");
    if(page!=16||busy)throw new ProsperoWeb.Refused(409,"Finish the current step on your PS5 first");
    if(action.equals("select")){
     try{library.selectServer(version,true);}catch(IllegalArgumentException invalid){throw new ProsperoWeb.Refused(400,"Choose a supported Vanilla server release");}
     focusSelectedServer();serverMessage="";break;
    }
    String instance=version.isEmpty()?library.selectedServer().id():version;
    if(!library.selectedServer().id().equals(instance)){
     if(!ProsperoDedicatedServer.validVersion(instance)||!library.selectedServer().legacy())
      throw new ProsperoWeb.Refused(409,"Select that server instance before starting it");
     library.selectServer(instance,true);
    }
    serverMessage="";
    boolean accepted=ProsperoDedicatedServer.accepted(serverHome());
    if(!accepted&&!acceptEula)throw new ProsperoWeb.Refused(409,"Read and accept the Minecraft EULA first");
    serverConsent=false;prepareServer(!accepted);
   }
   case "cancel"->{if(!serverPreparing)throw new ProsperoWeb.Refused(409,"No server setup is in progress");cancel();serverMessage="Server setup cancelled.";}
   case "stop"->{if(hosted==null||hosted.status!=ProsperoDedicatedServer.Session.Status.RUNNING)throw new ProsperoWeb.Refused(409,"The server is not running");hosted.requestStop();}
   case "return"->{if(hosted==null||!hosted.finished())throw new ProsperoWeb.Refused(409,"Stop the server before returning to the launcher");launch=true;}
   default->throw new ProsperoWeb.Refused(404,"Unknown server action");
  }
  cached=null;
 }
 synchronized String[] tick(int buttons){
  int desktopTag=buttons>>>28;
  boolean action=desktopTag==0?(buttons&0xf008)!=0:
      desktopTag!=1||(buttons&0x8000)!=0;
  if(action){
   // Foreground actions win. Scrolling and pointer hover can continue.
   migrationEpoch++;
   migrationAfter=System.nanoTime()+600_000_000L;
  }
  String[] before=state();int serial=feedbackSerial;String[] after=tickModel(buttons);
  serverWebLifecycle();
  if(buttons==0)queueMigration();
  if(buttons!=0&&serial==feedbackSerial){
   boolean changed=false;for(int at:new int[]{2,8,9,10,11,12,13,15,19,22,24,26,27,28,29,30,31,64,68,75,79})changed|=!before[at].equals(after[at]);
   if(changed)feedback((buttons&0x2000)!=0?"back":(buttons&0xf008)!=0?"confirm":"move");
  }
  return state();
 }
 private boolean migrationAllowed(long epoch){
  return !migrationClosed&&!busy&&!webMutating&&web==null&&!launch&&!launchPrepared&&epoch==migrationEpoch;
 }
 private void queueMigration(){
  if(page==STORAGE_PAGE||library.legacy==null||migrationWorker!=null||migrationFinished||
      System.nanoTime()<migrationAfter||!migrationAllowed(migrationEpoch))return;
  var instances=library.instances();
  var chosen=detail!=null&&library.usesLegacy(detail)&&!migrationFailed.contains(detail.id)?detail:
      instances.stream().filter(i->library.usesLegacy(i)&&!migrationFailed.contains(i.id)).findFirst().orElse(null);
  boolean moveCache=chosen==null&&cacheRoot.equals(library.legacy.resolve("cache"))&&!migrationFailed.contains("cache");
  String unit=chosen!=null?chosen.id:moveCache?"cache":"cleanup";
  long epoch=migrationEpoch;
  migrationWorker=new Thread(()->moveLibraryUnit(chosen,moveCache,unit,epoch),"ProsperoCraft storage");
  migrationWorker.setDaemon(true);
  try{migrationWorker.start();}catch(OutOfMemoryError refused){migrationWorker=null;migrationFinished=true;}
 }
 private void moveLibraryUnit(ProsperoLibrary.Instance instance,boolean moveCache,String unit,long epoch){
  try{
   if(instance==null&&!moveCache){
    for(var entry:library.instances()){
     ProsperoMigration.recoverRetired(ProsperoLibrary.instanceDir(library.legacy,entry),
         ProsperoLibrary.instanceDir(library.root,entry));
    }
    ProsperoMigration.recoverRetired(library.legacy.resolve("cache"),library.root.resolve("cache"));
    ProsperoMigration.retireCatalog(library.legacy,library.root);
    synchronized(this){migrationFinished=true;}
    return;
   }
   Path source=moveCache?library.legacy.resolve("cache"):ProsperoLibrary.instanceDir(library.legacy,instance);
   Path target=moveCache?library.root.resolve("cache"):ProsperoLibrary.instanceDir(library.root,instance);
   Path staged=ProsperoMigration.stage(source,target,library.root.resolve(".prospero-staged"),
       (phase,done,total)->{
        synchronized(this){
         if(!migrationAllowed(epoch))return false;
         migratingId=unit;
         migrationStatus=total>0?phase+" · "+(int)(100.0*done/total)+"%":phase;
         cached=null;
         return true;
        }
       });
   Path retired;
   synchronized(this){
    if(!migrationAllowed(epoch))return;
    if(moveCache){
     ProsperoMigration.publish(staged,target);
     cacheRoot=target;
     installer=installSource==null?new ProsperoInstall(target):new ProsperoInstall(target,installSource);
     fabric=new ProsperoFabric(target);
    }else library.publishInstance(instance,staged);
    retired=ProsperoMigration.retire(source,target);
   }
   ProsperoMigration.finishRetirement(retired);
  }catch(java.io.IOException failure){
   synchronized(this){
    if(migrationAllowed(epoch)){
     migrationFailed.add(unit);
     if(unit.equals("cleanup"))migrationFinished=true;
     System.err.println("PS5_STORAGE unit="+(moveCache?"CACHE":instance==null?"CATALOG":"INSTANCE")+
         " migration=DEFERRED code="+ProsperoStorage.code(failure));
    }
   }
  }finally{
   synchronized(this){
    migratingId="";migrationStatus="";migrationWorker=null;
    migrationAfter=System.nanoTime()+600_000_000L;
    cached=null;
   }
  }
 }
 private int tabPage(){return switch(tab){case 0->0;case 1->2;case 3->16;default->3;};}
 // Logical IDs stay stable (0 Instances, 1 Settings, 2 Accounts, 3 Servers); visible order puts Servers before Settings.
 private static final int[] SERVER_SLOT={0,2,3,1},SERVER_TAB={0,3,1,2};
 private int tabSlot(int logical){return serverTabVisible()?SERVER_SLOT[logical]:logical;}
 private int slotTab(int slot){return serverTabVisible()?SERVER_TAB[slot]:slot;}
 private void moveTab(int direction){selectTab(slotTab(Math.floorMod(tabSlot(tab)+direction,serverTabVisible()?4:3)));}
 private void selectTab(int next){
  if(page==12){rememberContent();stopThumbnails();if("MODRINTH".equals(task))cancel();}
  int keep=(page==4||page==5)&&detail!=null?library.instances().indexOf(detail):0;
  tab=next;page=tabPage();
  if(page==2)settingsFirst=0;
  top=false;selected=tab==0?Math.max(0,keep):0;row=0;cached=null;
  if(page==16){serverMessage="";focusSelectedServer();}
 }
 private void createInstance(){page=1;tab=0;top=false;row=0;if(versions.isEmpty()&&!busy)catalog();}
 private int cardCount(){return library.instances().size()+1;}
 private void navigateCards(int buttons){
  int first=selected/8*8,slot=selected-first,count=cardCount();
  if((buttons&0x80)!=0)selected=Math.max(0,selected-1);
  if((buttons&0x20)!=0)selected=Math.min(count-1,selected+1);
  if((buttons&0x10)!=0){if(slot<4)top=true;else selected-=4;}
  if((buttons&0x40)!=0&&slot<4)selected=Math.min(count-1,first+4+slot);
 }
 private void cardPage(int direction){int next=selected/8*8+direction*8;if(next>=0&&next<cardCount()){selected=Math.min(cardCount()-1,next+selected%8);top=false;}}
 private int listFirst=0,listReturnFirst=0;
 private int visibleListFirst(int size){int visible=page==13?7:8;listFirst=Math.max(0,Math.min(Math.min(listFirst,row),Math.max(0,size-visible)));if(row>=listFirst+visible)listFirst=row-visible+1;return listFirst;}
 private List<String> choices(){return switch(dropdownKind){case 0->versions.stream().map(v->v.id()+(v.type().equals("snapshot")?"  [snapshot]":"")+(draftSupported(v.id())?releaseBadge(v.id()):"  [Coming soon]")).toList();case 1,2->List.of(ProsperoLibrary.ICONS);case 3->java.util.stream.IntStream.range(0,ProsperoLibrary.RESOLUTIONS.length).mapToObj(ProsperoLibrary::resolutionLabel).toList();case 4->List.of("1","2","3","4","5","6");case 15->List.of("Instance settings","Java 17 memory  /  "+library.settings().java17Memory+" GiB");case 14->List.of("2 GiB","3 GiB","4 GiB","5 GiB","6 GiB","7 GiB","8 GiB");case 6->loaderChoices();case 13->ProsperoInput.KEYBOARD;case 7->ProsperoInput.LABELS;case 8->List.of(THEMES);case 9->List.of("Quick refresh - launch cache","Full repair - verify every file");case 11->ProsperoDedicatedServer.RELEASES.stream().map(ProsperoDedicatedServer.Release::version).toList();case SERVER_SETTING_PICKER->SERVER_SETTING_ROWS[dropdownRow].options.stream().map(ProsperoLauncher::serverOptionLabel).toList();default->List.of(BACKGROUNDS);};}
 private void dropdown(int kind,int choice){dropdownKind=kind;dropdownChoice=choice;dropdownReturn=page;dropdownRow=row;listReturnFirst=listFirst;page=10;row=choice;listFirst=Math.max(0,choice-7);top=false;}
 private void choose()throws Exception {
  if(dropdownKind==15){
   int choice=row;page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;
   if(choice==0){page=5;row=0;}
   else dropdown(14,library.settings().java17Memory-2);
   return;
  }
  if(dropdownKind==9){int choice=row;page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;if(choice==0)refreshCache();else install(false);return;}switch(dropdownKind){case 14->{library.settings().java17Memory=row+2;library.save();}case SERVER_SETTING_PICKER->{var setting=SERVER_SETTING_ROWS[dropdownRow];saveServerSetting(setting,setting.options.get(row));}case 11->{draftServerVersion=ProsperoDedicatedServer.RELEASES.get(row).version();row=dropdownRow;listFirst=listReturnFirst;beginServerName("Vanilla "+draftServerVersion);return;}case 0->{versionChoice=row;selectVanilla17();if(!customName)draftName=defaultName(versions.get(row).id());}case 1->draftIcon=row;case 2->library.icon(detail,row);case 3->{library.settings().resolution=row;library.save();}case 4->{library.settings().workers=row+1;library.save();}case 5->{library.settings().background=row+1;library.save();}case 8->{int before=library.settings().theme;library.settings().theme=row;try{library.save();}catch(Exception failed){library.settings().theme=before;throw failed;}}case 7,13->{
  int index=dropdownKind==13?0:bindingIndex;
  int[] keys=index<5?library.settings().inputExtras:library.settings().controllerKeys;
  int before=keys[index];keys[index]=dropdownKind==13?row:ProsperoInput.CODES.get(row);
  try{library.save();}catch(Exception failed){keys[index]=before;throw failed;}
 }case 6->{if(row>=2||draftJava17()&&row==1&&!ProsperoFabric.java17Supported(versions.get(versionChoice).id()))throw new java.io.IOException(
  (row==1?"Fabric":row==2?"NeoForge":"Forge")+" is coming soon for this version");draftLoader=row;if(!customName&&!versions.isEmpty())draftName=defaultName(versions.get(versionChoice).id());}}page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;}
 private boolean canUseMods(){return detail!=null&&"fabric".equals(detail.loader);}
 private void openContent(ProsperoModrinth.Kind kind)throws Exception {
  if(kind==ProsperoModrinth.Kind.MOD&&!canUseMods())return;
  contentKind=kind;
  shadowScale=kind==ProsperoModrinth.Kind.SHADER?ProsperoShaderSettings.scale(library.game(detail)):100;
  ContentView view=views.get(detail.id+"/"+kind);
  contentInstalled=view!=null&&view.local();
  contentQuery=view==null?"":view.query();installedQuery=view==null?"":view.filter();
  installedFilter=view==null?0:view.status();
  installedGrid=view!=null&&view.grid();installedIcons=view!=null&&view.icons();
  installedStart=view==null?0:view.localStart();browseStart=view==null?0:view.onlineStart();
  contentOffset=contentInstalled?installedStart:browseStart;
  activeContentIcon="";contentTotal=hitStart=0;contentHits=List.of();allInstalled=localContent=List.of();
  contentQueue=modrinth.queue(library.game(detail));page=12;row=view==null?0:view.focus();top=false;browse();
 }
 // Keep navigation local to each instance and category for this launcher session.
 private record ContentView(boolean local,String query,String filter,int status,boolean grid,boolean icons,
                            int localStart,int onlineStart,int focus){}
 private final Map<String,ContentView> views=new HashMap<>();
 private void rememberContent(){
  if(detail==null)return;
  int focus=row>=20&&row<36?row-16:row;
  views.put(detail.id+"/"+contentKind,new ContentView(contentInstalled,contentQuery,installedQuery,installedFilter,
     installedGrid,installedIcons,contentInstalled?contentOffset:installedStart,contentInstalled?browseStart:contentOffset,focus));
 }
 private static final int BROWSE_TAB=40,LOCAL_TAB=41,CONTENT_DETAILS=19;
 private int detailSlot;
 private String detailTitle,detailText,detailStatus,detailAction,detailImage;
 private String contentContext(){return detail.name+"  /  "+detail.version+"  /  "+("fabric".equals(detail.loader)?"Fabric":"Vanilla");}
 private void showContentDetails(int slot){
  if(slot<0||slot>=contentRows())return;
  stopThumbnails();detailSlot=slot;
  if(contentInstalled){
   var item=localContent.get(contentOffset+slot);
   detailTitle=item.title();detailText=item.filename();
   detailStatus=item.disabled()?"Disabled":"Installed";
   detailAction=contentKind==ProsperoModrinth.Kind.MOD?(item.disabled()?"Enable mod":"Disable mod"):"Uninstall…";
   detailImage=contentIcons.getOrDefault(item.project(),"");
   if(item.kind()==ProsperoModrinth.Kind.MOD){
    Path game=library.game(detail);
    thumbnails=new Thread(()->{
     try{
      var meta=ProsperoModrinth.modDetails(game,item);
      synchronized(this){
       if(page!=CONTENT_DETAILS||Thread.currentThread()!=thumbnails)return;
       detailStatus+="   /   "+meta[0];detailText=item.filename()+"   •   "+meta[1];cached=null;
      }
     }catch(Exception unreadable){/* Keep the filename and local state for unsupported JARs. */}
    },"ProsperoCraft mod details");
    thumbnails.setDaemon(true);thumbnails.start();
   }
  }else{
   var hit=visibleHit(slot);
   var matches=localContent.stream().filter(i->i.project().equals(hit.id())).toList();
   boolean queued=contentQueue.stream().anyMatch(q->q.project().equals(hit.id())&&q.kind()==contentKind);
   detailTitle=hit.title();detailText=hit.description()==null?"":hit.description();
   detailStatus=String.format(Locale.ROOT,"%,d downloads",hit.downloads())+
     (!matches.isEmpty()?"   /   Installed":queued?"   /   Queued":"");
   detailAction=matches.size()>1?"See installed files":matches.size()==1?"Uninstall…":queued?"Remove from queue":"Add to queue";
   detailImage=contentIcons.getOrDefault(hit.id(),"");
  }
  page=CONTENT_DETAILS;row=0;
 }
 private void switchContent(boolean local){
  if(local==contentInstalled)return;
  if(local)browseStart=contentOffset;else installedStart=contentOffset;
  contentInstalled=local;
  contentOffset=(local?installedStart:browseStart)/columns()*columns();
  contentHits=List.of();allInstalled=localContent=List.of();contentTotal=hitStart=0;
  row=local?LOCAL_TAB:BROWSE_TAB;browse();
 }
 private int hitStart;
 private Thread thumbnails;
 private void stopThumbnails(){
  if(thumbnails!=null){thumbnails.interrupt();thumbnails=null;}
 }
 private void loadThumbnails(Path game,List<ProsperoModrinth.Hit> hits,int visible){
  stopThumbnails();
  thumbnails=new Thread(()->{
   Thread self=Thread.currentThread();
   for(int n=0;n<hits.size();n++){
    var hit=hits.get((visible+n)%hits.size());
    synchronized(this){
     if(self!=thumbnails||page!=12||contentInstalled)return;
     if(contentIcons.containsKey(hit.id())||hit.icon().isEmpty())continue;
    }
    String icon=modrinth.icon(game,hit.id(),hit.icon(),self::isInterrupted);
    synchronized(this){
     if(self!=thumbnails||page!=12||contentInstalled)return;
     if(!icon.isEmpty()){contentIcons.put(hit.id(),icon);cached=null;}
    }
   }
  },"ProsperoCraft search icons");
  thumbnails.setDaemon(true);thumbnails.start();
 }
 private void browse(){browse(contentOffset,row);}
 private void browse(int offset,int focus){
  if(busy)return;
  stopThumbnails();
  var instance=detail;var kind=contentKind;String query=contentQuery;boolean installedView=contentInstalled;
  int start=Math.max(0,offset-8);
  message=installedView?"Reading installed files":"Loading Modrinth";
  runTask("MODRINTH",attempt->{
   Path game=library.game(instance);
   var locals=modrinth.local(game,kind);
   var result=installedView?null:modrinth.search(kind,instance.version,instance.loader,query,start,()->cancelled(attempt));
   var icons=new HashMap<String,String>();
   if(installedView)for(var local:locals){
    if(cancelled(attempt))return;
    if(!local.project().isEmpty()&&!icons.containsKey(local.project()))
     icons.put(local.project(),modrinth.cachedIcon(game,local.project()));
   }
   synchronized(this){
    if(cancelled(attempt)||detail!=instance||page!=12)return;
    localContent=locals;row=focus;cached=null;
    if(installedView){
     allInstalled=locals;filterInstalled(offset);if(row>=4&&row<20&&row-4>=contentRows())row=contentRows()==0?0:3+contentRows();contentIcons.putAll(icons);message="";return;
    }
    hitStart=start;contentHits=result.hits();
    int end=start+contentHits.size();
    contentTotal=contentHits.size()<ProsperoModrinth.SEARCH_LIMIT?end:Math.max(end,result.total());
    if(contentHits.isEmpty()){contentTotal=0;hitStart=0;}
    contentOffset=Math.max(hitStart,Math.min(offset,lastOffset()));
    if(row>=4&&row<16&&row>=4+contentRows())row=contentRows()==0?0:3+contentRows();
    if(contentIcons.size()>96)contentIcons.clear();
    message=contentHits.isEmpty()?"No compatible results. Try another search.":"";
    if(!contentHits.isEmpty())loadThumbnails(game,contentHits,contentOffset-start);
   }
  });
 }
 private int lastOffset(){return Math.max(0,(contentTotal+columns()-1)/columns()*columns()-capacity());}
 private ProsperoModrinth.Hit visibleHit(int slot){return contentHits.get(contentOffset-hitStart+slot);}
 private void moveSearch(int index){moveSearch(index,false);}
 private void moveSearch(int index,boolean jump){
  index=Math.max(0,Math.min(index,contentTotal-1));
  int offset=contentOffset;
  if(jump&&index>=offset+capacity())offset=Math.min(lastOffset(),offset+capacity());
  if(jump&&index<offset)offset=Math.max(0,offset-capacity());
  if(index<offset)offset=index/columns()*columns();
  if(index>=offset+capacity())offset=index/columns()*columns()+columns()-capacity();
  int focus=4+index-offset;
  if(offset<hitStart||Math.min(contentTotal,offset+capacity())>hitStart+contentHits.size()){
   browse(offset,focus);return;
  }
  contentOffset=offset;row=focus;
 }
 private static final int SHADOW_BUTTON=16;
 private void showInstalled(){switchContent(true);}
 private void searchInput(int b)throws Exception{
  boolean shader=contentKind==ProsperoModrinth.Kind.SHADER;
  if((b&0x300)!=0){
   if(contentTotal>0)moveSearch(contentOffset+(row>=4&&row<16?row-4:0)+((b&0x200)!=0?capacity():-capacity()),true);
   return;
  }
  if(row<4||row>=16){
   if((b&0x80)!=0)row=switch(row){case 1->0;case 3->1;case SHADOW_BUTTON->3;default->0;};
   if((b&0x20)!=0)row=switch(row){case 0->1;case 1->3;case 3->shader?SHADOW_BUTTON:LOCAL_TAB;default->LOCAL_TAB;};
   if((b&0x40)!=0&&contentRows()>0){row=4;return;}
   if((b&0x4000)==0)return;
   if(row==0){stopThumbnails();beginName(12);return;}
   if(row==1){downloadQueue();return;}
   if(row==3){
    installedGrid=!installedGrid;
    int offset=Math.min(lastOffset(),contentOffset/columns()*columns());
    if(offset<hitStart||Math.min(contentTotal,offset+capacity())>hitStart+contentHits.size())browse(offset,3);
    else contentOffset=offset;
    return;
   }
   if(row==SHADOW_BUTTON&&shader){shadowScale=ProsperoShaderSettings.toggle(library.game(detail));message="Shadow map scale "+shadowScale+"% next launch.";return;}

   return;
  }
  int slot=row-4,index=contentOffset+slot,cols=columns();
  if(slot>=contentRows()){row=0;return;}
  if((b&0x10)!=0){if(index<cols)row=0;else moveSearch(index-cols);return;}
  if((b&0x40)!=0){if(index/cols+1<(contentTotal+cols-1)/cols)moveSearch(index+cols);return;}
  if((b&0x80)!=0&&slot%cols>0){row--;return;}
  if((b&0x20)!=0&&slot%cols<cols-1&&slot+1<contentRows()){row++;return;}
  if((b&0x4000)==0)return;
  var hit=visibleHit(slot);
  var matches=localContent.stream().filter(i->i.project().equals(hit.id())).toList();
  if(matches.size()==1){
   stopThumbnails();pendingUninstall=matches.getFirst();uninstallReturnRow=row;page=14;row=0;return;
  }
  if(!matches.isEmpty()){showInstalled();return;}
  modrinth.toggle(library.game(detail),new ProsperoModrinth.Selection(hit.id(),hit.title(),contentKind));
  contentQueue=modrinth.queue(library.game(detail));
 }
 private boolean installedGrid,installedIcons;
 private boolean iconsOnly(){return contentInstalled&&installedIcons;}
 private int installedFilter,installedStart,browseStart;
 private String installedQuery="";
 private List<ProsperoModrinth.Local> allInstalled=List.of();
 private int columns(){return iconsOnly()?8:installedGrid?4:1;}
 private int capacity(){return iconsOnly()?16:installedGrid?12:8;}
 private void filterInstalled(int start){
  String term=installedQuery.toLowerCase(Locale.ROOT);
  localContent=allInstalled.stream().filter(i->installedFilter==0||i.disabled()==(installedFilter==2))
    .filter(i->i.title().toLowerCase(Locale.ROOT).contains(term)||i.filename().toLowerCase(Locale.ROOT).contains(term)).toList();
  contentTotal=localContent.size();
  int last=Math.max(0,(contentTotal+columns()-1)/columns()*columns()-capacity());
  contentOffset=Math.min(last,start/columns()*columns());
 }
 private void afterInstalledChange(List<ProsperoModrinth.Local> locals,int index){
  allInstalled=locals;filterInstalled(contentOffset);
  row=contentTotal==0?0:4+Math.min(contentRows()-1,Math.max(0,index-contentOffset));
 }
 private void moveInstalled(int index,boolean remove){
  int col=columns();
  index=Math.max(0,Math.min(index,contentTotal-1));
  if(index<contentOffset)contentOffset=index/col*col;
  if(index>=contentOffset+capacity())contentOffset=index/col*col+col-capacity();
  row=(remove?20:4)+index-contentOffset;
 }
 private boolean installedInput(int b){
  int cols=columns(),base=row>=20?20:4,slot=row-base;
  if((b&0x300)!=0){
   if(contentTotal>0){
    int step=(b&0x200)!=0?capacity():-capacity();
    int target=contentOffset+Math.max(0,slot)+step;
    contentOffset=Math.clamp(contentOffset+step,0,lastOffset());
    moveInstalled(target,false);
   }
   return true;
  }
  if(row<4){
   boolean mods=contentKind==ProsperoModrinth.Kind.MOD;
   if((b&0x80)!=0)row=!mods&&row==2?0:Math.max(0,row-1);
   if((b&0x20)!=0)row=row==2?BROWSE_TAB:!mods&&row==0?2:row+1;
   if((b&0x40)!=0&&contentRows()>0){row=4;return true;}
   if((b&0x4000)!=0){
    if(row==0)beginName(12);
    if(row==1&&mods){installedFilter=(installedFilter+1)%3;filterInstalled(0);}
    if(row==2){
     if(installedIcons){installedIcons=false;installedGrid=false;}
     else if(installedGrid)installedIcons=true;
     else installedGrid=true;
     filterInstalled(contentOffset);
    }
   }
   return true;
  }
  if(slot>=contentRows()){row=0;return true;}
  int index=contentOffset+slot;
  if((b&0x10)!=0){
   if(index<cols)row=base==20?2:0;
   else moveInstalled(index-cols,base==20);
  }else if((b&0x40)!=0){
   if(index/cols+1<(contentTotal+cols-1)/cols)moveInstalled(index+cols,base==20);
  }else if((b&0x80)!=0){
   if(base==20)row-=16;
   else if(slot%cols>0)row+=15;
  }else if((b&0x20)!=0){
   if(base==4)row+=16;
   else if(slot%cols<cols-1&&index+1<contentTotal)row-=15;
  }else if((b&0x8000)!=0){row=20+slot;return false;}
  return (b&0x4000)==0;
 }
 private int contentRows(){return contentInstalled?Math.min(capacity(),Math.max(0,localContent.size()-contentOffset)):Math.min(capacity(),Math.max(0,hitStart+contentHits.size()-contentOffset));}
 private void contentInput(int buttons)throws Exception {
  if((buttons&0x2000)!=0){if(busy){cancel();message="Cancelled. Verified downloads are kept.";}else{rememberContent();stopThumbnails();page=5;row=2+contentKind.ordinal();}return;}
  if(busy)return;
  if(buttons==0)return;
  if(row==BROWSE_TAB||row==LOCAL_TAB){
   if((buttons&0x80)!=0)row=BROWSE_TAB;
   if((buttons&0x20)!=0)row=LOCAL_TAB;
   if((buttons&0x40)!=0)row=0;
   else if((buttons&0x4000)!=0)switchContent(row==LOCAL_TAB);
   if((buttons&0x300)==0)return;
   row=0;
  }
  if((buttons&0x10)!=0&&(row<4||(!contentInstalled&&row==SHADOW_BUTTON))){
   row=contentInstalled?LOCAL_TAB:BROWSE_TAB;return;
  }
  if((buttons&0x1000)!=0){
   showContentDetails(row-(row>=20?20:4));return;
  }
  if(contentInstalled){
   if(installedInput(buttons))return;
   if(row>=20){pendingUninstall=localContent.get(contentOffset+row-20);uninstallReturnRow=row;page=14;row=0;return;}
   if(contentKind!=ProsperoModrinth.Kind.MOD){message="Select Uninstall to remove this pack.";return;}
  }else{searchInput(buttons);return;}
  if(contentInstalled&&contentKind==ProsperoModrinth.Kind.MOD&&row>=4&&row-4<contentRows()){
   var instance=detail;var item=localContent.get(contentOffset+row-4);message=item.disabled()?"Enabling mod":"Disabling mod";
   runTask("MOD",attempt->{
    ProsperoInstall.active(()->cancelled(attempt));modrinth.toggleEnabled(library.game(instance),item);
    var locals=modrinth.local(library.game(instance),contentKind);
    synchronized(this){if(!cancelled(attempt)){afterInstalledChange(locals,contentOffset+row-4);message=item.disabled()?"Mod enabled.":"Mod disabled until you enable it again.";feedback("success");cached=null;}}
   });return;
  }
 }
 private ProsperoModrinth.SodiumChange pendingSodium;
 private int sodiumReturnRow;
 private void downloadQueue(){downloadQueue(null);}
 private void downloadQueue(ProsperoModrinth.SodiumChange approved){
  stopThumbnails();
    var instance=detail;message="Preparing download queue";completed=0;total=1;runTask("CONTENT",attempt->{
   try(var checker="fabric".equals(instance.loader)?fabric.dependencies(instance.version):null){
    modrinth.downloadQueued(library.game(instance),instance.version,instance.loader,(text,done,size)->{synchronized(this){if(!cancelled(attempt)){message=text;completed=done;total=size;cached=null;}}},()->cancelled(attempt),file->{String icon=modrinth.icon(library.game(instance),file.project(),"",()->cancelled(attempt));synchronized(this){if(!cancelled(attempt)){activeContentIcon=icon;cached=null;}}},checker,approved);
   }catch(ProsperoModrinth.ConfirmSodium prompt){
    synchronized(this){
     if(!cancelled(attempt)&&detail==instance&&page==12){
      pendingSodium=prompt.change;sodiumReturnRow=row;page=9;row=0;
      message="";cached=null;
     }
    }
    return;
   }finally{
    synchronized(this){if(!cancelled(attempt)){contentQueue=modrinth.queue(library.game(instance));localContent=modrinth.local(library.game(instance),contentKind);activeContentIcon="";cached=null;}}
   }
   synchronized(this){if(!cancelled(attempt)){message="Downloads and required dependencies complete.";feedback("success");cached=null;}}
  });

 }
 private String[] desktopInput(int command){
  int deviceTag=command>>>28;
  if(deviceTag==4){physicalEditing=(command&255)==1;cached=null;return state();}
  if(deviceTag==2||deviceTag==3||(deviceTag==1&&(command&0x8000)!=0))physicalEditing=true;
  int tag=command>>>28;
  if(tag==5){physicalEditing=true;return tickModel(command&0xffff);}
  if(tag==1){
   int expected=(command>>>20)&255,kind=(command>>>16)&15,target=command&0x7fff;
   if(expected!=page||page==5&&kind==3&&target==2&&!canUseMods())return state();
   boolean click=(command&0x8000)!=0;
   if(page==16&&kind==3&&(hosted!=null||serverConsent||serverPreparing)){
    if(click&&target==SERVER_START)return tickModel(0x4000);
    return state();
   }
   if(page==12&&kind==6){if(click&&!busy)showContentDetails(row-(row>=20?20:4));cached=null;return state();}
   if(kind==0){if(page==CONTENT_DETAILS||page==STORAGE_PAGE)return state();if(click&&target<(serverTabVisible()?4:3)&&page!=SERVER_SETTINGS_PAGE&&page!=6&&!(page>=7&&page<=11)&&page!=14&&hosted==null&&!serverConsent&&!(page==16&&serverPreparing))selectTab(target);}
   else if(kind==1&&page==0&&target>=0&&target<=library.instances().size()){selected=target;top=false;if(click)return tickModel(0x4000);}
   else if(kind==2&&page==6&&!physicalEditing&&target<40){key=target;if(click)return tickModel(0x4000);}
   else if(kind==4&&page==6&&target<5){if(physicalEditing&&target<3)return state();if(!physicalEditing)key=40+target;if(click){int[] actions={0x1000,0x200,0x100,0x2000,0x8000};return tickModel(actions[target]);}}
   else if(kind==4&&click){if(page==6&&physicalEditing&&target<3)return state();int[] actions={0x1000,0x200,0x100,0x2000,0x8000,0x80,0x20,0x8000,0x1000};if(target<actions.length)return tickModel(actions[target]);}
   else if(kind==5&&page==0){if(click)cardPage(target==0?-1:1);}
   else if(kind==3&&page==16){
    if(target<library.serverInstances().size())focusServer(target);
    else if(target==SERVER_NEW||target==SERVER_START||target==SERVER_SETTINGS)row=target;
    else return state();
    if(click)return tickModel(0x4000);
   }
   else if(kind==3&&(page==10?target<choices().size():page==13?target<ProsperoInput.ROWS:page==2?target<SETTINGS_ROWS:page==SERVER_SETTINGS_PAGE?target<SERVER_SETTING_ROWS.length:page==STORAGE_PAGE?target<2:page==CONTENT_DETAILS?target<2:page==12?target==BROWSE_TAB||target==LOCAL_TAB||target<(iconsOnly()?36:32):target<32)){row=target;top=false;if(click)return tickModel(0x4000);}
  }else if(tag==2){int key=command&255;
   if(key==1)return tickModel(page==6?0x8000:0x4000);
   if(key==2&&page==6){if(!keyboard.isEmpty())keyboard=keyboard.substring(0,keyboard.offsetByCodePoints(keyboard.length(),-1));}
   if(key==3||key==4){if(page==6)return state();if(page==7||page==9||page==11||page==14)row=1-row;else if(page==10||page==13)return tickModel(key==3?0x40:0x10);else return tickModel(key==3?0x800:0x400);}
  }else if(tag==3&&page==6&&!busy){char ch=(char)(command&127);if(ch>=32&&ch<127&&keyboard.length()<keyboardLimit())keyboard+=ch;}
  cached=null;return state();
 }
 private String[] tickModel(int buttons){
  if((buttons>>>28)!=0){boolean before=desktopDispatch;desktopDispatch=true;try{return desktopInput(buttons);}finally{desktopDispatch=before;}}
  if(buttons!=0&&!desktopDispatch)physicalEditing=false;
  try{
   if(page==STORAGE_PAGE){
    if(buttons!=0){storageInput(buttons);cached=null;}
    return state();
   }
   if(page==SERVER_SETTINGS_PAGE){
    if(buttons!=0){serverSettingsInput(buttons);cached=null;}
    return state();
   }
   if(page==16){
    if(hosted!=null||serverConsent||serverPreparing||(buttons&0xc00)==0){
     if(buttons!=0){serverInput(buttons);cached=null;}
     if(hosted!=null&&cached!=null&&!cached[83].equals(hosted.status.name()))cached=null;
     return state();
    }
   }
   if(page==15){
    if((buttons&0x2000)!=0){stopWeb();page=5;row=8;}
    else if(!webMutating&&web!=null){var status=web.status();if(!status.addresses().isEmpty()&&(buttons&0xa0)!=0)webAddress=Math.floorMod(webAddress+((buttons&0x20)!=0?1:-1),status.addresses().size());}
    if(buttons!=0)cached=null;return state();
   }
   if(webMutating)return state();
   if(page==14){
    if(busy)return state();
    if((buttons&0x2000)!=0){page=12;row=uninstallReturnRow;pendingUninstall=null;}
    else{if((buttons&0x90)!=0)row=0;if((buttons&0x60)!=0)row=1;
     if((buttons&0x4000)!=0){if(row==0){page=12;row=uninstallReturnRow;pendingUninstall=null;}
      else{var instance=detail;var item=pendingUninstall;message="Uninstalling "+item.filename();runTask("UNINSTALL",attempt->{boolean cleaned=modrinth.uninstall(library.game(instance),item);var locals=modrinth.local(library.game(instance),contentKind);synchronized(this){if(!cancelled(attempt)){if(contentInstalled)afterInstalledChange(locals,contentOffset+uninstallReturnRow-20);else{localContent=locals;row=uninstallReturnRow;}page=12;pendingUninstall=null;message="Uninstalled "+item.filename()+(cleaned?".":". Storage cleanup pending.");feedback("success");cached=null;}}});}
     }
    }if(buttons!=0)cached=null;return state();
   }
   if(page==13){
    if((buttons&0x2000)!=0){page=2;row=SETTINGS_CONTROLS;}
    else{
     if((buttons&0x90)!=0)row=Math.max(0,row-1);
     if((buttons&0x60)!=0)row=Math.min(ProsperoInput.ROWS-1,row+1);
     if((buttons&0x4000)!=0)editBinding();
    }
    if(buttons!=0)cached=null;return state();
   }
   if(page==CONTENT_DETAILS){
    if((buttons&0x90)!=0)row=0;
    if((buttons&0x60)!=0)row=1;
    if((buttons&0x6000)!=0){
     boolean act=row==1&&(buttons&0x2000)==0;
     stopThumbnails();page=12;row=4+detailSlot;
     if(!contentInstalled)loadThumbnails(library.game(detail),contentHits,contentOffset-hitStart);
     if(act)contentInput(contentInstalled&&contentKind!=ProsperoModrinth.Kind.MOD?0x8000:0x4000);
    }
    cached=null;return state();
   }
   if(page==12){contentInput(buttons|((buttons&0xc00)>>2));if(buttons!=0)cached=null;return state();}
   if(page==10){int count=choices().size();if(dropdownKind==1||dropdownKind==2){if((buttons&0x80)!=0&&row%8>0)row--;if((buttons&0x20)!=0&&row%8<7&&row+1<count)row++;if((buttons&0x10)!=0)row=Math.max(row%8,row-8);if((buttons&0x40)!=0&&row+8<count)row+=8;}else{if((buttons&0x10)!=0)row=Math.max(0,row-1);if((buttons&0x40)!=0)row=Math.min(count-1,row+1);if((buttons&0x80)!=0)row=Math.max(0,row-1);if((buttons&0x20)!=0)row=Math.min(count-1,row+1);}if((buttons&0x2000)!=0){page=dropdownReturn;row=dropdownRow;listFirst=listReturnFirst;}else if((buttons&0x4000)!=0&&count>0)choose();if(buttons!=0)cached=null;return state();}
   if(page==9&&pendingSodium!=null){
    if(busy)return state();
    if((buttons&0x90)!=0)row=0;
    if((buttons&0x60)!=0)row=1;
    if((buttons&0x6000)!=0){
     var change=pendingSodium;pendingSodium=null;page=12;
     boolean accept=row==1&&(buttons&0x2000)==0;row=sodiumReturnRow;
     if(accept)downloadQueue(change);
     else message="Sodium kept. Vitrail is still in the queue.";
    }
    if(buttons!=0)cached=null;
    return state();
   }
   if(page==9){
    if((buttons&0x2000)!=0){page=5;row=6;}
    else if((buttons&0x4008)!=0&&busy){message="Wait for the current task before deleting an instance.";feedback("error");}
    else{if((buttons&0x90)!=0)row=0;if((buttons&0x60)!=0)row=1;
     if((buttons&0x4000)!=0){if(row==0){page=5;row=6;}else{boolean cleaned=library.delete(detail);detail=null;selected=0;page=0;tab=0;top=false;row=0;message=cleaned?"Instance and its worlds permanently deleted.":"Instance removed. Storage cleanup will finish on next launch.";}}}
    if(buttons!=0)cached=null;return state();
   }
   if(page==11){
    if((buttons&0x8)!=0){guideReturn=11;guideTab=tab;guideTop=top;guideSection=0;page=8;cached=null;return state();}
    if((buttons&0x80)!=0)row=1;if((buttons&0x20)!=0)row=0;
    if((buttons&0x2000)!=0){cancel();page=4;row=0;launchPrepared=false;awaitingTutorial=false;}
    else if((buttons&0x4000)!=0){if(row==0){library.settings().showControls=!library.settings().showControls;library.save();}else if(launchPrepared){awaitingTutorial=false;launch=true;}else message="Preparing Minecraft. Continue when loading is ready.";}
    if(buttons!=0)cached=null;return state();
   }
   if(page==7){if((buttons&0x80)!=0)row=1;if((buttons&0x20)!=0)row=0;if((buttons&0x4000)!=0){if(row==0){library.settings().showIntro=!library.settings().showIntro;library.save();}else{page=0;tab=0;row=0;}}if(buttons!=0)cached=null;return state();}
   if(page==8){if((buttons&0x2008)!=0){page=guideReturn;tab=guideTab;top=guideTop;}else if((buttons&0x220)!=0)guideSection=(guideSection+1)%5;else if((buttons&0x180)!=0)guideSection=Math.floorMod(guideSection-1,5);if(buttons!=0)cached=null;return state();}
   if(page==6){keyboard(buttons);if(buttons!=0)cached=null;return state();}
   if((buttons&0x8)!=0){guideReturn=page;guideTab=tab;guideTop=top;guideSection=0;page=8;cached=null;return state();}
   if((buttons&0xc00)!=0){moveTab((buttons&0x800)!=0?1:-1);return state();}
   if((buttons&0x2000)!=0){if(busy){cancel();message="Cancelled. Verified downloads are kept.";}if(page==5&&detail!=null){page=4;top=false;row=1;cached=null;return state();}int keep=(page==4||page==5)&&detail!=null?library.instances().indexOf(detail):0;page=tabPage();top=false;row=0;selected=Math.max(0,keep);cached=null;return state();}
   if(page==0&&(buttons&0x300)!=0){cardPage((buttons&0x200)!=0?1:-1);cached=null;return state();}
   if(top){if((buttons&0xa0)!=0){moveTab((buttons&0x20)!=0?1:-1);return state();}if((buttons&0x4040)!=0){top=false;row=0;}cached=null;return state();}
   if(page==0){navigateCards(buttons);
    if((buttons&0x4000)!=0&&!top){if(selected==library.instances().size())createInstance();else{detail=library.instances().get(selected);page=4;row=0;}}
    if(buttons!=0)cached=null;return state();
   }
   if(page==5){
    if((buttons&0x80)!=0){if(row==3&&canUseMods())row=2;else if(row==7)row=4;else if(row==6)row=5;}
    if((buttons&0x20)!=0){if(row==2)row=3;else if(row==4)row=7;else if(row==5)row=6;}
    if((buttons&0x10)!=0){if(row==0)top=true;else row=switch(row){case 1->0;case 2,3->1;case 4->canUseMods()?2:3;case 7->3;case 5->8;case 6->8;case 8->4;default->7;};}
    if((buttons&0x40)!=0)row=switch(row){case 0->1;case 1->canUseMods()?2:3;case 2->4;case 3->canUseMods()?7:4;case 4->8;case 7->8;case 8->5;default->row;};
   }else if((buttons&0x10)!=0){if(row==0)top=true;else row--;}
   if(page!=5&&(buttons&0x40)!=0)row=Math.min(page==1?4:page==2?SETTINGS_ROWS-1:page==3?(ProsperoChannel.tempGameTest()?2:0):page==4?(ProsperoChannel.offline()&&offlineAccount!=null?3:2):page==5?6:2,row+1);
   int direction=(buttons&0x80)!=0?-1:(buttons&0x20)!=0?1:0;
   if(!top&&page==1&&direction!=0&&!busy){if(row==0&&!versions.isEmpty()){versionChoice=Math.floorMod(versionChoice+direction,versions.size());selectVanilla17();if(!customName)draftName=defaultName(versions.get(versionChoice).id());}if(row==3)draftIcon=Math.floorMod(draftIcon+direction,ProsperoLibrary.ICONS.length);}
   if(!top&&page==5&&row==1&&direction!=0)library.icon(detail,Math.floorMod(detail.icon+direction,ProsperoLibrary.ICONS.length));
   if(!top&&page==2&&direction!=0&&(buttons&0x4000)==0)settingsInput(direction,false);
   if((buttons&0x4000)!=0){
    if(!top&&page==1&&!busy){if(row==0){if(versions.isEmpty())catalog();else{dropdown(0,versionChoice);cached=null;return state();}}if(row==1){dropdown(6,draftLoader);cached=null;return state();}if(row==2)beginName(1);if(row==3){dropdown(1,draftIcon);cached=null;return state();}if(row==4){if(versions.isEmpty())throw new java.io.IOException("Choose a version first");selectVanilla17();detail=library.add(draftName,versions.get(versionChoice).id(),draftIcon,draftLoader==1?"fabric":"vanilla");selected=library.instances().size()-1;page=4;row=0;install(false);customName=false;draftName=defaultName(versions.get(versionChoice).id());}}
    else if(page==2)settingsInput(0,true);
    else if(page==3&&!busy){if(row==0)microsoftAccount();else if(ProsperoChannel.tempGameTest()){if(row==1)chooseLocalProfile();else if(row==2)editLocalProfile();}}
    else if(!top&&page==4){if(row==0){play();cached=null;return state();}else if(row==1){if(detail!=null&&ProsperoVersions.java17(detail.version))dropdown(15,0);else{page=5;row=0;}}else if(row==2&&!busy){dropdown(9,0);cached=null;return state();}else if(row==3)playOffline();}
    else if(page==5){if(row==8){openWeb();return state();}if(row==7){duplicateInstance();cached=null;return state();}if(row>=2&&row<=4&&!busy){openContent(ProsperoModrinth.Kind.values()[row-2]);cached=null;return state();}if(row==0)beginName(5);if(row==1){dropdown(2,detail.icon);cached=null;return state();}if(row==5){page=4;row=0;}if(row==6){if(busy){message="Wait for the current task before deleting an instance.";feedback("error");}else{page=9;row=0;}}}
   }
   if(buttons!=0)cached=null;
  }catch(Exception error){
   if(page==16)serverMessage=friendly(error);
   else if(serverSettingsOpen()&&error instanceof IllegalArgumentException&&
       !(page==6&&SERVER_SETTING_ROWS[row]==ServerSetting.NAME))message=error.getMessage();
   else message=friendly(error);
   feedback("error");
  }
  return state();
 }
 private long rateAt,rateDone;private double rate;private String rateTask="";
 /** Smoothed transfer speed and remaining time for byte-based tasks; empty until a stable sample exists. */
 private String transferRate(){
  long now=System.nanoTime();
  if(!busy||total<=1||"REFRESH".equals(task)){rateAt=0;rate=0;rateTask="";return "";}
  if(!task.equals(rateTask)||rateAt==0||completed<rateDone){rateTask=task;rateAt=now;rateDone=completed;rate=0;return "";}
  long elapsed=now-rateAt;
  if(elapsed>=500_000_000L){double sample=(completed-rateDone)*1e9/elapsed;rate=rate==0?sample:rate*0.7+sample*0.3;rateAt=now;rateDone=completed;}
  return rateText(rate,total-completed);
 }
 static String rateText(double bytesPerSecond,long remaining){
  if(bytesPerSecond<32*1024||remaining<=0)return "";
  long seconds=(long)Math.ceil(remaining/bytesPerSecond);
  String left=seconds<60?seconds+" s left":seconds<3600?(seconds+59)/60+" min left":seconds/3600+" h "+seconds%3600/60+" min left";
  return String.format(Locale.ROOT,"  ·  %.1f MB/s  ·  %s",bytesPerSecond/1048576.0,left);
 }
 private String[] state(){
  if((page==15||page==16)&&System.currentTimeMillis()-webStateAt>(webMutating?125:500)){cached=null;webStateAt=System.currentTimeMillis();}
  if(cached!=null)return cached;String[] f=new String[FIELD_COUNT];Arrays.fill(f,"");
  f[0]="Instances";f[1]=serverTabVisible()?"ON":"OFF";f[2]=message;f[3]=code;f[4]=uri;f[5]=localProfileSelected()?"Offline profile":session==null?"Not signed in":session.name;f[6]=detail!=null&&!launchable(detail.version,detail.loader)?"COMING SOON":ProsperoChannel.tempGameTest()&&!localProfileSelected()&&(session==null||!session.valid(System.currentTimeMillis()))?"PLAY - Sign in":detail!=null&&detail.ready?(ProsperoChannel.tempGameTest()?"PLAY":"PLAY DEMO"):"DOWNLOAD & PLAY";if(detail!=null&&experimental(detail.version,detail.loader)&&ProsperoVersions.java17(detail.version)&&f[6].equals("PLAY"))f[6]="EXPERIMENTAL - PLAY";else if(detail!=null&&ProsperoVersions.release121(detail.version)&&developmentTest(detail.version,detail.loader)&&f[6].equals("PLAY"))f[6]=experimental(detail.version,detail.loader)?"EXPERIMENTAL - PLAY":"DEV TEST - PLAY";f[7]=page==0?"L1 / R1 Tabs     L2 / R2 Pages     D-PAD Navigate     X Select":page==10&&(dropdownKind==1||dropdownKind==2)?"D-PAD Choose icon     X Use icon     CIRCLE Cancel":page==10&&dropdownKind==8?"D-PAD / Hover Preview     X Save     CIRCLE Cancel":page==10||page==13?"D-PAD Scroll     X Confirm     CIRCLE Back":page==8?"L2 / R2 Pages     LEFT / RIGHT Pages     CIRCLE Back":page==11||page==7?"LEFT / RIGHT Choose     X Confirm":page==9||page==14?(row==1?"Hold X  Confirm     CIRCLE  Cancel":"X  Select     CIRCLE  Cancel"):busy?"CIRCLE Cancel":"L1 / R1 Pages     X Select     CIRCLE Back     OPTIONS Controls";f[8]=busy?task:localProfileSelected()?"OFFLINE PROFILE":session==null?"MICROSOFT ACCOUNT":"CONNECTED";f[9]=""+selected;f[10]=launch?"LAUNCH":"WAIT";f[11]=""+page;f[12]=""+tab;f[13]=""+library.instances().size();f[14]=""+(selected/8*8);f[15]=""+(top?-1:row);f[16]=detail==null?"":detail.name;f[17]=detail==null?"":detail.version+("fabric".equals(detail.loader)?" / Fabric":" / Vanilla");f[18]=""+(detail==null?1:detail.icon);f[19]=detail==null?"":detail.ready?"READY":"NOT DOWNLOADED";f[20]=""+(total==0?0:Math.min(1000,completed*1000/total));f[21]=busy&&"REFRESH".equals(task)?completed+" / "+total+" checks":total>1?String.format(java.util.Locale.ROOT,"%.0f / %.0f MB",completed/1048576.0,total/1048576.0)+transferRate():"";f[22]=draftName;f[23]=versions.isEmpty()?"Select to refresh versions":versions.get(versionChoice).id()+releaseBadge(versions.get(versionChoice).id());f[24]=""+draftIcon;f[25]=ProsperoLibrary.resolutionLabel(library.settings().resolution);f[26]=""+library.settings().workers;f[27]=library.settings().snapshots?"ON":"OFF";f[28]=top?"TOP":"CONTENT";f[29]=keyboard;f[30]=library.settings().reducedMotion?"ON":"OFF";f[31]=""+key;
  var all=library.instances();int start=selected/8*8;
  f[13]=""+(all.size()+1);for(int i=0;i<8&&start+i<=all.size();i++){int at=32+i*4;if(start+i==all.size()){f[at]="";f[at+2]="-1";f[at+3]="ADD";}else{var instance=all.get(start+i);f[at]=instance.name;f[at+1]=instance.version+("fabric".equals(instance.loader)?" / Fabric":"");f[at+2]=""+instance.icon;f[at+3]=!launchable(instance.version,instance.loader)?"COMING SOON":experimental(instance.version,instance.loader)?"EXPERIMENTAL":ProsperoVersions.release121(instance.version)&&developmentTest(instance.version,instance.loader)?"DEV TEST":"";}}
  if(page==10){List<String> options=choices();f[109]=options.stream().max(Comparator.comparingInt(String::length)).orElse("");int first=dropdownKind==1||dropdownKind==2?0:visibleListFirst(options.size());f[107]=first>0?options.get(first-1):"";f[108]=first+8<options.size()?options.get(first+8):"";f[82]=switch(dropdownKind){case 0->"Choose version";case 1,2->"Choose instance icon";case 3->"Game resolution";case 4->"Parallel downloads";case 15->"Instance settings";case 14->"Java 17 memory";case 6->"Choose loader";case 13->"Open the in-game keyboard";case 7->"Choose key or mouse button";case 8->"Color theme";case 9->"Repair download";case 11->"New server version";case SERVER_SETTING_PICKER->SERVER_SETTING_ROWS[dropdownRow].label;default->"Animated background";};f[83]=""+options.size();f[84]=""+first;for(int i=0;i<8&&first+i<options.size();i++)f[85+i]=options.get(first+i);f[93]=""+dropdownKind;}
  if(page==9&&pendingSodium!=null){
   f[103]="SODIUM";
   String from=pendingSodium.from().split("[+]",2)[0];
   if(!from.matches("[A-Za-z0-9._-]{1,36}"))from="(installed)";
   f[85]="Vitrail 0.13.0-beta works with Sodium 0.9.2 on Fabric 26.3. Replace Sodium "+from+" in this instance? Other mods may need the newer version.";
  }
  if(page==14&&pendingUninstall!=null){f[82]="Uninstall this file?";f[85]=pendingUninstall.filename();f[96]=contentIcons.getOrDefault(pendingUninstall.project(),"");f[70]="Only this file is removed. Worlds and settings are kept. Mods that depend on it may stop working.";}
  if(page==13){
   int count=ProsperoInput.ROWS,first=visibleListFirst(count);
   f[109]=java.util.stream.IntStream.range(0,count).mapToObj(this::bindingLabel).max(Comparator.comparingInt(String::length)).orElse("");
   f[82]="Controller keybinds";f[107]=first>0?bindingLabel(first-1):"";f[108]=first+7<count?bindingLabel(first+7):"";
   f[83]=""+count;f[84]=""+first;
   for(int n=0;n<7&&first+n<count;n++)f[85+n]=bindingLabel(first+n);
   f[70]="Built-in SDL controls. Touchpad clicks apply in gameplay. Controlify manages its own bindings.";
  }
  if(page==8||page==11)f[109]=ProsperoInput.KEYBOARD.get(library.settings().inputExtras[0]);
  if(page==5)f[103]=canUseMods()?"FABRIC":"VANILLA";
  if(page==1)f[82]=draftLoader==1?fabricLabel():"Vanilla";
  if(page==CONTENT_DETAILS){
   f[82]=detailTitle;f[85]=detailStatus;f[86]=detailAction;f[96]=detailImage;f[70]=detailText;f[107]=contentContext();
   f[7]="CIRCLE  Back to "+contentKind.title;
  }
  if(page==12){f[107]=contentContext();f[82]=contentKind.title;f[83]=""+contentTotal;f[84]=""+contentOffset;f[91]=""+contentQueue.size();f[92]=contentQuery.isEmpty()?"Search Modrinth...":contentQuery;f[93]=""+contentRows();f[103]=contentInstalled?"INSTALLED":"BROWSE";f[102]=activeContentIcon;for(int n=0;n<contentRows();n++){
   if(contentInstalled){
    var item=localContent.get(contentOffset+n);
    f[iconsOnly()?32+n:111+n]=(item.disabled()?"[D] ":"[I] ")+item.title();
    if(n<4)f[85+n]=f[iconsOnly()?32+n:111+n];
    f[n<6?96+n:125+n-6]=contentIcons.getOrDefault(item.project(),"");
   }
   else{
    var hit=visibleHit(n);
    boolean queued=contentQueue.stream().anyMatch(q->q.project().equals(hit.id())&&q.kind()==contentKind);
    boolean installed=localContent.stream().anyMatch(i->i.project().equals(hit.id()));
    f[111+n]=(installed?"[I] ":queued?"[X] ":"[ ] ")+hit.title();
    if(n<4)f[85+n]=f[111+n];
    f[32+n]=String.format(Locale.ROOT,"%,d downloads",hit.downloads());
    f[n<6?96+n:125+n-6]=contentIcons.getOrDefault(hit.id(),"");
   }
  }
  f[123]=iconsOnly()?"ICONS":installedGrid?"GRID":"LIST";
  if(!contentInstalled)f[7]="X  Select     SQUARE  Details     L1/R1 or L2/R2  Jump     CIRCLE  Back";
  if(contentInstalled){
   f[7]="SQUARE  Details     "+(contentKind==ProsperoModrinth.Kind.MOD?"X  Toggle     ":"")+"TRIANGLE  Uninstall     L1/R1 or L2/R2  Jump     CIRCLE  Back";
   f[92]=installedQuery.isEmpty()?"Search installed…":installedQuery;
   f[124]=contentKind!=ProsperoModrinth.Kind.MOD?"":installedFilter==0?"All mods":installedFilter==1?"Enabled":"Disabled";
  }
  f[70]=contentInstalled?"":contentKind==ProsperoModrinth.Kind.MOD?"Fabric mods for "+detail.version+". Required dependencies included.":contentKind==ProsperoModrinth.Kind.SHADER&&!canUseMods()?"Shaders require a compatible modded instance.":contentKind==ProsperoModrinth.Kind.SHADER?(ProsperoGraphics.zink(detail.version,detail.loader)?"Iris: use a Fabric instance, install matching Iris from Mods, then choose your pack in-game.":"Vitrail: install the mod from Mods, then choose your pack in-game."):"Downloaded packs are available in Minecraft Resource Packs.";}

  f[80]=localProfileSelected()?"":avatar;f[81]=localProfileSelected()?library.settings().localPlayer:session==null?"Sign in":session.name;f[94]=library.settings().showControls?"ON":"OFF";f[95]=page==12?"SHADOWS: "+shadowScale+"%":launchPrepared?"READY":"WAIT";
  f[77]=""+feedbackSerial;f[78]=feedbackCue;f[79]=library.settings().vibration?"ON":"OFF";
  if(page==15){
   f[7]="CIRCLE  Close browser management";f[107]=web==null?webError:web.status().state();f[108]="";f[109]="";f[110]="";
   var progress=web==null?null:web.transfer();
   if(progress!=null){
    f[7]="Keep browser management open";
    f[107]=progress.phase();f[108]=progress.name();f[109]=progress.total()==0?"-1":Integer.toString(progress.permille());
    f[110]=progress.amount();f[102]="@"+progress.timing();
   }else if(web!=null){var status=web.status();if(!status.addresses().isEmpty()&&status.state().equals("Ready")){
    webAddress=Math.floorMod(webAddress,status.addresses().size());String address="http://"+status.addresses().get(webAddress)+":"+status.port()+"/i";
    f[108]=address;f[109]=webMutating?"BUSY":web.pairing();if(webMutating)f[107]="Transfer in progress";f[110]=(webAddress+1)+" / "+status.addresses().size();
    var qr=ProsperoQrCode.encodeText(address,ProsperoQrCode.Ecc.MEDIUM);StringBuilder matrix=new StringBuilder();int size=qr.size+8;matrix.append(size).append(':');for(int y=-4;y<qr.size+4;y++)for(int x=-4;x<qr.size+4;x++)matrix.append(qr.getModule(x,y)?'1':'0');f[102]=matrix.toString();
   }}
  }
  f[105]=physicalEditing?"PHYSICAL":"CONTROLLER";f[106]=keyboardReturn==3?"Offline username":keyboardReturn==12?(contentInstalled?"Search installed":"Search content"):keyboardReturn==5?"Rename instance":keyboardReturn==16?"Server instance name":page==6&&keyboardReturn==SERVER_SETTINGS_PAGE?SERVER_SETTING_ROWS[row].label:"Instance name";
  if(page==4&&detail!=null&&lastFailure!=null&&detail.id.equals(lastFailure.instance())){
   f[107]=lastFailure.reason().title;f[108]=lastFailure.reason().action;
  }
  if(page==STORAGE_PAGE){
   f[7]="D-PAD  Navigate     X  Select     CIRCLE  Back";
   f[82]=confirmingCleanup?"CONFIRM":usage==null?"WAIT":usage.reclaimable>0?"READY":"EMPTY";
   f[83]=usage==null?"…":ProsperoLibraryUsage.size(Arrays.stream(usage.bytes).sum());
   f[84]=usage==null?"…":ProsperoLibraryUsage.size(usage.reclaimable);
   for(int i=0;i<8;i++)f[85+i]=usage==null?"…":ProsperoLibraryUsage.size(usage.bytes[i]);
   if(usage!=null){
    long largest=Arrays.stream(usage.bytes).max().orElse(0);
    for(int i=0;i<8;i++)f[111+i]=""+Math.round(usage.bytes[i]*1000.0/Math.max(1,largest));
   }
  }
  if(page==2){
   f[7]="L1 / R1  Tabs     X  Select     CIRCLE  Back     OPTIONS  Controls";
   settingsFirst=Math.min(settingsFirst,row);
   if(row>=settingsFirst+SETTINGS_VISIBLE)settingsFirst=row-SETTINGS_VISIBLE+1;
   f[83]=Integer.toString(SETTINGS_ROWS);f[84]=Integer.toString(settingsFirst);
   f[107]=library.settings().serverBeta?"ON":"OFF";
  }
  if(page==SERVER_SETTINGS_PAGE){
   f[7]="D-PAD  Navigate     X  Edit     CIRCLE  Servers";
   f[90]=library.selectedServer().name();
   for(int i=0;i<SERVER_SETTING_ROWS.length;i++){
    var setting=SERVER_SETTING_ROWS[i];
    String value=serverSettingValue(setting);
    f[32+i]=setting.label;
    if(setting==ServerSetting.SEED&&!consoleSeedEditable){f[42+i]="Set by the existing world";f[52+i]="LOCKED";}
    else if(value.isEmpty())f[42+i]=setting==ServerSetting.SEED?"Random":"Blank";
    else if(setting.textLimit==0&&setting.options.isEmpty()){f[42+i]=Boolean.parseBoolean(value)?"On":"Off";f[52+i]="TOGGLE";}
    else f[42+i]=setting.options.isEmpty()?value:serverOptionLabel(value);
   }
  }
  if(page==16){
   var profile=library.selectedServer();
   var release=ProsperoDedicatedServer.RELEASES.stream().filter(r->r.version().equals(profile.version())).findFirst().orElseThrow();
   Path home=serverHome();
   f[7]=serverPreparing?"CIRCLE  Cancel download":serverConsent?"X  Accept     CIRCLE  Back":
       hosted==null?"L1 / R1  Tabs     D-PAD  Navigate     X  Select     CIRCLE  Instances":
       hosted.status==ProsperoDedicatedServer.Session.Status.RUNNING?"Hold X  Save and stop":hosted.finished()?"X  Return to launcher":"Saving or starting. Please wait.";
   var profiles=library.serverInstances();
   int first=Math.min(serverFirst,Math.max(0,profiles.size()-SERVER_ROWS));
   f[91]=""+first;f[92]=""+profiles.size();f[93]=""+profiles.indexOf(profile);
   for(int i=0;i<SERVER_ROWS&&first+i<profiles.size();i++){
    var item=profiles.get(first+i);
    f[32+2*i]=item.name();f[33+2*i]="Vanilla "+item.version();
   }
   f[82]=profile.version();f[90]=profile.name();
   f[83]=serverPreparing?"PREPARING":hosted!=null?hosted.status.name():serverConsent?"EULA":"SELECT";
   f[84]=hosted==null?"":hosted.address();
   f[85]=Files.isRegularFile(home.resolve("world").resolve("level.dat"),LinkOption.NOFOLLOW_LINKS)?"Existing world":"New world";
   f[86]=Files.isRegularFile(home.resolve("server.jar"),LinkOption.NOFOLLOW_LINKS)?"Stored locally":Long.toString(Math.round(release.size()/1048576.0))+" MB download";
   f[87]=serverMessage;
   f[107]=web==null?webError:web.status().state();f[108]="";f[109]="";
   if(serverWeb&&web!=null){var status=web.status();if(!status.addresses().isEmpty()&&status.state().equals("Ready")){
    f[108]=status.addresses().get(0)+":"+status.port()+"/s";f[109]=web.pairing();
    var qr=ProsperoQrCode.encodeText("http://"+f[108],ProsperoQrCode.Ecc.MEDIUM);StringBuilder matrix=new StringBuilder();int size=qr.size+8;matrix.append(size).append(':');for(int y=-4;y<qr.size+4;y++)for(int x=-4;x<qr.size+4;x++)matrix.append(qr.getModule(x,y)?'1':'0');f[102]=matrix.toString();}}
   if(hosted!=null&&hosted.status==ProsperoDedicatedServer.Session.Status.RUNNING)
    f[88]="Online  ·  "+hosted.players().size()+" / "+hosted.maxPlayers()+" players  ·  up "+uptime(hosted.uptimeSeconds());
   else if(hosted!=null)f[88]="";
   f[89]=hosted==null?"":String.join(", ",hosted.players());if(f[89].length()>200)f[89]=f[89].substring(0,197)+"...";
   if(serverPreparing)f[21]=String.format(Locale.ROOT,"%.0f / %.0f MB",completed/1048576.0,total/1048576.0)+transferRate();
  }
  f[104]=""+(page==10&&dropdownKind==8?row:library.settings().theme);f[75]=""+library.settings().background;f[76]=BACKGROUNDS[library.settings().background-1];
  f[73]=ProsperoChannel.label();f[74]=page==8?""+guideSection:"";
  f[71]=ProsperoChannel.tempGameTest()?"LOCAL":ProsperoChannel.offline()&&offlineAccount!=null&&offlineAccount.valid(System.currentTimeMillis())?"OFFLINE":"";f[72]=ProsperoChannel.tempGameTest()?library.settings().localPlayer:offlineAccount==null?"":offlineAccount.name;
  f[69]=detail!=null&&launchable(detail.version,detail.loader)?"SUPPORTED":"PENDING";if(page!=12&&page!=13&&page!=14&&page!=CONTENT_DETAILS)f[70]=versions.isEmpty()?"":snapshot(versions.get(versionChoice).id())?versions.get(versionChoice).id()+" / supported snapshot. Use a separate world.":draftSupported(versions.get(versionChoice).id())?(ProsperoChannel.tempGameTest()?versions.get(versionChoice).id()+" use a Microsoft account or an offline profile.":versions.get(versionChoice).id()+" demo can launch on this build."):"Download available. Play support coming soon.";f[68]=library.settings().showIntro?"ON":"OFF";f[67]="Data and downloads: "+library.root;f[66]=lowercase?"LOWER":"UPPER";f[64]=busy?"BUSY":"IDLE";f[65]=detail!=null&&ProsperoGraphics.zink(detail.version,detail.loader)?detail.version+" full game / native GLFW/Zink gameplay":detail!=null&&!launchable(detail.version,detail.loader)?"Download available. Play support coming soon.":detail!=null&&snapshot(detail.version)?detail.version+" / native SDL gameplay":((detail==null?"26.3":detail.version)+(ProsperoChannel.tempGameTest()?" full game / native ":" demo / native ")+(detail!=null&&"26.2".equals(detail.version)?"GLFW/SDL gameplay":"SDL gameplay"));if(page==4&&!busy&&detail!=null&&detail.id.equals(migratingId))f[2]=migrationStatus;return cached=f;
 }
 synchronized String[] arguments(Path ignoredWork,Path ignoredAssets)throws Exception {
  if(!launch||detail==null||receipt==null)throw new IllegalStateException("No installed instance selected");
  if(offlineLaunch){if(!ProsperoChannel.offline())throw new java.io.IOException("Offline launch is unavailable in the Demo branch");offlineAccount=ProsperoOfflineAccount.load(library.root,System.currentTimeMillis());if(offlineAccount==null)throw new java.io.IOException("Offline profile needs verification");}
  boolean local=!localLaunchName.isEmpty();
  if(local){
   if(!ProsperoChannel.tempGameTest())throw new java.io.IOException("Local profiles are unavailable in this build.");
   ProsperoLibrary.localPlayerName(localLaunchName);
  }
  boolean full=ProsperoChannel.tempGameTest()&&!offlineLaunch&&!local;
  if(full&&(session==null||!session.valid(System.currentTimeMillis())))throw new java.io.IOException("Your session expired. Sign in again before launching.");
  String player=local?localLaunchName:full?session.name:offlineLaunch?offlineAccount.name:"PS5Demo",id=local?UUID.nameUUIDFromBytes(("OfflinePlayer:"+localLaunchName).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString():full?session.id:offlineLaunch?offlineAccount.id:UUID.nameUUIDFromBytes("OfflinePlayer:PS5Demo".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
  java.util.List<String> args=new java.util.ArrayList<>(java.util.List.of("--username",player,"--uuid",id,"--accessToken",full?session.accessToken():"0","--version",detail.version,"--versionType",snapshot(detail.version)?"snapshot":"release","--gameDir",library.game(detail).toString(),"--assetsDir",cacheRoot.resolve("assets").toString(),"--assetIndex",receipt.assetIndex,"--width",""+ProsperoLibrary.RESOLUTIONS[library.settings().resolution][0],"--height",""+ProsperoLibrary.RESOLUTIONS[library.settings().resolution][1]));if(!full&&!local){args.add(0,"--disableChat");args.add(0,"--disableMultiplayer");if(!offlineLaunch)args.add(0,"--demo");}  if(ProsperoGraphics.vulkan(detail.version,receipt.window))java.util.Collections.addAll(args,"--graphicsBackend","vulkan");return args.toArray(String[]::new);
 }
 @Override public String toString(){return "ProsperoCraft launcher [credentials redacted]";}
}
