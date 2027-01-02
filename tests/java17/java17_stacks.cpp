// SPDX-License-Identifier: GPL-3.0-or-later
#include <pthread.h>
#include <cassert>
#include <atomic>
#include <cstdlib>
#include <cerrno>
static bool rejectAll;
static int simulate(pthread_t* thread,const pthread_attr_t* attr,void*(*entry)(void*),void* arg){
 int state=0;
 if(attr)pthread_attr_getdetachstate(attr,&state);
 if(rejectAll||state==PTHREAD_CREATE_DETACHED){errno=ENOMEM;return EAGAIN;}
 return pthread_create(thread,attr,entry,arg);
}
#define pthread_create simulate
#include "../../client/java17_bootstrap/thread_stacks.hpp"
#undef pthread_create
static int maps=0;
static std::atomic<bool> finish(false),active(false);
static void heap_stage(const char*){}
int64_t sceKernelGetDirectMemorySize(){return 1LL<<30;}
int sceKernelAllocateDirectMemory(int64_t,int64_t,size_t,size_t,int,int64_t* p){*p=123;return 0;}
int sceKernelMapDirectMemory(void** p,size_t bytes,int,int,int64_t,size_t align){
 int rc=posix_memalign(p,align,bytes);
 if(!rc)maps++;
 return rc;
}
int sceKernelMunmap(void* p,size_t){--maps;free(p);return 0;}
int sceKernelReleaseDirectMemory(int64_t p,size_t){assert(p==123);return 0;}
bool __real__ZN2os18pd_uncommit_memoryEPcmb(char*,size_t,bool){return false;}
static void* task(void*){
 char inside=0;
 assert(worker_stacks::contains(&inside,1));
 active=true;
 while(!finish)usleep(1000);
 return nullptr;
}
int main(){
 using namespace worker_stacks;
 initialize();
 assert(!available);
 available=true; // use synchronous collection to verify join order
 pthread_t t;
 pthread_attr_t a;
 assert(!pthread_attr_init(&a));
 assert(!pthread_attr_setdetachstate(&a,PTHREAD_CREATE_DETACHED));
 assert(!pthread_attr_setstacksize(&a,(1<<20)-4096));
 assert(create(&t,budget+page,task,nullptr)==EAGAIN && !held);
 rejectAll=true;
 assert(mcvr_jvm_create(&t,&a,task,nullptr)==EAGAIN && !maps && !held);
 rejectAll=false;
 for(int i=0;i<12;i++){
  active=false;finish=false;
  assert(!mcvr_jvm_create(&t,&a,task,nullptr));
  for(int j=0;j<1000&&!active;j++)usleep(1000);
  assert(active);
  collect();
  assert(maps==1 && held==(1<<20));
  finish=true;
  for(int j=0;j<1000&&held;j++){usleep(1000);collect();}
  assert(!held&&!maps);
 }
 pthread_attr_destroy(&a);
}
