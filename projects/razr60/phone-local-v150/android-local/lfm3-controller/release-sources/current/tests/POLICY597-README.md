# 597 search-label Policy test

This is the original VisualAxPolicyFloorHost.java, unchanged. It exercises the existing AX classifier, OCR restriction combiner and action parser from the complete production JAR. The original full-JAR 597 qualification records **9 cases / 80 assertions**. Public reconstruction of that JAR is a separate build check; copying these test sources does not claim another test execution or an Android UI test.

ACTUAL-FIXTURE.json retains exactly the seven fields read by the original test. The observed label and hint are both “搜索「所有设备」文件”. The original internal review path and unused evidence metadata are omitted. “n3” is the local node label required by the test, not a device or account identifier. No resource identifier was available in that reviewed confirmation; the test continues to use its original empty resource field. The model's explanation is data for the existing “reason is not authority” cases, not an approval.

The cases preserve the priority of password/controller denials, consequential hints/resources and unknown controls. Only the exact ordinary search label is newly allowed. Consequential suffixes, aliases and the original consent label still require confirmation.

## Reproduce against the complete public build

First run the unchanged public builder using the locked toolchain and external inputs. From this current/ directory, the following uses the same eight dependency JARs from that build's config, compiles only this test class and invokes its original main. The output must be a new directory outside the source tree. It does not compile or overlay production classes.

~~~sh
python3 -I -B - /path/to/build-config.json /path/to/public-build/compiled-app.jar /path/to/new-test-output <<'PY'
import json
import os
from pathlib import Path
import subprocess
import sys

config = json.loads(Path(sys.argv[1]).read_text())
jar = Path(sys.argv[2]).resolve(strict=True)
out = Path(sys.argv[3]).absolute()
out.mkdir()
order = [
    "json-20240303.jar", "android.jar", "kotlin-stdlib-2.1.0.jar",
    "annotations-23.0.0.jar", "onnxruntime-android-1.21.1.jar",
    "compile-only-window-infos.jar", "ocr-dex-derived-host-only.jar",
    "opencv-dex-derived-host-only.jar",
]
cp = os.pathsep.join([str(jar)] + [config["compiler_dependencies"][n] for n in order])
env = dict(os.environ)
for key in ("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS",
            "PYTHONPATH", "LD_PRELOAD", "LD_LIBRARY_PATH"):
    env.pop(key, None)
env.update(PATH="/usr/bin:/bin", LANG="C.UTF-8", LC_ALL="C.UTF-8", TZ="UTC",
           PYTHONDONTWRITEBYTECODE="1")
subprocess.run([
    config["tools"]["javac"], "-J-Xmx512m", "--release", "8", "-proc:none",
    "-implicit:none", "-sourcepath", "", "-encoding", "UTF-8",
    "-cp", cp, "-d", str(out), "tests/VisualAxPolicyFloorHost.java",
], check=True, env=env, stdin=subprocess.DEVNULL, timeout=90)
subprocess.run([
    config["tools"]["java"], "-Xmx512m", "-cp", str(out) + os.pathsep + cp,
    "org.trillionnium.hepta.local.VisualAxPolicyFloorHost",
    str(jar), str(jar), str(Path("tests/ACTUAL-FIXTURE.json").resolve(strict=True)),
], check=True, env=env, stdin=subprocess.DEVNULL, timeout=90)
PY
~~~

The test itself checks that the classifier, Policy and action parser come from the supplied full JAR. Its final JSON reports the case/assertion counts and zero Phone operations. It does not authorize Phone input, process signals, cleanup or scope release. The original earlier failed HOST setup attempts remain historical failures; the public fixture does not convert them into passes.
