# Hepta 548 source capsule

This directory contains the complete public application source for version 548, its fixed build inputs, and the separately scoped acceptance-helper source material.

The owner build has completed. On its complete application JAR, the two affected HOST groups passed 321 Java cases with 1,952 checks and 145 Python reader cases. The complete 37-group version-547 matrix remains historical evidence and is not counted as a new version-548 run. Version-548 signing completed using the existing certificate. Version-548 installation, phone workflows, model comparisons, and app-cohort acceptance remain pending.

## Changes in this version

- Flight result loading: after an accepted query, the same authorized route and date can wait and reobserve within the existing bounds while the complete flight list is loading. Calendar minimum prices never become flight results. Only explicitly hidden overlay nodes are ignored; visible or malformed overlay state still refuses.
- Product home carousel: before an input claim, an unchanged complete home page may discard a stale child when the only changes are the already identified carousel leaves. The original one-time fresh observation, target and ancestor identity checks, deadline, and later dispatch checks remain.

## Build without an old release tree

The public build uses this source directory plus one explicit offline tool, compiler-library, and runtime bundle. It does not read a parent APK, parent JAR, old qualification tree, phone record, or model weight.

```sh
python3 -I -B build/build_public.py \
  --config /path/to/offline/build-config.json \
  --runtime-root /path/to/offline/runtime \
  --out /path/to/new-output
```

The inputs include the complete JDK, the five declared tool entries, eight compiler libraries, 92 runtime members containing 71 native libraries, and the exact HOST `lib64/libc++.so` beside `zipalign`. The latter is a build-host dependency and is not an Android application library.

One independent run of this recipe has now passed using the single offline input bundle. Its original receipt is [PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json).

The recipe verifies all 2,373 application class members, the application DEX, Android resources, every runtime member, and the exact public build identity. The public identity describes only distributed source and declared assets. The three private historical qualification assets are excluded, so the public APK is not represented as byte-identical to the private signed owner APK. Signing uses the operator's own certificate and is outside this unsigned recipe.

## Phone-local use and boundaries

The ordinary application UI starts the on-phone model and privileged background broker itself. A computer or external inference service is not required for each model decision or tool action. Root access, connected accessibility, installed model files, and the target app in the work profile remain prerequisites. Work-profile login and app data are separate from the personal profile; background notes do not automatically appear in the personal-profile copy of the app.

HOST-controlled acceptance is distinct from an unplugged-USB or reboot-resumption test. Those tests have not been established here. A finite workflow succeeding also does not establish every installed app or every model as production-ready.

See `USER-GUIDE_ZH.md`, `MODELS.zh.md`, `DEPENDENCIES.zh.md`, and the version-labelled validation records for detailed usage and historical evidence. Historical results keep their original version labels.
