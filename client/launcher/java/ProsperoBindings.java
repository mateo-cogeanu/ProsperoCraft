/** Parent binding verification and scoped audio warmup through the game loader. */
final class ProsperoBindings {
 static void verify(ClassLoader owner)throws ClassNotFoundException {
  for(String name:new String[]{"org.lwjgl.openal.ALC","org.lwjgl.openal.ALC10","org.lwjgl.openal.ALC11","org.lwjgl.openal.ALCCapabilities","org.lwjgl.openal.AL","org.lwjgl.openal.AL10","org.lwjgl.openal.AL11","org.lwjgl.openal.ALCapabilities"}){
   if(Class.forName(name,false,owner).getClassLoader()!=owner)throw new ClassNotFoundException("Packaged LWJGL binding owner mismatch");
  }
 }
 static boolean warmAudioFor(String version,String loader){
  return "fabric".equals(loader)&&("1.21.1".equals(version)||"1.21.11".equals(version));
 }
 // Exercise the real reserved mixer and JNI dispatch before Knot loads its mods.
 // Keep the library resident. Minecraft opens its own device and context later.
 static void warmAudio(Class<?> alc,java.util.function.Consumer<String> stage)throws Exception{
  var current=alc.getMethod("alcGetCurrentContext");
  var open=alc.getMethod("alcOpenDevice",CharSequence.class);
  var create=alc.getMethod("alcCreateContext",long.class,java.nio.IntBuffer.class);
  var bind=alc.getMethod("alcMakeContextCurrent",long.class);
  var destroy=alc.getMethod("alcDestroyContext",long.class);
  var close=alc.getMethod("alcCloseDevice",long.class);
  stage.accept("PS5_AUDIO_WARMUP check");
  if((long)current.invoke(null)!=0){stage.accept("PS5_AUDIO_WARMUP already active");return;}
  stage.accept("PS5_AUDIO_WARMUP open");
  long device=(long)open.invoke(null,(Object)null);
  if(device==0){stage.accept("PS5_AUDIO_WARMUP no device");return;}
  try{
   stage.accept("PS5_AUDIO_WARMUP create");
   long context=(long)create.invoke(null,device,null);
   if(context==0){stage.accept("PS5_AUDIO_WARMUP no context");return;}
   try{
    stage.accept("PS5_AUDIO_WARMUP bind");
    if(!(boolean)bind.invoke(null,context)){stage.accept("PS5_AUDIO_WARMUP bind refused");return;}
    try{
     stage.accept("PS5_AUDIO_WARMUP mixing");
     Thread.sleep(32); // Give the 256-frame, 48 kHz backend several silent periods.
    }finally{
     if(!(boolean)bind.invoke(null,0L))throw new IllegalStateException("Audio warmup detach failed");
    }
   }finally{
    stage.accept("PS5_AUDIO_WARMUP destroy");
    destroy.invoke(null,context);
   }
  }finally{
   stage.accept("PS5_AUDIO_WARMUP close");
   if(!(boolean)close.invoke(null,device))throw new IllegalStateException("Audio warmup close failed");
  }
  stage.accept("PS5_AUDIO_WARMUP complete");
 }
}
