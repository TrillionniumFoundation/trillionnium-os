# Release 618 validation and evidence scope

Release 618 completed a normal upgrade from actual release 616, and the ordinary controller, supervisor and separate Web entry are published against that installation. The source parent is also 616. The original signing checkpoint recorded 615 as its then-installed predecessor; that historical record is preserved separately from the actual 616 → 618 installation. [Installation facts](INSTALLATION618-FACTS.json)

## Source and complete builds

The production source contains 1,942 files and 558 Java files. The public projection contains 804 text files and every production Java file. Independent builds produce all 2,502 classes and the same 7,444,885-byte application JAR.

The 618 source change is the directory identity comparator plus its bound native artifact and build/version metadata. There is no changed Java execution logic relative to 616. VlmPins and the adapter class carrying its inlined constants change; the remaining 2,500 class members are identical, with no additions or removals. All 74 packaged native members are accounted for: 73 match 616 and one VLM worker is replaced. The newer text worker from 616 remains intact. [Public comparison](PUBLIC-BUILD-COMPARISON618.json)

The public build performs eight commands, all with exit code zero. javac retains 329 bytes of warning output. The complete JAR, both DEX files, Manifest, resources and all native members match the production build. Public build identity and a 1,060-byte synthetic corpus intentionally differ, and three private qualification assets are excluded. The resulting public APK was not signed or installed.

## Directory regression against production C functions

| Execution | Cases / checks | Result and scope |
| --- | --- | --- |
| Original helper baseline | 24 / 66 | Reproduced three benign directory-metadata interleavings as refusals while checking security controls. |
| Corrected helper | 24 / 66 | Accepts those three real filesystem interleavings; rejects inode, mode, owner, symlink and regular-file changes. |
| Public portable helper | 24 / 66 | Compiles the actual public production functions with the same declared HOST fixture. The old baseline is not rerun. |

A link-time fstat hook schedules real mkdir, same-value chmod and file creation between the held and named directory snapshots. The owner mismatch uses an explicitly authored getuid port; six comparator controls use authored security-stat fields. The tests are not Android model executions. [Portable result](tests/native-directory-identity/RESULT.json)

The comparator retains both directory-type checks, device/inode, full mode, UID and GID. Canonical paths, O_NOFOLLOW, owner/0700 requirements, close-error handling and the resident session's original identity checks remain. Regular-file same_stat, input hash/readback, output-parent validation and Java live-worker/request-ownership gates are unchanged.

The real 615 stderr identifies a private-directory rejection but not the particular directory or changed stat field. Its original failed Calculator result is preserved. A successful HOST reproduction and fix do not supply a new phone-business result.

## Native build and inherited qualifications

The corrected VLM runner was compiled with the pinned Android toolchain and SDK inputs, then included in the complete signed APK. SDK C++ closure and ELF checks passed. HOST linking does not establish live vendor OpenCL namespace behavior, accelerator utilization or successful repeated Android calls.

Release 616's 331 cases / 1,587 counted checks are retained through exact class evidence and are not counted as new executions. Unchanged Notes, history, receiver, menu, Web and text-diagnostic qualifications keep their original scope. The original budget failure is not converted into a pass by inheritance. [Qualification record](PUBLIC-QUALIFICATION618.json)

## Actual installation and controller publication

The normal upgrade independently rechecked the installed predecessor, seven fixed runtime alternatives, selected model files, complete archives and idle admission. Actual installation retained 73 native members and replaced the pinned VLM member. The two optional Sico files were both present and preserved by full size/hash/stat comparison. Model availability is separate from business success.

All three archive snapshots matched across seven roots, with 38,075 files and 4,399 directories. Fifteen recorded preservation conditions passed. Installation issued no business or physical-screen input. The original installation result and signing result are referenced by digest in [installation facts](INSTALLATION618-FACTS.json); no device identity is published.

C/U publication uses 29 sources and 23 dependencies. The 18 original loaders, actual Mini installation binding and one Web loader passed the original HOST publication path. The Mini fixed-artifact history remains 615 → 618 with 72 retained/two replaced members; the actual installation predecessor is separately 616 with 73 retained/one replaced member. Fresh runtime admission binds the actual 618 installation.

The paired Notes reader preserves raw CR/LF values. The 616 pre-admission failure reader requires the real new outcome and does not reclassify an old missing outcome as no Run, clean or retryable. Web pagination retains the reviewed 16-step bound, fresh observation, progress/cycle and ownership checks. No new phone case is inferred from these HOST checks.

## Completion and remaining device evidence

A normal model done may end a generic task and display its report after cleanup. Without independent evidence for a specialized goal, goal_verified remains false. Notes, Calculator, Flight, Product and specific reading contracts require their actual target observations and accepted actions.

One actual 618 Sico Calculator task completed two successive model rounds. The first accepted action only cleared the calculator; the second returned an answer and ended with reported completion false. No digit/arithmetic key or equals evidence established the requested expression, so the business result remains FAIL. Original task/resource records report normal model exit 0 with a valid receipt, broker exit 0 and owned-resource absence; the outer helper was subsequently released. Independent native-request timing and raw-output review remain pending at this checkpoint. No missing performance numbers are supplied. [Sanitized case facts](PHONE-CALCULATOR618-SICO-FACTS.json)

The actual 618 business results are maintained in [PHONE-RESULTS.md](PHONE-RESULTS.md). Installation, a saved model, a successful inference, an initial page or cleanup alone cannot fill a missing business result. USB disconnection, lock-screen/reboot continuation, unrestricted human concurrency, matched GPU comparison, sustained power/temperature and arbitrary-app coverage remain separate measurements.
