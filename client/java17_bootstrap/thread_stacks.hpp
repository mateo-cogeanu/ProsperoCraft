// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include <pthread.h>
#include <sys/mman.h>
#include <stdint.h>
#include <errno.h>
#include <string.h>
#include <unistd.h>

// Java 17's detached HotSpot workers can run out of flexible stack memory
// independently of the heap. Like the Java 25 port, own fallback stacks
// through pthread_join, including the thread's TLS destructors.
extern "C" {
int64_t sceKernelGetDirectMemorySize();
int sceKernelAllocateDirectMemory(int64_t,int64_t,size_t,size_t,int,int64_t*);
int sceKernelMapDirectMemory(void**,size_t,int,int,int64_t,size_t);
int sceKernelMunmap(void*,size_t);
int sceKernelReleaseDirectMemory(int64_t,size_t);
bool __real__ZN2os18pd_uncommit_memoryEPcmb(char*,size_t,bool);
}
static void heap_stage(const char*);
namespace worker_stacks {
constexpr size_t page=16384, budget=64ULL<<20;
using Entry=void*(*)(void*);
struct Slot {
 pthread_attr_t attr;
 bool valid, used, running;
 unsigned done;
 size_t bytes;
 int64_t physical;
 void* base;
 pthread_t thread;
 Entry func;
 void* arg;
};
static Slot slots[64]{};
static size_t held;
static pthread_mutex_t mutex=PTHREAD_MUTEX_INITIALIZER;
static bool available;
struct Lock {
 Lock(){pthread_mutex_lock(&mutex);}
 ~Lock(){pthread_mutex_unlock(&mutex);}
};
static bool contains(char* p,size_t bytes){
 Lock guard;
 for(auto& s:slots){
  if(!s.base||bytes>s.bytes)continue;
  uintptr_t offset=(uintptr_t)p-(uintptr_t)s.base;
  if(offset<=s.bytes-bytes)return true;
 }
 return false;
}
static void release(Slot& s){
 Lock guard;
 // Quarantine a failed release rather than reuse uncertain backing.
 if(s.base && sceKernelMunmap(s.base,s.bytes))return;
 s.base=nullptr;
 if(s.physical>=0 && sceKernelReleaseDirectMemory(s.physical,s.bytes))return;
 held-=s.bytes;
 s.used=false;
}
static void* start(void* ptr){
 auto& s=*static_cast<Slot*>(ptr);
 void* result=s.func(s.arg);
 __atomic_store_n(&s.done,1u,__ATOMIC_RELEASE);
 return result;
}
static void collect(){
 for(auto& s:slots){
  {
   Lock guard;
   if(!s.running||!__atomic_load_n(&s.done,__ATOMIC_ACQUIRE))continue;
   s.running=false;
  }
  if(!pthread_join(s.thread,nullptr))release(s);
 }
}
static void* reaper(void*){
 for(;;){usleep(100000);collect();}
 return nullptr;
}
static void initialize(){
 // Acquire reusable attributes before HotSpot and the renderer compete
 // for flexible memory. A slot is reused only after its thread is joined.
 for(auto& s:slots){
  s.valid=!pthread_attr_init(&s.attr) &&
          !pthread_attr_setdetachstate(&s.attr,PTHREAD_CREATE_JOINABLE) &&
          !pthread_attr_setguardsize(&s.attr,0);
 }
 pthread_attr_t a;
 if(pthread_attr_init(&a))return;
 pthread_t t;
 available=!pthread_attr_setdetachstate(&a,PTHREAD_CREATE_DETACHED) &&
           !pthread_attr_setstacksize(&a,128*1024) && !pthread_create(&t,&a,reaper,nullptr);
 pthread_attr_destroy(&a);
 heap_stage(available?"Stack fallback ready":"Stack fallback unavailable");
}
static int create(pthread_t* out,size_t bytes,Entry f,void* arg){
 if(!available||!bytes||bytes>budget){heap_stage("Stack retry size or unavailable");return EAGAIN;}
 bytes=(bytes+page-1)&~(page-1);
 Slot* chosen=nullptr;
 {
  Lock guard;
  if(bytes>budget-held){heap_stage("Stack retry budget");return EAGAIN;}
  for(auto& s:slots)if(s.valid&&!s.used){
   s.used=true;s.bytes=bytes;s.physical=-1;s.done=0;
   held+=bytes;chosen=&s;break;
  }
 }
 if(!chosen){heap_stage("Stack retry attributes");return EAGAIN;}
 auto& s=*chosen;
 int64_t physical=-1;
 if(sceKernelAllocateDirectMemory(0,sceKernelGetDirectMemorySize(),bytes,page,12,&physical)){
  heap_stage("Stack retry allocation");release(s);return EAGAIN;
 }
 s.physical=physical;
 void* base=reinterpret_cast<void*>(uintptr_t(0x1000000000ULL));
 if(sceKernelMapDirectMemory(&base,bytes,PROT_READ|PROT_WRITE,0,physical,page)){
  heap_stage("Stack retry mapping");release(s);return EAGAIN;
 }
 {Lock guard;s.base=base;}
 memset(base,0,bytes);
 s.func=f;s.arg=arg;
 int rc=pthread_attr_setstack(&s.attr,base,bytes);
 if(rc){heap_stage("Stack retry setstack");release(s);return rc;}
 rc=pthread_create(&s.thread,&s.attr,start,&s);
 if(rc){heap_stage(rc==EAGAIN?"Stack retry pthread EAGAIN":"Stack retry pthread error");release(s);return rc;}
 *out=s.thread;
 {Lock guard;s.running=true;}
 return 0;
}
}
// Only the embedded JVM object redirects pthread_create here.
extern "C" int mcvr_jvm_create(pthread_t* out,const pthread_attr_t* attr,
                              worker_stacks::Entry entry,void* arg){
 int rc=pthread_create(out,attr,entry,arg);
 if(rc!=EAGAIN||!attr)return rc;
 int saved=errno,mode=0;
 size_t bytes=0;
 if(!pthread_attr_getdetachstate(attr,&mode)&&mode==PTHREAD_CREATE_DETACHED &&
    !pthread_attr_getstacksize(attr,&bytes)){
  int retry=worker_stacks::create(out,bytes,entry,arg);
  heap_stage(retry?"Stack fallback failed":"Stack fallback started");
  if(!retry)rc=0;
 }
 errno=saved;
 return rc;
}
// Ordinary BSD uncommit can replace a mapping. Keep direct-backed stack
// guard pages in their original mapping until the matching join.
extern "C" bool __wrap__ZN2os18pd_uncommit_memoryEPcmb(char* base,size_t bytes,bool exec){
 if(!exec && worker_stacks::contains(base,bytes))return mprotect(base,bytes,PROT_NONE)==0;
 return __real__ZN2os18pd_uncommit_memoryEPcmb(base,bytes,exec);
}
