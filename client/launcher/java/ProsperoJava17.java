/* SPDX-License-Identifier: GPL-3.0-or-later */
import java.io.*;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

/** Transfer the verified Vanilla launch across LoadExec without persisting plaintext credentials. */
final class ProsperoJava17 {
 // The PS5 Java 17 image omits java.naming. Log4j 2.17.0 resolves
 // javax.naming.Context even with JNDI disabled. Gson 2.8.8 also needs
 // java.sql.Time. Use the 1.20.1 logging set and Gson for these releases.
 private static boolean legacyLibraries(String version){
  return switch(version){
   case "1.18","1.18.1","1.18.2","1.19","1.19.1","1.19.2" -> true;
   default -> false;
  };
 }
 static boolean needsLibraryRefresh(ProsperoInstall.Receipt r){
  return legacyLibraries(r.version)&&r.classpath.stream().anyMatch(path->
    path.startsWith("libraries/com/google/code/gson/gson/2.8.")||
    path.startsWith("libraries/org/apache/logging/log4j/log4j-core/2.17.0/")||
    path.startsWith("libraries/org/apache/logging/log4j/log4j-slf4j18-impl/"));
 }
 static ProsperoInstall.FilePin override(String version,String name)throws IOException{
  if(legacyLibraries(version)){
   var pin=switch(name.substring(0,name.lastIndexOf(':'))){
    case "com.google.code.gson:gson" -> pin("com/google/code/gson/gson/2.10/gson-2.10.jar","dd9b193aef96e973d5a11ab13cd17430c2e4306b",286235);
    case "org.apache.logging.log4j:log4j-api" -> pin("org/apache/logging/log4j/log4j-api/2.19.0/log4j-api-2.19.0.jar","ea1b37f38c327596b216542bc636cfdc0b8036fa",317566);
    case "org.apache.logging.log4j:log4j-core" -> pin("org/apache/logging/log4j/log4j-core/2.19.0/log4j-core-2.19.0.jar","3b6eeb4de4c49c0fe38a4ee27188ff5fee44d0bb",1864386);
    case "org.apache.logging.log4j:log4j-slf4j18-impl" -> pin("org/apache/logging/log4j/log4j-slf4j2-impl/2.19.0/log4j-slf4j2-impl-2.19.0.jar","5c04bfdd63ce9dceb2e284b81e96b6a70010ee10",27721);
    case "org.slf4j:slf4j-api" -> pin("org/slf4j/slf4j-api/2.0.1/slf4j-api-2.0.1.jar","f48d81adce2abf5ad3cfe463df517952749e03bc",61388);
    default -> null;
   };
   if(pin!=null)return pin;
  }
  // Pair the 1.18.x modules with our 3.3.1 native port using the 1.19 pins.
  if(!version.startsWith("1.18")||!name.startsWith("org.lwjgl:"))return null;
  return switch(name.split(":")[1]){
   case "lwjgl" -> pin("org/lwjgl/lwjgl/3.3.1/lwjgl-3.3.1.jar","ae58664f88e18a9bb2c77b063833ca7aaec484cb",724243);
   case "lwjgl-jemalloc" -> pin("org/lwjgl/lwjgl-jemalloc/3.3.1/lwjgl-jemalloc-3.3.1.jar","a817bcf213db49f710603677457567c37d53e103",36601);
   case "lwjgl-openal" -> pin("org/lwjgl/lwjgl-openal/3.3.1/lwjgl-openal-3.3.1.jar","2623a6b8ae1dfcd880738656a9f0243d2e6840bd",88237);
   case "lwjgl-opengl" -> pin("org/lwjgl/lwjgl-opengl/3.3.1/lwjgl-opengl-3.3.1.jar","831a5533a21a5f4f81bbc51bb13e9899319b5411",921563);
   case "lwjgl-glfw" -> pin("org/lwjgl/lwjgl-glfw/3.3.1/lwjgl-glfw-3.3.1.jar","cbac1b8d30cb4795149c1ef540f912671a8616d0",128801);
   case "lwjgl-stb" -> pin("org/lwjgl/lwjgl-stb/3.3.1/lwjgl-stb-3.3.1.jar","b119297cf8ed01f247abe8685857f8e7fcf5980f",112380);
   case "lwjgl-tinyfd" -> pin("org/lwjgl/lwjgl-tinyfd/3.3.1/lwjgl-tinyfd-3.3.1.jar","0ff1914111ef2e3e0110ef2dabc8d8cdaad82347",6767);
   default -> throw new IOException("Unknown 1.18 library");
  };
 }
 private static ProsperoInstall.FilePin pin(String path,String hash,long size){
  return new ProsperoInstall.FilePin("libraries/"+path,"https://libraries.minecraft.net/"+path,hash,size);
 }
 static String binding(ProsperoInstall.Receipt r)throws IOException{
  if(!ProsperoVersions.java17(r.version)||r.javaMajor!=17||!"GLFW".equals(r.window)||!"ZINK".equals(r.renderer)
     ||r.classpath.isEmpty()||r.classpath.size()>128||!r.classpath.get(0).equals("versions/"+r.version+"/client.jar"))
   throw new IOException("Invalid Java 17 installation. Repair this instance.");
  String group=switch(r.version){case "1.20.2","1.20.3","1.20.4"->"332";default->"331";};
  var modules=new java.util.HashSet<String>();
  for(String entry:r.classpath)if(entry.startsWith("libraries/org/lwjgl/")){
   String module=entry.split("/")[3];
   String revision="3.3."+group.charAt(2);
   if(!entry.equals("libraries/org/lwjgl/"+module+"/"+revision+"/"+module+"-"+revision+".jar")||!modules.add(module))
    throw new IOException("Mismatched Java 17 graphics libraries");
  }
  if(!modules.equals(java.util.Set.of("lwjgl","lwjgl-glfw","lwjgl-jemalloc","lwjgl-openal","lwjgl-opengl","lwjgl-stb","lwjgl-tinyfd")))
   throw new IOException("Incomplete Java 17 graphics libraries");
  return group;
 }
 // Keep the 352 native handoff intact. The worker needs the preset before JNI startup.
 static void saveHeap(Path path,int gib)throws IOException{
  if(gib<2||gib>8)throw new IOException("Invalid Java 17 memory setting");
  Files.deleteIfExists(path);
  Files.write(path,new byte[]{(byte)('0'+gib)},StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
 }
 static String prepare(Path path,Path cache,ProsperoInstall.Receipt r,String[] args)throws Exception{
  return prepare(path,cache,r,args,java.util.List.of());
 }
 static String prepare(Path path,Path cache,ProsperoInstall.Receipt r,String[] args,java.util.List<String> fabric)throws Exception{
  String group=binding(r);
  if(!fabric.isEmpty()&&(!ProsperoFabric.java17Supported(r.version)||fabric.size()>64))throw new IOException("Invalid Java 17 Fabric profile");
  var bytes=new ByteArrayOutputStream();
  try(var out=new DataOutputStream(bytes)){
   out.writeUTF(r.version);
   out.writeShort(r.classpath.size());
   for(String entry:r.classpath)out.writeUTF(ProsperoInstall.relative(cache,entry).toAbsolutePath().toString());
   out.writeShort(args.length);
   for(String value:args)out.writeUTF(value);
   // Vanilla retains the original packet format. Only verified profile entries follow the arguments.
   if(!fabric.isEmpty()){
    out.writeUTF("fabric");
    out.writeShort(fabric.size());
    for(String entry:fabric)out.writeUTF(ProsperoInstall.relative(cache,entry).toAbsolutePath().toString());
   }
  }
  if(bytes.size()>131044)throw new IOException("Java 17 launch options too large");
  byte[] key=new byte[32],iv=new byte[12];
  var random=new SecureRandom();random.nextBytes(key);random.nextBytes(iv);
  var cipher=Cipher.getInstance("AES/GCM/NoPadding");
  cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
  byte[] sealed=cipher.doFinal(bytes.toByteArray());
  Files.deleteIfExists(path);
  try(var out=Files.newOutputStream(path,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)){
   out.write(iv);out.write(sealed);
  }
  return group+"-"+HexFormat.of().formatHex(key);
 }
}
