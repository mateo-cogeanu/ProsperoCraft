/* SPDX-License-Identifier: GPL-3.0-or-later */
import java.io.*;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

/** Transfer the verified Vanilla launch across LoadExec without persisting plaintext credentials. */
final class ProsperoJava17 {
 // Minecraft 1.18.x uses 3.2.2. Pair all seven modules with our 3.3.1 native
 // port using the publisher's 1.19 pins. Use the 1.18.2 logging set consistently.
 static ProsperoInstall.FilePin override(String version,String name)throws IOException{
  if(!version.startsWith("1.18")||!(name.startsWith("org.lwjgl:")||name.startsWith("org.apache.logging.log4j:")))return null;
  return switch(name.split(":")[1]){
   case "lwjgl" -> pin("org/lwjgl/lwjgl/3.3.1/lwjgl-3.3.1.jar","ae58664f88e18a9bb2c77b063833ca7aaec484cb",724243);
   case "lwjgl-jemalloc" -> pin("org/lwjgl/lwjgl-jemalloc/3.3.1/lwjgl-jemalloc-3.3.1.jar","a817bcf213db49f710603677457567c37d53e103",36601);
   case "lwjgl-openal" -> pin("org/lwjgl/lwjgl-openal/3.3.1/lwjgl-openal-3.3.1.jar","2623a6b8ae1dfcd880738656a9f0243d2e6840bd",88237);
   case "lwjgl-opengl" -> pin("org/lwjgl/lwjgl-opengl/3.3.1/lwjgl-opengl-3.3.1.jar","831a5533a21a5f4f81bbc51bb13e9899319b5411",921563);
   case "lwjgl-glfw" -> pin("org/lwjgl/lwjgl-glfw/3.3.1/lwjgl-glfw-3.3.1.jar","cbac1b8d30cb4795149c1ef540f912671a8616d0",128801);
   case "lwjgl-stb" -> pin("org/lwjgl/lwjgl-stb/3.3.1/lwjgl-stb-3.3.1.jar","b119297cf8ed01f247abe8685857f8e7fcf5980f",112380);
   case "lwjgl-tinyfd" -> pin("org/lwjgl/lwjgl-tinyfd/3.3.1/lwjgl-tinyfd-3.3.1.jar","0ff1914111ef2e3e0110ef2dabc8d8cdaad82347",6767);
   case "log4j-slf4j18-impl" -> pin("org/apache/logging/log4j/log4j-slf4j18-impl/2.17.0/log4j-slf4j18-impl-2.17.0.jar","bd7f6c0b9224dd214afb4e684957e2349b529a8d",21244);
   case "log4j-api" -> pin("org/apache/logging/log4j/log4j-api/2.17.0/log4j-api-2.17.0.jar","bbd791e9c8c9421e45337c4fe0a10851c086e36c",301776);
   case "log4j-core" -> pin("org/apache/logging/log4j/log4j-core/2.17.0/log4j-core-2.17.0.jar","fe6e7a32c1228884b9691a744f953a55d0dd8ead",1789339);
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
 static String prepare(Path path,Path cache,ProsperoInstall.Receipt r,String[] args)throws Exception{
  String group=binding(r);
  var bytes=new ByteArrayOutputStream();
  try(var out=new DataOutputStream(bytes)){
   out.writeUTF(r.version);
   out.writeShort(r.classpath.size());
   for(String entry:r.classpath)out.writeUTF(ProsperoInstall.relative(cache,entry).toAbsolutePath().toString());
   out.writeShort(args.length);
   for(String value:args)out.writeUTF(value);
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
