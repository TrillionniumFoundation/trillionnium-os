"""Generate a C driver containing only exact extracted kernel bodies."""
HEADER=r"""
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <hexagon_types.h>
#include <hexagon_protos.h>
#include <hexagon_standalone.h>
#if __HEXAGON_ARCH__ != 79 || __HVX_ARCH__ != 79
#error "A real v79 target is required"
#endif
#define VLEN_FP32 32
_Static_assert(sizeof(HVX_Vector)==128,"128-byte HVX required");
"""
BODY=r"""
static float input_x[256] __attribute__((aligned(128)));
static float input_w[256] __attribute__((aligned(128)));
static float output[64] __attribute__((aligned(128)));
static float scale_vector[32] __attribute__((aligned(128)));
static volatile unsigned first_case=0;
static __attribute__((noinline)) void run_case(const struct test_case *c,int candidate) {
  unsigned count=c->kernel[0]=='s'?c->n*4:c->n;
  memcpy(input_x,c->x,count*sizeof(float));
  if(c->kernel[0]=='s')memcpy(input_w,c->w,count*sizeof(float));
  memset(output,0x7f,sizeof(output));
  for(unsigned k=0;k<32;k++)memcpy(&scale_vector[k],&c->scale,4);
  if(c->kernel[0]=='s') {
    if(candidate)candidate_hvx_ssm_conv_decode_4(input_x,input_w,output,c->n);
    else control_hvx_ssm_conv_decode_4(input_x,input_w,output,c->n);
  } else {
    HVX_Vector a=*(HVX_Vector*)input_x;
    HVX_Vector b=c->n==32?a:*((HVX_Vector*)input_x+1);
    HVX_Vector s=*(HVX_Vector*)scale_vector;
    if(candidate) {
      HVX_VectorPair p=candidate_hvx_fwht32_pair(a,b,s);
      if(c->n==32)candidate_hvx_fwht_store32((HVX_Vector*)output,p);
      else candidate_hvx_fwht_store64((HVX_Vector*)output,p);
    } else {
      HVX_VectorPair p=control_hvx_fwht32_pair(a,b,s);
      if(c->n==32)control_hvx_fwht_store32((HVX_Vector*)output,p);
      else control_hvx_fwht_store64((HVX_Vector*)output,p);
    }
  }
  printf("HEPTA_V79_KERNEL %s %s %s %u",candidate?"candidate":"control",c->kernel,c->name,c->n);
  for(unsigned k=0;k<c->n;k++){uint32_t w;memcpy(&w,&output[k],4);printf(" %08x",(unsigned)w);}
  printf("\n");
}
int main(void) {
  SIM_ACQUIRE_HVX;
  SIM_SET_HVX_DOUBLE_MODE;
  for(unsigned k=first_case;k<sizeof(cases)/sizeof(cases[0]);k++){run_case(&cases[k],0);run_case(&cases[k],1);}
  return 0;
}
"""
def generate(fragments,cases):
    lines=[HEADER,*fragments]
    for number,row in enumerate(cases):
        for key in ('x','w'):
            words=row[key] or [0]
            lines.append('static const uint32_t data_%d_%s[] = {%s};'%(number,key,','.join('0x%08xu'%w for w in words)))
    lines+=['struct test_case {const char *kernel;const char *name;unsigned n;const uint32_t *x;const uint32_t *w;uint32_t scale;};',
            'static const struct test_case cases[] = {']
    for number,row in enumerate(cases):
        lines.append('{"%s","%s",%d,data_%d_x,data_%d_w,0x%08xu},'%(row['kernel'],row['case'],row['n'],number,number,row['scale']))
    lines+=['};',BODY]
    return ('\n'.join(lines)+'\n').encode('ascii')
