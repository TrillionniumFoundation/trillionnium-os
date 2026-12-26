# Rebuilding public source 630

The public projection contains 856 text files and all 567 production Java sources. Its independent eight-command build reproduces the full qualified JAR:

```text
bytes: 7556905
sha256: 8559f8e8c6fc1fbeb5a87d5fbfc2feb01ea80b463cacc2b15fdd01c92839c9f1
classes: 2537
```

[Original build](PUBLIC-BUILD-RESULT630.json) · [Payload comparison](PUBLIC-BUILD-COMPARISON630.json) · [Source projection](SOURCE-PROJECTION630.json)

Only three Java leaves and the Manifest change from complete 629. No source/class is added or removed; 2,534 classes remain identical.

## Exact offline inputs

Use `CONFIG.example.json` with the exact Java/Javac installation, D8, AAPT2, zipalign, compiler dependencies, zipalign runtime library and 96 runtime members in `EXTERNAL-INPUTS.json`. Every size/SHA must match. Retain the complete JDK. The builder does not download dependencies or models.

```sh
python3 -I -B build/verify_public_source.py --root .
python3 -I -B build/build_public.py --config /absolute/path/build-config.json --runtime-root /absolute/path/offline-runtime --out /absolute/path/fresh-output
```

Use a new output outside this source tree. All eight original commands passed. The original rebuild used its recorded verifier; this repository retains the later peer-627 compatibility branch without claiming it was used by that original build.

## Native and APK boundaries

All 74 native members remain identical to 629: 70 library entries and four LiteRT asset libraries. Native code was not rebuilt or executed. The public624 offline-runtime closure remains an actual build dependency.

The public unsigned APK is 80,261,936 bytes, SHA-256 `9687d924adfed0f2cd4ce973305407afc8ccf235c4d44f80e19365889fcf2673`. Its 99 common payloads match; identity and synthetic corpus deliberately differ; three private assets are excluded. It was neither signed nor installed. [Boundary](PUBLIC-SOURCE-BOUNDARY.json)

The separate owner signing chain passed. The owner APK is 80,539,895 bytes, SHA-256 `e00f117beaae33dcac2a35b5c47867ddd379d53b195426bd369cc7e21a17d290`. Source, build-time installed parent and actual upgrade predecessor were 629. Normal installation and C/U publication then passed, preserving 40,433 files/4,582 directories and all eight runtime contracts. Later Phone identity changes do not alter this original event. [Signing evidence](../candidates/production630-prepared-r1/BUILD-SIGN-QUALIFICATION.json) · [Installation](INSTALLATION630-FACTS.json) · [Controller](CONTROLLER630-FACTS.json)

Public build, full-JAR tests, signing, installation and business are separate gates. See [Validation](VALIDATION.md), [Phone results](PHONE-RESULTS.md) and the preserved [629 build](BUILD629.md).
