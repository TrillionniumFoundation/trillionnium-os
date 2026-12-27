# Hepta Razr phone-local agent — source 568766

This directory contains the exact **868 source files / 579 Java sources** used to build **568766**. The complete 2,595-class application passed HOST regression and was signed with the existing application certificate.

**568766 has not been installed or accepted on the phone.** The normal upgrade stopped before installation because the existing 568763 Ctrip session remains in `CLEANUP_UNKNOWN`. The source snapshot and the installed APK are different; [STATUS.md](STATUS.md) records both.

## Changes

- Preserve integrated 568765 changes, including Notes editor readiness and typed stale-frame handling.
- Keep the current, visible Ctrip destination city in the model's ordinary action menu instead of scrolling it off screen.
- Expose the actual JD home search entry for the exact read-only search request.
- Track literal JD query entry and submission from observed UI and accepted action receipts. A product-results adapter still needs a real results-page observation; submission alone does not declare success.

The planned default is **LFM3-1.7B QAD Q4_0 on the phone NPU**, context 8,192 and four threads. MiniCPM5 15B-A2.5B remains a locally installed MoE research path. Model performance and real App outcomes are separate measurements.

[Status](STATUS.md) · [HOST validation](VALIDATION.md) · [Original build recipe](BUILD.md) · [中文使用说明](USER-GUIDE_ZH.md) · [Source provenance](SOURCE-PROVENANCE.json)

The current manifests and original build records describe this source exactly. Older versioned records remaining in the repository are historical and do not qualify 568766.
