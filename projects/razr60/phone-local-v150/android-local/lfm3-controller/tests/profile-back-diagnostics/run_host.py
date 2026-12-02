#!/usr/bin/env python3
"""Actual diagnostic parser, original receipt predicates, and archive framing.

Android calls are not made. Complete archived task requests are not invented.
The complete retained-business parser and original-history re-read execute with
explicit synthetic owner/receipt carriers. Pair and single-object checks are
identified as framing fragments, not full cleanup validation.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time


JSON_SHA = "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed"
OLD_BUSINESS_SHA = "bb0142683c5d3c4de4324b7087ba9f43b4c66d113d89fef04b03be66f6393d6e"
OLD_ABSENCE_SHA = "60f901b4a6d863f2e712d49aaa166859c4a2437fbf46a2562e16413acb3a65c4"
PACKAGE = "org.trillionnium.hepta.background"
IMPORTS = """package org.trillionnium.hepta.background;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import org.json.*;
"""


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def ref(path):
    raw = path.read_bytes()
    return dict(path=str(path), bytes=len(raw), sha256=sha(raw))


def block(text, anchor):
    assert text.count(anchor) == 1, anchor
    start = text.index(anchor)
    at = text.index("{", start)
    depth, state, i = 0, "code", at
    while i < len(text):
        c, following = text[i], text[i + 1:i + 2]
        if state == "line":
            if c == "\n":
                state = "code"
        elif state == "comment":
            if c == "*" and following == "/":
                state = "code"
                i += 1
        elif state in ("string", "char"):
            if c == "\\":
                i += 1
            elif c == ('"' if state == "string" else "'"):
                state = "code"
        elif c == "/" and following == "/":
            state = "line"
            i += 1
        elif c == "/" and following == "*":
            state = "comment"
            i += 1
        elif c == '"':
            state = "string"
        elif c == "'":
            state = "char"
        elif c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return text[start:i + 1]
        i += 1
    raise AssertionError("unclosed block: " + anchor)


def once(text, old, new):
    assert text.count(old) == 1, old[:160]
    return text.replace(old, new)


def prepare(app, out):
    bg = app / "src/org/trillionnium/hepta/background"
    fixture = app / "tests/profile-back-diagnostics/BackDiagnosticLedgerHostTest.java"
    generated = out / "generated"
    generated.mkdir()
    inputs = {}
    extraction = []

    def source(path):
        inputs[str(path)] = ref(path)
        return path.read_text()

    def method(path, anchor):
        text = source(path)
        value = block(text, anchor)
        extraction.append(dict(source=ref(path), anchor=anchor,
                               method_sha256=sha(value.encode()),
                               complete_original_method=True))
        return value

    business_path = bg / "PublicProfileBusinessAbsenceRecovery.java"
    absence_path = bg / "PublicProfileAbsenceRecovery.java"
    business = source(business_path)
    absence = source(absence_path)
    adapter = method(business_path, "        private byte[] profileBackTerminalOutput(")
    comment = """        /** This adapter validates only registered diagnostic prefixes. The returned
         * terminal bytes are parsed below by each unchanged historical rule. */
"""
    restored = once(business, comment + adapter + "\n", "")
    for anchor in (
        "        private JSONObject retainedOrigin(JSONObject bootstrap,JSONObject cleanup,byte[] output)throws Exception{",
        "        private JSONObject retainedBusinessTerminal(byte[] output)throws Exception{",
        "        private JSONObject postBusinessOrigin(JSONObject bootstrap,JSONObject cleanup,byte[] output)throws Exception{",
    ):
        restored = once(restored, anchor + "\n            output=profileBackTerminalOutput(output);", anchor)
    assert sha(restored.encode()) == OLD_BUSINESS_SHA, "complete old business source inverse differs"
    added = """
            output=ProfileBackDiagnostics.terminalSuffix(output,object(originals.get("broker_receipt")),generation,displayId,target.fullUid);
            need(output!=null,"PUBLIC_POSTLAUNCH_PROFILE_BACK_DIAGNOSTIC_PREFIX");"""
    restored_absence = once(absence, added, "")
    assert sha(restored_absence.encode()) == OLD_ABSENCE_SHA, "complete old absence source inverse differs"

    # Both constructors already require these same originals before any origin parser.
    assert 'JSONObject broker=object(task("background-broker-"+generation+".json"))' in restored
    assert 'JSONObject broker=object(originals.get("broker_receipt"))' in restored_absence
    assert 'ProfileIdentity.sha(output).equals(string(broker,"stored_sha256"))' in restored
    assert 'ProfileIdentity.sha(output).equals(string(broker,"stored_sha256"))' in restored_absence

    prelaunch = bg / "ProfilePrelaunchRecovery.java"
    primitive = "\n".join(method(prelaunch, anchor) for anchor in (
        "    public static JSONObject object(",
        "    public static void keys(",
        "    public static void need(",
        "    public static String string(",
        "    public static long number(",
    ))
    common = IMPORTS + """class Common {
    final String taskId="1234567890abcdef1234567890abcdef";
    final String generation=BackDiagnosticLedgerHostTest.GEN;
    final int ownerUid=10481,displayId=BackDiagnosticLedgerHostTest.DISPLAY;
    final long created=1,started=3;
    boolean retainedAfterBusiness,retainedBeforeFirstModel,historicalBrokerExitObserved;
    final Target target=new Target();
    static final class Target {final int fullUid=BackDiagnosticLedgerHostTest.UID;}
""" + primitive + """
    static JSONObject valid()throws Exception{return new JSONObject()
        .put("schema","hepta.background-broker-output.v1").put("task_id","1234567890abcdef1234567890abcdef")
        .put("generation",BackDiagnosticLedgerHostTest.GEN).put("app_uid",10481).put("app_pid",12345)
        .put("process_binding","owned_java_process_merged_stream").put("process_reference",12345)
        .put("command_sha256",BackDiagnosticLedgerHostTest.hash()).put("started_elapsed_ms",2)
        .put("output_limit_bytes",65536).put("output_file","background-broker-"+BackDiagnosticLedgerHostTest.GEN+".bin")
        .put("receipt_file","background-broker-"+BackDiagnosticLedgerHostTest.GEN+".json")
        .put("eof_seen",true).put("read_failed",false).put("overflow",false)
        .put("merged_stdout_stderr",true).put("model_input",false).put("release_evidence",false);}
}
"""
    (generated / "Common.java").write_text(common)
    for i, name in enumerate(("PublicProfileAbsenceRecovery", "PublicProfileBusinessAbsenceRecovery",
                              "PublicPersonalNotesAbsenceRecovery")):
        body = method(bg / (name + ".java"), "        private void requireBroker(")
        text = IMPORTS + "final class ReceiptPolicy%d extends Common {\n" % i
        text += body + "\n    void accept(JSONObject value)throws Exception{requireBroker(value);}\n}\n"
        (generated / ("ReceiptPolicy%d.java" % i)).write_text(text)

    # Full actual retained-business parser, closing parser and historical re-read.
    archive = IMPORTS + """final class ArchiveFraming extends Common {
    boolean closingResponseHistory;
    final JSONObject receipt;
    final byte[] originalRaw;
    ArchiveFraming(JSONObject r,byte[] raw){
        receipt=r;originalRaw=raw.clone();retainedAfterBusiness=true;
    }
    byte[] task(String leaf)throws Exception{
        if(leaf.equals("background-broker-"+generation+".json"))return receipt.toString().getBytes(StandardCharsets.UTF_8);
        if(leaf.equals("background-broker-"+generation+".bin"))return originalRaw.clone();
        throw new IOException("synthetic carrier has no such immutable original");
    }
""" + adapter + "\n"
    for anchor in (
        "        private JSONObject retainedBusinessTerminal(",
        "        private JSONObject retainedClosingTerminals(",
        "        private static JSONObject releasedCleanupFieldView(",
        "        public JSONObject originalHistoryRefusal(",
        "    public static boolean same(",
        "    public static String canonical(",
        "    private static JSONObject without(",
        "    private static void yes(",
        "    private static void no(",
    ):
        archive += method(business_path, anchor) + "\n"
    origin = method(business_path, "        private JSONObject retainedOrigin(")
    fragment = origin[origin.index("{") + 1:origin.index("            JSONObject terminal=")]
    extraction.append(dict(source=ref(business_path), kind="retainedOrigin_framing_fragment_only",
                           fragment_sha256=sha(fragment.encode()), full_cleanup_contract_executed=False))
    archive += "    JSONObject pair(byte[] output)throws Exception{" + fragment
    archive += "        return object(Arrays.copyOf(output,half-1));\n    }\n"
    archive += """    JSONObject business(byte[] output)throws Exception{return retainedBusinessTerminal(output);}
    // This is the unchanged strict object framing boundary, not full post-business cleanup validation.
    JSONObject post(byte[] output)throws Exception{return object(profileBackTerminalOutput(output));}
}
"""
    (generated / "ArchiveFraming.java").write_text(archive)
    inputs[str(fixture)] = ref(fixture)
    actual = [bg / "ProfileBackDiagnostics.java", bg / "ProfileIdentity.java", fixture]
    for path in actual:
        inputs[str(path)] = ref(path)
    (out / "EXTRACTION.json").write_text(json.dumps(dict(
        methods=extraction, complete_business_source_inverse_sha256=sha(restored.encode()),
        complete_absence_source_inverse_sha256=sha(restored_absence.encode()),
        receipt_reads_already_required_in_original_constructors=True,
        all_original_terminal_predicates_and_raw_hash_checks_unchanged=True,
        whole_archived_request_replayed=False, phone_operations=0), indent=2) + "\n")
    return [*sorted(generated.glob("*.java")), *actual], list(inputs.values())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("source", "output", "java-home", "json-jar"):
        parser.add_argument("--" + name, type=Path, required=True)
    args = parser.parse_args()
    app, out = args.source.resolve(), args.output.resolve()
    assert not out.exists() and app not in out.parents
    out.mkdir()
    assert sha(args.json_jar.read_bytes()) == JSON_SHA
    files, inputs = prepare(app, out)
    inputs.extend([ref(Path(__file__).resolve()), ref(args.json_jar.resolve())])
    classes = out / "classes"
    classes.mkdir()
    env = dict(os.environ)
    for key in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH", "PYTHONPATH"):
        env.pop(key, None)
    commands = [
        ("compile", [str(args.java_home / "bin/javac"), "--release", "8", "-Xlint:all", "-Werror",
                     "-encoding", "UTF-8", "-proc:none", "-cp", str(args.json_jar),
                     "-d", str(classes), *map(str, files)]),
        ("ledger", [str(args.java_home / "bin/java"), "-cp", str(classes) + os.pathsep + str(args.json_jar),
                    PACKAGE + ".BackDiagnosticLedgerHostTest"]),
    ]
    stages = []
    result = dict(schema="hepta.profile-back-ledger-gate.v1", all_pass=False,
                  source_inputs=inputs, phone_operations=0, device_qualified=False)
    for name, argv in commands:
        began = time.monotonic()
        p = subprocess.run(argv, capture_output=True, env=env, timeout=60)
        stdout, stderr = out / (name + ".stdout"), out / (name + ".stderr")
        stdout.write_bytes(p.stdout)
        stderr.write_bytes(p.stderr)
        stages.append(dict(name=name, argv=argv, exit_code=p.returncode,
                           elapsed_s=time.monotonic() - began, stdout=ref(stdout), stderr=ref(stderr)))
        if p.returncode:
            break
    if len(stages) == 2 and all(stage["exit_code"] == 0 for stage in stages):
        detail = json.loads((out / "ledger.stdout").read_bytes())
        assert detail["all_pass"] and detail["case_count"] == 17
        unchanged = all(ref(Path(row["path"])) == row for row in inputs)
        result.update(all_pass=unchanged, detail=detail, all_source_inputs_unchanged=unchanged)
    result.update(stages=stages, extraction=ref(out / "EXTRACTION.json"))
    target = out / "RESULT.json"
    target.write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps(dict(all_pass=result["all_pass"], result=ref(target))))
    return 0 if result["all_pass"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
