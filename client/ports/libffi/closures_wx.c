/* Project PS5 platform allocation adapter for genuine libffi. MIT license. */
#include <ffi.h>
#include <stdint.h>
#include <stddef.h>
#include <errno.h>
#include <unistd.h>
#include <sys/mman.h>
#include <string.h>
#include <stdatomic.h>
#include <stdio.h>
#ifndef PROSPERO_FFI_RESERVE_COUNT
#define PROSPERO_FFI_RESERVE_COUNT 0
#endif
#if PROSPERO_FFI_RESERVE_COUNT > 0
/* Explicit consumer pre-JVM reserve; each real page remains independently W->X.
 * Metadata stays writable outside executable pages. No allocator/ABI policy change
 * without the build opt-in; retired/uncertain cleanup never re-enters the pool. */
struct Reserve {void*base;size_t length;_Atomic unsigned state;};
static struct Reserve reserve[PROSPERO_FFI_RESERVE_COUNT];
static atomic_flag reserve_started=ATOMIC_FLAG_INIT;
static _Atomic unsigned fallback_count;
static _Atomic unsigned reserve_ready;
int prospero_ffi_reserve_prime(void){
 if(atomic_flag_test_and_set_explicit(&reserve_started,memory_order_acq_rel))return EBUSY;
 long page=sysconf(_SC_PAGESIZE);if(page<=64)return EINVAL;
 for(unsigned i=0;i<PROSPERO_FFI_RESERVE_COUNT;i++){
  void*p=mmap(NULL,(size_t)page,PROT_READ|PROT_WRITE,MAP_PRIVATE|MAP_ANON,-1,0);
  if(p==MAP_FAILED)return errno?errno:ENOMEM; /* prior pages remain owned, bounded */
  reserve[i].base=p;reserve[i].length=(size_t)page;
  atomic_store_explicit(&reserve[i].state,1,memory_order_release);
 }
 atomic_store_explicit(&reserve_ready,1,memory_order_release);return 0;
}
static void* reserve_take(size_t length){
 if(!atomic_load_explicit(&reserve_ready,memory_order_acquire))return MAP_FAILED;
 for(unsigned i=0;i<PROSPERO_FFI_RESERVE_COUNT;i++){
  unsigned available=1;
  if(reserve[i].length==length&&atomic_compare_exchange_strong_explicit(&reserve[i].state,&available,2,memory_order_acq_rel,memory_order_acquire)){
   unsigned n=atomic_fetch_add_explicit(&fallback_count,1,memory_order_relaxed);
   if(n<8)fprintf(stderr,"PS5_LIBFFI closure reserve fallback count=%u capacity=%u page=%zu\n",n+1,(unsigned)PROSPERO_FFI_RESERVE_COUNT,length);
   return reserve[i].base;
  }
 }
 return MAP_FAILED;
}
static int reserve_release(void*base){
 for(unsigned i=0;i<PROSPERO_FFI_RESERVE_COUNT;i++)if(reserve[i].base==base){
  if(atomic_load_explicit(&reserve[i].state,memory_order_acquire)!=2)return 1;
  if(mprotect(base,reserve[i].length,PROT_READ|PROT_WRITE)!=0){
   int error=errno;atomic_store_explicit(&reserve[i].state,3,memory_order_release);
   fprintf(stderr,"PS5_LIBFFI closure reserve reset failed errno=%d;page retained\n",error);return 1;
  }
  memset(base,0,reserve[i].length);
  atomic_store_explicit(&reserve[i].state,1,memory_order_release);return 1;
 }
 return 0;
}
#endif
#define MAGIC UINT64_C(0x5053354646495758)
#define OFFSET 64u
struct Header {uint64_t magic;size_t length;int prepared;};
extern ffi_status ps5ffi_prep_closure_loc_impl(ffi_closure*,ffi_cif*,void(*)(ffi_cif*,void*,void**,void*),void*,void*);
static struct Header* header(void*p){return (struct Header*)((char*)p-OFFSET);}
#ifdef PROSPERO_STATIC_CALLBACKS
/* The pinned x86-64 libffi Unix64 entry takes a closure in r10. The SSE
 * entry saves both floating-point and integer arguments. Each linked entry
 * has a separate, non-executable metadata slot. No instructions are patched. */
#if !defined(__x86_64__) || PROSPERO_FFI_RESERVE_COUNT != 512
#error Static callbacks require the 512-slot x86-64 provider
#endif
typedef union { ffi_closure closure; unsigned char storage[64]; } CallbackSlot;
_Static_assert(sizeof(CallbackSlot)==64 && offsetof(ffi_closure,cif)==32,"Unexpected closure layout");
static CallbackSlot slots[512] __asm__("pc_callback_data") __attribute__((used,aligned(64)));
static _Atomic unsigned slot_state[512];
extern const unsigned char entries[] __asm__("pc_callback_entries");
#ifdef __APPLE__
#define PC_DISPATCH "_ffi_closure_unix64_sse"
#else
#define PC_DISPATCH "ffi_closure_unix64_sse"
#endif
__asm__(".text\n.p2align 4\npc_callback_entries:\n"
        ".set pc_slot_offset,0\n.rept 512\n"
        "endbr64\n"
        "leaq pc_callback_data+pc_slot_offset(%rip),%r10\n"
        "jmp " PC_DISPATCH "\n"
        ".set pc_slot_offset,pc_slot_offset+64\n.endr\n");
static int slot_index(const void *p){
 uintptr_t offset=(uintptr_t)p-(uintptr_t)slots;
 return offset<sizeof(slots)&&offset%sizeof(CallbackSlot)==0?(int)(offset/sizeof(CallbackSlot)):-1;
}
static void *slot_code(int i){return (void*)(entries+16*i);}
static void *slot_alloc(void **code){
 for(int i=0;i<512;i++){
  unsigned available=0;
  if(atomic_compare_exchange_strong_explicit(&slot_state[i],&available,1,memory_order_acq_rel,memory_order_relaxed)){
   *code=slot_code(i);
   return &slots[i].closure;
  }
 }
 return NULL;
}
#endif
void* ffi_closure_alloc(size_t size,void**code){
 if(!code){errno=EINVAL;return NULL;}*code=NULL;
 long page=sysconf(_SC_PAGESIZE);if(page<=(long)OFFSET||size==0||size>(size_t)page-OFFSET){errno=EINVAL;return NULL;}
#ifdef PROSPERO_STATIC_CALLBACKS
 if(size==sizeof(ffi_closure)){
  void *slot=slot_alloc(code);
  if(slot)return slot;
 }
#endif
 void*base=mmap(NULL,(size_t)page,PROT_READ|PROT_WRITE,MAP_PRIVATE|MAP_ANON,-1,0);if(base==MAP_FAILED){
  int error=errno;
#if PROSPERO_FFI_RESERVE_COUNT > 0
  if(error==ENOMEM)base=reserve_take((size_t)page);
#endif
  if(base==MAP_FAILED){fprintf(stderr,"PS5_LIBFFI closure allocation failed errno=%d size=%zu page=%ld\n",error,size,page);errno=error;return NULL;}
 }
 struct Header*h=base;h->magic=MAGIC;h->length=(size_t)page;h->prepared=0;void*p=(char*)base+OFFSET;*code=p;return p;
}
void ffi_closure_free(void*p){if(!p)return;
#ifdef PROSPERO_STATIC_CALLBACKS
 int i=slot_index(p);
 if(i>=0){
  memset(&slots[i],0,sizeof(slots[i]));
  atomic_store_explicit(&slot_state[i],0,memory_order_release);
  return;
 }
#endif
 struct Header*h=header(p);if(h->magic!=MAGIC)return;
#if PROSPERO_FFI_RESERVE_COUNT > 0
 if(reserve_release(h))return;
#endif
 (void)munmap(h,h->length);}
void* ffi_data_to_code_pointer(void*p){
#ifdef PROSPERO_STATIC_CALLBACKS
 int i=slot_index(p);
 if(i>=0)return slot_code(i);
#endif
 return p;
}
int ffi_tramp_is_present(void*p){(void)p;return 0;}
// Only record the failing stage and numeric status, never callback addresses.
static ffi_status preparation_failure(const char *stage,ffi_status status,int error){
 static _Atomic unsigned reports;
 if(atomic_fetch_add_explicit(&reports,1,memory_order_relaxed)<8)
  fprintf(stderr,"PS5_LIBFFI prepare failed stage=%s status=%d errno=%d\n",stage,(int)status,error);
 errno=error;
 return status;
}
ffi_status ffi_prep_closure_loc(ffi_closure*c,ffi_cif*cif,void(*fun)(ffi_cif*,void*,void**,void*),void*data,void*code){
#ifdef PROSPERO_STATIC_CALLBACKS
 int i=slot_index(c);
 if(i>=0){
  if(!cif||!fun||code!=slot_code(i)||atomic_load_explicit(&slot_state[i],memory_order_acquire)!=1)
   return preparation_failure("static-state",FFI_BAD_TYPEDEF,0);
  // Let libffi validate the ABI and populate its native fields. Its generated
  // trampoline stays in data memory and is never executed.
  ffi_status status=ps5ffi_prep_closure_loc_impl(c,cif,fun,data,code);
  if(status!=FFI_OK)return preparation_failure("static-abi",status,0);
  atomic_store_explicit(&slot_state[i],2,memory_order_release);
  static atomic_flag announced=ATOMIC_FLAG_INIT;
  if(!atomic_flag_test_and_set_explicit(&announced,memory_order_relaxed))
   fprintf(stderr,"PS5_LIBFFI static callback ready capacity=512\n");
  return FFI_OK;
 }
#endif
 if(!c||!cif||!fun||code!=(void*)c)return preparation_failure("arguments",FFI_BAD_TYPEDEF,errno);
 struct Header*h=header(c);if(h->magic!=MAGIC||h->prepared)return preparation_failure("state",FFI_BAD_TYPEDEF,errno);
 ffi_status result=ps5ffi_prep_closure_loc_impl(c,cif,fun,data,code);if(result!=FFI_OK)return preparation_failure("abi",result,errno);
 h->prepared=1;__builtin___clear_cache((char*)c,(char*)c+sizeof(*c));
 if(mprotect(h,h->length,PROT_READ|PROT_EXEC)!=0){h->prepared=0;return preparation_failure("protect",FFI_BAD_TYPEDEF,errno);}
 return FFI_OK;
}
