import java.nio.file.*;
import java.net.URL;

public class Java17ReceiveCheck {
 public static void main(String[] args)throws Exception{
  var method=HelloLts.class.getDeclaredMethod("readLaunch",Path.class,String.class);
  method.setAccessible(true);
  var option=HelloLts.class.getDeclaredMethod("option",String.class);
  option.setAccessible(true);
  var mount=HelloLts.class.getDeclaredMethod("mountClient",URL.class);
  var resources=HelloLts.class.getDeclaredMethod("checkResources",ClassLoader.class,FileSystem.class);
  var log=HelloLts.class.getDeclaredField("log");
  mount.setAccessible(true);
  resources.setAccessible(true);
  log.setAccessible(true);
  log.set(null,new java.io.PrintWriter(System.out,true));
  for(String v:new String[]{"1.18","1.18.1","1.18.2","1.19","1.19.1","1.19.2","1.19.3","1.19.4","1.20","1.20.1","1.20.2","1.20.3","1.20.4"}){
   Path file=Path.of(args[0],v);
   String key=Files.readString(Path.of(args[0],v+".test-key"));
   var data=Files.readAllBytes(file);
   data[17]^=1;Files.write(file,data);
   try{method.invoke(null,file,key);throw new AssertionError("Accepted modified packet");}
   catch(java.lang.reflect.InvocationTargetException x){if(!(x.getCause() instanceof javax.crypto.AEADBadTagException))throw x;}
   data[17]^=1;Files.write(file,data);
   URL[] urls=(URL[])method.invoke(null,file,key);
   if(Files.exists(file)||!urls[1].getPath().endsWith("/versions/"+v+"/client.jar")||
    !urls[0].getPath().endsWith("/lwjgl"+key.substring(0,3)+".jar")||
    !"/example/My World".equals(option.invoke(null,"--gameDir")))throw new AssertionError(v);
   Path cache=Path.of(args[1]);
   urls[0]=Path.of(args[2], "lwjgl"+key.substring(0,3)+".jar").toUri().toURL();
   urls[1]=cache.resolve(v+"-client.jar").toUri().toURL();
   try(var loader=new java.net.URLClassLoader(urls,ClassLoader.getPlatformClassLoader());
       var fs=(FileSystem)mount.invoke(null,urls[1])){
    resources.invoke(null,loader,fs);
    String expected=key.startsWith("331-")?"3.3.1 build 7":"3.3.2+13";
    if(!expected.equals(loader.loadClass("org.lwjgl.Version").getMethod("getVersion").invoke(null)))
     throw new AssertionError("Wrong LWJGL version for "+v);
    Class.forName("prosperocraft.lwjgl"+key.substring(0,3)+".Bootstrap",false,loader);
    var main=Class.forName("net.minecraft.client.main.Main",false,loader);
    Thread self=Thread.currentThread();
    ClassLoader previous=self.getContextClassLoader();
    self.setContextClassLoader(loader);
    try{
     // Force the logging path that runs after argument parsing on the console.
     Class.forName("org.apache.logging.log4j.core.LoggerContext",true,loader);
     Object logger=loader.loadClass("org.slf4j.LoggerFactory").getMethod("getLogger",String.class).invoke(null,"launch-test");
     if(!logger.getClass().getName().equals("org.apache.logging.slf4j.Log4jLogger"))
      throw new AssertionError("Missing logging provider for "+v);
     main.getMethod("main",String[].class).invoke(null,(Object)new String[0]);
     throw new AssertionError("Unexpected launch");
    }catch(java.lang.reflect.InvocationTargetException x){
     var cause=x.getCause();
     if(!cause.getClass().getName().equals("joptsimple.MissingRequiredOptionsException")
        ||!cause.getMessage().contains("accessToken")||!cause.getMessage().contains("version"))throw x;
    }finally{self.setContextClassLoader(previous);}
   }
   Path packet=Path.of(args[0],v+".fabric");
   if(Files.exists(packet)){
    URL[] profile=(URL[])method.invoke(null,packet,Files.readString(Path.of(args[0],v+".fabric-key")));
    profile[0]=urls[0];profile[1]=urls[1];profile[2]=Path.of(args[2],"mixin-logging.jar").toUri().toURL();
    var configure=HelloLts.class.getDeclaredMethod("configureFabric",URL[].class);
    configure.setAccessible(true);
    configure.invoke(null,(Object)profile);
    var constructor=HelloLts.class.getDeclaredConstructor(URL[].class);
    constructor.setAccessible(true);
    try(var loader=constructor.newInstance((Object)profile)){
     if(!v.equals(System.getProperty("fabric.gameVersion")))throw new AssertionError(v);
     java.util.Collections.list(loader.getResources("org/objectweb/asm/ClassReader.class")).stream()
       .reduce((a,b)->{throw new AssertionError("Duplicate ASM");}).orElseThrow();
     Class.forName("net.fabricmc.loader.impl.launch.knot.KnotClient",true,loader);
     Class.forName("org.spongepowered.asm.mixin.transformer.MixinConfig",false,loader).getDeclaredFields();
     Class.forName("org.spongepowered.asm.mixin.refmap.ReferenceMapper",false,loader).getDeclaredFields();
     if(!loader.getResource("mappings/mappings.tiny").toString().contains("intermediary-"+v+".jar"))throw new AssertionError(v);
     System.out.println("PASS Fabric Knot, mappings, Mixin and ASM "+v);
    }
   }
   System.out.println("PASS Java 17 consumed "+v+" "+urls.length+" entries");
  }
 }
}
