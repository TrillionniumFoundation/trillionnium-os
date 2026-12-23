# Validation scope for 533

## Source and build

The public source verifier checks 634 text files, including all 508 production
Java files, against exact hashes. It also checks the manifest version and
absence of an INTERNET permission. The expected inventory contains every
one of the 2,288 classes from the actual owner JAR. The explicit-input builder
requires class, primary DEX, resource and external runtime equality.

The owner JAR is 6,688,219 bytes with SHA-256
`99febd2228b07d6463ff4c4bad3aa48b03e8d62de515b0231e695545988c932e`.
The 60 native libraries and dependency DEX preserve their existing bytes.
There are three changed source files relative to direct parent 532 and five
relative to public/installed predecessor 531, including the manifest.
No source file is added or removed.

[PUBLIC-BUILD-RESULT.json](PUBLIC-BUILD-RESULT.json) records that a separate
public 533 rebuild has not been run. It is not a failed build or a relabeled
older result. [BUILD.md](BUILD.md) gives the recipe for authorized inputs.
The successful public 529 rebuild is retained in Git history.

## Actual complete-533-JAR HOST executions

Each group below binds the actual complete 533 JAR, original command exits and
CodeSource checks. No production-class overlay substitutes for this JAR.

| Area | Actual 533 HOST result |
| --- | --- |
| Action decisions | 38 cases, 91 checks |
| Product search | 67 cases, 273 checks |
| Calculator/flight comparison | 774 inputs, 791 checks |
| Gemma adapter | 27 cases, 262 checks; matching consumer 21 cases, 53 checks |
| Main/model UI and verified notes | Main 47/174 and Note 41/63; original 11-file note replay retained |
| Closed note-owner scope | 126 cases across the original 44, new 60, policy 14 and plan-negative 8 groups; 3,432 reported checks |
| Matching note consumer | 104 cases, 570 checks: original 44/150 and new 60/420, including literal mutation checks |
| Returned calendar child | 58 cases, 218 checks |
| Sealed calendar grant | 12 cases, 82 checks |
| Calendar opening and flight | Opening 20/225 plus Flight 30/139; matching flight pairs retained |
| Calendar toast reobservation | 35 cases, 424 checks |

The four calendar groups total 155 cases and 1,088 checks. These counts are not
phone task counts. Counts of inputs, assertions, Java executions and consumer
pairs are kept distinct.

The opening HOST fixture initially omitted receipt schema/window/task/ownership
fields required by the production validator. Its isolated fixture port now
supplies those fields from the same fixture's graph and retained target, as the
original device receipt does. The production validator and original assertions
did not change. That original failed wrapper record remains retained.
Other preparation and aggregation failures also remain in private provenance;
they are not counted as successful executions.

## Explicitly inherited evidence

The existing 531 qualification was replayed as a HOST pin/gate check. Its Java
suites were not rerun. The 24 functional controller sources and loader results,
single-AX producer/protocol/reader groups, processless-retained cleanup group,
and Xiaomi read-only diagnostic replay remain labeled with their original 531
execution version. Their reviewed source/class relationships support the
inheritance; this publication does not relabel them as 533 executions.

All 41 Mini class members and the existing receipt helper are byte-identical.
The calculator helper was compiled against the actual 533 JAR and retains its
original bytes. Nineteen of its 21 producer classes are unchanged; the two
action-decision classes changed and are covered by the actual 533 groups above.
No claim is made that all 21 producer classes are unchanged.

## Signature status

The separate owner 533 APK passed the original seven-command standard signing
flow, with the original certificate, no INTERNET permission and unchanged
product payload. The signed artifact is 71,945,315 bytes with SHA-256
`7b102d3d9b5bd126ee74d030400918e5205a65c175efa5facc55d959e18735f2`.

This projection reads the retained successful signing result. It does not
re-sign or rerun signing commands. The public build entry remains unsigned,
and this signature does not establish phone business acceptance.

## Device observations and remaining acceptance

Version 533 phone business acceptance is pending. The source and HOST work
reported here do not execute a phone task or model. Actual installation and
model comparisons must be reported against their own observed version.

A retained version 531 Qwen Q02 device observation reported:

| Measurement | Observed value |
| --- | --- |
| Time to first token | 3,264.870 ms |
| Generated tokens | 139 |
| Generation interval | 8,578.659 ms |
| Tokens divided by that interval | approximately 16.203 tokens/s |
| Backend | HTP0 selected |
| Fallback | false |
| Single AX verification | passed |
| Business/workflow completion | not passed |

This is one historical observation, not a model benchmark or 533 acceptance.
The throughput is the stated token count divided by the stated interval; it
does not include all application startup and tool time. Successful verification
of one AX field does not establish completion of the requested workflow.

The retained 531 note trial did not reach the typed note workflow, and its
calendar trial accepted child inputs before failing returned-child validation.
Those original failures motivated the two current fixes. They remain failures
of their original trials; HOST regression does not convert them into phone
successes. Earlier 525 and 530 results likewise keep their original versions.

HOST synthetic Graph, clock, process and Binder fixtures do not prove Android
execution. No new CodeQL scan, USB-unplug trial, network capture, physical-screen
concurrency trial or hardware benchmark is claimed by this source projection.
Target applications may have their own network permissions; this inference
application has no INTERNET permission. Private device records are not public.
