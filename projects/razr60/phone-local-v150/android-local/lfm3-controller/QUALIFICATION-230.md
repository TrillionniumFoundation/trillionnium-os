# Hepta 230: qualification and device evidence

This record separates four facts: complete 230 compilation, prior HOST
qualifications linked by class identity, the public rebuild, and actual
229 phone results. At this checkpoint, 230 is signed but not installed.
No 230 business task has run or passed.

## Complete source and build

The actual source manifest contains 1,513 members and 379 production
Java files, SHA-256
7a719647e54279bfa75e598aefb48015392deedbd587df65128b2a22c031ae0f.
The public source projection contains 1,498 of those members with their
original bytes. Four private historical inputs and eleven external
Mobiinfer binaries remain excluded.

The complete build result is 65,227 bytes, SHA-256
d001ae2922ae08d570cbef3c063e2cde6ffeb47e3ced2d62a95d3d5fc26aedab.
It records nine successful compile/DEX/resource/package commands and
1,712 class members, with full_java_compilation=true and
host_regression_executed=false. It did not rebuild the 44 native
libraries or dependency DEX.

## Prior HOST qualifications and exact class comparison

The following original qualifications ran before final integration:

| Scope | Original evidence | Relation to actual 230 |
|---|---|---|
| General text contract | 32 Java cases / 90 assertions, plus 16 native grammar checks | Five production class families, 33 members, byte-identical in the final JAR. |
| EOF and output-drain diagnostics | 21 Java cases / 164 assertions | Two production class families, 18 members, byte-identical in the final JAR. |
| Diagnostic-file collector boundaries | 22 HOST cases / 55 assertions | HOST collector qualification only; no claim that this collector is a packaged Android class. |

The text qualification result is 47,442 bytes, SHA-256
7fb88d578733731a73727b90c55aba64c91ac1de8ea94d99fd017177a928b33d.
The diagnostic/collector qualification summary is 9,969 bytes, SHA-256
2439036963d091da8594d8830f1a284d041c01f6c4307fd32ca263ff8479cc92.

The final source/class comparison is 14,798 bytes, SHA-256
c20d4cb7f4281c4d5fddc54533e75dd65e1246039d54df4cd56eab5d38d33143.
It confirms all seven source files match their qualified inputs, the
51 family members match their respective qualified JARs, and the other
1,661 class members remain byte-identical to actual 229.

This comparison did not rerun the suites or alter the complete build's
host_regression_executed=false field. Android I/O collaborators were
substituted in the HOST tests; these are not phone runtime observations.
Private test inputs and device fixtures are not in this public projection,
so no public reproduction of those private suites is claimed.

[HOST230-QUALIFICATION-SUMMARY.json](provenance/HOST230-QUALIFICATION-SUMMARY.json)
contains the restricted original hashes, counts and class-family mapping.

## Public rebuild

The ten-command public build has actually passed. Its ten commands recompile all public production
Java, regenerate DEX, assemble resources and validate pinned inputs.
All class members and primary DEX equal actual 230. Every APK member
equals actual 230 except the truthfully different public build-identity
asset. No private test suite, native compilation, signing, installation,
phone operation or model inference is performed.

The exact public result is
[PUBLIC230-BUILD-RESULT.json](provenance/PUBLIC230-BUILD-RESULT.json),
SHA-256 928b336461b0f3cc90f5252412f0538ce8786cbf124cb759a04d32ffe0f4b4e6.

The public unsigned APK is 47842329 bytes, SHA-256
9593b82849ece30b396d89813417bcd7bea4fafc466706d471759d29ce36976e. Its different complete-file identity must not be
confused with the separately signed artifact.

## Separate signature

The actual separately signed 230 APK is 47,990,190 bytes, SHA-256
7210c066b310d562ed328c61e6ed4d7f0335b7721e6474b40d95ed54f6240ba0.
The single-signature receipt is 17,186 bytes, SHA-256
d8814e81047ad2f429e9ce419c7fea1f19695ff5cdee265a4499c25c10d71507.
The certificate SHA-256 is
202d00f853589c753069189086e0c76cb308d11745c33e70200985e4de3129d5.

Signature and qualified unsigned payload equality were verified. No
private key, password, signing wrapper or credential source is published.
Signing is not installation or runtime acceptance.

## Actual 229 device evidence

The previously published 229 recovery/import summary remains historical.
Normal recovery of the earlier pending task completed with an App cleanup
receipt, new-idle acknowledgement and release. A separate observation
passed two read-only waves / 54 reads. Normal LFM3 import and settings
then completed.

The cold-check collection is 1,840 bytes, SHA-256
164a0bdfa71b83d72ad0665c3e60777f9874c0fb9f12a388fe5804a320041249.
Its normal release result is 1,289 bytes, SHA-256
713fc935d5b8cfb4c31067c635825fd11f5b5dd2eaf747f43ff3c0ee20d67dac.
The check used 39 prompt tokens and generated one token. Its timing is
a single cold sample, not a steady-state throughput benchmark. The runtime
reported HTP0 routing; the original receipt explicitly records independent
hardware-execution verification as false.

Later 229 checks established a local NPU cold response of “42” and one
LFM3 HTP0 selector request choosing Calculator from 18 candidates.
The selector evidence includes 2,440 input tokens and 103 output tokens,
and its model worker completed. These facts concern the selector and
cold check only.

The retained route result is 3,676 bytes, SHA-256
d0d0730cf592b6032e75888f11b2264100ed6c02196dafec1764adde4aef280c.
The business result is 3,141 bytes, SHA-256
712a50da9d27d6a791f82206f2ed5634a32be2ffcdfd3bf779f79c7866db9f71.

The ensuing business create exchange failed with early EOF before any
App observation, tool action or App-model round. App cleanup remained
unknown even though model-worker cleanup was established. The subsequent
General recovery failed with RECOVERY_BROKER_OR_CREATOR_STILL_VISIBLE.
This independent recovery error is not proof of the cause of create EOF.
No Calculator in-App answer or full business success is recorded.

## Remaining acceptance work and privacy

230 still needs actual installation, runtime diagnostics, normal cleanup
or recovery, and independent App-goal evidence. Flight/date/fare queries,
shopping prices, saved and reopened notes, and all-app operation remain
unproven. No full target is marked successful by this publication.

The restricted
[RELEASE230-STATUS-SUMMARY.json](provenance/RELEASE230-STATUS-SUMMARY.json)
includes only reviewed status and original-record hashes. Device paths,
identifiers, detailed process/file metadata, raw screenshots and model
weights remain outside Git. Historical failure records are preserved
privately and are not rewritten as successful results.
