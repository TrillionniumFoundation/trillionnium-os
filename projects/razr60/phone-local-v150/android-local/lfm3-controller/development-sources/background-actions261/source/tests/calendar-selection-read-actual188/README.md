# Calendar selection read after actual 188 input

The archived task `40553362673942df99953df4762f61c9` remains failed. OCR returned at 2276494841; the original eight-second input deadline was 2276502841. The actual input returned and drained at 2276499282, and its private current callback was published at 2276499297. The subsequent FORM read started at 2276499610 with only 3231 ms left, failed during `screenshot_graph`, and never published a new FORM.

189 introduces one private `CalendarSelectionRead` bound to the same successful, drained, current callback. Its deadline is the minimum of original callback plus the existing 20-second observation cap, the original task deadline, and the original lease deadline. Claim/read time never renews it. Repeat claim/submission or read failure retires the chain. The capability has no serialized-evidence constructor or input method. Original input/send 8-second and fresh-pixel 2-second constraints remain unchanged, as do actual FORM/profile/window/date/route/passenger verification.

The test pins seven real188 original files and replays their real timing through production guards. Reflection creates explicitly authored partial private-object boundary fixtures, never a live Android producer or authority. The fixture's permit seal lower bound is conservatively authored at the actual input-journal claim; it is not represented as an exported original in-memory seal. No phone, model, socket, OCR inference, new FORM or business success is executed or asserted.

The runner confines subprocess writes to a fresh output directory using bubblewrap. It requires explicit baseline and candidate JARs; it never hides production classes through a test overlay. The complete188 baseline SHA256 is `42543ebe126cc78dc0ed50edfa65bdbcc7d27253e6c3cef5046271911e52509e`. Only the three reviewed production class families may differ. Production and test compilation use Java release8 with JDK17, matching the installed build chain. JSON precedes the Android stub jar.

Arguments: `--source`, `--baseline-app`, `--candidate-jar`, `--task`, `--out`, `--java-home`, `--json-jar`, `--android-jar`, and repeated `--dependency`.
