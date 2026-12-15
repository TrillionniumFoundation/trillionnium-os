#!/usr/bin/env python3
"""Checked adaptation of the existing explicit fixture; production is unchanged."""
from pathlib import Path
import hashlib,json
base=Path(__file__).resolve().parent
src=base/'reference/ExplicitOwnedTaskLifecycleHostTest.java'
s=src.read_text()
def change(a,b):
    global s
    if s.count(a)!=1: raise RuntimeError('fixture edit preimage: '+a[:100])
    s=s.replace(a,b)
change('public final class ExplicitOwnedTaskLifecycleHostTest {','public final class AliasOwnedTaskLifecycleHostTest {')
change('static final String HOME="com.zui.filemanager/fixture.Home";', '''static final String HOME="com.zui.filemanager/fixture.Home";
    static final String REAL="com.zui.filemanager/fixture.Real";
    static ProfileTaskPolicy.Activity facts(ExplicitProfileTarget t){
        try{return ProfileTaskPolicy.Activity.bindAlias(
            new ProfileTaskPolicy.Activity(t.packageName,t.component,t.fullUid,1,0,0,0x1440,true,true,true,"fixture.Real",null,"/synthetic.apk",t.packageName),
            new ProfileTaskPolicy.Activity(t.packageName,REAL,t.fullUid,1,0,0,0x1440,true,true,false,null,"private.fixture","/synthetic.apk",t.packageName));
        }catch(Exception impossible){throw new AssertionError(impossible);}
    }''')
change('boolean wrongIntent,wrongBase,wrongReal,wrongOrig;', '''boolean wrongIntent,wrongBase,wrongReal,wrongOrig;
        boolean aliasWrongReal,aliasWrongOrig,aliasWrongIntent,missingAliasFacts,missingSnapshotFacts;''')
change('@Override public ExplicitProfileTarget recheck(boolean ready){return actual;}', '''@Override public ExplicitProfileTarget recheck(boolean ready){return actual;}
        @Override public ProfileTaskPolicy.Activity resolvedLaunchActivity(){return missingAliasFacts?null:facts(actual);}''')
change('return new ProfileTaskPolicy.Snapshot(rows);','return missingSnapshotFacts?new ProfileTaskPolicy.Snapshot(rows):new ProfileTaskPolicy.Snapshot(rows).withResolvedActivity(actual,facts(actual));')
change('wrongCookie?Collections.emptyList():Collections.singletonList(launchCookie),wrongIntent?FOREIGN:SPLASH,',
       'wrongCookie?Collections.emptyList():Collections.singletonList(launchCookie),wrongIntent?FOREIGN:aliasWrongIntent?REAL:SPLASH,')
change('wrongBase?FOREIGN:SPLASH,foreignTop?FOREIGN:HOME,wrongReal?FOREIGN:SPLASH,wrongOrig?FOREIGN:null,true,true);',
       'wrongBase?FOREIGN:SPLASH,foreignTop?FOREIGN:HOME,wrongReal?FOREIGN:aliasWrongReal?HOME:REAL,wrongOrig?FOREIGN:aliasWrongOrig?HOME:SPLASH,true,true);')
change('new Object(),Collections.singletonList(launchCookie),SPLASH,SPLASH,HOME,SPLASH,null,true,true);',
       'new Object(),Collections.singletonList(launchCookie),SPLASH,SPLASH,HOME,REAL,SPLASH,true,true);')
needle='        System.out.println("{\\"schema\\":\\"hepta.explicit-owned-task-host-tests.v2\\",\\"passed\\":true,\\"cases\\":"+cases.size()'
change(needle,'''        for(String field:new String[]{"intent","real","orig"})test("alias exact original "+field+" rejects another same-package component",()->{
            Fake f=new Fake();ProfileOwnedTask p=prepared(f);p.beforeDispatch();f.launch();p.accepted(0);
            if(field.equals("intent"))f.aliasWrongIntent=true;else if(field.equals("real"))f.aliasWrongReal=true;else f.aliasWrongOrig=true;
            reject("PROFILE_NEW_LEAF_NOT_PROVEN",()->p.observe());
            yes(Boolean.FALSE.equals(((Map<?,?>)p.lastLeafValidation().get("checks")).get("alias_original_components_match")),"exact alias pair guard");
            reject("PROFILE_NEW_LEAF_NOT_PROVEN",()->p.retire(2400));yes(!f.mutations.contains("remove_leaf"),"same-package substitute not removed");
        });
        test("retained alias cannot replace current PM binding with target wire",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);f.missingAliasFacts=true;
            reject("PROFILE_ALIAS_CURRENT_BINDING_REQUIRED",()->p.window(14,300,2000));
            reject("PROFILE_ALIAS_CURRENT_BINDING_REQUIRED",()->p.retire(2400));yes(!f.mutations.contains("remove_leaf"),"no effect without fresh binding");
        });
        test("retained alias requires the same complete snapshot PM pair",()->{
            Fake f=new Fake();ProfileOwnedTask p=active(f);f.missingSnapshotFacts=true;
            reject("PROFILE_NEW_LEAF_NOT_PROVEN",()->p.window(14,300,2000));
            yes(Boolean.FALSE.equals(((Map<?,?>)p.lastLeafValidation().get("checks")).get("alias_current_pm_binding")),"missing snapshot pair refused");
        });
        System.out.println("{\\"schema\\":\\"hepta.alias-owned-task-host-tests.v1\\",\\"passed\\":true,\\"cases\\":"+cases.size()''')
out=base/'tests/org/trillionnium/hepta/background/AliasOwnedTaskLifecycleHostTest.java';out.parent.mkdir(parents=True,exist_ok=True);out.write_text(s)
meta={'input':{'path':str(src),'sha256':hashlib.sha256(src.read_bytes()).hexdigest()},'output':{'path':str(out),'sha256':hashlib.sha256(out.read_bytes()).hexdigest()},'framework_fixture_synthetic':True,'production_source_recompiled_by_this_script':False}
(base/'LIFECYCLE-FIXTURE-ADAPTATION.json').write_text(json.dumps(meta,indent=2)+'\n')
print(json.dumps(meta))
