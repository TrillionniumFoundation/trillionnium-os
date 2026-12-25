# Prefill diagnostic presentation regression

The Java harness is the unchanged authored HOST test used with the complete 620 application JAR. The recorded result has 25 cases and 96 checks. Both harness arguments were the same complete JAR; production classes were not overlaid. It checks status rendering, exact case/evidence booleans and disabled controls while busy or pending.

It does not run Android UI, a native worker, a model or a numerical comparison. The cases use synthetic immutable result objects. Re-execution needs the Android HOST ports and a functional org.json implementation used by the original HOST test; these ports are not supplied by this source-only folder. The public eight-step APK builder is a separate complete-source build and does not run this harness.

The two arguments to org.trillionnium.hepta.local.PrefillDiagnosticPresentationHost are the absolute path of the complete application JAR, repeated twice. The original harness checks the CodeSource of MainActivity, LocalModelEngine, Result and PrefillCase against those arguments.
