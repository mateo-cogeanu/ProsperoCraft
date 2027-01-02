// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from Shadow1363/MCVR v1.20.
#include <cstdio>
#include <cstdlib>
#include <initializer_list>
#include "../../client/java17_bootstrap/heap.hpp"
#include <cassert>

bool UseSerialGC=true, UseCompressedOops=false;
static bool available=true;
static char backing;
static size_t ordinary, direct, initialized;
int mcvr_page_size(){return 16384;}
static void heap_stage(const char*){}
char* ps5_reserve_direct_heap(size_t size,size_t){
 direct=size;
 return available?&backing:nullptr;
}
void __real__ZN17ReservedHeapSpaceC1EmmmPKc(void*,size_t size,size_t,size_t,const char*){
 ordinary=size;
}
void mcvr_members(void*,char* base,size_t size,size_t alignment,size_t page,bool special,bool executable){
 assert(base==&backing && alignment==65536 && page==16384 && special && !executable);
 initialized=size;
}
int main(){
 constexpr size_t gib=1ULL<<30;
 char path[]="/tmp/prospero-heap-XXXXXX", value[48];
 int fd=mkstemp(path);assert(fd>=0);
 assert(!std::strcmp(java17_heap::from_file(path),"-Xmx2048m"));
 for(int gb=1;gb<=12;gb++){
  assert(ftruncate(fd,0)==0&&lseek(fd,0,SEEK_SET)==0);
  int bytes=std::snprintf(value,sizeof(value),"%d",gb);
  assert(write(fd,value,bytes)==bytes);
  std::snprintf(value,sizeof(value),"-Xmx%dm",gb*1024);
  bool supported=gb>=2 && gb<=8;
  assert(!std::strcmp(java17_heap::from_file(path),supported?value:"-Xmx2048m"));
  if(!supported||gb==2)continue;
  ordinary=1;
  __wrap__ZN17ReservedHeapSpaceC1EmmmPKc(nullptr,gb*gib,65536,16384,nullptr);
  assert(!ordinary && direct==gb*gib && initialized==direct);
 }
 assert(close(fd)==0&&unlink(path)==0);
 assert(!std::strcmp(java17_heap::from_file(path),"-Xmx2048m"));
 direct=initialized=0;
 UseCompressedOops=true;
 __wrap__ZN17ReservedHeapSpaceC1EmmmPKc(nullptr,8*gib,65536,16384,nullptr);
 assert(!direct && ordinary==8*gib);
 UseCompressedOops=false;
 available=false;
 __wrap__ZN17ReservedHeapSpaceC1EmmmPKc(nullptr,6*gib,65536,16384,nullptr);
 assert(!initialized && direct==6*gib && ordinary==6*gib);
}
