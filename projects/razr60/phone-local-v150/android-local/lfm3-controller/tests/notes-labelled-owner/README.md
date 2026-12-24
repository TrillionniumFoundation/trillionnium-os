# Explicit labelled Notes requests

This regression covers the automatic-target failure for a complete Notes request
written as four lines. The existing owner parser rejected all line endings
before goal recognition, so the Notes completion contract stayed unknown and
the automatic target resolver correctly refused to choose a generic App route.

The additional syntax is a complete new-note request, one title line, one body
line, and the explicit save / return to list / reopen / verify-both-fields
workflow. For example:

```text
在备忘录中新建一条笔记。
标题：旅行备忘
正文：出发前检查身份证、充电器和耳机。
请保存，返回笔记列表，再重新打开这条笔记，核对标题和正文。保留其他笔记，不发送，不分享。
```

The title and body remain exact spans of the original immutable owner string,
including spaces and punctuation. Neither field may exceed 94 UTF-16 units.
LF and paired CRLF delimiters are accepted without rewriting the owner or its
hash. Unknown multiline forms, duplicate or missing fields, extra requests,
incomplete verification, bare CR, Unicode line/paragraph separators and
disallowed control characters are refused.

Only this parser changes. The saved-target resolver, original authority
compiler, model/action schemas, display scope, installed-App checks and Notes
completion evidence remain in place. A parsed request and a selected saved
target do not authorize an Android dispatch. The model still selects
`notes.create`, the title is separately bound to the immutable owner, and
save/list/reopen evidence is still required.

## Host regression

`run_host.py` compiles the real current source closure with JDK 17, an Android
SDK `android.jar`, the pinned org.json 20240303 JAR, the existing compile-only
WindowInfos header JAR, and the five OCR Java JARs checked against the source
pins. It does not generate substitute production parsers or fake Calendar
implementations.

```sh
python3 tests/notes-labelled-owner/run_host.py \
  --source /path/to/lfm3-controller \
  --output /tmp/hepta-labelled-notes-result \
  --java-home /path/to/jdk-17 \
  --android-jar /path/to/android.jar \
  --json-jar /path/to/json-20240303.jar \
  --compile-only-jar /path/to/compile-only-window-infos.jar \
  --ocr-java-dir /path/to/ocr-java
```

Default fixtures use explicitly synthetic saved profile identities and the
actual production parser, authority compiler, completion contract and automatic
resolver. They cover exact spans, hashing, field punctuation, UTF-16 bounds,
ambiguity, complete workflow, unchanged old forms and saved-target selection.

Optional `--actual-preferences-xml` reads an archived settings XML into a private
output directory and exercises the exact saved three-target snapshot without
rewriting it. `--notes-source` plus `--expect-original-rejection` can reproduce
the original version's empty automatic route. These inputs and outputs must
remain private and outside the source tree.

The test performs no phone operation, model inference, UI Start, APK install,
or business completion. Those require separate current device observations.
