#!/usr/bin/env python3
"""Actual Mobi adapter and engine lease; explicit host Android/cleanup fixtures.

No child is launched by these negative/pre-launch lifecycle tests. The unchanged
VLM fixture generator supplies exact production lease members; its platform and
grammar projections do not grant phone, native inference or kernel authority.
"""
import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import shutil
import subprocess
import time


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def prepare(source, out):
    helper = source / "tests/vlm-adapter/run_host.py"
    spec = importlib.util.spec_from_file_location("mobi047_original_lease_ports", helper)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    original = module.prepare(source, out)
    fixture = out / "fixture"
    package = source / "src/org/trillionnium/hepta/local"
    excluded = {"VlmInferenceAdapter.java", "VlmResultContract.java", "VlmPins.java", "UiVenusPins.java",
                "VlmAdapterLifecycleHostTest.java", "ObservationModeHostTest.java", "Debug.java", "SystemClock.java"}
    sources = [p for p in original if p.name not in excluded]
    generated = []

    def write(name, text):
        path = fixture / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)
        generated.append(path)
        return path

    stat = fixture / "android/system/StructStat.java"
    raw = stat.read_text()
    if raw.count("public int st_uid,st_mode;") != 1:
        raise ValueError("original host stat layout changed")
    stat.write_text(raw.replace("public int st_uid,st_mode;", "public int st_uid,st_gid,st_mode;"))
    app_info = fixture / "android/content/pm/ApplicationInfo.java"
    raw = app_info.read_text()
    app_info.write_text(raw.replace("public String nativeLibraryDir=", "public int uid=10481;public String nativeLibraryDir="))
    activity = fixture / "android/app/ActivityManager.java"
    raw = activity.read_text()
    activity.write_text(raw.replace(" public void getMemoryInfo(MemoryInfo out){}",
        " public void getMemoryInfo(MemoryInfo out){}\n"
        " public android.os.Debug.MemoryInfo[] getProcessMemoryInfo(int[] pids){throw new UnsupportedOperationException(\"host tests do not measure PSS\");}"))
    sources.append(write("android/os/Debug.java", """package android.os;
public final class Debug {public static long threadCpuTimeNanos(){throw new UnsupportedOperationException("CPU diagnostic unavailable in legacy host port");}public static final class MemoryInfo {
 public int getTotalPss(){throw new UnsupportedOperationException("PSS unavailable in host fixture");}}}
"""))
    sources.append(write("android/os/SystemClock.java", """package android.os;
public final class SystemClock {public static long elapsedRealtime(){return System.nanoTime()/1000000L;}public static long elapsedRealtimeNanos(){return System.nanoTime();}}
"""))
    constants = fixture / "android/system/OsConstants.java"
    raw = constants.read_text()
    before = "public static final int ENOENT=2,"
    if raw.count(before) != 1:
        raise ValueError("exact original Android constants fixture required")
    raw = raw.replace(before, "public static final int F_GETFL=3,F_GETFD=1,FD_CLOEXEC=1,O_ACCMODE=3,O_NONBLOCK=2048,ENOENT=2,")
    before = "public static boolean S_ISREG(int mode)"
    if raw.count(before) != 1:
        raise ValueError("exact original file-type facade required")
    constants.write_text(raw.replace(before, "public static boolean S_ISFIFO(int mode){return (mode&0170000)==0010000;}" + before))
    os_port = fixture / "android/system/Os.java"
    raw = os_port.read_text()
    before = "public final class Os {"
    if raw.count(before) != 1:
        raise ValueError("exact original Android Os facade required")
    os_port.write_text(raw.replace(before, before + '\n public static int fcntlInt(FileDescriptor fd,int command,int argument)throws Exception{throw new UnsupportedOperationException("FD-control unavailable in original negative adapter fixture");}'))
    sources.append(write("android/os/ParcelFileDescriptor.java", """package android.os;
import java.io.FileDescriptor;import java.io.IOException;import java.io.InputStream;
/** Explicit unavailable pipe API: original adapter cases launch no child. */
public final class ParcelFileDescriptor implements java.io.Closeable {
 public static ParcelFileDescriptor[] createPipe()throws IOException{throw new IOException("pipe launch unavailable in original adapter fixture");}
 public FileDescriptor getFileDescriptor(){throw new UnsupportedOperationException("no pipe");}
 public int getFd(){throw new UnsupportedOperationException("no pipe");}
 public void close()throws IOException{throw new IOException("no pipe");}
 public static final class AutoCloseInputStream extends InputStream {
  public AutoCloseInputStream(ParcelFileDescriptor value){throw new UnsupportedOperationException("no pipe");}
  public int read()throws IOException{throw new IOException("no pipe");}
 }
}
"""))
    transaction = (package / "RuntimeConfigTransaction.java").read_text()
    exact = module.section(transaction, "    static File contextFiles(Context context)throws Exception{",
                           "    private static File canonicalFiles(File files)throws Exception{")
    sources.append(write("org/trillionnium/hepta/local/RuntimeConfigTransaction.java", """package org.trillionnium.hepta.local;
import android.content.Context;import android.system.Os;import android.system.OsConstants;import android.system.StructStat;
import java.io.File;import java.io.IOException;
final class RuntimeConfigTransaction {
""" + exact + "}\n"))
    for name in ("Mobi047Pins", "Mobi047Assets", "Mobi047Contract", "Mobi047ProcessSession", "Mobi047ControlPipe", "Mobi047InferenceAdapter", "ConservativeTokenBudget"):
        sources.append(package / (name + ".java"))
    sources.append(source / "tests/mobi047-admission-diagnostics-082/Mobi047AdapterHostTest.java")
    extraction = json.loads((out / "EXTRACTION.json").read_bytes())
    extraction["schema"] = "hepta.mobi047.adapter-extraction.v1"
    extraction["actual_full_classes"] = sorted(p.stem for p in sources if p.parent == package)
    extraction["mobi_adapter_unmodified"] = True
    extraction["actual_context_files_member_sha256"] = sha(exact.encode())
    extraction["platform_changes"] = "Synthetic UID, unused gid field and throwing PSS facade; monotonic host clock. No model or native child launched."
    extraction["grammar_authority"] = "Original VLM immutable host projection; no real action parsed or authorized by this gate."
    extraction["generated_files"] = {str(p.relative_to(out)): sha(p.read_bytes()) for p in sorted(fixture.rglob("*.java"))}
    (out / "EXTRACTION.json").write_text(json.dumps(extraction, indent=2) + "\n")
    inputs = [helper, source / "src/org/trillionnium/hepta/local/LocalModelEngine.java",
              source / "src/org/trillionnium/hepta/local/LocalTaskController.java", package / "RuntimeConfigTransaction.java", Path(__file__).resolve()]
    inputs += sorted((source / "tests/vlm-adapter").glob("*.java.inc"))
    inputs += sorted((source / "tests/qualification-scope/fixtures/android/system").glob("*.java"))
    return sources, inputs


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--json-jar", required=True, type=Path)
    parser.add_argument("--java-home", type=Path)
    parser.add_argument("--supplemental-current-jdk", action="store_true",
                        help="Host compile only; explicitly not the mandatory strict --release 8 gate")
    args = parser.parse_args()
    source, out = args.source.resolve(), args.output.resolve()
    if out.is_relative_to(source):
        raise ValueError("output must be outside source")
    out.mkdir(parents=True, exist_ok=False)
    jar = args.json_jar.resolve()
    if jar.is_symlink() or sha(jar.read_bytes()) != "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed":
        raise ValueError("fixed org.json dependency differs")
    sources, inputs = prepare(source, out)
    paths = sorted(set(sources + inputs + [jar]))

    def identity():
        return [{"path": str(p), "bytes": p.stat().st_size, "sha256": sha(p.read_bytes())} for p in paths]

    before = identity()
    classes = out / "classes"
    classes.mkdir()
    java = str(args.java_home / "bin/java") if args.java_home else shutil.which("java")
    javac = str(args.java_home / "bin/javac") if args.java_home else shutil.which("javac")
    compiler = [javac] if javac else [java, "-m", "jdk.compiler/com.sun.tools.javac.Main"]
    if not args.supplemental_current_jdk:
        compiler += ["--release", "8"]
    lint = "-Xlint:all,-serial" if args.supplemental_current_jdk else "-Xlint:all"
    commands = [("compile", compiler + ["-encoding", "UTF-8", lint, "-Werror", "-cp", str(jar), "-d", str(classes)] + list(map(str, sources))),
                ("lifecycle", [java, "-cp", str(classes) + ":" + str(jar), "org.trillionnium.hepta.local.Mobi047AdapterHostTest",
                               str(out / "data"), str(out / "CASES.json")])]
    report = {"schema": "hepta.mobi047.adapter-host.v1", "all_pass": False, "strict_release8": not args.supplemental_current_jdk,
              "lint": lint, "supplemental_serial_lint_boundary": args.supplemental_current_jdk,
              "phone_operations": 0, "native_model_executed": False, "native_process_launched": False,
              "android_runtime": False, "kernel_generation_absence_proven": False,
              "actual_adapter_executed": False, "exact_engine_lease_members": True, "source_inputs": before, "commands": []}
    try:
        for name, argv in commands:
            started = time.monotonic()
            run = subprocess.run(argv, capture_output=True, timeout=90)
            (out / (name + ".stdout")).write_bytes(run.stdout)
            (out / (name + ".stderr")).write_bytes(run.stderr)
            report["commands"].append({"name": name, "returncode": run.returncode, "duration_s": time.monotonic() - started,
                "stdout_sha256": sha(run.stdout), "stderr_sha256": sha(run.stderr)})
            if run.returncode:
                raise RuntimeError(name + ": " + run.stderr.decode(errors="replace")[-4000:])
        cases = json.loads((out / "CASES.json").read_bytes())
        if cases.get("all_pass") is not True or cases.get("phone_operations") != 0 or cases.get("native_model_executed") is not False:
            raise RuntimeError("actual lifecycle cases did not pass")
        report["case_count"] = len(cases["cases"])
        report["actual_adapter_executed"] = True
        report["assertions"] = cases["assertions"]
        report["case_names_sha256"] = sha("\n".join(row["name"] for row in cases["cases"]).encode())
        if before != identity():
            raise RuntimeError("host input changed during lifecycle tests")
        report["source_inputs_unchanged"] = True
        report["all_pass"] = True
    except Exception as failure:
        report["error"] = type(failure).__name__ + ": " + str(failure)
    (out / "RESULT.json").write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps({k: v for k, v in report.items() if k not in {"commands", "source_inputs"}}, indent=2))
    return 0 if report["all_pass"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
