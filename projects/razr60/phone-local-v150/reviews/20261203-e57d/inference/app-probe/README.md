# Ordinary-App NPU comparison probe

This is an independent diagnostic package, `org.trillionnium.hepta.inferenceprobe`,
not the Hepta assistant. It declares no Activity and no Internet permission.
Its platform instrumentation entry starts one unchanged native inference process
from an observed ordinary `untrusted_app` domain. The fixture contains a synthetic
calculator screen; no tool or phone action is dispatched.

Version 4 has two closed initialization recipes. `production` is the default and
reproduces the NPU loader assignments in the pinned Hepta `LocalModelEngine`.
`isolated_v79` retains the earlier diagnostic's four device-local, verified driver
copies and explicit v79 selection. The successful version-4 device trial used
`production`; no isolated replay was necessary. Vendor binaries and model weights
are not distributed in this directory.

The process observer binds the public held `Process` object to its exact live
PID, parent, UID, executable, start time and SELinux context. A missing process
read is accepted only at the bounded monitor's explicit read sites, for the
same bound PID, with ENOENT/ESRCH, after the held child exits naturally. Identity
mismatches, malformed reads, permission failures, cancellation and other IO errors
remain failures. Termination uses only the held process object.

The first version-4 host build exposed a non-public Android SDK field and failed
before an APK was produced. The reviewed r2 sources use the public `errno` field
and an explicit internal operation enum. All five complete Java sources compiled
against the actual Android API34 SDK. The PID parser regression passed 44
assertions; initialization and exit-race regression passed 55 groups and 127
assertions. The two small Android classes under `tests/ports` are explicit JVM test
ports; the real APK compilation used the Android SDK, not those ports.

The installed diagnostic APK SHA256 was
`6a6a286d983c459c68008065a3eb4409bc969cf07edec3ce9562f5127882d387`.
All 32 native payloads were verified byte-for-byte against the original measured
Hepta payloads. The model was the separately held LFM3 1.7B QAD Q4_0 file.

See `../ordinary-app-npu-audit.json` for the device result and preserved earlier
failures. The version-4 trial passed native generation, normal process exit,
strict JSON, independent GBNF recognition and expected tool selection. Actual
HTP0/v79 buffers and all 25 offloaded layers were observed. This does not qualify
the real Hepta controller, VLM path, app ownership, tool dispatch or business
outcome; those require the normal owned-display acceptance flow.

The host executor is bound to the recorded device, exact APK identities and the
pre-existing operation mutex. It is a reviewable record of this experiment, not
an unrestricted installer or a generic remote-control interface.
