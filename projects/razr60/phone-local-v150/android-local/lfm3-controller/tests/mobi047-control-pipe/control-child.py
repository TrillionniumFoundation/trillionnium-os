#!/usr/bin/env python3
"""Real host subprocess: ready, one RUN, cooperative SIGTERM, sidecar then final frame."""
import hashlib
import json
import os
from pathlib import Path
import signal
import sys
import time

root=Path(sys.argv[1]);mode=sys.argv[2]
ready=json.loads((root/'READY.json').read_bytes())
terminal=json.loads((root/'TERMINAL-TEMPLATE.json').read_bytes())
signals=[]
def cancel(value,frame):signals.append(value)
signal.signal(signal.SIGTERM,cancel)
signal.signal(signal.SIGPIPE,signal.SIG_IGN)
def publish(path,raw):
 fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
 with os.fdopen(fd,'wb') as stream:stream.write(raw);stream.flush();os.fsync(stream.fileno())
os.write(1,(json.dumps(ready,separators=(',',':'))+'\n').encode())
line=sys.stdin.buffer.readline()
request=json.loads(line) if line else None
if request and request.get('op')=='close':
 assert not sys.stdin.buffer.read()
 terminal.update(status='closed',error='',exit_code=0,last_request_sequence=0)
else:
 assert request and request['op']=='run'
 publish(root/'ACTUAL-RUN.json',line)
 until=time.monotonic()+10
 while not signals and time.monotonic()<until:time.sleep(0.01)
 assert signals, 'fixture never received original Process.destroy SIGTERM'
 # Ensure Process.destroy has returned and closed its own streams before reply.
 time.sleep(0.25)
 terminal.update(status='cancelled',error='host fixture cancelled after original deadline',exit_code=143,last_request_sequence=1)
raw=(json.dumps(terminal,separators=(',',':'))+'\n').encode()
publish(root/'mobi047-terminal.json',raw)
frame={k:ready[k] for k in ('schema','task_id','worker_generation')}
frame.update(op='terminal',status=terminal['status'],error=terminal['error'],receipt_sha256=hashlib.sha256(raw).hexdigest())
data=(json.dumps(frame,separators=(',',':'))+'\n').encode()
if mode=='duplicate':data+=data
if mode=='partial':data+=b'{' 
if mode=='foreign':
 frame['task_id']='99999999999999999999999999999999';data=(json.dumps(frame)+'\n').encode()
success=False;error=None
try:
 if mode!='missing':os.write(1,data);success=True
except OSError as failure:error=f'{type(failure).__name__}: {failure}'
publish(root/'CHILD-OUTCOME.json',(json.dumps({'signals':signals,'terminal_frame_write_returned':success,'error':error,'exit_code':terminal['exit_code']})+'\n').encode())
sys.exit(terminal['exit_code'])
