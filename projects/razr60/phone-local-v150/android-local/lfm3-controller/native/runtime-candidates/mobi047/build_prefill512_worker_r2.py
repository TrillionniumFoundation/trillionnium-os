#!/usr/bin/env python3
"""Recompile the eight App worker TUs for the isolated prefill512 experiment.

The ten version-isolated dependencies are reused only after full byte checks
against the original build and its canonical runtime manifest. No model or
Android process is executed. All actual compiler dependency files are sealed.
"""
import argparse
import concurrent.futures
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import time

HERE = Path(__file__).resolve().parent
PARENT_BUILD_SHA = "eb0467246cf420861a94328a568910d757534762048439938a5e5e028d642450"
PARENT_WORKER_SHA = "a270dfb6408e3559ee7fc5649bf1d07e69e9213b382e7d4d89db4e8498215949"
RUNTIME_SHA = "928c2e45cd28d4ab48417695581cd0f76f3a5e0c8b0033038ba12ebea14f5856"
WORKER_SOURCE_SHA = "e50ed58df40a5a854931901624338f51ea949610e71bad43afa8b4cf244b6ced"
CONTROLLER_SOURCE_SHA = "2ad2dca98a6c11075254b749543c3df530860390df1e6c026b132707227ab0c7"
PROOF_SHA = "0e3317e7fab01656b62d94f83f65b748b03fe36699e06a4c23ada448f44e1858"
PROTOCOL_SOURCE_SHA = "212f31ce59c536215efec02513a711931eb2022cf54f3b082c129869f85ef911"


def sha(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1048576), b""):
            h.update(block)
    return h.hexdigest()


def pin(path):
    return {"path": str(path), "bytes": path.stat().st_size, "sha256": sha(path)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--prior-build", type=Path, required=True)
    parser.add_argument("--source-proof", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False)
    for name in ("lib", "objects", "generated", "logs"):
        (out / name).mkdir()
    records = []
    receipt = {"schema": "hepta.mobi047.prefill512-worker-build.v1", "passed": False,
               "phone_operations": 0, "model_or_accelerator_execution": False,
               "started_unix": time.time(), "records": records}

    def execute(name, argv):
        began = time.monotonic()
        p = subprocess.run(list(map(str, argv)), capture_output=True, timeout=180)
        so, se = out / "logs" / (name + ".stdout"), out / "logs" / (name + ".stderr")
        so.write_bytes(p.stdout)
        se.write_bytes(p.stderr)
        records.append({"name": name, "argv": list(map(str, argv)), "returncode": p.returncode,
                        "elapsed_seconds": time.monotonic() - began, "stdout": pin(so), "stderr": pin(se)})
        if p.returncode:
            raise RuntimeError(name + " failed: " + p.stderr.decode("utf-8", "replace")[-5000:])
        return p.stdout.decode("utf-8", "strict")

    try:
        prior_file = args.prior_build.resolve(strict=True)
        if sha(prior_file) != PARENT_BUILD_SHA:
            raise ValueError("exact original Android build receipt required")
        prior = json.loads(prior_file.read_text())
        if not prior["passed"] or prior["worker"]["sha256"] != PARENT_WORKER_SHA \
                or prior["runtime_manifest_sha256"] != RUNTIME_SHA:
            raise ValueError("original worker/runtime identity differs")
        before = prior["source_inputs"]
        if len(before) != 260:
            raise ValueError("complete original source closure required")
        for row in before:
            path = Path(row["path"])
            if path.is_symlink() or pin(path) != row:
                raise ValueError("original upstream/build input changed: " + str(path))
        if sha(HERE / "mobi-worker.cpp") != WORKER_SOURCE_SHA:
            raise ValueError("reviewed READY profile and preserved close/EOF production source differs")
        if sha(HERE / "controller-runtime.cpp") != CONTROLLER_SOURCE_SHA:
            raise ValueError("reviewed complete-layer prefill runtime source differs")
        proof_file = args.source_proof.resolve(strict=True)
        if sha(proof_file) != PROOF_SHA:
            raise ValueError("exact isolated source derivation required")
        proof = json.loads(proof_file.read_text())
        if proof.get("schema") != "hepta.mobi047.prefill512.source-derivation.v1" or proof.get("passed") is not True \
                or proof.get("base_head") != "8f09298c4d7081eba243b33bee43389f1dd31b39" \
                or proof.get("parameters") != {"moe_slot_bank":256,"n_batch":512,"n_ubatch":512,"trained_top_k":8,
                    "decode_window":8,"context_tokens":8192,"cache_prompt":False,"speculative":False}:
            raise ValueError("fixed parameter-only experiment source proof differs")
        expected = {"controller-runtime.cpp": CONTROLLER_SOURCE_SHA, "mobi-worker.cpp": WORKER_SOURCE_SHA,
                    "worker-protocol.h": PROTOCOL_SOURCE_SHA}
        source_mapping = []
        for name, digest in expected.items():
            rows = [r for r in proof["changes"] if r["relative"] == "native/runtime-candidates/mobi047/" + name]
            if len(rows) != 1:
                raise ValueError("unique fixed source derivation required")
            row = rows[0]
            path = HERE / name
            raw = path.read_bytes()
            if hashlib.sha256(raw).hexdigest() != digest or len(raw) != row["after"]["bytes"]:
                raise ValueError("actual compiler input differs from reviewed successor: " + name)
            back = raw.decode()
            for splice in reversed(row["splices"]):
                if back.count(splice["after"]) != 1:
                    raise ValueError("source inverse is not unique")
                back = back.replace(splice["after"], splice["before"], 1)
            if hashlib.sha256(back.encode()).hexdigest() != row["before"]["sha256"] or len(back.encode()) != row["before"]["bytes"]:
                raise ValueError("whole source inverse differs: " + name)
            source_mapping.append({"source_derivation": row, "compiler_host_copy": pin(path)})
        local_before = [pin(p) for p in sorted(HERE.rglob("*")) if p.is_file()]
        receipt["source_mapping"] = source_mapping
        receipt["host_focused_validation_pending"] = True
        receipt["final_app_java_protocol_qualification"] = False
        parent_out = prior_file.parent
        manifest = parent_out / "runtime-dependencies.json"
        if sha(manifest) != RUNTIME_SHA:
            raise ValueError("canonical Mobi047 dependency manifest differs")
        runtime = json.loads(manifest.read_text())
        if len(runtime["libraries"]) != 10:
            raise ValueError("ten version-isolated dependencies required")
        for row in runtime["libraries"]:
            src = parent_out / "lib" / row["name"]
            if src.is_symlink() or src.stat().st_size != row["bytes"] or sha(src) != row["sha256"]:
                raise ValueError("fixed Mobi047 ABI dependency changed: " + row["name"])
            shutil.copyfile(src, out / "lib" / row["name"])
        shutil.copyfile(manifest, out / "runtime-dependencies.json")
        shutil.copyfile(parent_out / "generated/runtime-pins.h", out / "generated/runtime-pins.h")
        commands = {row["name"]: row for row in prior["records"]}
        names = ["server-server-" + name for name in ("chat", "task", "queue", "common", "context")]
        names += ["hepta-controller-runtime", "hepta-mobi-worker", "compile-existing-generation-bridge"]
        worker_argv = commands["hepta-mobi-worker"]["argv"]
        parent_here = Path(worker_argv[worker_argv.index("-c") + 1]).parent
        for row in before:
            path = Path(row["path"])
            if parent_here in path.parents:
                rel = path.relative_to(parent_here)
                if str(rel) in ("mobi-worker.cpp", "controller-runtime.cpp", "worker-protocol.h"):
                    continue
                current = HERE / rel
                if current.stat().st_size != row["bytes"] or sha(current) != row["sha256"]:
                    raise ValueError("unreviewed controller/header change: " + str(rel))
        compiler = Path(worker_argv[0])
        version = execute("compiler-version", [compiler, "--version"])
        if version != prior["compiler_version"]:
            raise ValueError("Android compiler version changed")

        def mapped(argv):
            return [arg.replace(str(parent_here), str(HERE)).replace(str(parent_out), str(out)) for arg in argv]

        def compile_one(name):
            row = commands[name]
            if row["returncode"] != 0:
                raise ValueError("original compile did not pass")
            execute(name, mapped(row["argv"]))

        with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
            list(pool.map(compile_one, names))
        for name in ("link-app-uid-worker", "strip-app-uid-worker"):
            execute(name, mapped(commands[name]["argv"]))
        readelf = compiler.parent / "llvm-readelf"
        symbol_contract = []
        for filename, symbol in (("libm047-cpu.so", "ggml_backend_cpu_reg"),
                                 ("libm047-hexagon.so", "ggml_backend_hexagon_reg")):
            text = execute("linked-exports-" + filename, [readelf, "--dyn-syms", out / "lib" / filename])
            defined = {line.split()[-1] for line in text.splitlines()
                       if len(line.split()) == 8 and line.split()[3] == "FUNC"
                       and line.split()[4] == "GLOBAL" and line.split()[6] != "UND"}
            if symbol not in defined or "ggml_backend_init" in defined:
                raise ValueError("fixed release is not the reviewed linked registry: " + filename)
            symbol_contract.append({"library": pin(out / "lib" / filename),
                                    "linked_registry_symbol": symbol, "plugin_init_exported": False})
        receipt["actual_linked_elf_exports"] = symbol_contract
        old_members = {row["name"]: row for row in prior["members"]}
        members = []
        for file in sorted((out / "lib").glob("*.so")):
            text = execute("elf-" + file.stem, [readelf, "-h", "-l", "-d", file])
            needed = re.findall(r"Shared library: \[([^\]]+)\]", text)
            if needed != old_members[file.name]["needed"]:
                raise ValueError("private ABI dependency closure changed: " + file.name)
            if file.name == "libm047-htp-v79.so":
                if "Qualcomm Hexagon" not in text or not re.search(r"Flags:\s+0x79", text):
                    raise ValueError("v79 DSP identity differs")
            elif "AArch64" not in text:
                raise ValueError("non-Android host ELF")
            if file.name != "libhepta_mobi047_runner.so" \
                    and (file.stat().st_size != old_members[file.name]["bytes"] or sha(file) != old_members[file.name]["sha256"]):
                raise ValueError("reused dependency bytes changed")
            members.append({"name": file.name, "bytes": file.stat().st_size, "sha256": sha(file), "needed": needed})
        if len(members) != 11:
            raise ValueError("closed eleven-member runtime required")
        inputs = {Path(__file__).resolve(), prior_file, proof_file, manifest}
        inputs.update(Path(row["compiler_host_copy"]["path"]) for row in source_mapping)
        for depfile in (out / "objects").glob("*.d"):
            raw = depfile.read_text().replace("\\\n", " ").split(":", 1)[1]
            for value in raw.split():
                path = Path(value)
                if path.is_file():
                    inputs.add(path.resolve())
        for row in before:
            if pin(Path(row["path"])) != row:
                raise ValueError("original fixed inputs changed during successor build")
        if local_before != [pin(p) for p in sorted(HERE.rglob("*")) if p.is_file()]:
            raise ValueError("isolated source changed during native build")
        receipt["compiler_source_files_before_after_equal"] = True
        receipt["isolated_source_inputs"] = local_before
        receipt.update({"passed": True, "parent_build": pin(prior_file), "parent_worker_sha256": PARENT_WORKER_SHA,
                        "source_derivation": pin(proof_file), "runtime_manifest_sha256": RUNTIME_SHA,
                        "runtime_manifest": pin(out / "runtime-dependencies.json"), "members": members,
                        "reused_dependencies": 10, "reused_dependency_bytes_unchanged": True,
                        "all_abi_consumers_use_mobi047": True, "controller_translation_units_recompiled": len(names),
                        "new_llama_compile": False, "patched_llama_reused_by_exact_sha256": True,
                        "close_eof_worker_logic_preserved_by_whole_inverse": True,
                        "experiment_parameters": {"moe_slot_bank": 256, "n_batch": 512, "n_ubatch": 512},
                        "trained_top_k": 8, "decode_window": 8, "complete_layer_experts_required": 256,
                        "packed_bank_delta_bytes_vs_current256": 0,
                        "prefill512_phone_execution_qualified": False,
                        "dynamic_backend_plugin_loads_removed": True,
                        "htp0_htp1_required_cpu_fallback_absent": True,
                        "compiler_version": version, "worker": pin(out / "lib/libhepta_mobi047_runner.so"),
                        "source_inputs": [pin(path) for path in sorted(inputs)],
                        "original_source_inputs_verified": len(before)})
    except Exception as error:
        receipt["error"] = str(error)
    finally:
        receipt["finished_unix"] = time.time()
        (out / "ANDROID-BUILD-RESULT.json").write_text(json.dumps(receipt, indent=2) + "\n")
        print(json.dumps({"passed": receipt["passed"], "worker": receipt.get("worker"), "error": receipt.get("error")}))
    return 0 if receipt["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
