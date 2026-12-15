#!/usr/bin/env python3
"""Build a fresh v79 DSP from the retained Cache85 tree plus PR122.

All inputs are local and pinned. This entry never downloads an SDK, launches a
device, stages a runtime, or turns a build into numerical/phone qualification.
The original builder supplies only already-reviewed bounded file/process/ELF
helpers; its original main() and download() are never called.
"""
import argparse
import gzip
import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import platform
import re
import shlex
import stat
import sys
import tarfile
import time
import types

HERE = Path(__file__).resolve().parent
CONTRACT_SHA256 = "fe8cb2720c1b5aaccc92011d9fd5435b1b2027f5e0fe360ed33e8bd788e54a6b"
HTP = "ggml/src/ggml-hexagon/htp/"
RESULT_SCHEMA = "hepta.mobi047.cache85-pr122.v79.host-build.v1"


def need(ok, message):
    if not ok:
        raise RuntimeError(message)


def identity(data):
    return {"bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}


def require_bytes(data, pin, label):
    need(identity(data) == {k: pin[k] for k in ("bytes", "sha256")},
         "Pinned input differs: " + label)
    return data


def read_regular(path, cap):
    fd = os.open(path, os.O_RDONLY | os.O_NOFOLLOW)
    try:
        a = os.fstat(fd)
        need(stat.S_ISREG(a.st_mode) and a.st_nlink == 1 and a.st_size <= cap,
             "Bounded single-link regular input required: " + str(path))
        parts, size = [], 0
        while True:
            part = os.read(fd, min(1 << 20, cap + 1 - size))
            if not part:
                break
            size += len(part)
            need(size <= cap, "Input exceeded bound")
            parts.append(part)
        b = os.fstat(fd)
        fields = ("st_dev", "st_ino", "st_size", "st_mtime_ns", "st_ctime_ns")
        need(all(getattr(a, k) == getattr(b, k) for k in fields) and size == a.st_size,
             "Input changed while reading: " + str(path))
        return b"".join(parts)
    finally:
        os.close(fd)


def safe_relative(name):
    p = PurePosixPath(name)
    need(name == p.as_posix() and not p.is_absolute() and ".." not in p.parts
         and "\\" not in name and "\0" not in name, "Unsafe relative input name")
    return p


def load_contract():
    data = read_regular(HERE / "BUILD-CONTRACT.json", 1 << 16)
    need(hashlib.sha256(data).hexdigest() == CONTRACT_SHA256, "Build contract differs")
    result = json.loads(data)
    need(result["schema"] == "hepta.mobi047.cache85-pr122.v79.build-contract.v1",
         "Wrong contract schema")
    cache = {r["path"] for r in result["cache85_sources"]}
    patch = {r["path"] for r in result["pr122_sources"]}
    need(len(cache) == 6 and len(patch) == 3 and not cache & patch
         and sorted(cache | patch) == result["expected_htp_delta"], "Nine-file contract differs")
    return result


def load_base_builder(path, contract):
    data = require_bytes(read_regular(path, contract["base_builder"]["bytes"]),
                         contract["base_builder"], "original builder")
    module = types.ModuleType("hepta_original_v79_bounded_helpers")
    module.__file__ = str(Path(path).resolve())
    # Execute the exact reviewed bytes, not a second mutable path read.
    exec(compile(data, module.__file__, "exec"), module.__dict__)
    need(module.COMMIT == contract["baseline_commit"], "Original builder source differs")
    return module


def load_cache85_capsule(path, contract):
    pin = contract["cache85_capsule"]
    data = require_bytes(read_regular(path, pin["bytes"]), pin, "Cache85 source capsule")
    before, after = {}, {}
    with tarfile.open(fileobj=io.BytesIO(data), mode="r:xz") as archive:
        members = archive.getmembers()
        names = [m.name for m in members]
        need(len(names) == len(set(names)) and len(names) <= 64, "Capsule member identity")
        def member_bytes(name):
            m = archive.getmember(name)
            need(m.isfile() and 0 <= m.size <= (2 << 20), "Capsule member type or bound")
            return archive.extractfile(m).read()
        manifest_data = member_bytes("SOURCE-MANIFEST.json")
        need(hashlib.sha256(manifest_data).hexdigest() == pin["manifest_sha256"],
             "Cache85 manifest differs")
        manifest = json.loads(manifest_data)
        need(manifest["baseline_commit"] == contract["baseline_commit"] and
             manifest["production_sources"] == contract["cache85_sources"],
             "Cache85 production records differ")
        for row in contract["cache85_sources"]:
            name = row["path"]
            safe_relative(name)
            before[name] = require_bytes(member_bytes("baseline/" + name), row["before"], name)
            after[name] = require_bytes(member_bytes("candidate/" + name), row["after"], name)
    return before, after


def load_pr122_patch(directory, contract):
    directory = Path(directory)
    raw = require_bytes(read_regular(directory / "CANDIDATE-MANIFEST.json", 1 << 16),
                        contract["pr122_manifest"], "PR122 manifest")
    manifest = json.loads(raw)
    rows = [{k: row[k] for k in ("path", "before", "after")} for row in manifest["files"]]
    need(rows == contract["pr122_sources"] and
         manifest["cache85"]["successor_htp_delta_files"] == contract["expected_htp_delta"],
         "PR122 source set differs")
    pin = contract["pr122_patch"]
    return require_bytes(read_regular(directory / pin["filename"], pin["bytes"]), pin, "PR122 patch")


def apply_pr122(preimages, patch_bytes, contract):
    """Apply only the exact pinned, four-hunk textual delta to exact preimages."""
    require_bytes(patch_bytes, contract["pr122_patch"], "PR122 patch")
    rows = {row["path"]: row for row in contract["pr122_sources"]}
    need(set(preimages) == set(rows), "PR122 preimage set differs")
    for name, data in preimages.items():
        require_bytes(data, rows[name]["before"], name)
    lines = patch_bytes.decode("utf-8").splitlines(keepends=True)
    output, offset, total_hunks = {}, 0, 0
    while offset < len(lines):
        header = re.fullmatch(r"diff --git a/(\S+) b/(\S+)\n", lines[offset])
        need(header and header[1] == header[2], "Unexpected patch header")
        name = header[1]
        need(name in rows and name not in output, "Unexpected/repeated patch file")
        need(lines[offset + 1] == "--- a/" + name + "\n" and
             lines[offset + 2] == "+++ b/" + name + "\n", "Patch path mismatch")
        offset += 3
        source = preimages[name].decode("utf-8").splitlines(keepends=True)
        written, consumed, file_hunks = [], 0, 0
        while offset < len(lines) and not lines[offset].startswith("diff --git "):
            h = re.fullmatch(r"@@ -(\d+),(\d+) \+(\d+),(\d+) @@[^\n]*\n", lines[offset])
            need(h is not None, "Unsupported hunk framing")
            old_start, old_count, new_start, new_count = map(int, h.groups())
            need(old_start > 0 and old_start - 1 >= consumed, "Overlapping hunk")
            written += source[consumed:old_start - 1]
            need(len(written) == new_start - 1, "New hunk line offset differs")
            offset += 1
            old_part, new_part = [], []
            while offset < len(lines) and not lines[offset].startswith(("@@ ", "diff --git ")):
                line = lines[offset]
                need(line[:1] in (" ", "+", "-"), "Unsupported hunk line")
                if line[0] in " -":
                    old_part.append(line[1:])
                if line[0] in " +":
                    new_part.append(line[1:])
                offset += 1
            need(len(old_part) == old_count and len(new_part) == new_count and
                 source[old_start - 1:old_start - 1 + old_count] == old_part,
                 "Exact hunk preimage differs")
            written += new_part
            consumed = old_start - 1 + old_count
            file_hunks += 1
        written += source[consumed:]
        need(file_hunks > 0, "Patch file has no hunks")
        total_hunks += file_hunks
        output[name] = require_bytes("".join(written).encode(), rows[name]["after"], name)
    need(set(output) == set(rows) and total_hunks == 4, "Patch coverage differs")
    return output


def validate_nine_file_delta(before, after, contract):
    need(set(before) == set(after), "Source membership changed")
    changed = sorted(name for name in before if before[name] != after[name])
    need(changed == contract["expected_htp_delta"], "Expected exact nine-file HTP delta")
    for row in contract["cache85_sources"] + contract["pr122_sources"]:
        need(before[row["path"]] == {"kind": "file", **row["before"]} and
             after[row["path"]] == {"kind": "file", **row["after"]},
             "Nine-file pre/postimage differs: " + row["path"])
    return changed


def source_member_selected(name):
    p = safe_relative(name)
    return (name.startswith(HTP) or name.startswith("ggml/include/") or
            (str(p.parent) in ("ggml/src", "ggml/src/ggml-hexagon") and p.suffix == ".h"))


def prepare_source(source_root, source_map_path, output, cache85, patch, contract, base):
    map_bytes = require_bytes(read_regular(source_map_path, 2 << 20),
                              contract["cache85_source_map"], "retained Cache85 source map")
    source_map = json.loads(map_bytes)
    selected = {n: row for n, row in source_map.items() if source_member_selected(n)}
    need(len(selected) >= 100 and all(row["kind"] == "file" for row in selected.values()),
         "Expected regular complete native source closure")
    source_root = Path(source_root).resolve(strict=True)
    original = {}
    for name, row in selected.items():
        path = source_root / name
        need(path.resolve(strict=True) == path, "Source member uses a symlink")
        original[name] = require_bytes(read_regular(path, row["bytes"]), row, name)
    for row in contract["cache85_sources"]:
        need(original[row["path"]] == cache85[row["path"]], "Cache85 change was lost")
    require_bytes(original[HTP + "CMakeLists.txt"], contract["frozen_htp_cmake"], "HTP CMake")
    pr_names = {row["path"] for row in contract["pr122_sources"]}
    replacements = apply_pr122({n: original[n] for n in pr_names}, patch, contract)
    combined = dict(original)
    combined.update(replacements)
    before = {n: {"kind": "file", **identity(b)} for n, b in original.items()}
    for row in contract["cache85_sources"]:
        before[row["path"]] = {"kind": "file", **row["before"]}
    after = {n: {"kind": "file", **identity(b)} for n, b in combined.items()}
    changed = validate_nine_file_delta(before, after, contract)
    output.mkdir(mode=0o700)
    for name, data in sorted(combined.items()):
        path = output / name
        path.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
        base.write_new(path, data)
    return before, after, changed


def load_sdk_inventory(path, contract):
    compressed = require_bytes(read_regular(path, 1 << 20), contract["sdk"]["manifest_gzip"],
                               "retained complete SDK manifest gzip")
    raw = require_bytes(gzip.decompress(compressed), contract["sdk"]["manifest"],
                        "retained complete SDK manifest")
    inventory = json.loads(raw)
    need(len(inventory["rows"]) == contract["sdk"]["manifest_entries"] and
         inventory["regular_bytes"] == contract["sdk"]["regular_bytes"] and
         not inventory["hardlinks"], "SDK inventory completeness differs")
    return inventory


def verify_sdk(parent, inventory, base):
    parent = Path(parent).resolve(strict=True)
    expected = {row["path"]: row for row in inventory["rows"]}
    need(len(expected) == len(inventory["rows"]), "Duplicate SDK inventory member")
    observed = {"."}
    for directory, dirs, files in os.walk(parent, followlinks=False):
        base.budget()
        for name in dirs + files:
            observed.add((Path(directory) / name).relative_to(parent).as_posix())
    need(observed == set(expected), "SDK tree member set differs from retained 6.6.0.0")
    files = links = size = 0
    for name, row in expected.items():
        base.budget()
        safe_relative(name)
        path = parent / name
        st = path.lstat()
        if row["kind"] == "directory":
            need(stat.S_ISDIR(st.st_mode), "SDK directory type differs")
        elif row["kind"] == "symlink":
            need(stat.S_ISLNK(st.st_mode) and os.readlink(path) == row["target"] and
                 path.resolve(strict=True).is_relative_to(parent), "SDK link differs or escapes root")
            links += 1
        else:
            need(row["kind"] == "file" and stat.S_ISREG(st.st_mode) and st.st_nlink == 1,
                 "SDK regular file type differs")
            got = base.ref(path)
            need(got["bytes"] == row["size"] and got["sha256"] == row["sha256"],
                 "SDK file bytes differ: " + name)
            need((st.st_mode & 0o111) == (row["mode"] & 0o111), "SDK executable mode differs")
            files += 1
            size += got["bytes"]
    return {"entries": len(expected), "files": files, "symlinks": links,
            "regular_bytes": size, "complete_pinned_sdk_verified": True}


def expected_translation_units(cmake_bytes, contract):
    require_bytes(cmake_bytes, contract["frozen_htp_cmake"], "frozen HTP CMake")
    matches = re.findall(r"add_library\(\$\{HTP_LIB\} SHARED\s+([^)]*)\)", cmake_bytes.decode())
    need(len(matches) == 1, "Frozen CMake target is ambiguous")
    names = matches[0].split()
    need(len(names) == len(set(names)) == contract["translation_unit_count"] and
         all(re.fullmatch(r"[a-z0-9_-]+\.c", n) for n in names), "Translation-unit set differs")
    return names


def required_codegen_flags(tokens, contract, xqf):
    for flag in contract["architecture_flags"] + [contract["lto_flag"]]:
        need(tokens.count(flag) == 1, "Missing/duplicate exact compiler flag: " + flag)
    for token in tokens:
        if token.startswith(("-mcpu=", "-mhvx=", "-flto=")) or re.fullmatch(r"-mv\d+", token):
            need(token in contract["architecture_flags"], "Unexpected architecture/LTO override")
        need(token != "-fno-lto" and not token.startswith("@"), "Opaque/contradictory compiler arguments")
    if xqf:
        need(xqf == ["-mllvm", "-enable-xqf-gen=true"], "Fixed v79 XQF selection differs")
        need(sum(tokens[i:i + len(xqf)] == xqf for i in range(len(tokens) - len(xqf) + 1)) == 1 and
             [t for t in tokens if "xqf" in t.lower()] == xqf[1:],
             "Expanded XQF flags missing, duplicated or contradicted")


def parse_xqf_trace(text, sdk_arch_file, toolchain_file, contract):
    """Resolve the fixed main configuration, never flatten nested CMake scopes.

    SDK 6.6 initializes XQF_ARGS, then enables it for v79. CMake's nested
    compiler checks can subsequently initialize their own v68 variables. Their
    global/local frame offset is nonzero; those values cannot select this target.
    The real 37 compile commands and planned/actual link remain independent gates.
    """
    expected = ["-mllvm", "-enable-xqf-gen=true"]
    origins = {"XQF_ARGS": str(sdk_arch_file), "PIC_SHARED_LD_FLAGS": str(toolchain_file)}
    root_values, root_links, nested = [], [], []
    for trace_line, line in enumerate(text.splitlines(), 1):
        try:
            row = json.loads(line)
        except (ValueError, TypeError):
            continue
        if not isinstance(row, dict):
            continue
        command, args = row.get("cmd", "").lower(), row.get("args", [])
        if command not in ("set", "unset") or not args or args[0] not in origins:
            continue
        variable = args[0]
        need(command == "set" and isinstance(args, list) and all(isinstance(a, str) for a in args) and
             not any(a in ("CACHE", "PARENT_SCOPE") for a in args[1:]) and "defer" not in row,
             "Unsupported XQF/link scope mutation")
        need(row.get("file") == origins[variable], "XQF/link assignment comes from another source")
        frame, global_frame = row.get("frame"), row.get("global_frame")
        need(type(frame) is int and type(global_frame) is int and 0 < frame <= global_frame,
             "CMake trace must identify local and global scope")
        tokens = shlex.split(" ".join(args[1:]).replace(";", " "))
        event = {"trace_line": trace_line, "source_line": row.get("line"),
                 "frame": frame, "global_frame": global_frame, "variable": variable}
        if variable == "PIC_SHARED_LD_FLAGS":
            need(tokens.count("-flto") == 1, "Trace did not expand patched shared-link LTO")
        if global_frame != frame:
            event["scope_offset"] = global_frame - frame
            event["XQF_tokens"] = tokens if variable == "XQF_ARGS" else [t for t in tokens if "xqf" in t.lower()]
            event["architecture"] = [t for t in tokens if t.startswith("-mcpu=")]
            nested.append(event)
            continue
        if variable == "XQF_ARGS":
            need(not root_links, "Main XQF value changed after effective shared-link selection")
            root_values.append(dict(event, tokens=tokens))
        else:
            need([x["tokens"] for x in root_values] == [[], expected],
                 "Main SDK must initialize XQF then select the fixed v79 value")
            need(root_values[0]["frame"] == root_values[1]["frame"] == frame + 1,
                 "Main SDK include and toolchain scopes do not join")
            required_codegen_flags(tokens, contract, expected)
            need(tokens.count("-shared") == 1, "Main target is not the shared DSP library")
            root_links.append(event)
    need([x["tokens"] for x in root_values] == [[], expected] and len(root_links) == 1,
         "Exactly one main v79 effective XQF/link chain required")
    return {"tokens": expected, "assignment_observed": True,
            "patched_shared_link_assignments": len(root_links),
            "scope_resolution": "fixed-main-initialization-then-v79-enable",
            "main_assignments": root_values, "main_shared_link": root_links[0],
            "nested_assignments_observed_not_used": nested}


def command_argv(row):
    need(("arguments" in row) != ("command" in row), "Compile command representation is ambiguous")
    values = row["arguments"] if "arguments" in row else shlex.split(row["command"])
    need(isinstance(values, list) and all(isinstance(x, str) for x in values), "Invalid compile argv")
    return values


def verify_compile_commands(rows, source, build, compiler, units, contract, xqf):
    need(len(rows) == len(units), "Compile command count differs")
    htp = Path(source) / HTP
    expected = {str((Path(build) if n == "htp_iface_skel.c" else htp) / n) for n in units}
    seen = set()
    for row in rows:
        directory = Path(row["directory"]).resolve()
        need(directory == Path(build).resolve(), "Compile command directory differs")
        source_file = Path(row["file"])
        source_file = (directory / source_file).resolve() if not source_file.is_absolute() else source_file.resolve()
        name = str(source_file)
        need(name in expected and name not in seen, "Unexpected/duplicate translation unit")
        seen.add(name)
        argv = command_argv(row)
        need(argv and argv[0] == str(compiler), "Compile command uses another driver")
        required_codegen_flags(argv, contract, xqf)
        need(argv.count("-c") == 1 and argv.index("-c") + 1 < len(argv),
             "Compile command must compile one explicit source")
        actual_input = Path(argv[argv.index("-c") + 1])
        actual_input = (directory / actual_input).resolve() if not actual_input.is_absolute() else actual_input.resolve()
        need(actual_input == source_file, "Compile argv input differs from its database file")
        need(argv.count("-o") == 1 and argv.index("-o") + 1 < len(argv) and "-shared" not in argv,
             "Compile object output is ambiguous")
        actual_output = Path(argv[argv.index("-o") + 1])
        actual_output = (directory / actual_output).resolve() if not actual_output.is_absolute() else actual_output.resolve()
        expected_output = Path(build).resolve() / "CMakeFiles/ggml-htp-v79.dir" / (source_file.name + ".obj")
        need(actual_output == expected_output,
             "Compile object output differs from the frozen QURT CMake target")
    need(seen == expected, "Required translation unit omitted")
    return {"translation_units": len(rows), "exact_files": sorted(seen), "flags_checked": True}


def shared_link_signature(text, compiler, build, contract, xqf):
    found = []
    for raw in text.splitlines():
        line = re.sub(r"^\[\d+/\d+\]\s+", "", raw)
        if "-shared" not in line or "libggml-htp-v79.so" not in line:
            continue
        tokens = shlex.split(line)
        for i, token in enumerate(tokens):
            if token != str(compiler):
                continue
            end = next((j for j in range(i + 1, len(tokens)) if tokens[j] in ("&&", ";", "||")), len(tokens))
            args = tokens[i:end]
            if "-shared" not in args:
                continue
            need(args.count("-o") == 1, "Shared-link output is ambiguous")
            out = Path(args[args.index("-o") + 1])
            out = (Path(build) / out).resolve() if not out.is_absolute() else out.resolve()
            need(out == (Path(build) / "libggml-htp-v79.so").resolve(), "Shared link targets another artifact")
            required_codegen_flags(args, contract, xqf)
            found.append(args)
    need(len(found) == 1, "Exactly one expanded v79 shared-link command required")
    return found[0]


def require_fresh_artifact(pin, contract):
    need(isinstance(pin.get("bytes"), int) and pin["bytes"] > 52 and
         re.fullmatch(r"[0-9a-f]{64}", pin.get("sha256", "")), "Invalid new DSP identity")
    forbidden = {p["sha256"] for p in contract["forbidden_reused_artifacts"].values()}
    need(pin["sha256"] not in forbidden, "Prior raw/private DSP or worker cannot be the new candidate")


def require_successor_result(result, contract):
    need(result.get("schema") == RESULT_SCHEMA and result.get("candidate_id") == contract["candidate_id"],
         "Original/other build result cannot qualify the successor")
    need(result.get("passed") is True and result.get("mode") == "build" and
         result.get("source_delta") == contract["expected_htp_delta"] and
         result.get("actual_link_matches_planned") is True and
         result.get("complete_sdk_verified_before_and_after") is True,
         "Incomplete successor build result")
    require_fresh_artifact(result.get("output", {}), contract)
    need(result.get("runtime_activation_allowed") is False and
         result.get("numerical_qualification") == "NOT_EXECUTED", "Build qualification boundary differs")


def configure_argv(source, build, sdk_parent, contract):
    sdk = Path(sdk_parent) / contract["sdk"]["root_relative"]
    tools = sdk / "tools/HEXAGON_Tools" / contract["sdk"]["tools_version"]
    htp = Path(source) / HTP
    return ["/usr/bin/cmake", "--trace-expand", "--trace-format=json-v1",
            "-S", str(htp), "-B", str(build), "-G", "Ninja",
            "-DCMAKE_TOOLCHAIN_FILE=" + str(htp / "cmake-toolchain.cmake"),
            "-DCMAKE_BUILD_TYPE=Release", "-DDSP_VERSION=v79",
            "-DHEXAGON_SDK_ROOT=" + str(sdk), "-DHEXAGON_TOOLS_ROOT=" + str(tools),
            "-DHEXAGON_HTP_DEBUG=OFF", "-DPREBUILT_LIB_DIR=toolv19_v79",
            "-DPython3_EXECUTABLE=/usr/bin/python3", "-DCMAKE_EXPORT_COMPILE_COMMANDS=ON"]


def publish_json_marker(path, value, base):
    """Publish a complete fsynced marker without replacing any existing file.

    A same-directory hard link makes the final name appear atomically. The
    temporary link is removed before success; an exception retracts only this
    function's own inode, never a pre-existing marker or another writer's file.
    """
    path = Path(path)
    partial = path.with_name("." + path.name + ".partial")
    data = (json.dumps(value, sort_keys=True, indent=2) + "\n").encode()
    base.write_new(partial, data)
    need(read_regular(partial, len(data)) == data, "Complete marker readback differs")
    original = partial.lstat()
    directory = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
    linked = False
    try:
        os.fsync(directory)
        os.link(partial, path, follow_symlinks=False)
        linked = True
        partial.unlink()
        os.fsync(directory)
    except BaseException:
        if linked:
            try:
                current = path.lstat()
                if (current.st_dev, current.st_ino) == (original.st_dev, original.st_ino):
                    path.unlink()
                    try:
                        os.fsync(directory)
                    except OSError:
                        pass
            except FileNotFoundError:
                pass
        raise
    finally:
        os.close(directory)


def persist_result_and_marker(result_path, report, marker_path, marker, base):
    """Result is durable and hashed before the final optional publication."""
    base.json_new(result_path, report)
    result_pin = base.ref(result_path)
    if marker is not None:
        need(marker_path is not None, "Marker path is required")
        payload = dict(marker)
        payload["completed_result"] = result_pin
        publish_json_marker(marker_path, payload, base)
    return result_pin


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-builder", type=Path, required=True)
    parser.add_argument("--cache85-capsule", type=Path, required=True)
    parser.add_argument("--pr122-directory", type=Path, required=True)
    parser.add_argument("--cache85-source", type=Path, required=True)
    parser.add_argument("--source-map", type=Path, required=True)
    parser.add_argument("--sdk-parent", type=Path)
    parser.add_argument("--sdk-manifest-gzip", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--prepare-only", action="store_true",
                        help="prepare exact small native source tree; no compiler/SDK execution")
    args = parser.parse_args()
    contract = load_contract()
    base = load_base_builder(args.base_builder, contract)
    need(platform.system() == "Linux" and platform.machine() == "x86_64" and hasattr(os, "WNOWAIT"),
         "Linux x86_64 with unreaped-child observation required")
    if not args.prepare_only:
        need(args.sdk_parent is not None and args.sdk_manifest_gzip is not None,
             "Supply the restored pinned SDK and retained complete manifest; downloads are not performed")
    _, cache85 = load_cache85_capsule(args.cache85_capsule, contract)
    patch = load_pr122_patch(args.pr122_directory, contract)
    output = args.output.resolve()
    need(args.output.is_absolute() and not output.exists(), "Fresh absolute build output is required")
    for original in (args.cache85_source, args.sdk_parent):
        if original is not None:
            original = original.resolve()
            need(not output.is_relative_to(original) and not original.is_relative_to(output),
                 "Output must be separate from retained source and SDK roots")
    output.mkdir(mode=0o700)
    base.ROOT, base.START = output, time.monotonic()
    base.DEADLINE = base.START + 1800
    report = {
        "schema": RESULT_SCHEMA, "candidate_id": contract["candidate_id"], "passed": False,
        "mode": "prepare-only" if args.prepare_only else "build", "phase": "prepare-source",
        "phone_operations": 0, "DSP_execution": 0, "runtime_activation_allowed": False,
        "numerical_qualification": "NOT_EXECUTED", "private_namespace_applied": False,
        "native_bundle_or_239_changed": False, "downloads": [], "commands": [],
        "success_identity_marker_required": True,
        "contract": {"sha256": CONTRACT_SHA256}, "base_builder": contract["base_builder"],
        "producer_source": base.ref(Path(__file__).resolve()),
        "original_helpers_main_called": False,
    }
    base.R = report
    candidate_identity = None
    try:
        for name in ("evidence", "tmp"):
            (output / name).mkdir(mode=0o700)
        base.write_new(output / "evidence/empty-stdin", b"")
        source, build = output / "native-source", output / "build-v79"
        before, after, changed = prepare_source(args.cache85_source, args.source_map, source,
                                                cache85, patch, contract, base)
        base.json_new(output / "SOURCE-CLOSURE.before.json", before)
        base.json_new(output / "SOURCE-CLOSURE.after.json", after)
        report.update(source_delta=changed, source_members=len(after),
                      source_bytes=sum(r["bytes"] for r in after.values()),
                      source_prepared=True,
                      source_closure_before=base.ref(output / "SOURCE-CLOSURE.before.json"),
                      source_closure_after=base.ref(output / "SOURCE-CLOSURE.after.json"))
        if args.prepare_only:
            report["phase"] = "source-prepared-build-not-run"
        else:
            report["phase"] = "verify-sdk-and-host-tools"
            sdk_parent = args.sdk_parent.resolve(strict=True)
            inventory = load_sdk_inventory(args.sdk_manifest_gzip, contract)
            report["SDK_before"] = verify_sdk(sdk_parent, inventory, base)
            sdk = sdk_parent / contract["sdk"]["root_relative"]
            tools = sdk / "tools/HEXAGON_Tools" / contract["sdk"]["tools_version"]
            compiler = sdk_parent / contract["sdk"]["compiler_relative"]
            host_tools = {}
            for name, pin in contract["host_tools"].items():
                path = Path("/usr/bin") / name
                got = base.ref(path, allow_links=True)
                need(all(got[k] == pin[k] for k in ("bytes", "sha256")), "Pinned host tool differs: " + name)
                host_tools[name] = got
            env = {"PATH": "/usr/bin:/bin", "LANG": "C.UTF-8", "LC_ALL": "C.UTF-8",
                   "PYTHONDONTWRITEBYTECODE": "1", "TMPDIR": str(output / "tmp"),
                   "HEXAGON_SDK_ROOT": str(sdk), "HEXAGON_TOOLS_ROOT": str(tools),
                   "DEFAULT_TOOLS_VARIANT": "toolv19", "DEFAULT_DSP_ARCH": "v79",
                   "DEFAULT_HLOS_ARCH": "64", "DEFAULT_NO_QURT_INC": "0"}
            report["host_tools"] = host_tools
            for name, argv in [("cmake-version", ["/usr/bin/cmake", "--version"]),
                               ("ninja-version", ["/usr/bin/ninja", "--version"]),
                               ("hexagon-clang-version", [compiler, "--version"])]:
                base.run(name, argv, env, 30)
            report["phase"] = "configure-v79"
            base.run("configure-v79", configure_argv(source, build, sdk_parent, contract), env, 180)
            xqf = parse_xqf_trace((output / "evidence/configure-v79.stderr").read_text(),
                                  sdk / "build/cmake/hexagon_arch.cmake",
                                  source / HTP / "cmake-toolchain.cmake", contract)
            report["expanded_XQF"] = xqf
            units = expected_translation_units((source / HTP / "CMakeLists.txt").read_bytes(), contract)
            compile_path = build / "compile_commands.json"
            compile_raw = read_regular(compile_path, 16 << 20)
            report["compile_commands_review"] = verify_compile_commands(json.loads(compile_raw), source,
                                            build, compiler, units, contract, xqf["tokens"])
            base.run("expanded-build-commands", ["/usr/bin/ninja", "-C", build, "-t", "commands", "ggml-htp-v79"], env, 30)
            planned = shared_link_signature((output / "evidence/expanded-build-commands.stdout").read_text(),
                                            compiler, build, contract, xqf["tokens"])
            report["planned_link_argv"] = planned
            report["phase"] = "compile-v79"
            base.run("compile-v79", ["/usr/bin/cmake", "--build", build, "--target", "ggml-htp-v79",
                                      "--parallel", "2", "--verbose"], env, 600)
            actual = shared_link_signature((output / "evidence/compile-v79.stdout").read_text(),
                                           compiler, build, contract, xqf["tokens"])
            need(actual == planned, "Actual shared-link invocation differs from reviewed command")
            report["actual_link_matches_planned"] = True
            need(read_regular(compile_path, 16 << 20) == compile_raw, "Compile database changed during build")
            artifact = build / "libggml-htp-v79.so"
            report["output"] = base.ref(artifact)
            require_fresh_artifact(report["output"], contract)
            report["ELF"] = base.elf_metadata(artifact)
            need(report["ELF"]["e_flags"] == "0x79", "ELF architecture is not the pinned v79")
            objdump = sdk_parent / contract["sdk"]["objdump_relative"]
            base.run("actual-elf-disassembly", [objdump, "-d", artifact], env, 180)
            report["ELF_disassembly"] = base.ref(output / "evidence/actual-elf-disassembly.stdout")
            report["ELF_disassembly_semantic_audit"] = "PENDING_REVIEW"
            need(base.snapshot(source) == after, "Build changed prepared source bytes")
            report["SDK_after"] = verify_sdk(sdk_parent, inventory, base)
            need(report["SDK_before"] == report["SDK_after"], "SDK inventory changed")
            report["complete_sdk_verified_before_and_after"] = True
            for name, pin in host_tools.items():
                need(base.ref(Path("/usr/bin") / name, allow_links=True) == pin, "Host tool changed during build")
            report["phase"] = "built-numerical-qualification-pending"
            report["passed"] = True
            require_successor_result(report, contract)
            candidate_identity = {
                "schema": "hepta.mobi047.cache85-pr122.v79.raw-artifact.v1",
                "candidate_id": contract["candidate_id"], "contract_sha256": CONTRACT_SHA256,
                "source_closure_sha256": report["source_closure_after"]["sha256"],
                "raw_dsp": report["output"], "ELF": report["ELF"],
                "runtime_activation_allowed": False, "numerical_qualification": "NOT_EXECUTED",
                "next_required": ["actual ELF semantic review", "actual frozen-kernel numerical tests",
                                  "new private DSP and dependency manifest", "worker/header rebuild and Java pins",
                                  "exact-runtime phone qualification"]}
    except BaseException as exc:
        report["passed"] = False
        candidate_identity = None
        report["error"] = {"type": type(exc).__name__, "message": str(exc)[:1400]}
    finally:
        report["elapsed_seconds"] = round(time.monotonic() - base.START, 3)
        persist_result_and_marker(output / "RESULT.json", report,
                                  output / "CANDIDATE-IDENTITY.json", candidate_identity, base)
        print(json.dumps({"passed": report["passed"], "mode": report["mode"], "phase": report["phase"],
                          "source_prepared": report.get("source_prepared", False),
                          "result": str(output / "RESULT.json"), "phone_operations": 0,
                          "DSP_execution": 0, "runtime_activation_allowed": False}))
    return 0 if report["passed"] or (args.prepare_only and "error" not in report) else 1


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as failure:
        print(json.dumps({"passed": False, "phase": "input-admission", "error": str(failure),
                          "phone_operations": 0, "DSP_execution": 0}), file=sys.stderr)
        sys.exit(2)
