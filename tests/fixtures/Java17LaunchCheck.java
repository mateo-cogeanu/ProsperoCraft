import java.nio.file.*;
import java.util.*;
import com.google.gson.JsonParser;

public class Java17LaunchCheck {
 public static void main(String[] args)throws Exception{
  Path cache=Path.of(args[0]),dir=Path.of(args[1]);
  for(String version:List.of("1.18","1.18.1","1.18.2","1.19","1.19.1","1.19.2","1.19.3","1.19.4","1.20","1.20.1","1.20.2","1.20.3","1.20.4")){
   boolean fabric=Set.of("1.18","1.20.1","1.20.4").contains(version);
   if(!ProsperoVersions.catalog(version,"release",false)||ProsperoVersions.catalog(version,"snapshot",true)
      ||!ProsperoLauncher.launchable(version,"vanilla")
      ||ProsperoLauncher.developmentTest(version,"vanilla")||ProsperoLauncher.experimental(version,"vanilla")==version.equals("1.20.1")
      ||ProsperoLauncher.launchable(version,"fabric")!=fabric||ProsperoLauncher.experimental(version,"fabric")!=fabric||ProsperoLauncher.launchable(version,"forge")
      ||ProsperoLauncher.launchable(version,"neoforge"))throw new AssertionError(version);
   var meta=JsonParser.parseString(Files.readString(cache.resolve(version+".json"))).getAsJsonObject();
   var r=new ProsperoInstall.Receipt();
   r.version=version;r.window="GLFW";r.renderer="ZINK";r.javaMajor=meta.getAsJsonObject("javaVersion").get("majorVersion").getAsInt();
   r.classpath.add("versions/"+version+"/client.jar");
   for(var item:meta.getAsJsonArray("libraries")){
    var lib=item.getAsJsonObject();String name=lib.get("name").getAsString();
    if(name.contains(":natives-")||(name.startsWith("io.netty:netty-transport-native-")&&name.split(":").length>3)||!ProsperoInstall.allowed(lib))continue;
    if(lib.has("natives"))continue;
    var override=ProsperoJava17.override(version,name);
    if(override!=null){r.classpath.add(override.path());continue;}
    var artifact=lib.getAsJsonObject("downloads").getAsJsonObject("artifact");
    if(artifact!=null)r.classpath.add("libraries/"+artifact.get("path").getAsString());
   }
   for(String path:r.classpath)if(path.startsWith("libraries/")&&!Files.isRegularFile(cache.resolve(path)))throw new AssertionError(path);
   String group=version.matches("1[.]20[.][234]")?"332":"331";
   Path packet=dir.resolve(version);
   String ticket=ProsperoJava17.prepare(packet,cache,r,new String[]{"--version",version,"--assetIndex",meta.getAsJsonObject("assetIndex").get("id").getAsString(),"--gameDir","/example/My World","--accessToken","synthetic-test-value"});
   if(!ticket.startsWith(group+"-")||new String(Files.readAllBytes(packet),java.nio.charset.StandardCharsets.ISO_8859_1).contains("synthetic-test-value"))throw new AssertionError();
   Files.writeString(dir.resolve(version+".test-key"),ticket);
   if(fabric && args.length>2){
    Path game=Files.createDirectories(dir.resolve("game-"+version));
    ProsperoFabric.prepareJava17Cache(game,version);
    ProsperoFabric.prepareJava17Cache(game,version);
    var provider=new ProsperoFabric(cache);
    provider.install(version,(message,done,total)->{},()->false);
    var libraries=provider.java17Libraries(version);
    var real=ProsperoJava17.prepare(dir.resolve(version+".fabric"),cache,r,
      new String[]{"--version",version,"--assetIndex","fixture","--gameDir",game.toString()},libraries);
    Files.writeString(dir.resolve(version+".fabric-key"),real);
   }
   r.classpath.remove(r.classpath.stream().filter(n->n.contains("/org/lwjgl/")).findFirst().orElseThrow());
   try{ProsperoJava17.binding(r);throw new AssertionError("Missing module accepted");}catch(java.io.IOException expected){}
   System.out.println("PASS "+version+" -> "+group);
  }
  for(String id:List.of("1.20.0","1.20.5","1.20.6","1.20.40","1.20-pre1"))
   if(ProsperoVersions.catalog(id,"release",true))throw new AssertionError(id);
  if(!ProsperoLauncher.launchable("1.21.1","fabric")||!ProsperoLauncher.launchable("26.3","vanilla")||!ProsperoLauncher.serverBeta())throw new AssertionError("existing routes");
 }
}
