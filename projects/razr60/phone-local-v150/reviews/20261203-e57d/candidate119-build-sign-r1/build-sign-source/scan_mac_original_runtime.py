import os,json,hashlib,pathlib,stat,time
WANTED=[{'relative': 'java/ppocr6-sync-engine.jar', 'bytes': 91781, 'sha256': 'f82c267dc995244445b9050cbc3fec37d714d6784baae8041bb1d2d28ad2727c'}, {'relative': 'java/opencv453-ocr.jar', 'bytes': 143603, 'sha256': 'dfdd2486e8aee4640f0a6427a086d79234e0afde18a094c72f0f4a7e1a030be8'}, {'relative': 'java/onnxruntime-android-1.21.1.jar', 'bytes': 110888, 'sha256': '17e9e4867d2f71260fc1fba17f6e6e448dc56a8a8f737977c102058f6043f5c6'}, {'relative': 'java/kotlin-stdlib-2.1.0.jar', 'bytes': 1690048, 'sha256': 'd6f91b7b0f306cca299fec74fb7c34e4874d6f5ec5b925a0b4de21901e119c3f'}, {'relative': 'java/annotations-23.0.0.jar', 'bytes': 29371, 'sha256': '7b0f19724082cbfcbc66e5abea2b9bc92cf08a1ea11e191933ed43801eb3cd05'}, {'relative': 'build-tools/r8-8.7.18.jar', 'bytes': 17650417, 'sha256': '58366f77067207c39a17d469de7b05701d2877212a9c55201bcb0af43e59e903'}]
sizes={r['bytes']for r in WANTED};wanted={r['sha256']:r for r in WANTED}
roots=sorted(p for p in pathlib.Path('/Users/qianqi').glob('hepta*') if p.is_dir() and not p.is_symlink())
known=pathlib.Path('/Users/qianqi/.gradle/caches')
if known.is_dir() and not known.is_symlink():roots.append(known)
found=[];archives=[];errors=[];count=0;started=time.monotonic()
for root in roots:
 for dirname,dirs,files in os.walk(root,followlinks=False):
  if time.monotonic()-started>65:raise RuntimeError('bounded scan deadline')
  dirs[:]=[d for d in dirs if d not in ('.git','node_modules','models','model','.cache') and not pathlib.Path(dirname,d).is_symlink()]
  for name in files:
   p=pathlib.Path(dirname,name);count+=1
   try:
    a=p.lstat()
    if not stat.S_ISREG(a.st_mode) or a.st_nlink!=1:continue
    if a.st_size in sizes:
     b=p.read_bytes();z=p.lstat()
     if (a.st_dev,a.st_ino,a.st_size,a.st_mtime_ns,a.st_ctime_ns)!=(z.st_dev,z.st_ino,z.st_size,z.st_mtime_ns,z.st_ctime_ns):raise RuntimeError('changed file')
     digest=hashlib.sha256(b).hexdigest()
     if digest in wanted:found.append(dict(path=str(p),bytes=len(b),sha256=digest,relative=wanted[digest]['relative']))
    low=name.lower()
    if len(archives)<120 and any(x in low for x in ('ocr','opencv','runtime')) and low.endswith(('.zip','.tar','.tar.gz','.tgz','.aar')):archives.append(dict(path=str(p),bytes=a.st_size))
   except OSError as e:errors.append(dict(path=str(p),error=type(e).__name__))
print(json.dumps(dict(phone_operations=0,files_examined=count,roots=[str(x)for x in roots],matched=found,candidate_archives=archives,errors=errors[:20],elapsed=time.monotonic()-started)),flush=True)
