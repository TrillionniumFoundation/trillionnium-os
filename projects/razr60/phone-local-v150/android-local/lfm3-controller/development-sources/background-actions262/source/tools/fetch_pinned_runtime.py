#!/usr/bin/env python3
"""Extract the pinned cached 0.13 AAR into the one supported runtime closure."""
import argparse,hashlib,json,zipfile
from pathlib import Path,PurePosixPath
SHA256='c17fbc62efd09f2c56e4dbd1147e71319a56781b2ceb40e3654642904462cafe'
BYTES=95441574
URL='https://github.com/qualcomm/GenieX/releases/download/v0.13.0/geniex-android-aar-v0.13.0.aar'
def fetch(destination,archive):
 destination=Path(destination).resolve();archive=Path(archive).resolve(strict=True)
 if archive.stat().st_size!=BYTES or hashlib.sha256(archive.read_bytes()).hexdigest()!=SHA256:raise ValueError('fixed AAR mismatch')
 pins=json.loads((Path(__file__).resolve().parents[1]/'native/geniex-runtime-pins.json').read_bytes())
 if pins['sdk_version']!='0.13.0'or len(pins['files'])!=11:raise ValueError('0.13 fixed closure')
 destination.mkdir(parents=True,exist_ok=False)
 with zipfile.ZipFile(archive)as z:
  for r in pins['files']:
   if PurePosixPath(r['name']).name!=r['name']or not r['name'].endswith('.so'):raise ValueError('fixed file name')
   match=[i for i in z.infolist()if not i.is_dir()and PurePosixPath(i.filename).name==r['name']]
   if len(match)!=1 or match[0].file_size!=r['bytes']:raise ValueError('unique pinned AAR member required')
   b=z.read(match[0])
   if hashlib.sha256(b).hexdigest()!=r['sha256']:raise ValueError('AAR library mismatch')
   with(destination/r['name']).open('xb')as f:f.write(b)
   (destination/r['name']).chmod(0o755)
 return pins
if __name__=='__main__':
 p=argparse.ArgumentParser(description=__doc__);p.add_argument('--destination',type=Path,required=True);p.add_argument('--archive',type=Path,required=True);a=p.parse_args();print(json.dumps(fetch(a.destination,a.archive)))
