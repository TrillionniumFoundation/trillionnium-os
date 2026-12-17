#!/usr/bin/env python3
"""Execute the production GPU initialization and Resources destructor on host doubles."""
from pathlib import Path
import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]


def pin(path):
    raw = path.read_bytes()
    return {"path": str(path), "bytes": len(raw), "sha256": hashlib.sha256(raw).hexdigest()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--cxx", default=shutil.which("c++"))
    args = parser.parse_args()
    out = args.out.resolve()
    if not args.cxx or out.exists() or out == ROOT or ROOT in out.parents:
        raise ValueError("host compiler and new output outside source required")
    if sys.platform not in ("linux", "darwin"):
        raise ValueError("Linux/macOS host required")
    out.mkdir(parents=True, mode=0o700)
    paths = [ROOT / "native/vlm-worker.cpp", ROOT / "tests/opencl-lifecycle-fixture.cpp",
             Path(__file__).resolve()] + sorted((ROOT / "vendor/llama").glob("*.h"))
    before = {str(path.relative_to(ROOT)): pin(path) for path in paths}
    receipt = {"schema": "hepta.vlm.opencl-lifecycle-host-run.v1", "sources": before,
               "commands": [], "passed": False, "phone_contacted": False,
               "model_inference_performed": False, "opencl_backend_executed": False}

    def run(argv, name):
        result = subprocess.run(list(map(str, argv)), capture_output=True, timeout=60)
        so, se = out / (name + ".stdout"), out / (name + ".stderr")
        so.write_bytes(result.stdout)
        se.write_bytes(result.stderr)
        receipt["commands"].append({"argv": list(map(str, argv)), "exit_code": result.returncode,
                                    "stdout": pin(so), "stderr": pin(se)})
        if result.returncode:
            raise RuntimeError(name + " failed: " + result.stderr.decode("utf-8", "replace")[-4000:])
        return result.stdout

    try:
        source = (ROOT / "native/vlm-worker.cpp").read_text()
        resource_matches = list(re.finditer(r"^struct Resources \{.*?^\};", source, re.M | re.S))
        begin = '    stages.enter("vision_backend_init");r.check();\n'
        end = '    stages.enter("original_image_decode");\n'
        old_begin = '    auto vp=mtmd_context_params_default();vp.use_gpu=true;vp.device=gpu;vp.n_threads=4;\n'
        if len(resource_matches) != 1 or any(source.count(value) != 1 for value in (begin, end, old_begin)):
            raise ValueError("unique actual lifecycle source boundaries required")
        start, finish, old_start = source.index(begin), source.index(end), source.index(old_begin)
        if not start < old_start < finish:
            raise ValueError("GPU initialization must precede mtmd model loading")
        initialization = source[start:finish]
        control = source[old_start:finish]
        template = (ROOT / "tests/opencl-lifecycle-fixture.cpp").read_text()
        replacements = {"@RESOURCES@": resource_matches[0].group(),
                        "@PRODUCTION_INITIALIZATION@": initialization,
                        "@OLD_MODEL_FIRST_CONTROL@": control}
        for marker, value in replacements.items():
            if template.count(marker) != 1:
                raise ValueError("fixture placeholder differs: " + marker)
            template = template.replace(marker, value)
        generated = out / "opencl-lifecycle.cpp"
        generated.write_text(template)
        receipt["extraction"] = {
            "resources_line": source.count("\n", 0, resource_matches[0].start()) + 1,
            "initialization_line": source.count("\n", 0, start) + 1,
            "resources_utf8": resource_matches[0].group(), "initialization_utf8": initialization,
            "regression_control": "same actual mtmd block, with explicit GPU initialization omitted",
            "generated_fixture": pin(generated)}
        executable = out / "opencl-lifecycle-test"
        run([args.cxx, "-std=c++17", "-O2", "-Wall", "-Wextra", "-Werror", "-pedantic",
             "-I" + str(ROOT / "vendor/llama"), generated, "-o", executable], "compile-test")
        result = json.loads(run([executable], "execute-test"))
        if result.get("passed") is not True or type(result.get("cases")) is not int or result["cases"] != 13 \
                or type(result.get("checks")) is not int or result["checks"] != 169 \
                or result.get("actual_resources_executed") is not True \
                or result.get("actual_initialization_executed") is not True \
                or result.get("old_model_first_control_rejected") is not True:
            raise ValueError("production GPU lifecycle regression result differs")
        receipt["result"] = result
        receipt["sources_unchanged"] = all(pin(ROOT / name) == value for name, value in before.items())
        if not receipt["sources_unchanged"]:
            raise ValueError("source changed during test")
        receipt["passed"] = True
    except Exception as error:
        receipt["error"] = str(error)
    finally:
        (out / "RESULT.json").write_text(json.dumps(receipt, indent=2) + "\n")
        print(json.dumps({key: receipt.get(key) for key in ("passed", "result", "error")}))
    return 0 if receipt["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
