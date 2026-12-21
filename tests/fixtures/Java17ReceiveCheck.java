import java.nio.file.*;
import java.net.URL;

public class Java17ReceiveCheck {
 public static void main(String[] args)throws Exception{
  var method=HelloLts.class.getDeclaredMethod("readLaunch",Path.class,String.class);
  method.setAccessible(true);
  var option=HelloLts.class.getDeclaredMethod("option",String.class);
  option.setAccessible(true);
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
   try(var loader=new java.net.URLClassLoader(urls,ClassLoader.getPlatformClassLoader())){
    Class.forName("prosperocraft.lwjgl"+key.substring(0,3)+".Bootstrap",false,loader);
    var main=Class.forName("net.minecraft.client.main.Main",false,loader);
    Thread self=Thread.currentThread();
    ClassLoader previous=self.getContextClassLoader();
    self.setContextClassLoader(loader);
    try{
     main.getMethod("main",String[].class).invoke(null,(Object)new String[0]);
     throw new AssertionError("Unexpected launch");
    }catch(java.lang.reflect.InvocationTargetException x){
     var cause=x.getCause();
     if(!cause.getClass().getName().equals("joptsimple.MissingRequiredOptionsException")
        ||!cause.getMessage().contains("accessToken")||!cause.getMessage().contains("version"))throw x;
    }finally{self.setContextClassLoader(previous);}
   }
   System.out.println("PASS Java 17 consumed "+v+" "+urls.length+" entries");
  }
 }
}
