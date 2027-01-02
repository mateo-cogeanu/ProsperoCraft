/* SPDX-License-Identifier: GPL-3.0-or-later */
#include "demo_renderer.hpp"
#include "pad.h"
#include "jni_checks.hpp"
#include "../ports/zink/submit_policy.hpp"
#include "../startup/shader_cache_budget.hpp"
#include <cerrno>
#include <time.h>
#include <cstdarg>
#include <cstdio>
#include <cstring>
#include <fcntl.h>
#include <pthread.h>
#include <pthread_np.h>
#include <sys/stat.h>
#include <cstdlib>
#include <unistd.h>
#ifdef PROSPERO_JAVA17_WORKER
#include "heap.hpp"
#include "thread_stacks.hpp"
static const char* worker_heap="-Xmx2048m";
#endif
extern "C" int ps5shaderc_fault_begin(void);
// The Java 17 exception trace extension does not exist in the Java 21 VM.
#ifdef JNI_VERSION_21
#define LTS_MAJOR "21"
#else
#define LTS_MAJOR "17"
extern "C" void JVM_PS5SetExceptionTraceEnabled(bool);
#endif
extern "C" unsigned ps5shaderc_fault_extended_status(unsigned*);
extern "C" void ps5shaderc_fault_end(void);
extern "C" void ps5shaderc_fault_set_probe_stack(uintptr_t, uintptr_t, uintptr_t, uintptr_t);
extern "C" char __lts_jvm_text_start[], __eh_frame_start[];
using Initializer=void(*)();
extern "C" Initializer __jvm_init_array_start[],__jvm_init_array_end[];
extern "C" unsigned ps5DemoPresentationTargetHz() noexcept { return 60; }
struct VkInstance_T;
using VulkanLoader = void (*(*)(VkInstance_T*, const char*))();
extern "C" bool SDL_SetHint(const char*, const char*);
extern "C" int glfwInit();
extern "C" void glfwTerminate();
extern "C" void glfwInitHint(int, int);
extern "C" void glfwInitVulkanLoader(VulkanLoader);
extern "C" void (*vkGetInstanceProcAddr(VkInstance_T*, const char*))();
extern "C" void prospero_graphics_init();
extern "C" int client_wsi_videoout_prepare();
extern "C" int clientgpu_ps5zink_prepare_screen();
extern "C" int clientgpu_present_worker_preinit();
extern "C" int clientgpu_mutex_preinit();
extern "C" int clientgpu_condition_preinit();
extern "C" int prospero_sdl_mutex_preinit();
extern "C" int prospero_sdl_condition_preinit();
extern "C" int prospero_sdl_tls_preinit();
extern "C" int prospero_ffi_reserve_prime();
extern "C" int client_ps5_audio_worker_preinit();
extern "C" int client_ps5_audio_event_preinit();
extern "C" int sceAudioOutInit();
extern "C" int sceAudioOutOpen(int, int, int, unsigned, unsigned, unsigned);
extern "C" int sceAudioOutClose(int);
extern "C" char* client_startup_openal_getenv(const char*);
extern "C" jint ps5_ps5openal_JNI_OnLoad(JavaVM*, void*);
extern "C" {
int client_ps5_audio_early_init_result = INT32_MIN;
int client_ps5_audio_early_port = -1;
int client_ps5_audio_secondary_port = -1;
}
using GlfwErrorCallback = void (*)(int, const char*);
extern "C" GlfwErrorCallback glfwSetErrorCallback(GlfwErrorCallback);
extern "C" int sceKernelSendNotificationRequest(unsigned, void*, size_t, int);
extern "C" int sceSystemServiceLoadExec(const char*, const char* const*);
extern "C" int sceKernelUsleep(unsigned);
namespace {
using ps5::demo::Canvas;
JavaVM*vm=nullptr;
JNIEnv*env=nullptr;
FILE*logfile=nullptr;
int selected=0,pending=-1,pad=-1;
unsigned previous=0;
bool initialized=false,attempted=false,fault_stack_ready=false;
int status[4]{};
char details[4][120]{};
const char*names[]={"Initialize matched Java " LTS_MAJOR " + LWJGL", "Create real Java " LTS_MAJOR " VM", "Launch Minecraft demo", "Automatic Java " LTS_MAJOR " VM shutdown"};
unsigned color(unsigned r,unsigned g,unsigned b){return 0xff000000u|r|(g<<8)|(b<<16);}
void stage(const char*text){if(logfile){std::fprintf(logfile,"%s\n",text);std::fflush(logfile);}}
void notify_result(const char* text) {
 struct Notification { unsigned char reserved[45]; char message[3075]; };
 Notification notification{};
 std::snprintf(notification.message, sizeof(notification.message), "%s", text);
 (void)sceKernelSendNotificationRequest(0, &notification, sizeof(notification), 0);
}
// Match the launcher before any GPU constructor can sample the environment.
int configure_zink() {
 int rc = prospero_shader_cache::configure();
 if (!rc) rc = prospero_zink::enable_flushsync();
 if (!rc) rc = prospero_zink::disable_shader_objects();
 if (!rc) rc = prospero_zink::disable_background_compilation();
 if (!rc) rc = prospero_zink::enable_synchronous_context();
 return rc;
}
int prepare_graphics() {
 struct Reserve { const char* name; int (*prepare)(); };
 const Reserve reserves[] = {
  {"VideoOut worker", clientgpu_present_worker_preinit},
  {"RADV mutexes", clientgpu_mutex_preinit},
  {"RADV conditions", clientgpu_condition_preinit},
  {"SDL mutexes", prospero_sdl_mutex_preinit},
  {"SDL conditions", prospero_sdl_condition_preinit},
  {"SDL thread-ID TLS", prospero_sdl_tls_preinit},
  {"LWJGL callback pages", prospero_ffi_reserve_prime},
  {"OpenAL mixer workers", client_ps5_audio_worker_preinit},
  {"OpenAL event workers", client_ps5_audio_event_preinit},
 };
 for (const auto& reserve : reserves) {
  const int result = reserve.prepare();
  std::fprintf(logfile, "Graphics pre-JVM reserve: %s result=%d\n", reserve.name, result);
  std::fflush(logfile);
  if (result != 0) return result;
 }
 return 0;
}
int prepare_glfw() {
 glfwInitHint(0x00050003, 0x00060005); // GLFW_PLATFORM, GLFW_PLATFORM_NULL
 glfwInitVulkanLoader(vkGetInstanceProcAddr);
 glfwSetErrorCallback([](int code, const char* description) {
  if (logfile) {
   std::fprintf(logfile, "Pre-JVM GLFW error 0x%08x: %.240s\n",
                static_cast<unsigned>(code), description ? description : "(no description)");
   std::fflush(logfile);
  }
 });
 // Initialize GLFW's platform resources while native thread setup is still available.
 // Window and graphics context creation still belong to Minecraft.
 const int ready = glfwInit();
 glfwSetErrorCallback(nullptr); // LWJGL 3.3.1 requires a Java-owned previous callback.
 stage(ready ? "Pre-JVM GLFW initialized" : "Pre-JVM GLFW initialization failed");
 return ready ? 0 : -1725;
}
void prepare_audio_output() {
 client_ps5_audio_early_init_result = sceAudioOutInit();
 if (client_ps5_audio_early_init_result >= 0 ||
     static_cast<unsigned>(client_ps5_audio_early_init_result) == 0x8026000eu) {
  client_ps5_audio_early_port = sceAudioOutOpen(0xff, 0, 0, 256, 48000, 1);
 }
 std::fprintf(logfile, "Pre-JVM AudioOut init=%d playback port=%d\n",
              client_ps5_audio_early_init_result, client_ps5_audio_early_port);
 std::fflush(logfile);
}
bool configure_fault_stack() {
 pthread_attr_t attributes;
 if (pthread_attr_init(&attributes) != 0) return false;
 void* base = nullptr;
 size_t size = 0;
 const bool found = pthread_attr_get_np(pthread_self(), &attributes) == 0 &&
                    pthread_attr_getstack(&attributes, &base, &size) == 0;
 pthread_attr_destroy(&attributes);
 const uintptr_t bottom = reinterpret_cast<uintptr_t>(base);
 constexpr size_t window = 128 * 1024;
 if (!found || !base || size < 2 * window || size > UINTPTR_MAX - bottom) return false;

 const uintptr_t top = bottom + size;
 ps5shaderc_fault_set_probe_stack(top - window, top,
     reinterpret_cast<uintptr_t>(__lts_jvm_text_start),
     reinterpret_cast<uintptr_t>(__eh_frame_start));
 return true;
}
void JNICALL java_stage(JNIEnv*,jclass,jint index){
 const char*points[]={"JAVA: entered run", "JAVA: before Path.of", "JAVA: before writer open", "JAVA: writer opened", "JAVA: basics passed", "JAVA: before RuntimeMXBean", "JAVA: RuntimeMXBean passed", "JAVA: before LWJGL", "JAVA: LWJGL passed", "JAVA: before original Main", "JAVA: before classpath manifest", "JAVA: verified manifest parsed", "JAVA: before game classloader", "JAVA: game classloader ready", "JAVA: original Main class initialized", "JAVA: starting worker", "JAVA: joining worker", "JAVA: writing first stage", "JAVA: first stage buffered", "JAVA: first stage flushed"};
#ifndef JNI_VERSION_21
 if(index==14)JVM_PS5SetExceptionTraceEnabled(true);
#endif
 if(index>=0&&static_cast<unsigned>(index)<sizeof(points)/sizeof(points[0]))stage(points[index]);else stage("JAVA: unknown diagnostic stage");
}
void report_exception(JNIEnv*e,jthrowable error,int depth){
 if(!error||depth>2)return;
 jclass type=e->GetObjectClass(error),class_type=e->FindClass("java/lang/Class");
 jmethodID name=class_type?e->GetMethodID(class_type,"getName","()Ljava/lang/String;"):nullptr;
 jstring text=name?static_cast<jstring>(e->CallObjectMethod(type,name)):nullptr;
 char name_bytes[241]{};
 const char*label="exception class unavailable";
 if(text&&!e->ExceptionCheck()){
  const jsize length=e->GetStringLength(text);
  if(length>0&&length<=80){
   e->GetStringUTFRegion(text,0,length,name_bytes);
   bool valid=!e->ExceptionCheck();
   for(jsize i=0;valid&&i<length;++i){
    const char ch=name_bytes[i];
    valid=(ch>='A'&&ch<='Z')||(ch>='a'&&ch<='z')||(ch>='0'&&ch<='9')||ch=='.'||ch=='_'||ch=='$';
   }
   if(valid)label=name_bytes;
  }
 }
 if(logfile){std::fprintf(logfile,"JAVA exception class depth%d: %s\n",depth,label);std::fflush(logfile);}
 if(text)e->DeleteLocalRef(text);if(class_type)e->DeleteLocalRef(class_type);
 if(e->ExceptionCheck())e->ExceptionClear();
 jmethodID getter=type?e->GetMethodID(type,"getCause","()Ljava/lang/Throwable;"):nullptr;
 jthrowable cause=getter?static_cast<jthrowable>(e->CallObjectMethod(error,getter)):nullptr;
 if(e->ExceptionCheck())e->ExceptionClear();
 else if(cause&&cause!=error)report_exception(e,cause,depth+1);
 if(cause)e->DeleteLocalRef(cause);if(type)e->DeleteLocalRef(type);
}
#ifdef PROSPERO_JAVA17_WORKER
static char worker_key[69]{};
static int restart_launcher(){
 const char* args[]={"--prospero-library",nullptr};
 return sceSystemServiceLoadExec("/app0/eboot.bin",args);
}
#endif
int register_stage(JNIEnv*e,jclass klass){
#ifdef PROSPERO_JAVA17_WORKER
 auto field=e->GetStaticFieldID(klass,"launchKey","Ljava/lang/String;");
 if(!field)return -1730;
 auto key=e->NewStringUTF(worker_key);
 std::memset(worker_key,0,sizeof(worker_key));
 if(!key)return -1730;
 e->SetStaticObjectField(klass,field,key);
 e->DeleteLocalRef(key);
 if(e->ExceptionCheck())return -1730;
#endif
 JNINativeMethod n{const_cast<char*>("nativeStage"),const_cast<char*>("(I)V"),reinterpret_cast<void*>(&java_stage)};
 return e->RegisterNatives(klass,&n,1)==JNI_OK?0:-1722;
}
int print_vm(FILE* requested, const char* format, va_list args) {
 // Keep dedicated HotSpot log streams separate from the bootstrap report.
 FILE* target = logfile && (requested == stdout || requested == stderr) ? logfile : requested;
 if (!target) {
  errno = EINVAL;
  return -1;
 }
 const int count = std::vfprintf(target, format, args);
 return std::fflush(target) == 0 ? count : -1;
}
void exit_vm(int n) {
 if (logfile) {
  std::fprintf(logfile, "VM exit status %d\n", n);
  std::fflush(logfile);
 }
 if (n != 0) {
  char message[128];
  std::snprintf(message, sizeof(message), "Minecraft exited with status %d. Probe logs saved.", n);
  notify_result(message);
 }
#ifdef PROSPERO_JAVA17_WORKER
 const int result = restart_launcher();
#else
 const int result = sceSystemServiceLoadExec("exit", nullptr);
#endif
 if (logfile) {
  std::fprintf(logfile, "PS5 title exit returned 0x%08x; close the title manually\n",
               static_cast<unsigned>(result));
  std::fflush(logfile);
 }
 // HotSpot's VM exit operation has already marked this VM as exited.
 // Stay available for report retrieval if the platform call returns.
 for (;;) (void)sceKernelUsleep(1000000);
}
void abort_vm(){stage("VM abort hook");}
void finish(int i,int rc,const char*text){status[i]=rc? -1:1;std::snprintf(details[i],sizeof(details[i]),"%s / code %d",text,rc);if(logfile){std::fprintf(logfile,"CHECK %d result %d: %s\n",i,rc,text);std::fflush(logfile);}}
void run(int i){
 static unsigned char bytes[65536];
 static size_t entry_size=0;
 auto read_entry_class=[](){
  entry_size=0;
  FILE* input=std::fopen("/app0/assets/java" LTS_MAJOR "/classes/HelloLts.class","rb");
  if(!input){stage("Entry class open failed");return false;}
  const size_t count=std::fread(bytes,1,sizeof(bytes),input);
  const bool complete=!std::ferror(input)&&std::feof(input);
  std::fclose(input);
  if(!complete||count<10||std::memcmp(bytes,"\xca\xfe\xba\xbe",4)!=0){
   stage("Entry class incomplete or invalid");return false;
  }
  entry_size=count;
  return true;
 };
 if(i==0){
  if(initialized){finish(i,-1710,"Already initialized; relaunch to repeat");return;}
  logfile=std::fopen("/download0/mc120-java" LTS_MAJOR "-bootstrap.log","a");
  if(!logfile){finish(i,errno?errno:-1711,"Cannot create private probe log");return;}
  stage("ProsperoCraft Java " LTS_MAJOR " bootstrap070; original Minecraft demo title-screen test");
  stage(fault_stack_ready ? "Main stack capture configured" : "Main stack capture unavailable");
  std::fprintf(logfile, "Native entry addresses memcpy=%p memmove=%p memcmp=%p strlen=%p malloc=%p pthread_create=%p\n",
      reinterpret_cast<void*>(&std::memcpy), reinterpret_cast<void*>(&std::memmove),
      reinterpret_cast<void*>(&std::memcmp), reinterpret_cast<void*>(&std::strlen),
      reinterpret_cast<void*>(&std::malloc), reinterpret_cast<void*>(&pthread_create));
  std::fflush(logfile);
  const int policy = configure_zink();
  if (policy) { finish(i,policy,"Zink configuration failed"); return; }
  stage("Zink direct context, synchronous flush and pipeline shader compilation configured");
  for(auto*p=__jvm_init_array_start;p!=__jvm_init_array_end;++p)if(*p)(*p)();
  int graphics_result = prepare_graphics();
  initialized = graphics_result == 0;
  if (initialized) prepare_audio_output();
  finish(i, graphics_result, initialized ? "Core constructors and graphics reserves ready"
                                         : "Graphics reserve initialization failed");
  return;
 }
 if(!initialized){finish(i,-1712,"Run core initialization first");return;}
 if(i==1){
  if(attempted){finish(i,-1713,"VM creation already attempted; relaunch");return;}
  attempted=true;
  stage("Preview display released; opening VideoOut for Zink before Java");
  prospero_graphics_init();
#ifndef JNI_VERSION_21
  if (!SDL_SetHint("PS5_TEMPORARY_CONTROLS", "1")) {
   finish(i,-1728,"Vanilla DualSense controls hint refused");
   return;
  }
  stage("Vanilla DualSense controls enabled");
  if (!SDL_SetHint("PS5_LEGACY_GUI_VERTEX_UPLOAD", "1")) {
   finish(i,-1727,"Legacy GUI upload hint refused");
   return;
  }
  stage("Legacy GUI vertex upload enabled");
#endif
  stage("Preparing Zink screen before VM creation");
  if (!clientgpu_ps5zink_prepare_screen()) {
   finish(i,-1726,"Pre-JVM Zink screen preparation failed");
   return;
  }
  stage("Zink screen and queues ready");
  int display_result = client_wsi_videoout_prepare();
  if (display_result < 0) {
   // The WSI owner permits one retry after two seconds, before any buffers exist.
   (void)sceKernelUsleep(2100000);
   display_result = client_wsi_videoout_prepare();
  }
  if(display_result<0){finish(i,display_result,"Zink VideoOut open failed");return;}
  const int glfw_result = prepare_glfw();
  if(glfw_result!=0){finish(i,glfw_result,"Pre-JVM GLFW initialization failed");return;}
  FILE*f=std::fopen("/app0/assets/java" LTS_MAJOR "/lib/modules","rb");unsigned char magic[4]{};
  size_t n=f?std::fread(magic,1,4,f):0;if(f)std::fclose(f);
  if(n!=4||magic[0]!=0xda||magic[1]!=0xda||magic[2]!=0xfe||magic[3]!=0xca){finish(i,-1714,"Packaged Java " LTS_MAJOR " image preflight failed");return;}
#ifdef PROSPERO_JAVA17_WORKER
  // Stage the entry class while app0 reads are known to work. LoadExec
  // workers run the checks sequentially on the same thread.
  if(!read_entry_class()){finish(i,-1717,"Entry class preflight failed");return;}
  stage("Java 17 worker entry class buffered before VM creation");
  stage(worker_heap);
#endif
  JavaVMOption options[]={
#ifdef JNI_VERSION_21
   {const_cast<char*>("-Xint"),nullptr},
   {const_cast<char*>("-XX:ReservedCodeCacheSize=8m"),nullptr},
   {const_cast<char*>("-Xms16m"),nullptr},{const_cast<char*>("-Xmx192m"),nullptr},
#else
   // Allow frequently executed render and terrain loops to reach C2.
   {const_cast<char*>("-Xmixed"),nullptr},
   {const_cast<char*>("-XX:+TieredCompilation"),nullptr},
   {const_cast<char*>("-XX:TieredStopAtLevel=4"),nullptr},
   {const_cast<char*>("-XX:CICompilerCount=2"),nullptr},
   // Avoid the optional pre-allocation scheduling graph and constrain
   // large C2 compilations on the Java 17 native memory budget.
   {const_cast<char*>("-XX:-OptoRegScheduling"),nullptr},
   {const_cast<char*>("-XX:MaxNodeLimit=16000"),nullptr},
   {const_cast<char*>("-XX:NodeLimitFudgeFactor=800"),nullptr},
   {const_cast<char*>("-XX:ReservedCodeCacheSize=64m"),nullptr},
   {const_cast<char*>("-Xlog:codecache=info,safepoint=info,jit+compilation=info:file=/download0/java17-jit-070-%p.log:uptimemillis,tags:filecount=1,filesize=2M"),nullptr},
   // The Java 17 direct heap may be placed outside the compressed oop window.
   {const_cast<char*>("-XX:-UseCompressedOops"),nullptr},
#ifdef PROSPERO_JAVA17_EARLY_HEAP
   // The direct reservation already backs the maximum heap. The 3.3.1
   // worker sees heavy promotion during first-world load on 1.18. Keep a 2 GiB
   // initial heap and allow more short-lived survivors.
   {const_cast<char*>("-Xms2048m"),nullptr},
   {const_cast<char*>("-XX:SurvivorRatio=5"),nullptr},
   {const_cast<char*>("-XX:MetaspaceSize=96m"),nullptr},
#else
   {const_cast<char*>("-Xms1024m"),nullptr},
#endif
#ifdef PROSPERO_JAVA17_WORKER
   {const_cast<char*>(worker_heap),nullptr},
   {const_cast<char*>("-XX:NativeMemoryTracking=off"),nullptr},
#else
   {const_cast<char*>("-Xmx2048m"),nullptr},
#endif
#endif
   {const_cast<char*>("-XX:UseAVX=0"),nullptr},{const_cast<char*>("-XX:UseSSE=2"),nullptr},
   // Leave native thread capacity for Minecraft on both Java 17 workers.
   {const_cast<char*>("-XX:+UseSerialGC"),nullptr},
#ifdef JNI_VERSION_21
   {const_cast<char*>("-XX:ActiveProcessorCount=2"),nullptr},
#elif defined(PROSPERO_JAVA17_WORKER)
   {const_cast<char*>("-XX:ActiveProcessorCount=3"),nullptr},
   {const_cast<char*>("-Dmax.bg.threads=2"),nullptr},
   {const_cast<char*>("-Djava.util.concurrent.ForkJoinPool.common.parallelism=2"),nullptr},
#else
   // Minecraft 1.20 derives its worker count from availableProcessors minus one.
   {const_cast<char*>("-XX:ActiveProcessorCount=6"),nullptr},
   {const_cast<char*>("-Dmax.bg.threads=5"),nullptr},
   {const_cast<char*>("-Djava.util.concurrent.ForkJoinPool.common.parallelism=3"),nullptr},
#endif
#ifdef JNI_VERSION_21
   {const_cast<char*>("-XX:CompressedClassSpaceSize=16m"),nullptr},
#else
   {const_cast<char*>("-XX:-UseCompressedClassPointers"),nullptr},
#endif
   {const_cast<char*>("-XX:-UsePerfData"),nullptr},
   {const_cast<char*>("-Xshare:off"),nullptr},{const_cast<char*>("-Duser.timezone=UTC"),nullptr},
   {const_cast<char*>("-Dlog4j2.disableJmx=true"),nullptr},
   {const_cast<char*>("-Dsun.nio.fs.chdirAllowed=true"),nullptr},
   {const_cast<char*>("--add-modules=ALL-SYSTEM"),nullptr},
   {const_cast<char*>("-Djava.io.tmpdir=/download0"),nullptr},{const_cast<char*>("-Duser.home=/download0"),nullptr},
   {const_cast<char*>("-Djava.class.path=/app0/assets/java" LTS_MAJOR "/classes"),nullptr},
   {const_cast<char*>("-XX:-CreateCoredumpOnCrash"),nullptr},
   {const_cast<char*>("-XX:ErrorFile=/download0/java" LTS_MAJOR "-hs-error-%p.log"),nullptr},
   {const_cast<char*>("-Xlog:class+init=info,gc=info,os+thread=info,jni+resolve=debug:file=/download0/java" LTS_MAJOR "-startup-070-%p.log:uptimemillis,tid,tags:filecount=0"),nullptr},
#ifdef PROSPERO_JAVA17_WORKER
   {const_cast<char*>("-Xlog:os+thread=warning:file=/download0/prospero-java17-thread-warnings.log:level,tags:filecount=0"),nullptr},
#endif
   {const_cast<char*>("vfprintf"),reinterpret_cast<void*>(&print_vm)},
   {const_cast<char*>("exit"),reinterpret_cast<void*>(&exit_vm)},{const_cast<char*>("abort"),reinterpret_cast<void*>(&abort_vm)}
  };
  JavaVMInitArgs args{};args.version=JNI_VERSION_1_8;args.options=options;args.nOptions=sizeof(options)/sizeof(options[0]);args.ignoreUnrecognized=JNI_FALSE;
  // This diagnostic-only process uses its own title-local fault report.
  if(getenv("PROSPERO_DIAGNOSTIC_ROOT")&&unsetenv("PROSPERO_DIAGNOSTIC_ROOT")!=0){finish(i,-1720,"Cannot select private fault log");return;}
  int handlers=ps5shaderc_fault_begin();unsigned errors=0;
  unsigned owned=ps5shaderc_fault_extended_status(&errors);
  if(logfile){std::fprintf(logfile,"Fault recorder handlers=%d owned=0x%x errors=0x%x anchor=%p\n",handlers,owned,errors,reinterpret_cast<void*>(&run));std::fflush(logfile);}
  if(handlers!=4){ps5shaderc_fault_end();finish(i,-1721,"Incomplete startup fault recorder");return;}
  // The pinned OpenAL lifecycle adapter ignores both arguments and runs
  // only its retained native constructors. Run those with the pre-VM
  // graphics and audio reserves, before HotSpot takes over process resources.
  stage("OpenAL checking driver");
  const char* driver=client_startup_openal_getenv("ALSOFT_DRIVERS");
  if(!driver||std::strcmp(driver,"ps5")!=0){
   stage("OpenAL PS5 driver unavailable");
   ps5shaderc_fault_end();finish(i,-1724,"PS5 audio driver unavailable");return;
  }
  stage("OpenAL starting constructors");
  if(ps5_ps5openal_JNI_OnLoad(nullptr,nullptr)!=JNI_VERSION_1_8){
   stage("OpenAL JNI version mismatch");
   ps5shaderc_fault_end();finish(i,-1729,"OpenAL initialization failed");return;
  }
  stage("OpenAL PS5 ready");
#if defined(PROSPERO_JAVA17_WORKER) && !defined(JNI_VERSION_21)
  stage("Serial GC, 3 processors, 2 background workers");
#endif
#ifdef PROSPERO_JAVA17_WORKER
  worker_stacks::initialize();
#endif
  stage("Entering genuine Java " LTS_MAJOR " JNI_CreateJavaVM");
  int rc=JNI_CreateJavaVM(&vm,reinterpret_cast<void**>(&env),&args);
  ps5shaderc_fault_end();
  if(rc==JNI_OK&&(!vm||!env))rc=-1715;
  if(rc!=JNI_OK){vm=nullptr;env=nullptr;}
  finish(i,rc,"VM creation returned");return;
 }
 if(!vm||!env){finish(i,-1716,"Create the VM first");return;}
 if(i==2){
#ifndef PROSPERO_JAVA17_WORKER
  if(!read_entry_class()){finish(i,-1717,"Probe class read failed");return;}
#endif
  const size_t n=entry_size;
  stage("Installing row3 fault scope and entering JNI consumer checks");
  int handlers=ps5shaderc_fault_begin();
  if(handlers!=4){ps5shaderc_fault_end();finish(i,-1723,"Incomplete row3 fault recorder");return;}
  stage("JNI consumer fault scope ready");
  int rc=ps5_lts_probe::run(env,bytes,n,stage,register_stage);
#ifndef JNI_VERSION_21
  JVM_PS5SetExceptionTraceEnabled(false);
#endif
  if(env->ExceptionCheck()){jthrowable failure=env->ExceptionOccurred();env->ExceptionClear();report_exception(env,failure,0);env->DeleteLocalRef(failure);if(env->ExceptionCheck())env->ExceptionClear();}
  glfwTerminate();
  glfwSetErrorCallback(nullptr);
  ps5shaderc_fault_end();
  finish(i,rc,"Original Minecraft demo returned");return;
 }
 stage("Entering DestroyJavaVM");int rc=vm->DestroyJavaVM();if(rc==JNI_OK){vm=nullptr;env=nullptr;}
 finish(i,rc,"DestroyJavaVM returned; relaunch for another VM");
}
[[maybe_unused]] bool update()noexcept{
 if(pending==1)return false; // Java and the game start after the preview releases VideoOut.
 if(pending>=0){int i=pending;pending=-1;run(i);return true;}
 if(pad<0)return false;
 PadSample samples[64]{};int count=scePadRead(pad,samples,64);
 if(count<0||count>64)return false;
 bool changed=false;
 for(int i=0;i<count;++i){
  unsigned buttons=samples[i].connected&&!(samples[i].buttons&0x80000000u)?samples[i].buttons:0;
  unsigned pressed=buttons&~previous;previous=buttons;
  if(pressed&0x10){selected=(selected+3)%4;changed=true;}
  if(pressed&0x40){selected=(selected+1)%4;changed=true;}
  if((pressed&0x4000)&&status[selected]==0
     && selected<2 && (selected==0||status[0]==1)
   ){status[selected]=2;pending=selected;return true;}
 }
 return changed;
}
[[maybe_unused]] void draw(Canvas&c)noexcept{
 c.gradient(color(16,28,42),color(8,13,22));
 c.label(100,65,"Minecraft / Java " LTS_MAJOR " bootstrap 070",54,color(235,243,250));
 c.label(103,151,"Title screen test: row 2 hands the display to Minecraft.",24,color(157,175,193));
 for(int i=0;i<4;++i){int y=245+i*125;
  if(selected==i)c.rounded(95,y-5,1730,106,20,color(101,170,215));
  c.rounded(100,y,1720,96,18,color(26,38,54));
  c.label(126,y+12,names[i],30,color(235,243,250));
  c.label(126,y+57,details[i][0]?details[i]:(i<2?"D-pad to select, X to run":"Runs automatically"),20,color(157,175,193));
  c.label(1650,y+26,status[i]==1?"PASS":status[i]<0?"FAIL":status[i]==2?"RUN":"--",24,status[i]==1?color(100,219,160):color(235,191,115));
 }
 c.label(103,837,"Run row 1, then row 2. Wait for the Minecraft title screen.",25,color(157,175,193));
 c.label(103,897,"Reports: download0/mc120-java" LTS_MAJOR "-bootstrap.log and java" LTS_MAJOR "-vm-trace.log",22,color(157,175,193));
 c.label(103,967,"If a stage hangs or crashes: close with PS, reopen, and report the stage.",22,color(157,175,193));
}
}
extern "C" void client_gpu_stage(const char* message, int code) {
 if (logfile) {
  std::fprintf(logfile, "GPU: %s (%d)\n", message, code);
  std::fflush(logfile);
 }
}
extern "C" void client_sdl_diagnostic(const char* message) {
 static unsigned count;
 if (__atomic_fetch_add(&count, 1, __ATOMIC_RELAXED) < 64) stage(message);
}
extern "C" void client_input_change(unsigned) {}
extern "C" int client_input_present_trace(int queue) {
#ifdef PROSPERO_JAVA17_WORKER
 return queue == 1;
#else
 return 0;
#endif
}
extern "C" void client_input_present_note(const char* event, unsigned, long long) {
#ifdef PROSPERO_JAVA17_WORKER
 // Measure spacing of successful queue submissions, outside the VideoOut lock.
 if (std::strcmp(event, "queue-return")) return;
 timespec now{};
 if (clock_gettime(CLOCK_MONOTONIC, &now)) return;
 const long long us = now.tv_sec * 1000000LL + now.tv_nsec / 1000;
 static long long start, last, worst;
 static unsigned frames, slow, windows;
 if (windows >= 120) return;
 if (!last) { start = last = us; return; }
 const long long gap = us - last;
 last = us;
 if (gap > worst) worst = gap;
 if (gap > 50000) ++slow;
 ++frames;
 if (us - start >= 5000000) {
  char line[160];
  std::snprintf(line, sizeof(line), "Frame window %u: %u submissions in %lld ms, %u over 50 ms, max %lld us",
                ++windows, frames, (us - start) / 1000, slow, worst);
  stage(line);
  start = us;
  frames = slow = 0;
  worst = 0;
 }
#endif
}
extern "C" const char* prospero_gpu_display_name() { return "PS5 AMD Radeon"; }

#ifdef PROSPERO_JAVA17_WORKER
static void heap_stage(const char* message){stage(message);}
int main(int argc,char** argv){
 worker_heap=java17_heap::from_file("/download0/prospero-java17.heap");
 for(int i=0;i+1<argc;i++)if(argv[i]&&argv[i+1]&&!std::strcmp(argv[i],"--prospero-java17")){
  auto value=argv[i+1];
  if(std::strlen(value)==68&&!std::strncmp(value,PROSPERO_JAVA17_WORKER "-",4)
      &&std::strspn(value+4,"0123456789abcdef")==64){
   std::memcpy(worker_key,value,69);
   std::memset(value,0,68);
  }
 }
 if(!worker_key[0]){notify_result("Invalid Java 17 launch request");return restart_launcher();}
 fault_stack_ready=configure_fault_stack();
 sceUserServiceInitialize(nullptr);
 // LoadExec starts a fresh process. SDL expects the pad service to be
 // initialized and the launcher's temporary handle released before it opens.
 int user=-1;
 const int user_result=sceUserServiceGetInitialUser(&user);
 const int pad_result=scePadInit();
 const int initial=user_result>=0&&pad_result>=0?scePadOpen(user,0,0,nullptr):-1;
 const int released=initial>=0?scePadClose(initial):-1;
 run(0);
 if(logfile){
  std::fprintf(logfile,"Java 17 pad startup: userResult=%d init=%d opened=%d close=%d\n",
               user_result,pad_result,initial>=0,released);
  std::fflush(logfile);
 }
 if(status[0]==1)run(1);
 if(status[1]==1)run(2);
 if(status[2]!=1)notify_result("Java 17 could not start Minecraft. Check the game logs.");
 std::fflush(nullptr);
 return restart_launcher();
}
#else
int main(){
 fault_stack_ready = configure_fault_stack();
 // Preserve prior bytes and make this unauthenticated probe's diagnostics readable
 // by the FTP service. Never touch account files or another title's storage.
 const char*diagnostics[]={"/download0/mc120-java" LTS_MAJOR "-bootstrap.log","/download0/java" LTS_MAJOR "-vm-trace.log","/download0/mc120-java" LTS_MAJOR "-fault.log","/download0/mc120-java" LTS_MAJOR "-game.log"};
 for(const char*path:diagnostics){
  int fd=open(path,O_CREAT|O_WRONLY|O_APPEND,0644);if(fd>=0){(void)fchmod(fd,0644);close(fd);}
 }

 sceUserServiceInitialize(nullptr);int user=-1;
 if(sceUserServiceGetInitialUser(&user)>=0&&scePadInit()>=0)pad=scePadOpen(user,0,0,nullptr);
 const bool released = ps5::demo::run_ui_until(draw,update,[]() noexcept { return pending==1; },
                                               "Java " LTS_MAJOR " graphics handoff ready");
 if (!released) {
  stage("FAIL: native VideoOut cleanup; Java graphics was not started");
  notify_result("Java " LTS_MAJOR " test failed to release the display.");
  for (;;) sleep(1);
 }
 if (pad >= 0) { scePadClose(pad); pad=-1; }
 notify_result("Starting Java " LTS_MAJOR " and Minecraft. Please wait.");
 run(1);
 if (status[1] == 1) {
  run(2);
  run(3);
 }
 // An adopted port belongs to OpenAL. Close only an unclaimed reservation.
 if (client_ps5_audio_early_port >= 0) {
  (void)sceAudioOutClose(client_ps5_audio_early_port);
  client_ps5_audio_early_port = -1;
 }
 const bool passed = status[2] == 1 && status[3] == 1;
 stage(passed ? "Minecraft returned and JVM shut down" : "FAIL: Minecraft launch or VM shutdown");
 notify_result(status[1] != 1 ? details[1] :
               passed ? "Minecraft demo ended." : "Minecraft demo failed. Logs are ready.");
 // The Mesa WSI owner retains VideoOut for this process. Keep logs mounted.
 for (;;) sleep(1);
}

#endif
