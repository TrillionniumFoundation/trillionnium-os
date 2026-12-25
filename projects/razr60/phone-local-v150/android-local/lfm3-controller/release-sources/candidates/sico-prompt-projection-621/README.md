# Sico completion guidance projection — candidate on complete 621

**Status: complete-JAR HOST qualified; no release version assigned and not installed.** This directory contains one production source change and portable tests. It leaves the repository's `current/` release checkpoint unchanged.

The source parent is the complete 621 tree published at commit `cd0df077d94c47a255b1cb391e419f14aed3002b`. It retains 620's Main diagnostic presentation, 621's owner-preselection changes, and all 74 native members including the resident-directory identity fix. The sole production edit is in `GeneralSicoToolProtocol.Exchange.project`.

## What changes

The original model-facing observation already supplies optional completion guidance and rejection feedback. The Sico projection now copies these original fields when present:

| Field | Meaning retained from the original observation |
| --- | --- |
| `allowed_done_statuses` | The available completion statuses |
| `done_semantics` | What ending the current task means |
| `completion_rule` | The existing completion requirement |
| `tool_rejection` | Existing feedback for an action that was not sent |

Structure and values are preserved, including null, nested data and Unicode. Missing fields remain missing. Existing Notes, Product, Calculator and Flight progress remain present.

The fields are prompt data. They cannot add an action, node, target, authorization or completion permission. The finite action menu, grammar, decoder, answer termination, model-round limits and independent business checks are unchanged. A model answer may still terminate without satisfying the goal.

## Evidence and limits

- All **561 production Java sources** were compiled together into a **2,517-class JAR**.
- Only `GeneralSicoToolProtocol.class` and `GeneralSicoToolProtocol$Exchange.class` changed. The other **2,515 classes** match the complete 621 parent.
- The single complete-JAR execution passed **16 cases / 177 checks**. All eight inspected production CodeSources resolve to the complete candidate JAR. No production overlay was used.
- `tests/RESULT.json` is the sanitized result of that same execution. “Portable” and “full-JAR” do not represent two separate runs.
- The parent 621 qualifications and all unaffected class families are retained by exact byte comparison. They were not rerun or counted as new tests here.

The synthetic cases check exact field projection, absence, structured values, unchanged business progress, unchanged action authority, strict malformed-output refusal and existing prompt limits. They do not replay missing original device/model outputs or establish better model behavior.

The two recorded 618 Sico Calculator cases remain business failures. This candidate does not reclassify them. No candidate APK packaging, signing, installation, Phone operation or model request has occurred.

## Reproduce

Use the complete public 621 source at the pinned base commit. Its original public build reproduced the parent JAR recorded in `BASE-REQUIREMENTS.json`. Preserve the complete tree and its existing build inputs.

```sh
cd "$COMPLETE_621_SOURCE"
patch -p1 < "$CANDIDATE/SOURCE.patch"
```

Compile all production Java sources using the complete build workflow. Then run the supplied harness against that complete JAR:

```sh
python3 "$CANDIDATE/tests/RUN.py" \
  --jar "$COMPLETE_CANDIDATE_JAR" \
  --jar-sha256 6c9115823cf14b8e86505800afa545908695a9ea09533718ffaf185f8bbc8bf9 \
  --compiler-config "$BUILD_CONFIG" \
  --output "$NEW_TEST_OUTPUT"
```

The usual build configuration supplies `tools.java`, `tools.javac` and all eight `compiler_dependencies` paths. The synthetic harness uses JDK 17; the production compiler options remain those of the parent. The output directory must be new. The runner compiles only the synthetic helpers and harness, never replacement production classes. Local logs remain in the chosen output directory; the public result records hashes and CodeSource equality without private paths.

The fixed JAR digest identifies this exact full-source integration. A different base or later source edit needs its own build and evidence.

## Parent 621 and future controller pairing

621 authenticates the original owner control Task before automatic catalogue selection. It retains the original deadlines and identity checks and later adopts the same broker process into the existing resource. These changes are preserved in this candidate; they are not attributed to the Sico field projection.

The new preselection runtime receipt requires its corresponding controller reader. Future controller preparation must retain the qualified 30-source/23-dependency pairing instead of using an older 29-source controller. The existing runtime receipt domain and all business verification rules remain separate.

No controller is activated by these files. Future version selection, packaging, signing, a fresh actual predecessor, normal installation and exact identity binding remain pending.

## Prompt-size behavior

The original UTF-8 limit is unchanged. Original history trimming and omission of optional screen values remain in force. Required guidance is copied without truncation; construction refuses if mandatory data cannot fit. The candidate does not increase the budget or automatically retry terminal answers.
