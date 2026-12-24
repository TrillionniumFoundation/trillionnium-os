# Repository integration boundary

This capsule is a separate Android source/build contract. Its presence does
not add a Cargo workspace member, change a product profile, or grant a new
Android, ADB, capability, lifecycle, or evidence authority.

The applicable repository rules are
[START_HERE](../../../../../../../docs/START_HERE.md),
[TEAM_AND_DELIVERY_MODEL](../../../../../../../docs/TEAM_AND_DELIVERY_MODEL.md),
[CONTRIBUTING](../../../../../../../CONTRIBUTING.md), and
[SECURITY](../../../../../../../SECURITY.md). Current machine-readable module
definitions remain in the
[module catalog](../../../../../../../docs/machine/module-catalog.v1.json).

| Boundary | Capsule responsibility | Unchanged repository responsibility |
| --- | --- | --- |
| Android integration | Publish the exact app source and explicit build inputs. | MOD-ANDROID retains its source-overlay and device-evidence requirements. |
| ADB and tooling | The public rebuild has no device or ADB calls. | MOD-ADB and MOD-TOOL-RUNTIME retain transport, process, and ownership policy. |
| State and concurrency | Build into a new external output directory; verify source and input pins before and after. | No runtime session, task, lease, capability, or shared machine state is created by this capsule. |
| Resources | Compile all listed Java sources and package the pinned external runtime. | Model memory, CPU/GPU/NPU execution, and device limits require separate actual observations. |
| Evidence | Record source verification and exact HOST class/JAR/DEX/resource/runtime equivalence. | MOD-EVIDENCE and existing evidence levels remain authoritative; no phone or OS release status is inferred. |
| Migration and rollback | A source change uses a short-lived branch and protected PR review; prior revisions remain in Git. | Installing or rolling back an APK requires a separately reviewed procedure and current device identity. |

Consumers of the public manifest, expected class inventory, external-input
lock, and build result must agree on the same version. The rebuild rejects
missing, changed, or extra source inputs and mismatched runtime bytes.
Producer/consumer review remains required for any change to those contracts.

The submitted tree is a source PR. It makes no default-product, hardware,
background-business, unplugged-operation, or device-release claim. Generated
repository catalogs and other modules are outside this change.
