# Hepta 524 source candidate

This candidate inherits the complete 523 production source and runtime. Its
production changes are confined to two note-owner parsers and the Android
version fields.

## Note request behavior

The named Notally request grammar now accepts Notally, NotallyX and
com.philkes.notallyx. A complete new-note request may end with the bounded
restriction “只创建这条测试备忘录，不修改已有笔记。” after its save, reopen
and verify workflow. The equivalent supported note/备忘录 variants are
defined by the checked source grammar.

Title and body are read from the exact original owner string and retain their
UTF-16 spans. The restriction applies to the new note; it does not become a
global write prohibition. Global no-write requests, unknown application
names, conditional requests, mixed deletion actions and quoted data that
contains instruction-like text remain rejected. Parsing alone grants no tool
authority. Current task, profile, display and origin guards remain required.

The 523 ordinary entry, model-menu guidance, numeric ownership checks,
calendar observation logic and local model selection are retained. There is
no change to model weights, model authority, networking permission, display
isolation or cleanup behavior.

## Build and bounded regression evidence

The public projection contains 632 production files and 505 Java sources.
The explicit-input rebuild must reproduce all 2,272 application classes,
the complete application JAR, primary DEX and compiled resources of the
524 owner candidate. The public APK has a distinct source identity and omits
private qualification assets, so its whole-file hash differs.

All 81 runtime members are byte-identical to 523, including classes2.dex and
all 60 shared libraries (56 under lib/arm64-v8a and four in LiteRT assets).
The minimum OCR canvas width of 320 is inherited unchanged. The historical
523 OCR recipe and receipt are retained as runtime provenance; they are not
a new runtime modification or a phone result for 524.

The complete 524 JAR is qualified with 33 numeric Notally-origin checks,
54 model-menu filesystem checks, 26 note-owner grammar cases with 185
assertions, and 10 private original-image geometry cases with 1,371 checks.
The geometry and grammar qualification sources and private records remain in
the owner's retained build evidence. The public 33- and 54-check test sources
are retained. No production stubs, model inference or phone operation is
used by these host checks.

Signing, installation, controller admission and actual phone business
acceptance remain separate. STATUS.json reports this export's scope.
Private screenshots, task records, credentials and device identifiers are
not distributed.
