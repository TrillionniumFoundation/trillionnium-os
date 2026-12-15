# Hepta 244: background launch and cleanup

The Calculator test on the installed 243 build selected the correct application with the phone's local LFM3/HTP0 provider, but its fixed seven-second launch request expired while completing the response's current-state checks. It reached no business observation or action. Its initial error cleanup removed the owned leaf but exceeded the 1.4-second cleanup-read bound. A separate retained-cleanup attempt then failed with `PHYSICAL_RETIRED_CURRENT_JOIN_REQUIRED` in 256 ms: the current foreign HOME/history observation was missing from the physical cleanup check.

The failed business outcome is preserved. Its remaining empty display was released using the verified original broker identity, the app subsequently confirmed current absence and retired its journal, and the outer test display was normally released. Those recovery steps are separate from business success.

## Changes

* Allocate the launch request's 9.5-second deadline before sending its one request. The lease still clips that deadline. The protocol maximum remains ten seconds, the create budget remains seven seconds, and an expired or dispatched request is never replayed.
* Bind an unobserved child during cleanup only through the original launch cookie, complete current ATM membership, full UID, components and retained Binder tokens. This claim grants no business input or renewed session admission.
* Carry a newly obtained, typed foreign-history observation through each retained cleanup sample into the complete physical check. Bind the raw recents, target, start time, deadline and live task membership. Preserved JSON diagnostics cannot provide this authority.
* Reserve a fixed five-second exceptional cleanup interval for GeneralApp profile sessions. Its task-read budget is 4.9 seconds. Every complete exceptional sample independently retains a maximum age of 1.5 seconds, with a final freshness check at task-removal entry and before publishing absence. The authenticated normal close retains its original 1.4-second initial phase and bounded three-second convergence phase.

The earlier WM show-user versus owner-UID correction, independent detached-HOME absence check and fixed native worker payload are retained. The default model and provider are unchanged.

## Verification boundary

The build uses the complete 240 source donor with the declared source changes, compiles every production Java source, and checks that other class families and dependency DEX remain unchanged. All dependency hashes and byte sizes are retained across version updates. Signing uses the existing certificate; private signing material is not part of this directory.

The host suites exercise the real production classes with explicitly synthetic framework identities and clocks. They cover original Binder ownership, foreign HOME/hidden history joins, stale or changed observations, normal cleanup, exceptional cleanup timing, protocol bounds, and the actual compiled launch constant. The final verification record must bind the exact complete product JAR, rather than a fixture-only implementation.

Host regression results do not demonstrate successful phone operation. Installation, local-model app actions, physical-screen preservation, app coverage and space cleanup are reported separately in `VALIDATION.json` once measured.
