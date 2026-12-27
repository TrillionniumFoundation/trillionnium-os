# Hepta Razr phone-local agent — source 568766

This directory contains the exact **868 source files / 579 Java sources** used to build **568766**. The complete 2,595-class application passed HOST regression and was signed with the existing application certificate.

**The phone's last fully verified installation is 568759343, installed by a separate normal workflow. This directory remains the exact built and signed 568766 source candidate; it was not installed.** The two source lines are being integrated to retain the newer Notes/recovery/city-progress changes and this candidate's JD, visible-destination and visual-input fixes. The subsequent integrated 568766001 build passed, but its original SICO regression failed on unknown-cause object identity; it remains unsigned and uninstalled. This failure is being corrected for a new candidate. No new-version App acceptance is claimed. See [STATUS.md](STATUS.md) and [the integration checkpoint](INTEGRATION568766001.json).

## Changes

- Preserve integrated 568765 changes, including Notes editor readiness and typed stale-frame handling.
- Keep the current, visible Ctrip destination city in the model's ordinary action menu instead of scrolling it off screen.
- Expose the actual JD home search entry for the exact read-only search request.
- Track literal JD query entry and submission from observed UI and accepted action receipts. A product-results adapter still needs a real results-page observation; submission alone does not declare success.

The planned default is **LFM3-1.7B QAD Q4_0 on the phone NPU**, context 8,192 and four threads. MiniCPM5 15B-A2.5B remains a locally installed MoE research path. Model performance and real App outcomes are separate measurements.

[Status](STATUS.md) · [HOST validation](VALIDATION.md) · [Original build recipe](BUILD.md) · [中文使用说明](USER-GUIDE_ZH.md) · [Source provenance](SOURCE-PROVENANCE.json)

The current manifests and original build records describe this source exactly. Older versioned records remaining in the repository are historical and do not qualify 568766.
