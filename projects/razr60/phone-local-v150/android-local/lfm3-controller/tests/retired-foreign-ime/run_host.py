#!/usr/bin/env python3
"""Run synthetic parser checks without an Android SDK, network, or device."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile


HERE = Path(__file__).resolve().parent
COMPONENT = HERE.parents[1]
PACKAGE = Path("org/trillionnium/hepta/background")
MAIN = "org.trillionnium.hepta.background.PublicRetiredForeignImeHostTest"


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def checked(argv):
    completed = subprocess.run(argv, text=True, capture_output=True, timeout=60, check=False)
    if completed.returncode:
        raise RuntimeError(
            f"command failed ({completed.returncode}): {argv[0]}\n"
            + completed.stdout + completed.stderr
        )
    return completed.stdout


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java", default=shutil.which("java"), help="JDK 17+ java executable")
    parser.add_argument("--production-jar", type=Path,
                        help="use real guard and exception classes from this JAR; do not compile the exception port")
    parser.add_argument("--result", type=Path, help="optional new JSON result file; never overwritten")
    args = parser.parse_args()
    if not args.java:
        parser.error("a JDK with the jdk.compiler module is required")
    if args.result and args.result.exists():
        parser.error("--result must name a new file")
    test = HERE / "PublicRetiredForeignImeHostTest.java"
    source = COMPONENT / "src" / PACKAGE / "PublicRetiredForeignWindows.java"
    port = HERE / "ports" / PACKAGE / "ProfileTaskPolicy.java"
    jar = args.production_jar.resolve(strict=True) if args.production_jar else None
    if jar and not jar.is_file():
        parser.error("--production-jar must be a regular file")

    with tempfile.TemporaryDirectory(prefix="hepta-retired-ime-") as temporary:
        root = Path(temporary)
        classes, empty = root / "classes", root / "empty-sourcepath"
        classes.mkdir()
        empty.mkdir()
        inputs = [test] if jar else [source, port, test]
        compiler = [args.java, "-Xmx256m", "--module", "jdk.compiler/com.sun.tools.javac.Main",
                    "-Xlint:all", "-Werror", "-implicit:none",
                    "-sourcepath", str(empty), "-classpath", str(jar or classes),
                    "-d", str(classes)] + [str(path) for path in inputs]
        checked(compiler)
        classpath = str(classes) + (os.pathsep + str(jar) if jar else "")
        output = checked([args.java, "-Xmx256m", "-Dfile.encoding=UTF-8",
                          "-classpath", classpath, MAIN, str(jar or classes)])
        lines = output.splitlines()
        summary = json.loads(lines[-1])
        if summary.get("passed") is not True:
            raise RuntimeError("test did not report success")
        passed = [line.removeprefix("PASS ") for line in lines if line.startswith("PASS ")]
        if len(passed) != summary["cases"] or len(set(passed)) != len(passed):
            raise RuntimeError("test case census mismatch")
        summary.update({
            "schema": "hepta.retired-foreign-ime.synthetic-host.v1",
            "scope": "production_jar_parser_only" if jar else "isolated_parser_with_exception_port",
            "subject_sha256": digest(jar or source),
            "test_sha256": digest(test),
            "runner_sha256": digest(Path(__file__)),
            "exception_port_sha256": None if jar else digest(port),
            "case_names": passed,
            "java_version": subprocess.run([args.java, "-version"], text=True,
                                           capture_output=True, timeout=15, check=True).stderr.strip(),
            "full_application_qualification": False,
            "recorded_receipt_compatibility_tested": False,
            "device_actions": 0,
            "android_or_business_acceptance": False,
        })
    rendered = json.dumps(summary, indent=2, sort_keys=True) + "\n"
    if args.result:
        with args.result.open("x", encoding="utf-8") as destination:
            destination.write(rendered)
    print(rendered, end="")


if __name__ == "__main__":
    main()
