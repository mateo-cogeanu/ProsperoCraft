/* SPDX-License-Identifier: MIT
 * Exercise the client resolver and synchronous glyph map fallback with a simulated GL driver.
 */
#define PS5_PROBE_MAPPED_UPLOAD
#define PS5_CLIENT_UPLOAD_LOG
#include <assert.h>
#include "legacy_buffer_upload.c"
static int enabled,available,maps,failed,flushes,copies,logs;
static unsigned char store[112];
static void upload(unsigned target,ptrdiff_t n,const void *data,unsigned usage){
 (void)target;(void)usage;
 if(data){assert(n==112);memcpy(store,data,112);copies++;}
}
static void *map(unsigned t,ptrdiff_t off,ptrdiff_t n,unsigned flags){
 assert(t==0x8892&&off==0&&n==112&&flags==2);maps++;return failed==1?NULL:store;
}
static unsigned char unmap(unsigned t){assert(t==0x8892);return failed!=2;}
static void flush(void){flushes++;}
void client_sdl_diagnostic(const char *s){assert(!strncmp(s,"PS5_GUI ",8));logs++;}
const char *SDL_GetHint(const char *s){assert(!strcmp(s,"PS5_LEGACY_GUI_VERTEX_UPLOAD"));return enabled?"1":NULL;}
GlProc __real_clientgpu_ps5zink_get_proc_address(const char *s){
 if(!strcmp(s,"glBufferData"))return (GlProc)upload;
 if(!available)return NULL;
 if(!strcmp(s,"glMapBufferRange"))return (GlProc)map;
 if(!strcmp(s,"glUnmapBuffer"))return (GlProc)unmap;
 if(!strcmp(s,"glFlush"))return flush;
 return NULL;
}
int main(void){
 assert(__wrap_clientgpu_ps5zink_get_proc_address("glBufferData")== (GlProc)upload);
 enabled=1;
 assert(__wrap_clientgpu_ps5zink_get_proc_address("glBufferData")== (GlProc)upload);
 available=1;
 BufferDataProc f=(BufferDataProc)__wrap_clientgpu_ps5zink_get_proc_address("glBufferData");
 unsigned quad[28]={0};
 f(0x8892,112,quad,0x88e8);assert(!maps&&copies==1);
 quad[6]=quad[27]=0x00f000f0;
 for(failed=0;failed<3;failed++){
  quad[0]=42+failed;
  f(0x8892,112,quad,0x88e8);
  assert(!memcmp(store,quad,112)&&copies==1+failed&&maps==1+failed&&flushes==failed);
 }
 f(0x8892,112,NULL,0x88e8);assert(flushes==3&&maps==3&&logs==5);
}
