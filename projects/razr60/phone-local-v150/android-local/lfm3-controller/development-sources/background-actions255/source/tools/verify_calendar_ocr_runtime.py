"""Verify the exact offline OCR build/runtime package before compilation and assembly."""
import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import re
import stat
import struct
import zipfile

PIN_PATH = "native/calendar-ocr-runtime-pins.json"
JARS = {
    "java/ppocr6-sync-engine.jar", "java/opencv453-ocr.jar",
    "java/onnxruntime-android-1.21.1.jar", "java/kotlin-stdlib-2.1.0.jar",
    "java/annotations-23.0.0.jar",
}
ASSETS = {
    "assets/hepta-ppocr6-tiny/det/inference.onnx",
    "assets/hepta-ppocr6-tiny/rec/inference.onnx",
    "assets/hepta-ppocr6-tiny/rec/inference.yml",
}
NATIVE = {"libonnxruntime.so", "libonnxruntime4j_jni.so", "libopencv_java4.so"}
JAVA_RESOURCES = {
    "kotlin/annotation/annotation.kotlin_builtins",
    "kotlin/collections/collections.kotlin_builtins",
    "kotlin/coroutines/coroutines.kotlin_builtins",
    "kotlin/internal/internal.kotlin_builtins",
    "kotlin/kotlin.kotlin_builtins",
    "kotlin/ranges/ranges.kotlin_builtins",
    "kotlin/reflect/reflect.kotlin_builtins",
}
MODEL_SHA = {
    "assets/hepta-ppocr6-tiny/det/inference.onnx":
        "193bab7a04fca699a6c82e6abb5b81bdb28177f0abd4062552b04908dafb19f8",
    "assets/hepta-ppocr6-tiny/rec/inference.onnx":
        "9ef676d6ed3c88256a2d92c640c44f25b0c40947e111b14b8be8f594091563e6",
    "assets/hepta-ppocr6-tiny/rec/inference.yml":
        "66170210bad538e83fff3c4a3867e547d6bf20b50d64b20347c4b913f3034ea1",
}


def _need(condition, message):
    if not condition:
        raise RuntimeError("Calendar OCR package: " + message)


def _relative(value):
    _need(type(value) is str and value and "\\" not in value, "invalid member path")
    path = PurePosixPath(value)
    _need(not path.is_absolute() and path.as_posix() == value
          and all(part not in ("", ".", "..") for part in path.parts),
          "member path is not normalized and relative")
    return path


def _read(root, relative, expected=None):
    rel = _relative(relative)
    root = Path(root)
    _need(root.is_dir() and not root.is_symlink(), "package root must be a regular directory")
    current = root
    for component in rel.parts[:-1]:
        current = current / component
        _need(current.is_dir() and not current.is_symlink(), "symbolic or missing member parent")
    path = root.joinpath(*rel.parts)
    descriptor = os.open(path, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK)
    with os.fdopen(descriptor, "rb") as stream:
        before = os.fstat(stream.fileno())
        _need(stat.S_ISREG(before.st_mode), "member must be a regular file: " + relative)
        if expected is not None:
            _need(type(expected.get("bytes")) is int and 0 < expected["bytes"] <= 128 * 1024 * 1024
                  and type(expected.get("sha256")) is str
                  and re.fullmatch(r"[0-9a-f]{64}", expected["sha256"]) is not None,
                  "invalid member pin: " + relative)
            _need(before.st_size == expected["bytes"], "member size differs: " + relative)
        else:
            _need(0 < before.st_size <= 1024 * 1024, "manifest size is invalid")
        data = stream.read(before.st_size + 1)
        after = os.fstat(stream.fileno())
    identity = lambda item: (item.st_dev, item.st_ino, item.st_size,
                             item.st_mtime_ns, item.st_ctime_ns)
    _need(identity(before) == identity(after) and len(data) == before.st_size,
          "member changed while reading: " + relative)
    digest = hashlib.sha256(data).hexdigest()
    if expected is not None:
        _need(digest == expected["sha256"], "member digest differs: " + relative)
    return path, data, {"path": relative, "bytes": len(data), "sha256": digest}


def _elf_load_segments(data):
    _need(len(data) >= 64 and data[:7] == b"\x7fELF\x02\x01\x01",
          "native member is not little-endian ELF64")
    _need(struct.unpack_from("<H", data, 18)[0] == 183,
          "native member is not Android AArch64")
    offset = struct.unpack_from("<Q", data, 32)[0]
    width, count = struct.unpack_from("<HH", data, 54)
    _need(width == 56 and 0 < count <= 64 and offset + width * count <= len(data),
          "invalid ELF program headers")
    loads = []
    for index in range(count):
        at = offset + index * width
        if struct.unpack_from("<I", data, at)[0] != 1:
            continue
        file_offset, virtual, _, file_bytes, memory_bytes, alignment = struct.unpack_from(
            "<QQQQQQ", data, at + 8)
        _need(file_offset + file_bytes <= len(data) and memory_bytes >= file_bytes,
              "invalid ELF load extent")
        _need(alignment >= 16384 and alignment & (alignment - 1) == 0
              and file_offset % 16384 == virtual % 16384,
              "native load segment is not compatible with 16 KiB pages")
        loads.append({"offset": file_offset, "vaddr": virtual,
                      "filesz": file_bytes, "memsz": memory_bytes,
                      "alignment": alignment})
    _need(loads, "native member has no load segments")
    return loads


def verify_calendar_ocr_runtime(source_root, runtime_root):
    source_root, runtime_root = Path(source_root), Path(runtime_root)
    _, pin_bytes, pin = _read(source_root, PIN_PATH)
    _, manifest_bytes, manifest_ref = _read(runtime_root, "MANIFEST.json")
    _need(manifest_bytes == pin_bytes, "external manifest differs from exact source pin")
    manifest = json.loads(pin_bytes)
    _need(manifest.get("schema") == "hepta.ppocr6.android-runtime-package.v1"
          and manifest.get("passed") is True
          and manifest.get("paths_are_relative_to_package_root") is True,
          "unqualified package manifest")
    for field in ("manifest_changes", "new_android_components", "new_permissions"):
        _need(manifest.get(field) == [], "OCR package must not add Android components or permissions")
    _need(manifest.get("original_hepta_native29_modified") is False,
          "OCR package must preserve the existing inference runtime")
    _need(manifest.get("phone_operations") == 0,
          "build package must not claim phone execution")

    inventory = []
    jars, class_names, libraries, resources = [], set(), {}, {}
    java_rows = manifest.get("java_jars")
    _need(type(java_rows) is list and len(java_rows) == 5
          and {row.get("path") for row in java_rows} == JARS,
          "exact five Java runtime artifacts are required")
    for row in java_rows:
        path, data, item = _read(runtime_root, row["path"], row)
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            names = archive.namelist()
            _need(len(names) == len(set(names)), "duplicate JAR entry")
            classes = [name for name in names if name.endswith(".class")]
            # Preserve complete JAR bytes for D8. The reviewed inventory excludes
            # multi-release metadata entries, which are retained in the archive.
            program_classes = [name for name in classes
                               if not name.startswith("META-INF/versions/")]
            _need(type(row.get("class_count")) is int
                  and len(program_classes) == row["class_count"],
                  "JAR program class inventory differs: " + row["path"])
            for name in program_classes:
                _relative(name)
                _need(not name.startswith("android/"), "compile-only framework class entered OCR runtime")
                # Java 9 module descriptors are archive metadata, not application classes.
                if name.startswith("META-INF/") or name == "module-info.class":
                    continue
                _need(name not in class_names, "duplicate Java program class: " + name)
                class_names.add(name)
        item["class_count"] = row["class_count"]
        inventory.append(item)
        jars.append(path)
    _need({"org/trillionnium/hepta/ocr/PpOcrTinyBridge.class",
           "ai/onnxruntime/OrtEnvironment.class",
           "org/opencv/core/Mat.class"} <= class_names,
          "actual OCR bridge, ONNX Runtime and OpenCV classes are required")

    for field, expected in (("assets", ASSETS), ("java_resources", JAVA_RESOURCES)):
        rows = manifest.get(field)
        _need(type(rows) is list and len(rows) == len(expected)
              and {row.get("apk_path") for row in rows} == expected,
              "exact " + field + " membership is required")
        for row in rows:
            apk_path = row["apk_path"]
            _relative(apk_path)
            _need(apk_path not in resources, "duplicate APK resource")
            if field == "assets":
                _need(row["path"] == apk_path and row["sha256"] == MODEL_SHA[apk_path],
                      "OCR model or complete dictionary differs")
            path, _, item = _read(runtime_root, row["path"], row)
            item["apk_path"] = apk_path
            inventory.append(item)
            resources[apk_path] = dict(item, source_path=path)

    native_rows = manifest.get("native_libraries")
    _need(type(native_rows) is list and len(native_rows) == 3
          and {PurePosixPath(row.get("apk_name", "")).name for row in native_rows} == NATIVE,
          "exact three independent OCR native libraries are required")
    for row in native_rows:
        name = PurePosixPath(row["apk_name"]).name
        _need(row["apk_name"] == "lib/arm64-v8a/" + name
              and row["path"] == "native/arm64-v8a/" + name,
              "unexpected native member path")
        path, data, item = _read(runtime_root, row["path"], row)
        needed = row.get("needed")
        _need(type(needed) is list and needed and len(needed) == len(set(needed))
              and all(type(name) is str for name in needed)
              and not any("c++" in name or "stdc++" in name for name in needed),
              "OCR may not introduce a second C++ runtime")
        item.update(apk_name=row["apk_name"], needed=needed,
                    load_segments=_elf_load_segments(data))
        inventory.append(item)
        libraries[name] = dict(item, path=path,
                               provenance="pinned_ppocr6_sync_runtime_and_static_opencv453")

    tools = manifest.get("build_tools")
    _need(type(tools) is dict and type(tools.get("d8_jar")) is dict,
          "the Kotlin 2.1 compatible D8 build tool must be pinned")
    d8_row = tools["d8_jar"]
    d8_path, d8_data, d8_ref = _read(runtime_root, d8_row["path"], d8_row)
    with zipfile.ZipFile(io.BytesIO(d8_data)) as archive:
        _need("com/android/tools/r8/D8.class" in archive.namelist(),
              "pinned build tool does not contain the D8 compiler")
    inventory.append(d8_ref)

    receipt = {
        "schema": "hepta.calendar-ocr.verified-package.v1",
        "manifest": manifest_ref,
        "source_pin_sha256": pin["sha256"],
        "files": sorted(inventory, key=lambda row: row["path"]),
        "java_runtime_jars": 5,
        "java_program_class_count_excluding_module_descriptors": len(class_names),
        "ocr_assets": 3,
        "java_resources": 7,
        "native_libraries": 3,
        "all_native_load_segments_16k": True,
        "additional_cpp_runtime": False,
        "android_components_added": [],
        "permissions_added": [],
        "phone_ocr_executed": False,
    }
    return {"java_jars": jars, "d8_jar": d8_path, "libraries": libraries,
            "resources": resources, "receipt": receipt}
