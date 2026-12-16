#!/usr/bin/env python3
# Authored host transport double. It never loads an SDK/model or operates a phone.
import os,sys,pathlib,re
g,t,root=sys.argv[1:]
root=pathlib.Path(root)
os.write(1,('HEPTA_VLM_V2_READY '+g+' '+t+' '+str(os.getpid())+'\n').encode('ascii'))
for raw in sys.stdin.buffer:
 f=raw.decode('ascii').rstrip('\n').split(' ')
 if f[0]=='CLOSE_V2':
  assert len(f)==5 and f[1:3]==[g,t]
  sys.exit(0)
 assert f[0]=='RUN_V2' and len(f)==7 and f[1:3]==[g,t] and re.fullmatch('[0-9a-f]{32}',f[3])
 seal=(root/(f[3]+'.retired-sha')).read_text().strip()
 assert re.fullmatch('[0-9a-f]{64}',seal)
 os.write(1,('HEPTA_VLM_V2_RETIRED '+g+' '+t+' '+f[3]+' '+f[4]+' '+seal+'\n').encode('ascii'))
sys.exit(4)
