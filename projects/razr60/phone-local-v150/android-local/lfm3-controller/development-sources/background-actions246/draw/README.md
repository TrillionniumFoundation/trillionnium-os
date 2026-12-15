# Shopping245 WM draw-prefix parser fix

## Diagnosis from complete saved phone data

The actual245 parser source is 39617 bytes, SHA-256 `b95e3828c93b682c4fbaf286300ae0ade123848d04dd758d76cded2a27ae5d72`. Its draw-state matcher accepts a plain draw field or the existing Surface prefix. The saved full WM dump contains 26 windows and 26 draw-state lines. Exactly 25 lines match that original grammar. Line 893 is the sole exception:

```text
       mAnimationIsEntrance=true      mDrawState=NO_SURFACE       mLastHidden=true
```

There are seven leading spaces and six spaces between `true` and the next field. This is Window #24 / token `33af5fa`, show-user 10, owner UID 1010485, display 544, task 1000128, package `com.xiaomi.shop`. The window belongs to the task under retirement. The error name alone does not prove an unrelated App window or an interactive draw state.

The original broker log reports `TASK_RETIRE / RETIRED_FOREIGN_WM_WINDOW_DRAW` before any leaf/root/display effect. This code comes from the unique field matcher, rather than the separate retained-window interaction checks. The full raw WM snapshot was saved during diagnosis; this report does not claim an atomic capture at the original failure instant.

[AOSP WindowStateAnimator.dump](https://android.googlesource.com/platform/frameworks/base/+/7771e3b9b687615a5f72ec3bcfd8a695bb8ede20/services/core/java/com/android/server/wm/WindowStateAnimator.java) prints the true-only entrance-animation flag without a newline, then continues with draw state if no surface controller is present. The full dump prints last-hidden afterwards. This producer shape explains the observed OEM line. Retrieval of the Android16/main branch did not succeed; the fixed commit is not represented as this OEM build's exact source.

## Minimal change

One source, one regex: add the exact optional ` mAnimationIsEntrance=true {6}` prefix before the pre-existing draw grammar. All original owner/show-user, full UID, task, display, reference, census, IME, interaction and effect-authority consumers remain unchanged. The parser continues to grant no input/removal/launch authority. Independent source review by `/root/mobile_models` passed.

Final source: `src/org/trillionnium/hepta/background/PublicRetiredForeignWindows.java`, 39811 bytes, SHA-256 `9e55999838d79342d3f1f3857871b9ed1de26baeac12a7c4c49257b1f97841e6`.

## Regression and limitations

Final report `regression-r2/RESULT.json`: 12854 bytes, SHA-256 `0f2bc7f927c1e4c5788e675440c1c01090e5e6366b5e4fa2bfee43599313a0e9`. HOST job `1a27ac6d0e9-10ced-1e1f5` succeeded with exit 0.

| Product | Cases | Assertions | Result |
|---|---:|---:|---|
| Original complete actual245 JAR | 4 | 16 | Unmodified real dump refuses at WINDOW_DRAW; synthetic removal of only this prefix passes |
| Candidate complete JAR | 29 | 68 | Unmodified real dump passes; exact parsed identity values are preserved; malformed prefix, boolean, duplicate field, UID, task, display and window-reference negative cases still refuse |

Four production class origins per run are checked against the corresponding complete JAR. Fixtures contain only test classes and do not shadow product classes. The candidate JAR is 5173985 bytes, SHA-256 `27211cb8facebb124bbac02605b302567eaa96d30865f0ed638230a6a57d6a42`.

The r1 failure report remains unchanged: one test incorrectly assumed that the old suffix must occupy the same line. The old regex uses `\s+`, which can consume a newline; an ordinary standalone draw-state line can therefore consume following indented text. R2 corrects only that test assumption and proves baseline/candidate behavior matches. Production source 9e559998 has never changed between r1/r2.

These are saved-data HOST parser tests, not live system-service, business or cleanup-effect success. Phone operations: zero.

## Raw input pins and rerun

| File | Bytes | SHA-256 |
|---|---:|---|
| wm-windows.stdout | 90601 | 2cf1d9c926269fccb511c88252ff65e1fbc3b6cf629d285aa10d08e86e7d493b |
| wm-displays.stdout | 43828 | 0bb0f4349e26ccc3fa7128fa10c2c48c295eb9f62bf239124658f48c38bc753c |
| broker-output-stream.stdout | 16816 | f1f0eaf4e93507697ebb6c303f68b423cc930be642da7e786c6089a3217daa18 |

HOST fixed source/tests/runner: `/home/qq/hepta-2817368e-shopping245-draw-fix-r1/stage-r2/`. Report: same root, `regression-r2/`. Local complete copies and `SOURCE-PINS-r2.json` are in this folder.

For a newly integrated product, run the existing stage-r2 runner with `--product-jar /absolute/final/compiled-app.jar --out /absolute/new/output`. This mode compiles only tests and verifies class origins and unchanged JAR bytes.
