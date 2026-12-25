# Release 621 validation and evidence scope

621 is a complete production build based on actual release 618. It retains the VLM directory fix and both native worker artifacts, adds the qualified early owner-binding flow, and carries the full release 620 diagnostic presentation. The formal build, qualification and signature have passed. This publication has not yet received a release 621 installation or phone-business receipt. [Current checkpoint](STATUS.json)

## Complete source and payload comparison

The private production source contains 1,945 files and 561 Java sources. The public projection contains 807 text files and all 561 production Java sources. Relative to 618, eight Java files change, three Java files are added, and the Manifest version changes. There are no source removals. The complete application JAR contains 2,517 classes: 82 modified, 15 added and 2,420 unchanged against 618, with no removals.

Independent public and production builds produce the identical 7,491,440-byte application JAR. Application and dependency DEX, Manifest, resources and all 74 native members match. Public identity and a synthetic corpus intentionally differ; three private qualification assets are excluded. The public APK has no INTERNET permission and remains unsigned and uninstalled. [Exact public comparison](PUBLIC-BUILD-COMPARISON621.json)

## Tests actually executed on the complete 621 JAR

| Suite | Cases / checks | Evidence boundary |
| --- | --- | --- |
| Automatic Main selection and binding | 35 / 97 | Original compiled harness, complete 621 production JAR, asserted production CodeSource. |
| Prefill diagnostic presentation | 25 / 96 | Original compiled release 620 harness, complete 621 JAR, four production CodeSources. Presentation only. |
| Total new execution | 60 / 193 | No baseline rerun, harness recompile, production overlay, Phone operation or model execution. |

## Explicitly inherited original qualifications

| Original domain | Cases / checks | Inheritance condition |
| --- | --- | --- |
| Early binding core | 102 / 311 | Complete tested release 619 production families are byte-identical. |
| Legacy permission contract | 7 / 13 | Complete tested release 619 families are byte-identical; old reader remains separate. |
| Preselection transport and cancellation | 254 / 419 | Complete tested release 619 families are byte-identical. |
| Web producer | 71 / 244 | Complete nine-family bridge to release 619; original results retained. |
| Web consumer | 47 checks | Original release 619 consumer and complete production family bridge. |
| Notes parser / entry / suffix | 93 / 826; 71 / 124; 35 / 118 | Complete tested release 616 families are byte-identical. |
| Terminal ownership bounds | 31 cases | Complete tested release 616 families are byte-identical. |
| Configuration predicate | 10 / 31 | Complete tested release 616 families are byte-identical. |
| Native directory identity | 24 / 66 | Production authoring sources, native inputs and two bound Java families match release 618. |

Inherited counts are not added to new executions. The old release 616 start-handoff and diagnostic-request suite families changed and are retained as historical records only; their results are not blanket-inherited. The original Web consumer field `complete_web_successor_jar_tested=false` remains part of its original result. No original result is rewritten to name 621. [Qualification summary](PUBLIC-QUALIFICATION621.json)

## Early-binding contract

Before application catalogue work and model selection, the producer authenticates the real owner button and the same Run. Its target-unbound stage creates no business display, launches no target application and sends no business input. A target can be committed only once to the same authenticated stage.

The original preparation deadline remains an absolute upper bound through target commitment and RuntimeIdentity. Neither the original 15-second locator time nor the existing preparation budget is refreshed. The final target follows the original Config, permission, full owner identity, peer, Task and display checks. Stop, cancellation, EOF, expiration and abnormal termination invalidate the stage and prevent later target commitment.

The release 619 transport harness exercises actual production methods and declared HOST ports. It does not supply a live Android Binder/socket exchange, whole-session Android Start or phone cleanup receipt. The new HOST reader verifies its own strict new schema; original schema acceptance is not widened. A recorded JSON file supplies evidence, not authority.

## Native and diagnostic limits

All 74 packaged native members match actual 618, including the VLM directory comparator repair and the existing text runner with fixed-input prefill modes. No native inference was executed by the build or these new HOST tests. The five displayed modes are CPU and HTP ubatch 16, 31, 32 and default. A working result card does not establish numerical equivalence, vendor runtime correctness, accelerator utilization or successful business execution.

The retained directory regression uses real filesystem interleavings with explicitly authored owner/stat ports. Its original baseline failures and original 615/618 Sico business failures remain unchanged. [Native input closure](NATIVE-RUNTIME621.json) · [Original portable directory regression](tests/native-directory-identity/README.md)

## Phone and entry boundaries

The latest completed installation evidenced during publication preparation is 620; its controller was also published. The build parent of 621 remains 618. A separate exact source/JAR/native comparison confirms that 621 preserves the entire 620 Main family while adding the reviewed early-binding families, with all 74 native members unchanged. This does not establish a 621 installation, current idle state or business result. [Versioned installation facts](INSTALLATION620-FACTS.json)

Release 618's Sico Calculator case reached two model rounds and normal owned cleanup, but lacked actual expression entry and equals evidence; it remains a business failure. Previous successful Notes, Calculator and Stop/restart cases retain their actual release labels. Release 618 also has two verified read-only HOME initial observations and cleanup, with zero model calls or business passes. The original batch failure and later same-request FileManager capture/release remain separate; 45 candidates are unexecuted. These new concurrent facts are preserved in [the original versioned record](PHONE-HOME618-FACTS.json). [Versioned phone results](PHONE-RESULTS.md)

Generic model done may end normally and display its report, while independent goal verification remains false when the necessary observations are absent. Initial-page reading, inference completion, installation and cleanup do not substitute for a business pass.

Ordinary Main on an owned virtual display supports the reviewed General entry. Native Ctrip's permission locator still has a distinct role restriction: the current native virtual-display fixture uses BackgroundControl, and does not establish the ordinary Main virtual-display native chain. Physical USB disconnection, lock-screen/reboot recovery, unrestricted human concurrency, arbitrary-app coverage, real orders, sustained power and numerical comparisons require separate evidence.
