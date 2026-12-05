# Ctrip HOME AX history host checks

These tests exercise the actual compiled production classes for the initial Ctrip HOME AX history path. Every node, profile, window and clock used by this public suite is a synthetic test fixture. No phone dump, private census, screenshot, account state or device access is required.

The production change adds a distinct historical HOME capture kind. Its immutable receipt must preserve both complete original censuses, recompute the existing HOME classifier and retain the original task, window, profile and deadline. If classified sampling was used, its original A/B pair must remain attached and B must equal the later B/C seal's first census. Publication permits only explicitly recorded content events; it grants no current-tree, input or business-completion authority.

The resulting Domain may propose only the exact existing flight entry with open_flight_form. The original full fresh native action comparison, final complete census, live node/ancestry/window checks and one-effect claim remain mandatory. This suite never dispatches an action.

## Run

Use a complete production jar or class directory from the current full application build. Do not substitute a test implementation for any production class. Supply the build's actual API jar, host JSON implementation and, when needed, its fixed compile-only/OCR dependency jars.

```sh
python3 -B tests/native-ctrip-home-ax-history/run_host.py \
  --production-classes /path/to/current-build/compiled-app.jar \
  --java-home /path/to/jdk-17 \
  --android-jar /path/to/android-36/android.jar \
  --json-jar /path/to/json-20240303.jar \
  --dependency-jar /path/to/current-build/compile-only-window-infos.jar \
  --output /path/to/new-output-directory
```

Repeat --dependency-jar for additional build dependencies. Dependencies may not contain replacement classes under org/trillionnium/hepta/local. The runner records and rechecks production and test hashes, creates only its own output directory, compiles exactly the four test/fixture files and refuses unexpected production class overrides.

## Coverage

- HOME receipt kind, exact readback/hash, recomputed classifier and fixed provider identity.
- Protected flight pager, search button, other controls, hint capabilities, profile/window identity, complete collection and original clocks.
- Publication boundary/unknown events, current-tree claims, expired/renewed capture clocks and phase substitution.
- Consecutive classified sampling clocks and ordinals, retained B identity, original observation ID and unchanged event classifications.
- Actual NativeAppEvidence.Frame and NativeAppDomain restrictions: exact flight target only; no search, Back, alternate phase or result.
- Existing ordinary AX consumer regression.
- The current compiled HeptaAccessibilityService.CaptureIdentity.matches and unchanged ObservationStabilityGate on detached synthetic values. This check proves the changed A/B classified-pair predicate cannot also satisfy the ordinary equal-pair predicate. It does not instantiate the Service or establish runtime scope admission.

The tests use actual production implementations. The reflective detached-value test avoids Android object constructors solely to exercise the pure identity predicate in the current compiled class; it runs no Android IPC.

A passing host suite does not establish device observation scheduling, model quality, NPU execution, platform dispatch or business completion. Those require a new ordinary task and its actual owned-session evidence on the signed application.
