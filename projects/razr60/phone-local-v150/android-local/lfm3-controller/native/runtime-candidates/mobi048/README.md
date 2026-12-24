# Mobi 0.4.8 runtime acquisition

The repository distributes this integration's Java source, a native hash manifest, the original upstream notices and a host-only pack reproducer. **The eleven runtime libraries and the upstream APK are not included.** No model weights are fetched or generated.

## Exact upstream input

- Release: [MobiInfer Android v0.4.8](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.4.8).
- APK: [MobiInfer-Android-v0.4.8.apk](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/download/v0.4.8/MobiInfer-Android-v0.4.8.apk), **34,082,829 bytes**.
- APK SHA-256: `e55ab1b614780ae337de5de4c4c898042f9f351d913b17647e4025557c3642a5`.
- Source commit: [a48fdd02e25ef9502e61c5b77e1da8f2febbded9](https://github.com/IPADS-SAI/Mobiinfer-Android/tree/a48fdd02e25ef9502e61c5b77e1da8f2febbded9).
- The debug APK is a different artifact and is not accepted by this reproducer.

Obtain the release APK separately, verify its size and hash, and choose a new build-output directory. With Python 3 and GNU `readelf` available, run:

```sh
python3 build_runtime_pack.py \
  --apk /path/to/MobiInfer-Android-v0.4.8.apk \
  --out /path/to/new-runtime-pack \
  --readelf /usr/bin/readelf
```

The tool performs no network request, ADB call, installation or model inference. The input APK is read-only. The output directory must not exist.

## What is reproduced

The reproducer extracts the eleven selected ARM64/v79 libraries from the pinned APK. It applies the same-length standalone library-name changes used by the qualified pack. It preserves instruction sections and complete dynamic-symbol output, verifies each SONAME and the closed dependency set, and checks every resulting size/hash against `integration-pins.json`.

The complete resulting `PACK.json` must have SHA-256:

```text
34952df0c904e56678725179cd6678b4249386f52acf285b191b910661a97aca
```

The output includes original extracted ELF files for comparison, the transformed libraries under `lib/arm64-v8a/`, dynamic-symbol/dependency evidence and `PACK.json`. Keep generated binaries and reports outside the text source publication.

Renaming the libraries does **not** namespace generic ggml/llama symbols. This runtime must execute in the dedicated worker defined by the integration; it must not be loaded alongside another engine in the same process.

## Packaging and notices

Every `native_libraries` entry in `integration-pins.json` specifies its required size, SHA-256 and APK destination. Packaging must include all eleven exact files together. The manifest also gives the eight notice paths, hashes and upstream Git blob IDs. Their unmodified texts are included under `assets/mobi048-notices/`:

- The upstream root `LICENSE` and `THIRD_PARTY_NOTICES.md`.
- `Android-App/LICENSE`.
- The curl, httplib, jsonhpp, linenoise and llama.cpp notices.

The original version-137 build helpers are retained. This increment adds a pack reproducer, not an automatic replacement for the existing APK assembly flow. A runtime-enabled build still needs explicit packaging of the pinned libraries and notices, the current Java/dex output and an authorized signing configuration. No signing material is supplied.

The manifest's `java_sources` list is the historical version-138 integration snapshot. It intentionally retains that provenance; current Java hashes come from the later checkpoint source/qualification manifest. Native and notice hashes in the manifest remain the required pack identities.

Host byte reproduction establishes the distribution inputs. It does not establish NPU execution, model compatibility or completed phone tasks; the current observed device limits are documented in [qualification-current145.md](../../../docs/qualification-current145.md).
