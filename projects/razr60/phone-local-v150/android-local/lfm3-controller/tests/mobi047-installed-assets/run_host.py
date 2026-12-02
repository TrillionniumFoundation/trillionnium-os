#!/usr/bin/env python3
"""Execute exact old/new Java Asset classes and the existing native metadata gate.

Actual captured metadata and explicit synthetic IO ports. No Android process,
phone IO or native inference. The 11 portable actual vectors are SHA-bound to
the original read-only capture; --actual-stat also replays that exact original.
The production hash reader and asset identity verifier are unchanged. The separate
reviewed control-pipe launch change is reversed byte-for-byte before the old
metadata-only comparison; the actual current Asset class is still executed.
"""
import argparse
import importlib.util
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import time

OLD_SHA = "ac9f4ebe24331bd415aa7becebecc9deb144177751aa039c234eb4451333373e"
NEW_SHA = "039320ee2b7276b2416019d09fd5637637385b75facf5fef4429e621ec394bf7"
DEADLINE_SHA = "b901f9eea23a5117bfa0c5ec9c20ea96ac57dd10fc4336e9e11d4e606aa9b11d"
DEADLINE_DERIVATION_SHA = "13a5380f4c32f019bf37590eec8b1cb416781bf13dd5b87e685841a131fbc8b3"
METADATA_SHA = "6e82af10731e2e1c17dd5e4b9db58aba1df7ecda10fc00f4e01759a4f72c163c"
PIPE_DERIVATION_SHA = "72582fbc380aca46a9c364654df29df9819be937a7fbb87b7f50cd04caa2ee47"
NATIVE_SHA = "40af0d1aaee6dacc347e1abbfcec6320dd45ef27c05e7421fb31042661cd32b4"
PINS_SHA = "06caada1d124b31f60ef0d14bdcac1f41851ce29162baa011305fd0f3ed21ddc"
RECORDED_PINS_SHA = "9cd4b6659ffade5ff04fbed63a8f3f7d636d2a48ebe70528eca4dc6c87a4f02b"
FIXTURE_SHA = "4c9763fc91b16e81775d2207d0dfa67b1a3c6e57cb34cc7cef75ea1fe0ac7376"
ACTUAL_SHA = "5f159cf68f80a865d2d4c67c77eb77b459ceec5b972f702e87eafc1c467e8d2a"
OLD_GATE = '''            need(OsConstants.S_ISREG(stat.st_mode)&&stat.st_nlink==1&&stat.st_size==size
                    &&(!owned||stat.st_uid==android.os.Process.myUid()&&(stat.st_mode&0777)==0600)
                    &&(owned||(stat.st_mode&0022)==0),"pinned asset size/type/owner/mode differs: "+file.getName());'''
NEW_GATE = '''            // Match native generation-bridge.c pin_metadata_allowed. PackageManager
            // owns installed runtime libraries; private model files keep their separate policy.
            need(OsConstants.S_ISREG(stat.st_mode)&&stat.st_size>0&&stat.st_size==size
                    &&(owned?stat.st_nlink==1&&stat.st_uid==android.os.Process.myUid()&&(stat.st_mode&0777)==0600
                    :stat.st_nlink>0&&stat.st_uid==1000&&stat.st_gid==1000&&(stat.st_mode&06022)==0),
                    "pinned asset size/type/owner/mode differs: "+file.getName());'''


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def ref(path):
    raw = path.read_bytes()
    return dict(path=str(path.resolve()), bytes=len(raw), sha256=sha(raw))


def read_json(raw):
    def pairs(items):
        result = {}
        for key, value in items:
            if key in result:
                raise ValueError("duplicate JSON key")
            result[key] = value
        return result
    return json.loads(raw.decode("utf-8", "strict"), object_pairs_hook=pairs,
                      parse_constant=lambda value: (_ for _ in ()).throw(ValueError(value)))


def actual_projection(raw, source_ref):
    if len(raw) != 54617 or sha(raw) != ACTUAL_SHA:
        raise ValueError("exact original 73 native metadata capture required")
    value = read_json(raw)
    if not value.get("passed") or value.get("status") != "READ_ONLY_NATIVE_LIBRARIES_CAPTURED":
        raise ValueError("complete original capture required")
    return dict(schema="hepta.mobi047.recorded-native-library-metadata.v1", capture=source_ref,
                capture_status=value["status"], identity_before=value["identity_before"],
                identity_after=value["identity_after"], members=value["members"])


def actual_cases(fixture, pins_raw):
    if fixture["capture"]["bytes"] != 54617 or fixture["capture"]["sha256"] != ACTUAL_SHA:
        raise ValueError("portable actual metadata provenance differs")
    identity = fixture["identity_before"]
    if fixture["identity_after"] != identity or identity["serial"] != "ZY22LS7WZT" or identity["app_uid"] != 10481 \
            or identity["phone_boot"] != "af20f640-b8ed-48e4-9b12-e826497ebec8" \
            or identity["apk_sha256"] != "cdb4f2ed1df62d22f15d0cfad1904c2014a86fad39ec27fda38f0b405d31337d":
        raise ValueError("actual before/after identity differs")
    text = pins_raw.decode("utf-8", "strict")
    runtime = text[text.index("public static FilePin[] runtimeFiles()"):text.index("public static void requireBuilt()")]
    pins = {name: (int(size), digest) for name, size, digest in re.findall(
        r'new FilePin\("([a-zA-Z0-9_.-]+)",([0-9]+)L,"([0-9a-f]{64})"\)', runtime)}
    pins[re.search(r'String WORKER="([^"]+)";', text).group(1)] = (
        int(re.search(r'long WORKER_BYTES=([0-9]+)L;', text).group(1)),
        re.search(r'String WORKER_SHA256="([0-9a-f]{64})";', text).group(1))
    if len(pins) != 11 or len(fixture["members"]) != 11:
        raise ValueError("all ten dependencies and worker required")
    result = []; seen = set()
    for index, row in enumerate(fixture["members"]):
        expected = row["expected"]; name = expected["name"]; before = row["before"]
        if name in seen or name not in pins or pins[name] != (expected["bytes"], expected["sha256"]) \
                or not row["captured"] or row["after"] != before or not row["metadata_unchanged"] \
                or not row["size_matches"] or not row["sha_matches"] or row["actual_sha256"] != expected["sha256"] \
                or before["bytes"] != expected["bytes"] or before["type"] != "regular" \
                or before["mode"] != 0o100555 or before["nlink"] != 3 or before["uid"] != 1000 or before["gid"] != 1000 \
                or row["current_java_metadata_rejections"] != ["single_link"]:
            raise ValueError("actual captured runtime vector differs: " + name)
        seen.add(name)
        result.append(("actual73_%02d_" % index + name, 0, before["mode"], before["nlink"], before["uid"],
                       before["gid"], before["bytes"], expected["bytes"], 1, 0))
    if seen != set(pins):
        raise ValueError("actual runtime pin set is incomplete")
    return result


def block(text, signature):
    at = text.index(signature)
    assert text.count(signature) == 1
    begin = text.index("{", at)
    level = 1
    end = begin + 1
    while level:
        if text[end] == "{":
            level += 1
        elif text[end] == "}":
            level -= 1
        end += 1
    return text[at:end]


# name, private-model, mode, links, uid, gid, actual-size, pinned-size, new/native, old
CASES = [
    ("runtime_single_system", 0, 0o100755, 1, 1000, 1000, 1170640, 1170640, 1, 1),
    ("runtime_multiple_system", 0, 0o100755, 3, 1000, 1000, 1170640, 1170640, 1, 0),
    ("runtime_unlinked", 0, 0o100755, 0, 1000, 1000, 1170640, 1170640, 0, 0),
    ("runtime_foreign_uid", 0, 0o100755, 1, 10481, 1000, 1170640, 1170640, 0, 1),
    ("runtime_foreign_gid", 0, 0o100755, 1, 1000, 10481, 1170640, 1170640, 0, 1),
    ("runtime_group_write", 0, 0o100775, 1, 1000, 1000, 1170640, 1170640, 0, 0),
    ("runtime_other_write", 0, 0o100757, 1, 1000, 1000, 1170640, 1170640, 0, 0),
    ("runtime_setuid", 0, 0o104755, 1, 1000, 1000, 1170640, 1170640, 0, 1),
    ("runtime_setgid", 0, 0o102755, 1, 1000, 1000, 1170640, 1170640, 0, 1),
    ("runtime_wrong_size", 0, 0o100755, 1, 1000, 1000, 1170641, 1170640, 0, 0),
    ("runtime_zero_size", 0, 0o100755, 1, 1000, 1000, 0, 0, 0, 1),
    ("runtime_symlink", 0, 0o120755, 1, 1000, 1000, 1170640, 1170640, 0, 0),
    ("runtime_directory", 0, 0o040755, 1, 1000, 1000, 1170640, 1170640, 0, 0),
    ("private_single_app", 1, 0o100600, 1, 10481, 10481, 4096, 4096, 1, 1),
    ("private_multiple_app", 1, 0o100600, 3, 10481, 10481, 4096, 4096, 0, 0),
    ("private_system_owner", 1, 0o100600, 1, 1000, 1000, 4096, 4096, 0, 0),
    ("private_wrong_mode", 1, 0o100644, 1, 10481, 10481, 4096, 4096, 0, 0),
    ("private_wrong_size", 1, 0o100600, 1, 10481, 10481, 4097, 4096, 0, 0),
]

PORTS = r'''
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
final class %s {
    private static void need(boolean ok,String why)throws IOException{if(!ok)throw new IOException(why);}
    private static final class StructStat {
        long st_dev=1,st_ino=2,st_nlink,st_size,st_mtime=3,st_ctime=4;
        int st_mode,st_uid,st_gid;
        StructStat copy(){StructStat s=new StructStat();s.st_dev=st_dev;s.st_ino=st_ino;s.st_nlink=st_nlink;
            s.st_size=st_size;s.st_mtime=st_mtime;s.st_ctime=st_ctime;s.st_mode=st_mode;s.st_uid=st_uid;s.st_gid=st_gid;return s;}
    }
    private static final class Os {static StructStat value;static StructStat lstat(String ignored){return value.copy();}}
    private static final class OsConstants {static boolean S_ISREG(int value){return (value&0170000)==0100000;}}
%s
    public static void main(String[] args)throws Exception{
        int checks=0;boolean candidate=args[1].equals("candidate");
        for(String line:Files.readAllLines(Paths.get(args[0]),StandardCharsets.US_ASCII)){
            String[] v=line.split(" ");StructStat st=new StructStat();st.st_mode=Integer.parseInt(v[2],8);
            st.st_nlink=Long.parseLong(v[3]);st.st_uid=Integer.parseInt(v[4]);st.st_gid=Integer.parseInt(v[5]);st.st_size=Long.parseLong(v[6]);
            Os.value=st;boolean accepted=false;
            try{new Asset(new File("/tmp/hepta-fixed-asset-host-port"),Long.parseLong(v[7]),v[1].equals("1"));accepted=true;}
            catch(IOException expected){need(expected.getMessage().startsWith("pinned asset size/type/owner/mode differs:"),"unexpected metadata failure");}
            boolean want=v[candidate?8:9].equals("1");need(accepted==want,"metadata vector differs: "+v[0]);checks++;
            System.out.println(v[0]+" "+(accepted?1:0));
        }
        StructStat st=new StructStat();st.st_mode=0100755;st.st_nlink=candidate?3:1;st.st_uid=1000;st.st_gid=1000;st.st_size=1170640;
        Os.value=st;Asset bound=new Asset(new File("/tmp/hepta-fixed-asset-host-port"),1170640,false);bound.verify();checks++;
        for(String field:new String[]{"st_dev","st_ino","st_nlink","st_size","st_mtime","st_ctime","st_mode","st_uid","st_gid"}){
            Os.value=st.copy();java.lang.reflect.Field f=StructStat.class.getDeclaredField(field);
            if(f.getType()==long.class)f.setLong(Os.value,f.getLong(Os.value)+1);else f.setInt(Os.value,f.getInt(Os.value)+1);
            boolean refused=false;try{bound.verify();}catch(IOException expected){refused=expected.getMessage().equals("pinned asset identity changed");}
            need(refused,"identity mutation accepted: "+field);checks++;
        }
        Os.value=st;boolean refused=false;
        try{new Asset(new File("/tmp/alias-component/../hepta-fixed-asset-host-port"),1170640,false);}
        catch(IOException expected){refused=expected.getMessage().equals("pinned asset path is aliased");}
        need(refused,"canonical alias accepted");checks++;
        System.out.println("checks "+checks);
    }
}
'''


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--source", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    p.add_argument("--java-home", type=Path, required=True)
    p.add_argument("--actual-stat", type=Path)
    args = p.parse_args()
    out = args.output.resolve(); out.mkdir(parents=True, exist_ok=False)
    report = dict(schema="hepta.mobi047.installed-assets-host.v1", passed=False,
                  phone_operations=0, model_inference_tested=False, actual_metadata_tested=False,
                  started=time.time(), commands=[])
    inputs = [args.source / "src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java",
              args.source / "native/vlm-worker/native/generation-bridge.c",
              args.source / "src/org/trillionnium/hepta/local/Mobi047Pins.java",
              Path(__file__).resolve(), Path(__file__).resolve().parent / "actual-native-metadata.json",
              args.source / "tests/mobi047-control-pipe/DERIVATION.json",
              args.source / "tests/native-mobi-task-deadline/source-splices.json",
              args.source / "tools/mobi047_prefill512_source.py",
              args.source / "native/runtime-candidates/mobi047/prefill512-source-splices.json",
              args.source / "tools/mobi047_checkpoint0_source.py",
              args.source / "tools/mobi047_checkpoint0_source.json"]
    try:
        new, native, pins = [p.read_bytes() for p in inputs[:3]]
        proof_spec=importlib.util.spec_from_file_location('metadata_prefill512_proof',inputs[7])
        proof_module=importlib.util.module_from_spec(proof_spec);proof_spec.loader.exec_module(proof_module)
        original256_pins=proof_module.predecessor(pins,"src/org/trillionnium/hepta/local/Mobi047Pins.java")
        assert [sha(new),sha(native),sha(original256_pins)] == [DEADLINE_SHA,NATIVE_SHA,PINS_SHA]
        new_text = new.decode("utf-8"); assert new_text.count(NEW_GATE) == 1
        # Metadata qualification only: reconstruct the exact prior full Adapter.
        # The actual new Asset below is still compiled and executed unchanged.
        deadline_raw = inputs[6].read_bytes(); assert sha(deadline_raw) == DEADLINE_DERIVATION_SHA
        deadline = read_json(deadline_raw)
        assert deadline["schema"] == "hepta.mobi-original-task-deadline-source.v1"
        assert deadline["after"]["sha256"] == sha(new) and deadline["after"]["bytes"] == len(new)
        assert deadline["before"]["sha256"] == NEW_SHA and deadline["before"]["bytes"] == 43559
        assert deadline["whole_inverse_verified"] is True and len(deadline["splices"]) == 3
        qualification_text = new_text
        for span in reversed(deadline["splices"]):
            assert qualification_text.count(span["after"]) == 1
            qualification_text = qualification_text.replace(span["after"],span["before"],1)
        assert sha(qualification_text.encode("utf-8")) == NEW_SHA
        forward = qualification_text
        for span in deadline["splices"]:
            assert forward.count(span["before"]) == 1
            forward = forward.replace(span["before"],span["after"],1)
        assert forward == new_text
        report["deadline_complete_inverse"] = dict(derivation=ref(inputs[6]),
            actual_adapter_sha256=sha(new),qualified_control_pipe_input_sha256=NEW_SHA,
            changed_spans=3,complete_inverse_equal=True,current_actual_asset_executed=True)
        pipe_raw = inputs[5].read_bytes(); assert sha(pipe_raw) == PIPE_DERIVATION_SHA
        pipe = read_json(pipe_raw)
        assert pipe["schema"] == "hepta.mobi047.control-pipe-derivation.v1"
        boundary = pipe["sources"]["Mobi047InferenceAdapter.java"]
        assert boundary["new_sha256"] == NEW_SHA and boundary["original_sha256"] == METADATA_SHA
        assert boundary["bytes"] == len(qualification_text.encode("utf-8")) and boundary["complete_inverse"] is True
        changes = boundary["changes"]; assert len(changes) == 3
        metadata_text = qualification_text
        for before, after in reversed(changes):
            assert isinstance(before,str) and isinstance(after,str) and metadata_text.count(after) == 1
            metadata_text = metadata_text.replace(after,before,1)
        assert sha(metadata_text.encode("utf-8")) == METADATA_SHA
        report["control_pipe_complete_inverse"] = dict(derivation=ref(inputs[5]),
                actual_adapter_sha256=sha(new),metadata_baseline_sha256=METADATA_SHA,
                changed_spans=3,complete_inverse_equal=True)
        old_text = metadata_text.replace(NEW_GATE, OLD_GATE, 1); old = old_text.encode("utf-8")
        assert sha(old) == OLD_SHA
        fixture_raw = inputs[4].read_bytes(); assert sha(fixture_raw) == FIXTURE_SHA
        portable = read_json(fixture_raw)
        # These eleven metadata records remain the original version 73 capture.
        # Current production pins are admitted above; reconstruct only the two
        # reviewed worker fields, then bind the complete historical pins bytes.
        recorded_pins = original256_pins
        for current, recorded in (
                (b"long WORKER_BYTES=1238856L;", b"long WORKER_BYTES=1238248L;"),
                (b"a85b4324709e8351eaab260ed0987fea76913c1d3a4fbddce85ca0a2e041e53c",
                 b"12f93766e84426281a4f1e82792e4d21e252d9b9f727303ceca434e155017da3")):
            assert recorded_pins.count(current) == 1
            recorded_pins = recorded_pins.replace(current, recorded, 1)
        assert sha(recorded_pins) == RECORDED_PINS_SHA
        report["current_pin_context_sha256"] = sha(pins)
        report["recorded73_pin_context_sha256"] = sha(recorded_pins)
        report["current_device_metadata_observed"] = False
        actual = actual_cases(portable, recorded_pins)
        cases = CASES + actual
        assert len(CASES) == 18 and len(actual) == 11 and len(cases) == 29
        report.update(baseline_reconstructed_sha256=sha(old),baseline_external_source_required=False,
                      portable_actual_metadata=ref(inputs[4]),recorded_actual_metadata_vectors=len(actual))
        if args.actual_stat is not None:
            raw = args.actual_stat.read_bytes(); original_ref = ref(args.actual_stat)
            assert actual_projection(raw, original_ref) == portable
            inputs.append(args.actual_stat); report["actual_original_capture_replayed"] = original_ref
        else:
            report["actual_original_capture_replayed"] = None
        report["source_inputs"] = [ref(p) for p in inputs]
        old_text,new_text,native_text = [x.decode("utf-8") for x in (old,new,native)]
        old_asset = block(old_text,"private static final class Asset {")
        new_asset = block(new_text,"private static final class Asset {")
        assert new_asset == block(metadata_text,"private static final class Asset {")
        assert old_text.replace(old_asset,new_asset,1) == metadata_text
        assert block(old_asset,"void verify()") == block(new_asset,"void verify()")
        assert block(old_text,"private static void hashAsset(") == block(new_text,"private static void hashAsset(")
        report["unchanged_hash_reader_and_identity_verifier"] = True
        oracle = block(native_text,"static bool pin_metadata_allowed(")
        report["native_metadata_function_sha256"] = sha(oracle.encode())
        fixtures = out / "metadata.txt"
        fixtures.write_text("".join("%s %d %o %d %d %d %d %d %d %d\n" % c for c in cases), encoding="ascii")
        report["fixture"] = ref(fixtures)
        for name, body in (("Baseline",old_asset),("Candidate",new_asset)):
            (out / (name+".java")).write_text(PORTS % (name,body),encoding="utf-8")
        process = out / "android/os/Process.java";process.parent.mkdir(parents=True)
        process.write_text("package android.os; public final class Process {private Process() {} public static int myUid(){return 10481;}}\n",encoding="utf-8")
        native_main = '''
#include <sys/types.h>
#include <sys/stat.h>
#include <stdint.h>
#include <stdbool.h>
#include <stdio.h>
static uid_t fixture_uid(void){return 10481;}
#define getuid fixture_uid
'''+oracle+'''
int main(int argc,char **argv){
    if(argc!=2){return 2;}
    FILE *f=fopen(argv[1],"r");
    if(!f){return 3;}
    char name[80];int owned,expected,old;unsigned mode,uid,gid;unsigned long long links,pinned;long long size;unsigned count=0;
    while(fscanf(f,"%79s %d %o %llu %u %u %lld %llu %d %d",name,&owned,&mode,&links,&uid,&gid,&size,&pinned,&expected,&old)==10){
        struct stat st={0};st.st_mode=mode;st.st_nlink=links;st.st_uid=uid;st.st_gid=gid;st.st_size=size;
        int allowed=pin_metadata_allowed(&st,pinned,owned)?1:0;
        if(allowed!=expected){return 4;}
        printf("%s %d\\n",name,allowed);count++;
    }
    if(fclose(f)!=0){return 5;}
    printf("checks %u\\n",count);return count==29?0:6;
}
'''
        (out / "native-oracle.c").write_text(native_main,encoding="utf-8")
        def run(name,argv):
            env = dict(os.environ)
            for key in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH", "PYTHONPATH"):
                env.pop(key, None)
            started=time.time();result=subprocess.run([str(x) for x in argv],capture_output=True,check=False,env=env,timeout=90)
            (out / (name+".stdout")).write_bytes(result.stdout);(out / (name+".stderr")).write_bytes(result.stderr)
            report["commands"].append(dict(name=name,argv=[str(x) for x in argv],returncode=result.returncode,
                seconds=time.time()-started,stdout=ref(out/(name+".stdout")),stderr=ref(out/(name+".stderr"))))
            assert result.returncode == 0, name+" returned "+str(result.returncode)
            return result.stdout.decode("utf-8")
        classes=out/"classes";classes.mkdir()
        run("javac",[args.java_home/"bin/javac","--release","8","-Xlint:all","-Werror","-proc:none","-d",classes,
                     out/"Baseline.java",out/"Candidate.java",process])
        baseline=run("baseline",[args.java_home/"bin/java","-cp",classes,"Baseline",fixtures,"baseline"])
        candidate=run("candidate",[args.java_home/"bin/java","-cp",classes,"Candidate",fixtures,"candidate"])
        run("native-compile",["/usr/bin/cc","-std=c11","-D_DEFAULT_SOURCE","-Wall","-Wextra","-Werror",out/"native-oracle.c","-o",out/"native-oracle"])
        native_result=run("native-oracle",[out/"native-oracle",fixtures])
        assert candidate.splitlines()[:-1] == native_result.splitlines()[:-1]
        assert baseline.endswith("checks 40\n") and candidate.endswith("checks 40\n") and native_result.endswith("checks 29\n")
        assert [ref(p) for p in inputs] == report["source_inputs"]
        report.update(passed=True,metadata_cases=29,synthetic_metadata_cases=18,old_java_checks=40,new_java_checks=40,native_checks=29,
                      actual_metadata_tested=True,actual_io="recorded metadata via explicit synthetic Os.lstat ports",
                      sources_unchanged=True,native_and_java_metadata_exactly_agree=True)
    except Exception as error:
        report["error"] = type(error).__name__+": "+str(error)
    finally:
        report["finished"]=time.time()
        (out/"RESULT.json").write_text(json.dumps(report,indent=2)+"\n",encoding="utf-8")
        print(json.dumps(dict(passed=report["passed"],result=ref(out/"RESULT.json"))))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())

