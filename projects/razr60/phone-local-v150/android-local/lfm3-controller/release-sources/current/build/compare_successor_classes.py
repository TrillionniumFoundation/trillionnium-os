#!/usr/bin/env python3
"""Compare actual complete 632 and 633 JARs without inferring device success."""
import argparse,hashlib,json,zipfile
from pathlib import Path

def need(ok,why):
    if not ok:raise ValueError(why)
def pin(path):
    b=Path(path).read_bytes();return dict(bytes=len(b),sha256=hashlib.sha256(b).hexdigest())
def load(path):return json.loads(Path(path).read_bytes())
def actual(path,version):
    b=load(path);root=path.resolve(strict=True).parent;o=load(root/'BUILD-OUTPUT-PINS.json')
    need(b['passed']is True and b['version_code']==o['version_code']==version,'actual complete version')
    need(pin(root/'BUILD-OUTPUT-PINS.json')==b['output_pins'],'build output pin')
    p=root/'compiled-app.jar';need(pin(p)==b['compiled_app']==o['compiled_app'],'whole JAR identity')
    with zipfile.ZipFile(p)as z:
        names=z.namelist();need(len(names)==len(set(names))and all(n.endswith('.class')for n in names),'class-only unique JAR')
        classes={n:dict(bytes=len(x),sha256=hashlib.sha256(x).hexdigest())for n in names for x in[z.read(n)]}
    need(classes==load(root/'APPLICATION-CLASSES.json'),'complete class inventory')
    return o,classes
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--before',type=Path,required=True);p.add_argument('--after',type=Path,required=True);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
    need(not a.out.exists(),'create-only output')
    old,x=actual(a.before,632);new,y=actual(a.after,633)
    need(old['compiled_app']['sha256']=='c7c899d3d2e4c5dae60134f4571fc2cb34ab839622e1e4baab58aec2e50f998c'and old['source_manifest']['sha256']=='938e831d9fdf2b02aa955e6f25e804e491d7bbb640b7ba0a062917bee0a127bc','actual frozen632 baseline')
    need(new['source_manifest']==pin(Path(__file__).resolve().parents[1]/'PUBLIC-SOURCE-MANIFEST.json'),'new633 complete source')
    changed=sorted(n for n in x.keys()&y.keys()if x[n]!=y[n]);added=sorted(y.keys()-x.keys());removed=sorted(x.keys()-y.keys())
    families=['org/trillionnium/hepta/local/'+n for n in ('GeneralAppCalendarGeometry','GeneralAppActionPolicy','GeneralAppObservation')]
    allowed=lambda n:any(n==f+'.class'or n.startswith(f+'$')for f in families)
    need(changed and added==['org/trillionnium/hepta/local/GeneralAppActionPolicy$ReadOnlyLogin.class'] and not removed and all(allowed(n)for n in changed),'only reviewed calendar and readonly-policy class families plus the exact nested guard may differ')
    report=dict(schema='hepta633.actual632-to633-class-delta.v1',passed=True,before_jar=old['compiled_app'],after_jar=new['compiled_app'],before_source_manifest=old['source_manifest'],after_source_manifest=new['source_manifest'],changed=[dict(path=n,before=x[n],after=y[n])for n in changed],added=added,removed=removed,unchanged_count=sum(x[n]==y.get(n)for n in x),reviewed_families=families,phone_operations=0,installed=False)
    with a.out.open('x')as f:json.dump(report,f,sort_keys=True,indent=2);f.write('\n')
    print(json.dumps(dict(passed=True,changed=len(changed),unchanged=report['unchanged_count'],report=str(a.out))))
if __name__=='__main__':main()
