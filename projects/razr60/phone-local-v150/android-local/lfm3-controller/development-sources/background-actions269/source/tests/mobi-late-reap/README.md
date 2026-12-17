# Mobi retained-worker recovery after explicit Stop

The actual v159 task debd54f6192348c4bd3565b0cee3fa39 completed two native requests and then exhausted its original task/request budget. Its App finisher published cleanup unknown and retained the shared process slot. A later original native terminal reported cancelled, runtime joined, and no request in flight; the original leader subsequently disappeared. The earlier App result remains blocked and unchanged.

This change gives that retained in-memory task a separate user recovery path. Only the ordinary visible Stop button calls cancelActiveFromUser. Lifecycle cancellation still calls cancelActive and cannot initiate this recovery.

## Production behavior

The captured original TaskExternalLease must still own the exact Process, cancellation object, generation and scope token. Every original model round must have finished. The original pending, failed worker terminal, aggregate and blocked business result are read back by exact bytes; the business result uses its real external_model field. The failed finisher's original deadline must already have elapsed.

A new explicit Stop captures one eight-second recovery deadline. Time in the serial queue and original cancellation queue is spent within that deadline. Repeated Stop during that invocation does not enqueue another recovery or renew its deadline. The exact held Process must expose an actual exit immediately; no numeric PID is used as authority. The original native cancelled/failed terminal must satisfy the unchanged Mobi contract and complete original control stream. No model RUN, restart or tool operation occurs.

A copy of the immutable original OwnedGenerationScope invokes the unchanged generation helper. This preserves its four-second maximum, original App/boot/identity checks, complete process census, pidfd-bound descendant handling and two independent empty group observations. Every helper invocation has a new random nonce and new generation-cleanup files; neither the old scope's sealed result nor old output files are reset. The new Mobi recovery receipt is also a separately named, exclusively created file.

Only after the fresh proof is durably published and reread may the captured request and shared process slot be retired. The old TaskCleanup, failed aggregate and business result stay failed. Normal interruption acknowledgement remains a separate owner action and must pass its existing current-process and background-resource checks. The new receipt deliberately does not claim business success or that the slot release has already happened.

The bounded completion callback posts a presentation-only notification to LocalTaskSession's current UI listener. It writes no session journal and changes no blocked or acknowledgement flag. This avoids relying on an Activity instance or a periodic refresh.

## Qualification

All 301 production Java files were compiled together. The final host suite passed 37 cases / 185 assertions. It reads the actual 32 task files, 35 exported native files and two later identity/native-terminal originals; all 69 were unchanged after the tests.

The suite executes the production original-evidence validator and native terminal contract on real bytes. It executes the actual LocalModelEngine Stop/queue/lease methods with a host FakeProcess: lifecycle cancellation does not recover; duplicate Stop shares the pending window; replacement ownership, missing publication, foreign Process, unknown scope and executor rejection cannot release the original slot. Scope positives are explicitly host-authored helper JSON checked by the unchanged production WorkerGenerationProof; they are not phone measurements.

The unchanged WorkerGenerationProof, OwnedWorkerCancellation, Mobi047Contract, Mobi047ProcessSession and Mobi047Pins class files are compared byte-for-byte against the v159 complete JAR. The native owned-generation source hash is also fixed. No Android or production class is shadowed. No native helper, phone command, model inference or UI render is executed by this host suite.

These tests do not establish live late-reap success on the phone. Installing v160 restarts the App and loses the held Process object, so acknowledgement of the old debd54 task after installation is cold recovery, not execution of this new live path. A later independently bounded ordinary Mobi cancellation is required to verify live recovery.

## Final complete-JAR gate

Run run_host.py with --compiled-app pointing to the one final complete APK build JAR and --out pointing to a new directory. --source must be that build's source tree. The runner produces RESULT.json with passed=true only after all checks and unchanged-original verification. The default fixture paths are exact immutable artifacts under /home/qq/hepta-razr-20261207-6a4173, and may be specified explicitly with --native-export, --current-worker and --task-dir. No phone option exists.
