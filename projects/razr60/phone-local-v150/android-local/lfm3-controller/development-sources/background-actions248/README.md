# Hepta Razr background commands — candidate 248

## Retained display cleanup

Shopping246 removed the original leaf and root but stopped before releasing its empty virtual display. The last pre-release branch used a plain physical-state callback after owned Recents disappeared. Unrelated retired HOME and hidden history still required a current typed foreign-state join, which that callback could not carry.

The candidate always performs the original complete retained cleanup sample before release, under the existing deadline and 1500 ms freshness limit. It rechecks that live owned resources remain absent. No consumed cleanup claim is replayed; original errors and unknown effects remain recorded.

The unchanged247 production JAR reproduces the failure through the real physical-reader overloads. The candidate has 12 cases and 171 assertions, including nine late changes that must refuse before display release. The existing full retirement suite also passes. Binder, task, display and clock interactions in these HOST tests are explicitly synthetic; saved diagnostic fixtures are private and are not published here.

This is an independently reviewed production-source overlay on247. It has not yet been assembled into a complete248 APK, signed, installed or run as a new handset business task. The current phone installation is247. Normal-cleanup stale-read recovery and GeneralApp MoE integration are still being prepared independently.
