/* SPDX-License-Identifier: MIT */
#include <assert.h>
#include <ffi.h>
#include <errno.h>
#include <stdint.h>
#include <stdio.h>
#include <sys/mman.h>
#include <pthread.h>
#include <stdatomic.h>

extern void *ffi_data_to_code_pointer(void *);
extern int prospero_ffi_reserve_prime(void);
static atomic_int protections;
static int priming;
void *test_mmap(void *a,size_t n,int prot,int flags,int fd,off_t off){
 if(priming)return mmap(a,n,prot,flags,fd,off);
 errno=ENOMEM;return MAP_FAILED;
}
int test_mprotect(void *a,size_t n,int prot){
 atomic_fetch_add(&protections,1);errno=EACCES;return -1;
}
static void framebuffer(ffi_cif *c,void *ret,void **args,void *data){
 assert(*(void**)args[0]==data);
 assert(*(int*)args[1]==1920&&*(int*)args[2]==1080);
}
static void cursor(ffi_cif *c,void *ret,void **args,void *data){
 assert(*(void**)args[0]==data);
 *(double*)ret=*(double*)args[1]+*(double*)args[2];
}
static void error_callback(ffi_cif *c,void *ret,void **args,void *data){
 assert(*(int*)args[0]==42&&*(void**)args[1]==data);
}
static void *exercise(void *unused){
 ffi_type *types[]={&ffi_type_pointer,&ffi_type_double,&ffi_type_double};
 ffi_cif cif;
 assert(ffi_prep_cif(&cif,FFI_DEFAULT_ABI,3,&ffi_type_double,types)==FFI_OK);
 for(int i=0;i<200;i++){
  void *fn;ffi_closure *c=ffi_closure_alloc(sizeof(*c),&fn);
  assert(c&&fn!=c&&ffi_prep_closure_loc(c,&cif,cursor,c,fn)==FFI_OK);
  assert(((double(*)(void*,double,double))fn)(c,1.25,4.5)==5.75);
  ffi_closure_free(c);
 }
 return NULL;
}
int main(void){
 ffi_type *args[]={&ffi_type_pointer,&ffi_type_sint,&ffi_type_sint};
 ffi_type *errors[]={&ffi_type_sint,&ffi_type_pointer};
 ffi_cif cif,err;
 assert(ffi_prep_cif(&cif,FFI_DEFAULT_ABI,3,&ffi_type_void,args)==FFI_OK);
 assert(ffi_prep_cif(&err,FFI_DEFAULT_ABI,2,&ffi_type_void,errors)==FFI_OK);
 priming=1;
 assert(prospero_ffi_reserve_prime()==0);
 priming=0;
 void *fn[512],*extra;ffi_closure *c[512];
 for(int i=0;i<512;i++){
  c[i]=ffi_closure_alloc(sizeof(ffi_closure),fn+i);
  assert(c[i]&&fn[i]!=c[i]&&fn[i]==ffi_data_to_code_pointer(c[i]));
  assert(ffi_prep_closure_loc(c[i],&cif,framebuffer,c[i],fn[i])==FFI_OK);
 }
 // The old reserve remains available at capacity. Reproduce a protection
 // failure there, then execute the linked entries under the same conditions.
 assert(!atomic_load(&protections));
 ffi_closure *old=ffi_closure_alloc(sizeof(*old),&extra);
 assert(old&&extra==old);
 assert(ffi_prep_closure_loc(old,&err,error_callback,old,extra)!=FFI_OK);
 assert(atomic_load(&protections)==1&&errno==EACCES);
 ffi_closure_free(old);
 atomic_store(&protections,0);
 for(int i=511;i>=0;i--){
  ((void(*)(void*,int,int))fn[i])(c[i],1920,1080);
  ffi_closure_free(c[i]);
 }
 ffi_closure *p=ffi_closure_alloc(sizeof(*p),&extra);
 assert(ffi_prep_closure_loc(p,&err,error_callback,p,p)!=FFI_OK);
 assert(ffi_prep_closure_loc(p,&err,error_callback,p,extra)==FFI_OK);
 ((void(*)(int,void*))extra)(42,p);
 assert(ffi_prep_closure_loc(p,&err,error_callback,p,extra)!=FFI_OK);
 ffi_closure_free(p);
 pthread_t threads[16];
 for(int i=0;i<16;i++)assert(!pthread_create(&threads[i],NULL,exercise,NULL));
 for(int i=0;i<16;i++)assert(!pthread_join(threads[i],NULL));
 assert(!atomic_load(&protections));
 puts("PASS static callbacks: GLFW error/framebuffer signatures, all 512 slots, exhaustion, reuse, 3200 concurrent mixed calls, no permission changes");
}
