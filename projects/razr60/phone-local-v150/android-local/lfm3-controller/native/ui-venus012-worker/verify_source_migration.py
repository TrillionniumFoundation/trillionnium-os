#!/usr/bin/env python3
"""Reconstruct the permitted ABI migration from preserved Q4_0 source bytes."""
import hashlib
import json
from pathlib import Path
import sys

SOURCE = Path(__file__).resolve().parent
ROOT = SOURCE.parents[1]
sys.path.insert(0, str(ROOT / "native"))
from geniex012_abi import adapt


def verify():
    baseline = ROOT / "provenance/ui-venus-app-r1/native-worker"
    recipe_bytes = (baseline / "SOURCE-GENERATION.json").read_bytes()
    if recipe_bytes != (SOURCE / "BASELINE-SOURCE-GENERATION.json").read_bytes():
        raise RuntimeError("preserved Q4_0 baseline source generation changed")
    recipe = json.loads(recipe_bytes)
    count = 0
    unchanged = []
    for item in recipe["files"]:
        path = baseline / item["path"]
        raw = path.read_bytes()
        if len(raw) != item["bytes"] or hashlib.sha256(raw).hexdigest() != item["sha256"]:
            raise RuntimeError("preserved Q4_0 source changed: " + item["path"])
        expected = raw
        if item["path"].startswith("native/vendor/"):
            expected = (ROOT / item["path"]).read_bytes()
        elif item["path"] == "native/worker-venus.c":
            text = adapt(raw.decode())
            text = text.replace(".grammar_string=NULL,.chat_template_grammar=(geniex_ChatTemplateGrammar){0}};",
                ".grammar_string=NULL,.chat_template_grammar=(geniex_ChatTemplateGrammar){0},.set_fields=255u};")
            text = text.replace('\\"seed\\":42},\\"image_token_bounds_exposed_by_abi',
                '\\"seed\\":42,\\"set_fields\\":255},\\"image_token_bounds_exposed_by_abi')
            expected = text.encode()
        elif item["path"] == "native/probe-worker.c":
            expected = raw.replace(b"0.10.0", b"0.12.0")
        elif item["path"] == "native/venus-runtime.inc":
            expected = raw.replace(b"profile->prompt_tokens", b"profile->total_prompt_tokens")
        if (SOURCE / item["path"]).read_bytes() != expected:
            raise RuntimeError("UI-Venus source changed outside exact ABI migration: " + item["path"])
        if expected == raw: unchanged.append(item["path"])
        count += 1
    guards = {"native/app-entry-guard.h", "native/parent-death-guard.h", "native/publish-appuid.inc", "native/sha256-dispatch.h"}
    if not guards <= set(unchanged): raise RuntimeError("App ownership/publication guards changed")
    return {"schema": "hepta.ui-venus.geniex012-source-migration.v1", "passed": True,
        "baseline_source_generation_sha256": hashlib.sha256(recipe_bytes).hexdigest(),
        "baseline_members_verified": count, "unchanged_members": unchanged,
        "shared_sdk_headers_match": True, "model_pair_unchanged": True,
        "only_declared_abi_migration": True, "phone_contacted": False}


if __name__ == "__main__":
    print(json.dumps(verify(), indent=2))
