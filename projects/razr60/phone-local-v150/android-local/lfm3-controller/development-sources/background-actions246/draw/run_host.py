#!/usr/bin/env python3
from pathlib import Path
import argparse,hashlib,json,os,re,subprocess,time,zipfile

BASE=Path(__file__).resolve().parent
ACTUAL=Path('/home/qq/hepta-2817368e-integrated245-r3/build-r1')
JDK=Path('/home/qq/hepta-d930-retained218-r1/toolchain/jdk-17.0.21+9/bin')
PREIMAGE='b95e3828c93b682c4fbaf286300ae0ade123848d04dd758d76cded2a27ae5d72'
CANDIDATE='9e55999838d79342d3f1f3857871b9ed1de26baeac12a7c4c49257b1f97841e6'
ACTUAL_JAR='838bc31a3af1499437f518efc371c58e3b91a023b00e691dc70e8f324f1a7511'

def pin(path):
    p=Path(path).resolve();b=p.read_bytes();return {'path':str(p),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}

def main():
    args=argparse.ArgumentParser();args.add_argument('--out',required=True);args.add_argument('--product-jar');a=args.parse_args()
    out=Path(a.out).resolve();out.mkdir(parents=True,exist_ok=False)
    report={'schema':'hepta.wm-animation-prefix-regression.v1','passed':False,'phone_operations':0,'live_cleanup_proof':False,
      'saved_actual_phone_raw':True,'failure_instant_raw_claimed':False,
      'scope':'Unmodified actual245 baseline, full saved Shopping245 WM census, and explicitly synthetic parser mutations. No Android service, ownership capability or cleanup effect.',
      'production_recompiled':not bool(a.product_jar),'production_classes_shadowed_by_fixture':False,'steps':[]}
    def stage(name,argv):
        t=time.monotonic();r=subprocess.run(list(map(str,argv)),cwd=BASE,capture_output=True,timeout=120)
        so=out/(name+'.stdout');se=out/(name+'.stderr');so.write_bytes(r.stdout);se.write_bytes(r.stderr)
        report['steps'].append({'name':name,'exit_code':r.returncode,'seconds':time.monotonic()-t,'argv':list(map(str,argv)),'stdout':pin(so),'stderr':pin(se)})
        if r.returncode:raise RuntimeError(name+': '+r.stderr.decode(errors='replace')[-2500:])
    try:
        source=BASE/'src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java'
        original=ACTUAL/'source/src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java'
        baseline=ACTUAL/'compiled-app.jar';test=BASE/'test/WindowDrawPrefixRegression.java'
        raw=[BASE/'reference/wm-displays.stdout',BASE/'reference/wm-windows.stdout']
        assert pin(source)['sha256']==CANDIDATE and pin(original)['sha256']==PREIMAGE
        assert pin(BASE/'reference/PublicRetiredForeignWindows.java')['sha256']==PREIMAGE
        assert pin(baseline)['sha256']==ACTUAL_JAR
        expected=['0bb0f4349e26ccc3fa7128fa10c2c48c295eb9f62bf239124658f48c38bc753c','2cf1d9c926269fccb511c88252ff65e1fbc3b6cf629d285aa10d08e86e7d493b']
        for f,h in zip(raw,expected):assert pin(f)['sha256']==h
        report['inputs']=[pin(f) for f in [source,original,baseline,test,*raw,BASE/'run_host.py',BASE/'reference/broker-output-stream.stdout']]
        empty=out/'empty-sourcepath';empty.mkdir()
        if a.product_jar:
            product=Path(a.product_jar).resolve();report['product_before']=pin(product)
        else:
            compiled=out/'candidate-classes';compiled.mkdir()
            stage('compile-one-production-source',[JDK/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',baseline,'-d',compiled,source])
            classes=sorted(compiled.rglob('*.class'));assert classes and all(p.name.startswith('PublicRetiredForeignWindows') for p in classes)
            report['compiled_production_classes']=[pin(f) for f in classes]
            replacements={str(f.relative_to(compiled)):f.read_bytes() for f in classes}
            product=out/'candidate-product.jar'
            with zipfile.ZipFile(baseline) as z,zipfile.ZipFile(product,'w',zipfile.ZIP_DEFLATED) as w:
                assert set(replacements)<=set(z.namelist())
                for item in z.infolist():w.writestr(item,replacements.pop(item.filename) if item.filename in replacements else z.read(item.filename))
                assert not replacements
            report['product_before']=pin(product)
        names=['org/trillionnium/hepta/background/PublicRetiredForeignWindows.class','org/trillionnium/hepta/background/PublicRetiredForeignWindows$WindowRow.class','org/trillionnium/hepta/background/PublicRetiredForeignWindows$Observation.class','org/trillionnium/hepta/background/ProfileTaskPolicy$Refusal.class']
        report['product_class_sha256']={}
        for label,jar in [('baseline',baseline),('candidate',product)]:
            with zipfile.ZipFile(jar) as z:report['product_class_sha256'][label]={n:hashlib.sha256(z.read(n)).hexdigest() for n in names}
        fixture=out/'test-classes';fixture.mkdir()
        stage('compile-test-fixture',[JDK/'javac','--release','8','-encoding','UTF-8','-proc:none','-implicit:none','-sourcepath',empty,'-cp',product,'-d',fixture,test])
        fixture_classes=sorted(fixture.rglob('*.class'));assert fixture_classes and all(f.name.startswith('WindowDrawPrefixRegression') for f in fixture_classes)
        report['fixture_classes']=[pin(f) for f in fixture_classes];report['runs']={}
        for mode,jar in [('baseline',baseline),('candidate',product)]:
            log=out/(mode+'.class-load.log')
            stage('run-'+mode,[JDK/'java','-Xmx256m','-Xlog:class+load=info:file='+str(log),'-cp',str(fixture)+os.pathsep+str(jar),'org.trillionnium.hepta.background.WindowDrawPrefixRegression',mode,*raw])
            text=(out/('run-'+mode+'.stdout')).read_text();m=re.search(r'^RESULT mode='+mode+r' cases=(\d+) assertions=(\d+) phone_operations=0 live_cleanup_proof=false$',text,re.M);assert m
            loaded=log.read_text().splitlines();origins=[]
            for name in names:
                cls=name[:-6].replace('/','.');lines=[line for line in loaded if ' '+cls+' source: ' in line]
                assert len(lines)==1 and lines[0].endswith('file:'+str(jar)),(cls,lines)
                origins.append({'class':cls,'origin':str(jar),'class_load_line':lines[0]})
            report['runs'][mode]={'cases':int(m.group(1)),'assertions':int(m.group(2)),'class_origin_checks':origins,'class_load_log':pin(log)}
        assert report['runs']['baseline']['cases']==4 and report['runs']['candidate']['cases']==29
        assert pin(product)==report['product_before'];report['product_after']=pin(product)
        for record in report['inputs']:assert pin(record['path'])==record
        report['passed']=True
    except Exception as e:report['failure']=type(e).__name__+': '+str(e)
    result=out/'RESULT.json';result.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'passed':report['passed'],'result':pin(result),'failure':report.get('failure')}))
    return 0 if report['passed'] else 1

if __name__=='__main__':raise SystemExit(main())
