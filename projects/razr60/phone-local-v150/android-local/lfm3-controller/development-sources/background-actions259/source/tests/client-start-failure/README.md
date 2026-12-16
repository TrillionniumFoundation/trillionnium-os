# Client startup failure regressions

These host tests use the fully compiled production application, with no production class replacement and no Android phone access.

Supply the original background-cleanup.json from an authenticated, released NOT_STARTED managed-profile attempt through --fixture. The original APK's compiled JAR must reject that exact empty-owned receipt as profile owned task cleanup incomplete; the candidate must accept it only after the strict shared terminal parser and existing history validator agree. Mutations of dispatch, preparation, custody, release state, identity, lease, diagnostics and unknown cleanup remain rejected.

The separate first-error test verifies that a later cleanup exception cannot replace the initial error, returned JSON cannot mutate its retained copy, and message, stack and cause chains are bounded. The real controller writes this diagnostic before cleanup and includes it separately in result.json; task status and cleanup authority remain unchanged.

run_host.py --help lists the required JDK, Android JAR, JSON JAR, compiled applications, fixture and output paths. Actual private phone captures are not committed here.
