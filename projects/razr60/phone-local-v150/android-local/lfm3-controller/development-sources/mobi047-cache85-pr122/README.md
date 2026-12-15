# Mobi047 + Cache85: PR122 source-only candidate

Status: **UNACTIVATED_SOURCE_ONLY**. Reviewed on 2026-12-15. This candidate adapts the three production-file changes from upstream MobiInfer PR122 to the frozen Mobi047 source plus the existing Cache85 DSP backport. It does not redefine, replace, sign, install, or activate Hepta build 239.

## Why this candidate exists

The frozen toolchain compiles with `-flto` and `${XQF_ARGS}`, but its custom shared-library link rule does not forward those flags. Its SSM decode and FWHT kernels also contain the pre-PR122 patterns that pass live QF32 results through untyped vector permutations. These are source and build-recipe findings. They do not establish numerical corruption in the retained ELF or on the phone.

Upstream: [PR122](https://github.com/IPADS-SAI/Mobiinfer-Android/pull/122), head `da7f2e456b63c5b0b20b79eab5ff3906ee94d13b`, merge `4e97a7f0f45e0dddcd66deffb33fd1bcc9dc5d51`. The fix is included in [v0.5.3](https://github.com/IPADS-SAI/Mobiinfer-Android/releases/tag/v0.5.3), commit `6ba1c576d0d2e2f34af3ec72c6c30443cbb32ac9`. Upstream results are not Hepta qualification results.

## Exact scope

The baseline is MobiInfer commit `61b9a2c37a702eec985703434e7e4a440a413b41`. Apply `mobi047-cache85-pr122-minimal.patch` from that source root after confirming all three preimage hashes in `CANDIDATE-MANIFEST.json`.

- `cmake-toolchain.cmake`: add `-flto` and `${XQF_ARGS}` to `PIC_SHARED_LD_FLAGS`, immediately after `${ARCH_FLAGS}`. This is an adaptation of upstream's link-time fix: this older baseline always uses full LTO and has no `_HTP_LTO_CFLAG` or `HTP_LTO` mode selector. Do not paste the newer upstream conditional into the old file.
- `ssm-conv.c`: use the exact upstream production hunk in `hvx_ssm_conv_decode_4`, converting products to IEEE SF before `vdeal` and using SF-input additions afterward.
- `unary-ops.c`: use both exact upstream production hunks, retaining IEEE SF values across FWHT `vshuff` stages and matching the store operations to that representation.

The two C source patches retain upstream hunk bodies; only line offsets change. The combined patch is 4,746 bytes, SHA256 `e35848ba86b5c9ef901cc8fd5c7678411df70e97e01c912f2bcdb69b5c67d584`.

## Compatibility boundary

The existing Cache85 HTP source delta is six files: `get-rows-ops.c`, `hex-common.h`, `hex-utils.h`, `htp-dcache.c`, `htp-dcache.h`, and `main.c`. None overlaps this candidate. Preserve all six and all unrelated existing ARM/runtime changes.

The old builder pins the original toolchain and admits exactly the six Cache85 HTP source changes. A successor builder must carry a new identity, the updated toolchain pin, and the exact nine-file HTP delta union. The original builder, receipts, and DSP identities must remain intact. Nine refers to the HTP build delta, not the complete application's total source changes.

This patch adds no JNI method, wire structure, opcode, model, MoE pool, scheduler, or App/virtual-display behavior. It does not establish compatibility of a full MobiInfer 0.5.3 runtime replacement. A later rebuilt DSP requires coherent new artifact hashes and all runtime-manifest, worker-header, worker, and Java pin consumers before activation.

## Checks completed

In-memory checks verified the frozen preimage hashes, all four unique exact hunk preimages, all four unique exact postimages, and byte-for-byte recovery of each original file by reversing the changes. The resulting file hashes are recorded in the manifest. A subsequent independent local check ran `git apply --check`, applied the patch to isolated verified baseline copies, checked all three expected output hashes, checked and applied the reverse patch, and recovered all three exact original hashes. See `LOCAL-APPLY-CHECK.json`. No compiler or numerical test was run.

## Evidence still required

No successor build, expanded link-command inspection, ELF disassembly audit, simulator numeric run, phone numeric test, App test, or performance measurement has been performed for this candidate. The retained Cache85 build used Hexagon SDK 6.6.0.0 / Clang 19.0.07 / v79; that earlier successful build does not qualify these new bytes.

Rebuild under a new identity, verify that link-time XQF codegen is actually enabled, audit the resulting ELF, and run numerical checks for zeros, underflow, SSM decode, and FWHT before activation. Retain raw and private DSP identities separately. Phone-level validation must then use the exact newly bound runtime.

Upstream's two added test files are outside this minimal production patch. Its simulator runner defaults to SDK 6.7 / Tools 21.0.04, checks the newer `_HTP_LTO_CFLAG` contract, and extracts `hvx_ssm_conv_direct_snap_conv4`, which is absent from frozen Mobi047. Do not claim that unadapted upstream test runner is applicable or passing on this baseline. Any test adaptation must preserve meaningful numerical checks for the kernels actually present.

No speedup, larger-model support, or business-tool success is claimed.

## Review and integration contract

Affected scope is the phone-local prototype native backend under `projects/razr60/phone-local-v150/android-local/lfm3-controller`; this development-only patch does not add a Cargo module or activate a product-graph member. Review classes are D1 (kernel implementation), D3 (build/runtime resource behavior) and D5 (qualification scope). Public JNI, wire data, persistence and App execution state are unchanged. Resource and latency effects are unmeasured; activation requires a separately built and bound successor plus actual numerical and phone checks. Rollback before activation is to omit this development candidate; existing native artifacts remain unchanged. No current release evidence is replaced.
