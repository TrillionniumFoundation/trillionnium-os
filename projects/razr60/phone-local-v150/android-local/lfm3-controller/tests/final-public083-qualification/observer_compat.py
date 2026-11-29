"""Exact proof copies and refusing Java type ports for older observer fixtures.

Every current HOME/diagnostic method is compiled verbatim. These ports cannot
create public capability, authorization, a model result, or Android evidence.
"""
import hashlib
import json
import runpy
from pathlib import Path

SERVICE_SHA = "277c2a16397d3bc6bc518c61de5c809218dc7738bee60ea39ee754a2afaa94ad"
SERVICE_BYTES = 952260
GOAL_SHA = "448b928e7a468b6b587cb5f2d6eb23fdd9b5e55b5afed14fbe39ad139f06b725"
GOAL_BASE_SHA = "1b2210563630e870ac3e8a54cd55cba9db0ccd5baae1b56d5b3dbb14864aa7e0"
CHILD_PROOF_SHA = "8e9d0ce6ed01ff6674d27f1e1d2def58322a3d056b7a4895dad81efc32dffdfe"
PUBLIC_DELTA_SHA = "4b896cbee7bd158629ef0ceeeb2b3e22303b7589b321edce3fcaff7ca89a1412"


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def need(value, reason):
    if not value:
        raise RuntimeError(reason)


def once(text, before, after):
    need(text.count(before) == 1, "one complete observer compatibility boundary")
    return text.replace(before, after, 1)


def template_proof(source, raw):
    helper = Path(source)/"tests/native-ctrip-child-identity/protected_fixture.py"
    need(sha(helper.read_bytes()) == CHILD_PROOF_SHA, "exact original template inverse helper")
    prior = runpy.run_path(str(helper))["template_before_initial_diagnostic_types"](raw)
    need(len(prior) == 41031 and sha(prior) == "8f66a666795ee827c9baea55342f96862ccb2d891cbd9c79abc2f813714be212",
         "complete original legacy observer template")
    return prior


def goal_predecessor(source, raw):
    if sha(raw) == GOAL_BASE_SHA:
        need(len(raw) == 24849, "complete original detail-scroll goal")
        return raw
    need(len(raw) == 28883 and sha(raw) == GOAL_SHA, "complete current public goal")
    path = Path(source)/"tests/native-public-preview-navigation/FINAL-PRODUCTION-SPLICES.json"
    delta = path.read_bytes()
    need(len(delta) == 101813 and sha(delta) == PUBLIC_DELTA_SHA, "exact complete public source delta")
    spec = json.loads(delta)["files"]["NativeAppGoal.java"]
    need((spec["after_bytes"], spec["after_sha256"]) == (len(raw), sha(raw)), "actual public goal binding")
    text = raw.decode()
    for item in reversed(spec["splices"]):
        text = once(text, item["after"], item["before"])
    prior = text.encode()
    need((len(prior), sha(prior)) == (spec["before_bytes"], spec["before_sha256"]) == (24849, GOAL_BASE_SHA),
         "complete public goal inverse to original detail-scroll goal")
    for item in spec["splices"]:
        text = once(text, item["before"], item["after"])
    need(text.encode() == raw, "complete public goal forward")
    return prior


PUBLIC_PORTS = '''
    /** Type-only public authorization ABI. No constructor or call can grant authority. */
    static final class TaskAuthorization {
        final String instructionSha256=null;
        private TaskAuthorization(){throw new AssertionError("legacy observer cannot create public authorization");}
        Object requirePublicPreviewNavigation(Selection selection,NativeAppGoal goal){
            throw new AssertionError("legacy observer cannot grant public navigation");
        }
        static final class Gate {
            final String taskId=null;final TaskAuthorization authorization=null;
            private Gate(){throw new AssertionError("legacy observer cannot create public gate");}
            Object requireNativePreviewNavigation(Selection selection,NativeAppGoal goal){
                throw new AssertionError("legacy observer cannot grant public navigation");
            }
        }
    }
'''
GOAL_PORT = "        String ownerSha256,packageName,kind,productModel,recognition;NativeOrderPreview orderPreview;\n"


def public_type_ports(text):
    if "static final class TaskAuthorization" in text:
        need(text.count(PUBLIC_PORTS) == 1 and text.count("static final class TaskAuthorization") == 1,
             "only the complete refusing public authorization port may be reused")
        return text
    # Scheduler-only fixtures keep a nullable incapable goal carrier. Form/HOME
    # fixtures compile the actual top-level Goal and remove this shadow first.
    if GOAL_PORT in text:
        text = once(text, GOAL_PORT, GOAL_PORT + "        final Object publicPreviewNavigation=null;\n")
    end = text.rfind("}")
    need(end >= 0 and text[end:].strip() == "}", "complete generated outer fixture")
    return text[:end] + PUBLIC_PORTS + text[end:]


def current_home_overlay(text, actual, component, body):
    if isinstance(actual, bytes):
        actual = actual.decode()
    if isinstance(component, bytes):
        component = component.decode()
    need(len(actual.encode()) == SERVICE_BYTES and sha(actual.encode()) == SERVICE_SHA,
         "complete final current Service before HOME overlay")
    members = []
    for anchor in ("    private boolean xiaomiHomeOwner(",
                   "    private void recordXiaomiInitialSampleCensus(",
                   "    private void recordXiaomiInitialGraphStale("):
        previous, current = body(component, anchor), body(actual, anchor)
        text = once(text, previous, current)
        need(text.count(current) == 1, "actual complete current HOME member")
        members.append(dict(anchor=anchor, bytes=len(current.encode()), sha256=sha(current.encode())))
    anchor = "    private boolean xiaomiInitialDiagnosticOwner("
    need(anchor not in text, "new diagnostic owner absent from original scaffold")
    current = body(actual, anchor)
    text = once(text, "    private static void recordNativeSampleCensus(",
                current + "\n    private static void recordNativeSampleCensus(")
    need(text.count(current) == 1, "actual complete diagnostic owner compiled")
    members.append(dict(anchor=anchor, bytes=len(current.encode()), sha256=sha(current.encode())))
    return public_type_ports(text), members
