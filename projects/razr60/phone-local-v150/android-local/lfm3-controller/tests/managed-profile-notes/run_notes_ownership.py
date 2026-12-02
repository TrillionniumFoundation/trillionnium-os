#!/usr/bin/env python3
"""Run actual ownership policy and original regressions with explicit synthetic Android ports."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import time

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', type=Path, required=True)
    parser.add_argument('--java-home', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--json-jar', type=Path, required=True)
    args = parser.parse_args()
    root = args.source.resolve(strict=True)
    jar = args.json_jar.resolve(strict=True)
    if sha(jar) != '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed':
        raise RuntimeError('Exact current host JSON dependency required')
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    names = ['ProfileIdentity', 'ProfileTarget', 'ProfileNotesTarget', 'WindowOwnership',
             'BrokerProtocol', 'PublicPermissionControllerUi', 'PublicOwnGroupPolicy', 'FixedIntentTools',
             'BackgroundOwnedTaskPolicy', 'BackgroundOwnedSingleTask', 'ProfileTaskPolicy','ProfileTargetForeground','PublicOwnGroupPhysicalFence','PublicProfileRecentHistory',
             'ProfileOwnedTask', 'ProfilePermissionTransient', 'ProfileDisplayCustody']
    inputs = [root/'src/org/trillionnium/hepta/background'/(name+'.java') for name in names]
    inputs += [root/'tests/profile-broker'/name for name in
               ('ProfileBrokerHostTest.java', 'ProfileRootRefusalHostTest.java')]
    inputs += [Path(__file__).with_name('ProfileNotesOwnershipHostTest.java')]
    pins = {str(path):sha(path) for path in inputs + [jar]}
    result = dict(schema='hepta.profile-notes-ownership-run.v1', all_pass=False,
                  phone_contacted=False, model_inference_performed=False,
                  framework_fixtures_synthetic=True, source_sha256=pins,
                  runner_sha256=sha(Path(__file__)), commands=[], summaries=[])
    def run(name, command):
        started = time.monotonic()
        process = subprocess.run([str(x) for x in command], capture_output=True, timeout=60)
        logs = {}
        for stream in ('stdout', 'stderr'):
            path=out/(name+'.'+stream)
            path.write_bytes(getattr(process, stream))
            logs[stream]=dict(path=str(path), bytes=path.stat().st_size, sha256=sha(path))
        result['commands'].append(dict(name=name, command=[str(x) for x in command],
                                       returncode=process.returncode, elapsed_ms=round((time.monotonic()-started)*1000), **logs))
        if process.returncode:
            raise RuntimeError(name+' failed: '+process.stderr.decode(errors='replace')[-5000:])
        return process.stdout.decode()
    try:
        run('javac', [args.java_home/'bin/javac', '-encoding', 'UTF-8', '--release', '8', '-proc:none',
                      '-cp', jar, '-d', out/'classes', *inputs])
        for name in ('ProfileBrokerHostTest', 'ProfileRootRefusalHostTest', 'ProfileNotesOwnershipHostTest'):
            text=run(name, [args.java_home/'bin/java', '-cp', str(out/'classes')+':'+str(jar), 'org.trillionnium.hepta.background.'+name])
            summary=json.loads(text.splitlines()[0])
            if summary.get('passed') is not True or summary.get('phone_contacted') is not False:
                raise RuntimeError(name+' did not retain host-only provenance')
            result['summaries'].append(dict(test=name, **summary))
        result['inputs_unchanged']=all(sha(Path(path))==value for path,value in pins.items())
        result['all_pass']=result['inputs_unchanged']
    except Exception as error:
        result['error']=str(error)
    (out/'RESULT.json').write_text(json.dumps(result, indent=2)+'\n')
    print(json.dumps({key:result.get(key) for key in ('schema','all_pass','summaries','error')}))
    return 0 if result['all_pass'] else 1

if __name__=='__main__':
    raise SystemExit(main())
