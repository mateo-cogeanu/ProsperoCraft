// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
// Adapted from Shadow1363/MCVR v1.20 for ProsperoCraft's per-launch settings.
#include <cstring>
#include <fcntl.h>
#include <unistd.h>
#include <sys/stat.h>
#include <initializer_list>
namespace java17_heap {
inline const char* from_file(const char* path){
 int fd=open(path,O_RDONLY|O_NOFOLLOW|O_NONBLOCK);
 if(fd<0)return "-Xmx2048m";
 struct stat st{};
 char value=0;
 bool ok=fstat(fd,&st)==0&&S_ISREG(st.st_mode)&&st.st_size==1&&read(fd,&value,1)==1;
 close(fd);
 if(!ok||value<'2'||value>'8')return "-Xmx2048m";
 constexpr const char* limits[]={"-Xmx2048m","-Xmx3072m","-Xmx4096m","-Xmx5120m","-Xmx6144m","-Xmx7168m","-Xmx8192m"};
 return limits[value-'2'];
}
}
// Runtime 339, HotSpot 17 virtualspace.cpp. Extend the PS5 direct-heap
// path only for these workers (Serial, uncompressed, NMT off). Keep the
// VM's own backing store, release path and ReservedSpace field layout.
extern "C" {
extern bool UseSerialGC, UseCompressedOops;
int mcvr_page_size() asm("_ZN2os12vm_page_sizeEv");
void mcvr_members(void*,char*,size_t,size_t,size_t,bool,bool)
 asm("_ZN13ReservedSpace18initialize_membersEPcmmmbb");
void __real__ZN17ReservedHeapSpaceC1EmmmPKc(void*,size_t,size_t,size_t,const char*);
}
char* ps5_reserve_direct_heap(size_t,size_t);
static void heap_stage(const char*);
extern "C" void __wrap__ZN17ReservedHeapSpaceC1EmmmPKc(
 void* self,size_t bytes,size_t alignment,size_t page,const char* file){
 constexpr size_t gib=1ULL<<30;
 if(bytes>2*gib && bytes<=8*gib && !file && UseSerialGC && !UseCompressedOops &&
    page==static_cast<size_t>(mcvr_page_size())){
  if(char* base=ps5_reserve_direct_heap(bytes,alignment)){
   // Zero-size construction initializes the empty reservation and file descriptor.
   __real__ZN17ReservedHeapSpaceC1EmmmPKc(self,0,alignment,page,nullptr);
   mcvr_members(self,base,bytes,alignment,page,true,false);
   heap_stage("Java 17 direct heap reserved");
   return;
  }
  heap_stage("Java 17 direct heap unavailable, trying ordinary reservation");
 }
 __real__ZN17ReservedHeapSpaceC1EmmmPKc(self,bytes,alignment,page,file);
}
