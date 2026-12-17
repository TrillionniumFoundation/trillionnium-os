#!/usr/bin/env python3
import os,sys,time
mode,g,t=sys.argv[1:]
if mode=='slow-ready' or mode=='cumulative':time.sleep(.30)
if mode=='bad-ready':t='f'*32
os.write(1,('HEPTA_VLM_V2_READY '+g+' '+t+' '+str(os.getpid())+'\n').encode())
if mode=='exit-after-ready':sys.exit(7)
for raw in sys.stdin.buffer:
 f=raw.decode('ascii').rstrip('\n').split(' ')
 if f[0]=='CLOSE_V2':
  assert len(f)==5 and f[1]==g and f[2]==t and time.monotonic_ns()<int(f[4])
  if mode=='extra-close':os.write(1,b'UNSOLICITED_AFTER_CLOSE\n')
  if mode=='bad-close-byte':os.write(1,b'\x80\n')
  sys.exit(0)
 assert f[0]=='RUN_V2' and len(f)==7 and f[1]==g and f[2]==t
 if mode=='no-reply':time.sleep(30)
 if mode=='cumulative':time.sleep(.30)
 rid=f[3] if mode!='wrong-request' else 'f'*32
 seq=f[4] if mode!='wrong-sequence' else '0'
 out='HEPTA_VLM_V2_RETIRED '+g+' '+t+' '+rid+' '+seq+' '+'e'*64
 if mode=='old-protocol':out='HEPTA_WARM_DONE '+g+' '+t+' '+rid+' '+seq+' 0'
 if mode=='bad-byte':os.write(1,b'\x80\n');time.sleep(30)
 elif mode=='truncated':os.write(1,out.encode());sys.exit(9)
 else:
  os.write(1,(out+'\n').encode())
  if mode=='duplicate':os.write(1,(out+'\n').encode())
sys.exit(3)
