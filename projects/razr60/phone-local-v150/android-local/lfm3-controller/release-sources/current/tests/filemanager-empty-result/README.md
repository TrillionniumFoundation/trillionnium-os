# FileManager empty-result HOST fixture

This is an authored 44-node synthetic layout. It is not a saved phone AX tree, a device success, or cleanup evidence. Public Android resource names and a fixed example query are used to exercise the production result contract. No actual task, PID, boot identity, account, phone path, or private input manifest is included.

The original finite harness is retained. Its public adaptation changes only descriptions, output labels, and synthetic window constants (700/701). The generic helper and paired Python consumer are byte-identical to the qualified sources. There are 41 Java cases / 108 checks and 32 paired Python cases / 64 checks. The Java harness compiles test classes only and uses an already built complete application JAR. It does not compile production overlays, install an APK, or issue device commands.

## Reproduce

Use JDK 17 and the eight dependencies already listed by the public build configuration, in this order:

1. `json-20240303.jar`
2. `android.jar`
3. `kotlin-stdlib-2.1.0.jar`
4. `annotations-23.0.0.jar`
5. `onnxruntime-android-1.21.1.jar`
6. `compile-only-window-infos.jar`
7. `ocr-dex-derived-host-only.jar`
8. `opencv-dex-derived-host-only.jar`

Set `APP_JAR` to the complete rebuilt application JAR, `JSON_JAR` to the first dependency above, and `OTHER_DEPS` to the remaining seven absolute JAR paths joined with colons. Set `TEST_ROOT` to this directory and `TEST_OUT` to a new output directory.

```bash
mkdir -p "$TEST_OUT/test-classes"
javac -J-Xmx512m --release 8 -proc:none -implicit:none -sourcepath "" -encoding UTF-8 \
  -classpath "$JSON_JAR:$APP_JAR:$OTHER_DEPS" -d "$TEST_OUT/test-classes" \
  "$TEST_ROOT/tests/GeneralReadResultHostTest.java" \
  "$TEST_ROOT/tests/FileManagerEmptyResultHostTest.java"
java -Xmx512m -cp "$JSON_JAR:$TEST_OUT/test-classes:$APP_JAR:$OTHER_DEPS" \
  org.trillionnium.hepta.local.FileManagerEmptyResultHostTest \
  "$TEST_ROOT/fixtures/AUTHORED-LAYOUT.json" "$TEST_OUT/layout"
python3 -I -B "$TEST_ROOT/tests/test_layout_parity.py" \
  "$TEST_OUT/layout/PARITY.json" "$TEST_OUT/PAIRED-RESULT.json"
```

Expected: `layout/RESULT.json` reports 41/108 and `PAIRED-RESULT.json` reports 32/64, with both `passed=true`. The Java result records the production CodeSource; it must be the selected complete application JAR. The original strict default API remains rejecting, and package, query, window, freshness, contradiction, and ancestry negatives remain enabled.
