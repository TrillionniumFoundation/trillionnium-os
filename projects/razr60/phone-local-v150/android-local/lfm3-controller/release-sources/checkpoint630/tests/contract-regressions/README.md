# Synthetic contract regressions

The four inherited Java sources use authored inputs and the complete application JAR. No production class overlay or private phone fixture is included.

- PublicProductIdentityTest covers the narrow discard-eligibility identity helper: protected ancestors, missing or duplicate handles, and old-handle reassignment. It does not replace the full HOME or final live input checks.
- PublicSingleAxProtocolTest covers exact canonical GBNF and LiteRT values, immutable choice sets, strict post-parse selection, and preserved wait/failure behavior.
- PublicMiniGrammarTest exports eight grammar domains and checks exact note literals, escaping, bounds and fenced-output refusal. Its serializer-only metadata objects never enter live Request factories. Long cases do not claim admission under the separate owner-byte limit.
- InitialFocusHostTest is the original authored-clock test source and checks ownership, ambiguity, cancellation and the original four-second deadline.

Compile the four inherited sources with Java 17 --release 8, -proc:none, -implicit:none and an empty -sourcepath, against the complete public compiled-app.jar followed by the pinned compiler dependencies in EXTERNAL-INPUTS.json order. Write test classes to a fresh external directory.

Run these package-qualified main classes with that test directory first on the classpath:

1. org.trillionnium.hepta.local.PublicProductIdentityTest: arguments = complete JAR path.
2. org.trillionnium.hepta.local.PublicSingleAxProtocolTest: arguments = complete JAR path, new result JSON path.
3. org.trillionnium.hepta.local.PublicMiniGrammarTest: arguments = complete JAR path, nonexistent grammar-output directory.
4. org.trillionnium.hepta.local.InitialFocusHostTest: arguments = candidate, new result JSON path, complete JAR path, the same complete JAR path.

These serialization tests use the declared JSON compiler dependency. The platform's different slash escaping is covered by the separately pinned AOSP pairing in the formal qualification. No native or phone execution is claimed.

## Added in 544

PublicCalendarDateOnlyV2Test uses a newly authored 19-node calendar tree and synthetic OCR boxes derived from the production contract. It retains the date-only v2 positive and rejection conditions from the qualified harness; it does not read any original AX, raw OCR, screenshot or task file. It checks the historical price/date-only contracts separately and checks that a changed reading cannot reuse an earlier panel data proof.

PublicTaskPresentationTest preserves the qualified task-view checks with fixed synthetic task IDs and an authored instruction. It does not claim to render or interact with Android. No original device task ID is distributed.

Compile these two sources using Java 17 --release 17 and the same complete-JAR/dependency classpath. Run org.trillionnium.hepta.local.PublicCalendarDateOnlyV2Test with the complete JAR and a fresh output JSON path; run org.trillionnium.hepta.local.PublicTaskPresentationTest with the complete JAR. Both production origins must be the complete JAR, with no production overlay.

## Version scope in public 545

All six source files above are preserved byte-for-byte from public544. This export has not rerun them and does not relabel their historical results as 545 execution. In particular, PublicCalendarDateOnlyV2Test belongs to the 544 field dialect; use its original 544 JAR to reproduce that historical result. The 545 paired reading keeps a distinct current nullable-auxiliary contract. Its actual complete-JAR legacy/current/date/flight qualification is summarized in HOST-QUALIFICATION545.json. Private original phone fixtures remain excluded, and no old expectation was edited to manufacture a new pass.

## New 546 owner parser contracts

Three additional authored HOST sources are included: `ProductPreviewOwnerHost.java`, `Product546SixPlanHost.java` and `NoteNavigation544Host.java`. The last name reflects its original development case; it executes against the complete 546 JAR and the explicit 546 owner case file here. The input contains authored instructions, not a captured phone session.

Run `run_owner_parsers.py` as shown in BUILD.md. Expected focused results are Product 66 cases / 434 checks, Notes 50 cases / 251 checks, and six exact owner parser cases. Product/Notes negative cases cover changed restrictions, extra actions, whole-input matching, literal spans, quoted command text as data, Unicode/length limits, malformed model proposals and unavailable live authority. The flight case uses its actual GeneralAppFlightResult.Spec; a null optional NativeAppGoal does not mean the General flight request is invalid.

The six older Java test sources above are preserved unchanged and are not rerun just for this export. Their historical counts remain historical. The new checks perform no model inference, phone calls, inputs, signing, installation or business completion verification.


## 549 reproduction binding

All nine existing Java harnesses and OWNER-PARSER-CASES546.json are retained byte-for-byte. run_owner_parsers549.py binds the actual 549 complete JAR and leaves the three harnesses, six authored owners, class-origin checks and no-shadow rule unchanged. The older runner and reports retain their historical scope.

The actual 549 JAR passed Notes 50 cases / 251 checks, Product owner 66 / 434, all six owner parser cases, and Flight loading 58 / 249, plus Product reader 290 / 418 and Flight reader 24 cases. Original accepted receipts are summarized separately; the export does not repeat unrelated suites. Flight authored readiness/custody fixtures are not phone business evidence. No model call, phone input or installation is performed by this projection.
