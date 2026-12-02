#!/usr/bin/env python3
"""Compile the real READY contract and the pinned upstream bank allocation expression.

Host-only capacity/protocol proof. It does not predict accelerator throughput,
measure widened compute buffers, shorten a prompt, or qualify phone inference.
"""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import re
import shutil
import subprocess
import time
import legacy_profile

UPSTREAM_QWEN_SHA = "ec4fa0434ffda33c1977b53341e39dcc03b862ee15d6b914af3c86041ec069d9"
JAR_SHA = "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"

def pin(path):
    raw=path.read_bytes()
    return {"path":str(path),"bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest()}

CPP = r'''
#include <algorithm>
#include <cstdint>
#include <cstdio>
#include <stdexcept>
#include <vector>
static int assertions=0;
static std::vector<const char *> names;
static void check(const char * name,bool ok) {
    ++assertions;
    if (!ok) throw std::runtime_error(name);
    names.push_back(name);
}
static int64_t capacity(int64_t prefill_cap,int64_t group_total,bool dec_enabled,bool phase_reuse) {
    return @EXPRESSION@;
}
static bool union_fits(int rows,int used,int experts,int bank) {
    return std::min(rows*used,experts)<=bank;
}
int main() {
 try {
    const int64_t MiB=1024*1024, packed=1572864, resident=1351680;
    const int bank=@BANK@, batch=@BATCH@, ubatch=@UBATCH@, used=8, experts=256;
    const int old0=static_cast<int>(capacity(64,21*8,true,true));
    const int old1=static_cast<int>(capacity(64,19*8,true,true));
    const int new0=static_cast<int>(capacity(bank,21*8,true,true));
    const int new1=static_cast<int>(capacity(bank,19*8,true,true));
    check("observed_parent_two_device_slots",old0==168&&old1==152);
    check("candidate_two_device_full_layer_banks",new0==256&&new1==256);
    check("observed_packed_parent_bytes",(old0+old1)*packed==480*MiB);
    check("candidate_packed_bank_bytes",(new0+new1)*packed==768*MiB);
    check("packed_bank_delta_exact_288_mib",(new0+new1-old0-old1)*packed==288*MiB);
    check("resident_layout_parent_412_5_mib",(old0+old1)*resident==825*MiB/2);
    check("resident_layout_candidate_660_mib",(new0+new1)*resident==660*MiB);
    check("phase_reuse_max_not_sum",capacity(bank,168,true,true)==256&&capacity(bank,168,true,false)==424);
    check("disabled_decode_still_complete_bank",capacity(bank,168,false,true)==256);
    check("batch_ubatch_fixed_pair",batch==512&&ubatch==512);
    bool windows=true;
    for(int split: {21,19}) for(int layer=0;layer<split;++layer)
        windows=windows&&(layer*8>=0&&(layer+1)*8<=capacity(bank,split*8,true,true));
    check("all_forty_decode_windows_remain_bounded",windows);
    check("old_eight_rows_fit_64",union_fits(8,used,experts,64));
    check("old_bank_cannot_hold_wide_worst_union",!union_fits(32,used,experts,64));
    check("bank_255_refuses_full_union",!union_fits(ubatch,used,experts,255));
    const int rows[]={1,8,32,128,256,512};
    const char * labels[]={"tail_one","tail_eight","width_32","width_128","width_256","width_512"};
    for(int i=0;i<6;++i) check(labels[i],union_fits(rows[i],used,experts,bank));
    check("trained_top_eight_unchanged",used==8);
    std::printf("{\"passed\":true,\"cases\":%zu,\"assertions\":%d,\"case_names\":[",names.size(),assertions);
    for(size_t i=0;i<names.size();++i) std::printf("%s\"%s\"",i?",":"",names[i]);
    std::puts("]}");
 } catch(const std::exception & e) {std::fprintf(stderr,"%s\n",e.what());return 1;}
}
'''

def main():
    p=argparse.ArgumentParser(description=__doc__)
    for key in ("source","output","java-home","json-jar"):
        p.add_argument("--"+key,type=Path,required=True)
    p.add_argument("--cxx",default=shutil.which("c++"))
    a=p.parse_args()
    source=a.source.resolve(strict=True);out=a.output.resolve()
    if source in out.parents or out.exists(): raise ValueError("new output outside source required")
    out.mkdir(parents=True,mode=0o700)
    here=Path(__file__).resolve().parent
    report={"schema":"hepta.mobi047.wide-prefill-host.v1","passed":False,
            "phone_operations":0,"model_or_accelerator_execution":False,
            "current_wide_profile_device_memory_measured":False,
            "throughput_improvement_measured":False,"records":[]}
    def execute(name,argv):
        started=time.monotonic()
        cp=subprocess.run(list(map(str,argv)),cwd=source,capture_output=True,timeout=90)
        so,se=out/(name+".stdout"),out/(name+".stderr")
        so.write_bytes(cp.stdout);se.write_bytes(cp.stderr)
        report["records"].append({"name":name,"argv":list(map(str,argv)),
            "returncode":cp.returncode,"elapsed_seconds":time.monotonic()-started,
            "stdout":pin(so),"stderr":pin(se)})
        if cp.returncode: raise RuntimeError(name+": "+cp.stderr.decode("utf-8","replace")[-6000:])
        return cp.stdout
    try:
        native=source/"native/runtime-candidates/mobi047"
        runtime=native/"controller-runtime.cpp";worker=native/"mobi-worker.cpp"
        contract=source/"src/org/trillionnium/hepta/local/Mobi047Contract.java"
        layout=here/"upstream-qwen35moe.cpp.inc"
        initial=[runtime,worker,contract,layout,here/"legacy_profile.py",Path(__file__).resolve()]
        initial += legacy_profile.prefill512_inputs()
        before=[pin(x) for x in initial]
        legacy_profile.inverse_runtime(runtime.read_bytes())
        legacy_profile.inverse_worker(worker.read_bytes())
        legacy_profile.inverse_contract(contract.read_bytes())
        report["whole_parent_inverse_equal"]=True
        report["parent_sources"]={"runtime":legacy_profile.PARENT_RUNTIME_SHA,
            "worker":legacy_profile.PARENT_WORKER_SHA,"contract":legacy_profile.PARENT_CONTRACT_SHA}
        text=runtime.read_text()
        parameters={}
        for key in ("moe_slot_bank","n_batch","n_ubatch"):
            values=re.findall(r"p\."+key+r" = ([0-9]+);",text)
            if values!=[str(256 if key=="moe_slot_bank" else 512)]: raise ValueError("one complete fixed wide parameter required")
            parameters[key]=int(values[0])
        if pin(layout)["sha256"]!=UPSTREAM_QWEN_SHA:
            raise ValueError("exact fixed upstream Qwen bank layout source required")
        upstream=layout.read_text()
        marker='group_slots[tn(fam_ids[fi], "weight", kv.second.front()).str()] ='
        if upstream.count(marker)!=1:raise ValueError("unique upstream bank allocation required")
        expression=upstream.split(marker,1)[1].split(";",1)[0].strip()
        if expression!='dec_enabled ? (phase_reuse ? std::max(prefill_cap, group_total)\n                                          : prefill_cap + group_total) : prefill_cap':
            raise ValueError("fixed upstream allocation expression differs")
        unit=out/"capacity.cpp"
        unit.write_text(CPP.replace("@EXPRESSION@",expression).replace("@BANK@",str(parameters["moe_slot_bank"]))
            .replace("@BATCH@",str(parameters["n_batch"])).replace("@UBATCH@",str(parameters["n_ubatch"])))
        execute("compile-capacity",[a.cxx,"-std=c++17","-O2","-Wall","-Wextra","-Werror",unit,"-o",out/"capacity"])
        native_result=json.loads(execute("capacity",[out/"capacity"]))
        if native_result.get("passed") is not True or native_result.get("cases")!=21 or native_result.get("assertions")!=21:
            raise ValueError("complete original/wide capacity refusal cases required")
        report["native_capacity"]=native_result
        helper=source/"tests/mobi047/run_adapter_host.py"
        spec=importlib.util.spec_from_file_location("prefill_actual_protocol_fixture",helper)
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        java_out=out/"java";java_out.mkdir()
        java_sources,inputs=module.prepare(source,java_out)
        java_sources+=[source/"tests/Mobi047ContractHostTest.java",source/"tests/mobi047/Mobi047ProcessHostAssertions.java"]
        if len(java_sources)!=len(set(java_sources)):raise ValueError("duplicate Java sources")
        jar=a.json_jar.resolve(strict=True)
        if pin(jar)["sha256"]!=JAR_SHA:raise ValueError("exact JSON dependency required")
        java_inputs=sorted(set(java_sources+inputs+[helper,jar]))
        java_before=[pin(x) for x in java_inputs]
        combined={x["path"]:x for x in before+java_before}
        if any(combined[x["path"]]!=x for x in before+java_before):
            raise ValueError("source identity changed between native and Java preparation")
        report["source_inputs"]=[combined[k] for k in sorted(combined)]
        classes=java_out/"classes";classes.mkdir()
        execute("compile-ready-contract",[a.java_home/"bin/javac","--release","8","-encoding","UTF-8",
            "-Xlint:all","-Werror","-cp",jar,"-d",classes,*java_sources])
        output=execute("actual-ready-contract",[a.java_home/"bin/java","-ea","-cp",str(classes)+":"+str(jar),"Mobi047ContractHostTest"]).decode()
        match=re.fullmatch(r"Mobi047ContractHostTest PASS ([0-9]+) assertions; synthetic host protocol only; phone_operations=0; native_model_executed=false\n",output)
        if not match or int(match.group(1))!=129:raise ValueError("full actual protocol cases required")
        report["java_protocol_assertions"]=int(match.group(1))
        report["strict_release8"]=True
        report["parameters"]=parameters
        report["trained_top_k"]=8;report["decode_window"]=8
        report["context_tokens"]=8192
        report["admission_available_bytes"]=5<<30;report["runtime_available_bytes"]=3<<29
        report["bank_delta_bytes"]=288<<20
        report["bank_delta_comparison"]="historical64_to256_bank_not512_microbatch"
        report["packed_bank_delta_bytes_vs_current256"]=0
        report["actual_upstream_allocation_expression_executed"]=True
        report["actual_java_ready_contract_executed"]=True
        report["source_files_unchanged"]=before==[pin(x) for x in initial] and java_before==[pin(x) for x in java_inputs]
        report["generated_capacity_unit"]=pin(unit)
        report["passed"]=report["source_files_unchanged"]
    except Exception as error:
        report["error"]=type(error).__name__+": "+str(error)
    dest=out/"RESULT.json";dest.write_text(json.dumps(report,indent=2)+"\n")
    print(json.dumps({"passed":report["passed"],"result":pin(dest),"error":report.get("error")}))
    return 0 if report["passed"] else 1

if __name__=="__main__":raise SystemExit(main())
