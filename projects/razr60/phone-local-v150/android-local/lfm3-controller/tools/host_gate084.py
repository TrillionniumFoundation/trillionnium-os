"""Strict current512 experiment gate, appended to all original172 host entries."""
import hashlib,json
from pathlib import Path
import host_gate083
from host_gate082 import need

ROOT_INPUTS=["native/runtime-candidates/mobi047/controller-contract.h","native/runtime-candidates/mobi047/controller-runtime.cpp","native/runtime-candidates/mobi047/controller-runtime.h","native/runtime-candidates/mobi047/mobi-worker.cpp","native/runtime-candidates/mobi047/prefill512-source-splices.json","native/runtime-candidates/mobi047/test-worker-protocol.cpp","native/runtime-candidates/mobi047/vendor/nlohmann/json.hpp","native/runtime-candidates/mobi047/vendor/nlohmann/json_fwd.hpp","native/runtime-candidates/mobi047/worker-protocol.h","src/org/trillionnium/hepta/local/ConservativeTokenBudget.java","src/org/trillionnium/hepta/local/LocalInference.java","src/org/trillionnium/hepta/local/LocalModelEngine.java","src/org/trillionnium/hepta/local/LocalRuntimeConfig.java","src/org/trillionnium/hepta/local/LocalTaskController.java","src/org/trillionnium/hepta/local/MemoryAvailability.java","src/org/trillionnium/hepta/local/Mobi047Assets.java","src/org/trillionnium/hepta/local/Mobi047Contract.java","src/org/trillionnium/hepta/local/Mobi047ControlPipe.java","src/org/trillionnium/hepta/local/Mobi047InferenceAdapter.java","src/org/trillionnium/hepta/local/Mobi047Pins.java","src/org/trillionnium/hepta/local/Mobi047ProcessSession.java","src/org/trillionnium/hepta/local/MobiMindContract.java","src/org/trillionnium/hepta/local/MobiMindPins.java","src/org/trillionnium/hepta/local/MobiMindPrivateFiles.java","src/org/trillionnium/hepta/local/ModelFileVerifier.java","src/org/trillionnium/hepta/local/ModelProfile.java","src/org/trillionnium/hepta/local/OwnedWorkerCancellation.java","src/org/trillionnium/hepta/local/RuntimeConfigTransaction.java","src/org/trillionnium/hepta/local/TaskCancellationQueue.java","src/org/trillionnium/hepta/local/WarmProcessSession.java","src/org/trillionnium/hepta/local/WorkerGenerationProof.java","tests/Mobi047ContractHostTest.java","tests/mobi047/Mobi047AdapterHostTest.java","tests/mobi047/Mobi047ProcessHostAssertions.java","tests/mobi047/run_adapter_host.py","tests/mobi047-prefill512/Mobi047Prefill512CrossProfileTest.java","tests/mobi047-prefill512/run_canonical.py","tests/qualification-scope/fixtures/android/system/ErrnoException.java","tests/qualification-scope/fixtures/android/system/Os.java","tests/qualification-scope/fixtures/android/system/OsConstants.java","tests/qualification-scope/fixtures/android/system/StructStat.java","tests/vlm-adapter/GenerationScopeFixture.java.inc","tests/vlm-adapter/ObservationModeFixture.java.inc","tests/vlm-adapter/run_host.py","tools/mobi047_prefill512_source.py","tools/mobi047_checkpoint0_source.py","tools/mobi047_checkpoint0_source.json"]
GENERATED_INPUTS=["java/Mobi047Contract256.java","java/fixture/android/app/ActivityManager.java","java/fixture/android/content/Context.java","java/fixture/android/content/pm/ApplicationInfo.java","java/fixture/android/content/pm/PackageInfo.java","java/fixture/android/content/pm/PackageManager.java","java/fixture/android/graphics/Bitmap.java","java/fixture/android/graphics/BitmapFactory.java","java/fixture/android/os/Debug.java","java/fixture/android/os/Looper.java","java/fixture/android/os/ParcelFileDescriptor.java","java/fixture/android/os/Process.java","java/fixture/android/os/SystemClock.java","java/fixture/android/system/ErrnoException.java","java/fixture/android/system/Os.java","java/fixture/android/system/OsConstants.java","java/fixture/android/system/StructStat.java","java/fixture/org/trillionnium/hepta/local/DecisionGrammar.java","java/fixture/org/trillionnium/hepta/local/LocalModelEngine.java","java/fixture/org/trillionnium/hepta/local/LocalProbeApplication.java","java/fixture/org/trillionnium/hepta/local/OwnedGenerationScope.java","java/fixture/org/trillionnium/hepta/local/RuntimeConfigTransaction.java","worker-protocol512.cpp"]

def require_check_order(rows):
    need(type(rows) is list and len(rows)==173,"all original172 and current512 gate required")
    host_gate083.require_check_order(rows[:172])
    need(rows[172].get("name")=="mobi047-prefill512-profile"
         and type(rows[172].get("exit_code")) is int and rows[172]["exit_code"]==0,
         "current512 gate must actually return zero")

def profile(root,out,java_home,json_jar,source_inputs):
    root,out,json_jar=Path(root),Path(out),Path(json_jar).resolve(strict=True)
    directory=out/"mobi047-prefill512-profile";path=directory/"RESULT.json"
    raw=path.read_bytes();value=json.loads(raw)
    scope=host_gate083._Scope(root,out,java_home,json_jar,source_inputs)
    need(value.get("schema")=="hepta.mobi047.prefill512.canonical-host.v1"
         and value.get("passed") is True and value.get("phone_operations")==0
         and value.get("model_or_accelerator_execution") is False and value.get("strict_release8") is True
         and value.get("throughput_improvement_measured") is False and value.get("new_accelerator_memory_measured") is False
         and value.get("whole_five_source_inverse_equal") is True and value.get("source_files_unchanged") is True
         and value.get("cross_profile_checks")==14 and value.get("native_protocol_checks")==63
         and value.get("original_native_protocol_cases_preserved")==62
         and value.get("new_native_original256_rejection_cases")==1,"current512 exact protocol gate differs")
    stages=value.get("records",[])
    scope.stages(stages,["compile-cross-profile","cross-profile","compile-native-profile","native-profile"],"returncode")
    need(scope.file(stages[1]["stdout"],"output").decode()=="Mobi047Prefill512CrossProfileTest PASS 14 checks; synthetic=true; phone_operations=0\n"
         and scope.file(stages[3]["stdout"],"output").decode().startswith("PASS 63 strict private IPC cases;"),
         "current512 summaries differ from actual executable stdout")
    expected={str(root/p) for p in ROOT_INPUTS}|{str(directory/p) for p in GENERATED_INPUTS}|{str(json_jar)}
    inputs=value.get("source_inputs")
    need(type(inputs) is list and len(inputs)==len(expected)==71 and {r.get("path") for r in inputs}==expected,
         "current512 closed complete input set differs")
    scope.rows(inputs)
    for name in ("Mobi047Contract.java","Mobi047Pins.java","Mobi047ProcessSession.java","Mobi047InferenceAdapter.java"):
        need(str(root/"src/org/trillionnium/hepta/local"/name) in stages[0]["argv"],
             "current complete App source was not compiled: "+name)
    return scope.summary(path,raw,cross_profile_checks=14,native_protocol_checks=63,
        old256_receipts_accepted_by512=False,phone_execution_qualified=False,
        packed_bank_delta_bytes_vs_current256=0,performance_measured=False)
