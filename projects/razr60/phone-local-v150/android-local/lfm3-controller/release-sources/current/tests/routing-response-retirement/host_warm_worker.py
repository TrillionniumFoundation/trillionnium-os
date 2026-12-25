import os,sys
generation,task,log,mode=sys.argv[1:]
def record(value):
    with open(log,"a",encoding="ascii") as f:
        f.write(value+"\n");f.flush();os.fsync(f.fileno())
print("HEPTA_WARM_READY",generation,task,os.getpid(),flush=True)
for raw in sys.stdin:
    row=raw.rstrip("\n");parts=row.split(" ");record(row)
    if parts[0]=="RUN":
        assert len(parts)==7 and parts[1:3]==[generation,task]
        if mode!="stop":
            print("HEPTA_WARM_DONE",generation,task,parts[3],parts[4],0,flush=True)
    elif parts[0]=="CLOSE":
        assert parts==["CLOSE",generation,task]
        sys.exit(0)
    else:
        raise AssertionError("unsupported host frame")
sys.exit(2)
