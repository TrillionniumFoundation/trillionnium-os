# Ordinary launcher alias support after product245

This is an independent candidate. Product245 source, JAR, APK and validation outputs remain frozen.

## Actual cause and framework shape

The four missing installed Apps all publish a launcher activity alias. The actual245 catalogue, launch policy and affinity binding each reject every alias. Fresh saved user10 PM dumps bind the alias and real ActivityInfo to the same full UID and APK path. Qiyi's real class is in the `org.qiyi` Java namespace but its component package is `com.qiyi.video`.

The selected public alias remains the dispatched MAIN/LAUNCHER component. The candidate will not launch the real component directly. The real activity's exported/permission fields do not replace the alias's dispatch checks. Both complete ActivityInfo records will be sampled before and after the existing installation/signature/APK/profile bracket; changes, loops, a second alias, package/UID/source disagreement or ambiguous launcher selection remain refusals.

Android's current Task.setIntent preserves the original alias intent, sets realActivity to the target activity, and origActivity to the alias. TaskInfo can expose the alias ActivityInfo with a real top component; exact typed alias-to-real evidence is needed at that adapter. Existing same-package string tests alone are insufficient. The exact OEM TaskInfo/Recents shape still requires a real background test after HOST validation.

## Boundaries

- Existing target schemas and canonical bytes remain unchanged; target.component continues to mean the selected launcher alias.
- A private in-process alias relation supplements the actual PM Activity facts. A decoded target or recorded JSON does not create this relation.
- The original fresh PM read, unique package-per-UID, signer/version/APK set, profile identity, real root/leaf Binder, launch cookie, new task identity, parent and display guards all remain.
- New alias checks require base intent and origActivity to equal the selected alias, and realActivity to equal its exact PM target. They do not accept arbitrary same-UID components.
- Current dormant history uses the current typed PM relation; recorded affinity evidence may describe an alias relation but never reconstructs live authority.
- Generic non-profile task adapters and old non-alias domains retain their behavior. Internal helpers are omitted only from future catalogues; parsers/recovery of old helper journals remain available.
- No phone input, app launch, UID process kill, task reparenting, display relocation, manifest override, or global restriction removal is performed by this candidate work.

## Primary sources

- Android activity-alias documentation: https://developer.android.com/guide/topics/manifest/activity-alias-element
- AOSP Task.setIntent and TaskInfo fields: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/wm/Task.java

These explain platform semantics, not proof of the Razr OEM implementation. The saved PM fixtures are listed in ../catalogue_missing244/FILTER_FINDINGS.json. Synthetic framework/Binder fixtures will be labelled explicitly.
