This is the retained 523 runtime recipe. Version 524 preserves these bytes; the following describes the original 523 change.

# OCR minimum recognition canvas

Only classes2.dex changes. The RecPreprocessor preprocessBatch method adds
a minimum normalized canvas width of 320; pixel resize widths and normalized
zero padding remain the same. The existing width cap of 3200, model assets,
confidence thresholds and calendar guards are unchanged.

rebuild_runtime.py accepts --donor, --tools, --output and --java. Supply the
pinned original dependency DEX and JDK from EXTERNAL-INPUTS.json, the locked
tool jars and a new output directory. Missing jars may be fetched only with
the explicit --fetch-tools flag; all must match TOOLS.lock.json. Assembly
uses one thread. The exact expected DEX SHA is enforced by the script.

The public recipe differs from its retained private predecessor only in
requiring an explicit Java executable instead of a host-specific default.
An independent public-recipe run reproduced the candidate bytes. Canonical
baksmali comparison verifies all 1,234 other classes and all other methods
of the one changed class. It does not prove phone OCR or app acceptance.
OCR-RUNTIME-RESULT.json records the bounded result without private images.
