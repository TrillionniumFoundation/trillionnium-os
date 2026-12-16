#!/usr/bin/env python3
"""Prepare an isolated four-file candidate from exact 257 source bytes. No phone or remote IO."""
import difflib, hashlib, json
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BASELINES = {
    'ProfileOwnedTask.java': (Path('/workspace/scratch/2817368e5cf7/work/launch256/ProfileOwnedTask.java'), '8569dc174f4a565081a634929d37252dbfc509a393ba71a5cd38c4568286d26b'),
    'BackgroundDisplayBroker.java': (Path('/workspace/scratch/2817368e5cf7/work/launch256/BackgroundDisplayBroker.java'), '47faaf0cb7a649c4b190e41f7ead5c390f2401a7ec478e4c11425d52b2b30d4a'),
    'GeneralAppResource.java': (Path('/workspace/scratch/71b9cf57d7dc/review/sources/GeneralAppResource.java'), '2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2'),
    'GeneralAppObservation.java': (Path('/workspace/scratch/71b9cf57d7dc/work/window_budget257/GeneralAppObservation.java'), '265d8ba6ed5813959f9ba582cf05790a8ba090bdb1fa8c40a6c7b02e5851d91f'),
}

def digest(data): return hashlib.sha256(data).hexdigest()
def publish(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        if path.read_bytes() != data: raise RuntimeError('Refuse to overwrite different candidate: ' + str(path))
    else: path.write_bytes(data)
def once(text, old, new):
    if text.count(old) != 1: raise AssertionError('Unique exact source anchor required: ' + old[:90])
    return text.replace(old, new, 1)

new_window = '''    /** A newly completed General App observation has a bounded readback lifetime
     * independent of this read RPC's execution deadline. The original observation
     * start, lease and full current read remain fixed; this value grants no input.
     * Legacy window() callers retain their original request-clipped contract. */
    public synchronized WindowOwnership windowForGeneralObservation(BrokerProtocol.Config config,
            int windowId,int observedTaskId,long deadline)throws Exception{
        need(config!=null&&config.generalAppLease&&config.publicOwnGroupScope!=null
                &&config.profileTarget!=null&&config.profileTarget.same(target)&&generation.equals(config.generation)
                &&publicHistory!=null&&deadline>0&&deadline<=config.expiresElapsedMs,
                "PROFILE_GENERAL_WINDOW_SCOPE");
        need(startAccepted&&!retiring&&windowId>=0&&observedTaskId>0,"PROFILE_WINDOW_REQUEST_INVALID");
        platform.guard();ProfileInstallation fresh=actual(true);
        long at=platform.now();
        need(at>=0&&at<=Long.MAX_VALUE-10000&&at<deadline,"PROFILE_GENERAL_WINDOW_CLOCK_OR_DEADLINE");
        BackgroundOwnedSingleTask.Task current=observeTree(true);
        need(current!=null&&current.id==observedTaskId,"PROFILE_WINDOW_TASK_MISMATCH");
        platform.guard();long completed=platform.now();
        need(completed>=at&&completed<deadline,"PROFILE_WINDOW_DEADLINE");
        return new WindowOwnership(fresh,generation,display,windowId,current.id,current.parent,
                leafTokenId,UUID.randomUUID().toString(),current.user,fresh.profile.serial,current.topUid,
                at,Math.min(config.expiresElapsedMs,at+10000));
    }
'''

def transform(name, text):
    if name == 'ProfileOwnedTask.java':
        return once(text, '    /** A separate, read-only permission identity. It never becomes WindowOwnership,',
                    new_window + '    /** A separate, read-only permission identity. It never becomes WindowOwnership,')
    if name == 'BackgroundDisplayBroker.java':
        return once(text,
            '                profileWindow=profileOwnedTask.window(r.windowId,r.observedTaskId,Math.min(r.deadline,expires));',
            '                profileWindow=config.generalAppLease\n'
            '                        ?profileOwnedTask.windowForGeneralObservation(config,r.windowId,r.observedTaskId,Math.min(r.deadline,expires))\n'
            '                        :profileOwnedTask.window(r.windowId,r.observedTaskId,Math.min(r.deadline,expires));')
    if name == 'GeneralAppResource.java':
        return once(text,
            '            proof.requireMatches(selected.target,generation,display,id,task,SystemClock.elapsedRealtime());return proof;\n'
            '        }\n'
            '        JSONObject rpc(',
            '            long returned=SystemClock.elapsedRealtime();requireWindowReadReturn(returned,deadline);\n'
            '            proof.requireMatches(selected.target,generation,display,id,task,returned);return proof;\n'
            '        }\n'
            '        static void requireWindowReadReturn(long returned,long originalDeadline){\n'
            '            if(returned<0||returned>=originalDeadline)throw new IllegalStateException("GENERAL_APP_WINDOW_READ_DEADLINE");\n'
            '        }\n'
            '        JSONObject rpc(')
    if name == 'GeneralAppObservation.java':
        text = once(text,
            'return preparationDeadline(now,planningStarted,workDeadline,leaseDeadline,"GENERAL_APP_BACK");',
            'return preparationDeadline(now,planningStarted,workDeadline,leaseDeadline,26000,"GENERAL_APP_BACK");')
        text = once(text,
            'return preparationDeadline(now,planningStarted,workDeadline,leaseDeadline,"GENERAL_APP_ACTION");',
            'return preparationDeadline(now,planningStarted,workDeadline,leaseDeadline,16000,"GENERAL_APP_ACTION");')
        text = once(text,
            'private static long preparationDeadline(long now,long planningStarted,long workDeadline,long leaseDeadline,String code){',
            'private static long preparationDeadline(long now,long planningStarted,long workDeadline,long leaseDeadline,long budget,String code){')
        text = once(text, 'now<=Long.MAX_VALUE-16000&&planningStarted<=Long.MAX_VALUE-90000,',
                    'now<=Long.MAX_VALUE-budget&&planningStarted<=Long.MAX_VALUE-90000,')
        return once(text, 'Math.min(now+16000,planningStarted+90000)', 'Math.min(now+budget,planningStarted+90000)')
    raise AssertionError(name)

def main():
    rows=[]; diffs=[]
    for name, (path, expected) in BASELINES.items():
        raw=path.read_bytes()
        if name=='GeneralAppResource.java' and digest(raw)!=expected:
            if not raw.endswith(b'\n\n'): raise AssertionError('Resource copy newline discrepancy changed')
            raw=raw[:-1]
        if digest(raw)!=expected: raise AssertionError('Baseline SHA mismatch: '+name)
        before=raw.decode('utf-8'); after=transform(name,before); data=after.encode('utf-8')
        publish(ROOT/'baseline'/name,raw); publish(ROOT/'candidate'/name,data)
        relative=('src/org/trillionnium/hepta/background/' if name in ('ProfileOwnedTask.java','BackgroundDisplayBroker.java') else 'src/org/trillionnium/hepta/local/')+name
        rows.append({'name':name,'product_relative_path':relative,'baseline':{'bytes':len(raw),'sha256':expected},
                     'candidate':{'bytes':len(data),'sha256':digest(data)},'baseline_source':str(path)})
        diffs.append(''.join(difflib.unified_diff(before.splitlines(True),after.splitlines(True),fromfile='257/'+relative,tofile='258-candidate/'+relative)))
    publish(ROOT/'production-source.diff',''.join(diffs).encode('utf-8'))
    publish(ROOT/'SOURCE-PINS.json',(json.dumps({'schema':'hepta.back-budget258.candidate-source.v1','base_version':257,
        'production_modified':False,'phone_operations':0,'files':rows},ensure_ascii=False,indent=2)+'\n').encode('utf-8'))
    print(json.dumps({'files':rows,'production_modified':False,'phone_operations':0},ensure_ascii=False,indent=2))

if __name__=='__main__': main()
