"""Exact managed Notes inverse for historical proofs; compiled bytes stay current."""
from pathlib import Path
import hashlib
import json

SPEC_SHA = "d76ef1f4626e54f617533af00833a77654b3b57d99efc08da1f6f18ab75be07a"

def predecessor(relative, raw):
    if type(relative) is not str or type(raw) is not bytes:
        raise ValueError("exact managed Notes predecessor input types required")
    data = Path(__file__).resolve().with_name("production-predecessor.json").read_bytes()
    if hashlib.sha256(data).hexdigest() != SPEC_SHA:
        raise ValueError("fixed managed Notes predecessor data differs")
    spec = json.loads(data)
    if (set(spec) != {"schema", "proof_only_not_compiled", "files"}
            or spec["schema"] != "hepta.managed-notes.exact-predecessor.v1"
            or spec["proof_only_not_compiled"] is not True or relative not in spec["files"]):
        raise ValueError("closed managed Notes predecessor member required")
    row = spec["files"][relative]
    if (len(raw), hashlib.sha256(raw).hexdigest()) != (row["current_bytes"], row["current_sha256"]):
        raise ValueError("reviewed complete current Notes source required")
    lines = raw.decode("utf-8", errors="strict").splitlines(keepends=True)
    limit = len(lines)
    for edit in reversed(row["inverse_edits"]):
        start, end = edit["start"], edit["end"]
        if type(start) is not int or type(end) is not int or not 0 <= start <= end <= limit:
            raise ValueError("exact Notes inverse coordinates required")
        if lines[start:end] != edit["current"]:
            raise ValueError("exact complete Notes inverse hunk required")
        lines[start:end] = edit["previous"]
        limit = start
    restored = "".join(lines).encode("utf-8")
    if (len(restored), hashlib.sha256(restored).hexdigest()) != (row["previous_bytes"], row["previous_sha256"]):
        raise ValueError("complete pre-Notes source identity required")
    return restored
