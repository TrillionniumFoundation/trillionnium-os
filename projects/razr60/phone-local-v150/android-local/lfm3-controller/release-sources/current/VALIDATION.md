# Validation scope — 624

The production APK was built from 1993 source files, including 565 Java files, and contains 2534 application classes. All tests listed as full-JAR executions used the actual complete 624 JAR, with no production-class overlay.

## Formal production-JAR qualification

| Group | Actual cases | Counted assertions | Scope |
| --- | ---: | ---: | --- |
| Existing runtime, permission, preselection, Sico, automatic-start and diagnostic presentation suites | 481 | 1186 | Nine original harness invocations; the feedback tests include 15 groups without an assertion counter |
| Moto request, receipt and workflow suites | 390 | 958 | Three original harness invocations; Android/framework ports are HOST fixtures |
| Existing Notes parser | 93 | 826 | Original compiled harness, complete 624 JAR |
| **Total** | **964** | **2970** | **13 invocations; no inherited tests counted again** |

The nine-suite group includes permission-pair 27/73, preselection 363/743, Sico 16/177, automatic-start 35/97 and diagnostic-presentation 25/96. The feedback groups have no assertion total and are not assigned an invented one. [PUBLIC-QUALIFICATION624.json](PUBLIC-QUALIFICATION624.json) binds the original aggregate and its component results.

## Separate HOST and native evidence

| Evidence | Result | What it establishes |
| --- | --- | --- |
| Moto paired HOST reader | 260 cases / 336 assertions | Current producer output accepted; identity, origin, value and cleanup counterexamples rejected |
| Mini native40 input domain | 27 HOST cases | Exact 73-retained / one-replaced native domain, preserving the older domains |
| Web producer, complete 624 JAR | 71 cases / 244 assertions | The three original producer harnesses on the new complete JAR |
| Web consumer | 47 cases | Original paired consumer against the complete 624 JAR |
| Calculator proof | One original successful 623 payload replay plus six negative cases | Four production CodeSource checks point to the complete 624 JAR; Math's six changed classes are not claimed byte-identical |
| Independent public build | Eight commands, all exit 0 | Complete JAR, 2534 classes, DEX, manifest/resources and all fixed native inputs match |
| Native text runner rebuild | Passed original Android ARM build | Exact two-limit source change and fixed worker; no Phone model inference in this build |

Mini's 51 and Xiaomi's 27 producer classes are byte-identical to their qualified parent. The source freeze and controller publication retain 31 source files, 23 direct runtime dependencies, 34 frozen files, 20 ordinary loaders plus the separate Mini and Web loaders. These counts describe HOST publication, not phone business acceptance.

## Actual installation and phone boundary

The single successful normal upgrade from 623 to signed 624 has a completed installation receipt and a sealed full preservation verification. The original event includes nine identity streams, 3028 history commands, 156 census commands, six archive streams, six optional-model streams and seven runtime contracts. The published controller consumes that sealed evidence without repeating the installation or its full event reader.

[INSTALLATION624-FACTS.json](INSTALLATION624-FACTS.json) and [CONTROLLER624-FACTS.json](CONTROLLER624-FACTS.json) expose safe summaries. Raw device paths, serials, UIDs, private logs, model contents and signing secrets are excluded.

**624 Moto save/reopen, arbitrary-App execution and other phone business acceptance remain pending.** The original 623 calculator success and native flight failure remain separate historical records. HOST fixture success, a successful installation, a loader check or a single accessible-page read cannot replace a completed business result with cleanup and release evidence.
