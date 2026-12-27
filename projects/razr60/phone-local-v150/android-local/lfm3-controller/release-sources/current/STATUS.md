# Current status — signed source568766002; actual phone568759344

## Phone and installation

Fresh read-only job `1a2b6c63199-d253-3c4f8` observed **568759344 / 0.568759344.0-local-bg-litert**, APK SHA256 `5dcfaabd4faf7ea0f59ef5921096438c06398b3d85cdbd720030aa0cd8749001`, on the same Razr boot. Its six commands did not start an App, send input, execute a model or install anything.

The earlier normal002 upgrade job `1a2b6c5080d-d253-3c4c4` completed with a known refusal: `installed APK identity differs`. It performed 14 read-only Phone operations, sent no input and **did not attempt installation**. Its complete original result is 12,162 bytes, SHA256 `c0fe7085c4220ef6923084f64a17bdb9e14c6fe94070346b85a7c1eebca6010f`. It was not replayed.

## Exact candidate in this directory

| Item | Actual result |
| --- | --- |
| Source | 869 files / 580 Java; current-source parent343, comparison1002, compile lineage629 |
| Complete application JAR | 2,595 classes; 7,753,478 bytes; SHA256 `8c72297a5a69e587ae91e781d6a23d72729bdc9f7706d2ba8e4f405c66ab2404` |
| Build | All eight original steps passed |
| Required regression | Original job `1a2b6b301e7-d253-3c1c6`: all22 commands passed against this actual JAR |
| Native/runtime closure | 77 native and99 runtime members retained |
| Signing | Original job `1a2b6c34fa1-d253-3c476`: one signer invocation, all seven steps passed, original certificate and product bytes verified |
| Signed APK | 80,552,152 bytes; SHA256 `35af3365165dc4c85bf11e25f2657e598a721a305ab7a1ac5d787643d789407f` |
| Installed / App-qualified | No / No |

[VALIDATION.md](VALIDATION.md) separates helper cases, provenance checks, transport comparisons and actual Phone outcomes. The preceding001 failure remains unchanged in [INTEGRATION568766001.json](INTEGRATION568766001.json). The signing-preparation r1 fixture-path failure was also retained; r2 binds the actual unchanged343 fixture paths and original byte pins.

## Integration now required

The installed344 source adds five changed Java files and one new helper for a narrowly defined detached-history observation and runtime-handoff recovery. These edits do not overlap the002 JD, visible-city or visual-input Java edits. Its paired HOST controller also adds a history-evidence consumer. **568766003 is being prepared to retain both complete sets**, with fresh full-JAR qualification and an installation binding to the actual predecessor. No003 build, signature, installation or Phone PASS is claimed at this checkpoint.

The selected future acceptance configuration is LFM3-1.7B QAD Q4_0 / NPU /8192 /4. It must be verified in the actual installed runtime; selecting a UI item alone is not configuration proof.

## Last completed Root phone acceptance:568761

| App | Actual outcome |
| --- | --- |
| Calculator | PASS: actual key actions and App readback produced1264 for `125*8+37*8-96/3` |
| NotallyX | FAIL: CREATE accepted, then the editor changed before TITLE claim |
| JD | FAIL: login dismissed, HOME scroll loop, no literal query or submitted results |
| Ctrip | FAIL: destination picker reached, visible Shenzhen scrolled away, no flight query |

Those tasks ran on owned background displays, recorded zero main-screen and cover-screen input events, and were released. They do not qualify the newer source or prove unrestricted simultaneous human use, audio isolation or USB-disconnected operation.

The older Ctrip preparation/recovery history remains available in the [previous complete status](https://github.com/TrillionniumFoundation/trillionnium-os/blob/09a470f1d9a4b41368bcd8af83daadc5df859be6/projects/razr60/phone-local-v150/android-local/lfm3-controller/release-sources/current/STATUS.md). An observed foreign dormant Feishu record disappeared; the actor responsible was not established. Root did not delete the old marker or replay its consumed cleanup.

Fresh acceptance still requires Notes save/leave/reopen, Calculator App readback, submitted JD product results and real Ctrip flights/prices for the requested route/date. No purchase, booking or payment has been performed.

[Machine-readable status](STATUS.json) · [Model research](MODELS.zh.md)
