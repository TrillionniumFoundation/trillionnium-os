#!/usr/bin/env python3
"""Exact proof-copy inverse for the isolated ordinary FORM evidence successor.
This module cannot run observation, extend deadlines, or confer action authority.
Execution gates must compile the current production members, not the proof copy.
"""
import hashlib,json
from pathlib import Path
PARENT_SHA256="15a9889b01296f00dd2514e465e11fcf4ff5356de1805650b71d040101640f2d"
CURRENT_SHA256="4b37e03e3dafc8d8713bc4eb090022b4cf8de542a9c4cd510690daa60f8ffbc7"
SPLICES_SHA256="a3be061fcd93361fe88c40f1421a1f90cd200ff1be00df0b21f02e4e21382029"
def predecessor(raw):
    if not isinstance(raw,bytes) or hashlib.sha256(raw).hexdigest()!=CURRENT_SHA256:
        raise ValueError("exact current whole Service required for proof")
    encoded=Path(__file__).with_name("service-splices.json").read_bytes()
    if hashlib.sha256(encoded).hexdigest()!=SPLICES_SHA256:
        raise ValueError("exact reviewed seven splices required")
    contract=json.loads(encoded)
    if contract["base_sha256"]!=PARENT_SHA256 or contract["result_sha256"]!=CURRENT_SHA256 or len(contract["splices"])!=7:
        raise ValueError("exact derivation identities required")
    value=raw.decode("utf-8")
    for splice in reversed(contract["splices"]):
        if value.count(splice["after"])!=1:
            raise ValueError("one exact current splice: "+splice["name"])
        value=value.replace(splice["after"],splice["before"])
    result=value.encode("utf-8")
    if hashlib.sha256(result).hexdigest()!=PARENT_SHA256:
        raise ValueError("complete original 079 Service inverse required")
    return result
