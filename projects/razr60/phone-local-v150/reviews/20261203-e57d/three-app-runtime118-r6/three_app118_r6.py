#!/usr/bin/env python3
"""Current signed-install/ACK-bound ordinary UI bridge and lossless task collector.

The handoff owns installation and recovery qualification. This module never sets
PHONE_READY, changes an actor global, writes private phone files, or drives a
business App. Business tools remain choices of the installed phone-local model.
Raw collection deliberately does not assert business or native-model success.
"""
import argparse
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import shlex
import stat
import sys
import time
import types

CASES = {"notes": ("com.motorola.stylus", 10),
         "ctrip": ("ctrip.android.view", 10),
         "xiaomi": ("com.xiaomi.shop", 10),
         "xiaomi_selector_diagnostic": ("com.xiaomi.shop", 10)}
ID = re.compile(r"[0-9a-f]{32}")
NAME = re.compile(r"[A-Za-z0-9_.-]+")
HANDOFF_ROOT = Path("/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-e57dd0181fd1-20261203-r4")
BUSINESS_EXPORT_ROOT = Path("/home/qq/hepta-razr-root1876-20261129/ordinary118-readonce-business-e57dd0181fd1-r4")


def need(ok, why):
    if not ok:
        raise ValueError(why)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def decode(raw):
    def pairs(rows):
        value = {}
        for k, v in rows:
            need(k not in value, "duplicate JSON key")
            value[k] = v
        return value
    return json.loads(raw.decode("utf-8", "strict"), object_pairs_hook=pairs,
                      parse_constant=lambda value: (_ for _ in ()).throw(ValueError(value)))


def put(path, raw):
    path.parent.mkdir(parents=True, exist_ok=True, mode=0o700)
    if not isinstance(raw, bytes):
        raw = (json.dumps(raw, ensure_ascii=False, sort_keys=True, indent=2) + "\n").encode()
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL | os.O_NOFOLLOW, 0o600)
    with os.fdopen(fd, "wb") as f:
        f.write(raw)
        f.flush()
        os.fsync(f.fileno())
    need(path.read_bytes() == raw, "create-only local evidence readback")
    return {"path": str(path), "bytes": len(raw), "sha256": sha(raw)}


def load_actor(ready_path, ready_sha256, binding_path):
    """Consume the exact completed export without extending Python's search path."""
    def original(path, limit):
        need(path.is_absolute() and path.resolve() == path and path.parent == HANDOFF_ROOT,
             "one canonical completed118 export directory")
        before = path.lstat()
        need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1 and 0 < before.st_size <= limit,
             "bounded complete single-link export")
        raw = path.read_bytes()
        after = path.lstat()
        need(all(getattr(before, k) == getattr(after, k) for k in
                 ("st_dev", "st_ino", "st_uid", "st_mode", "st_nlink", "st_size", "st_mtime_ns", "st_ctime_ns")),
             "completed export changed during read")
        return raw

    need(ready_path == HANDOFF_ROOT / "READY.json"
         and binding_path == HANDOFF_ROOT / "HANDOFF-BINDING.json"
         and type(ready_sha256) is str and re.fullmatch(r"[0-9a-f]{64}", ready_sha256),
         "explicit complete READY identity and fixed binding path")
    ready_raw = original(ready_path, 1024 * 1024)
    need(sha(ready_raw) == ready_sha256, "whole completed118 READY digest")
    ready = decode(ready_raw)
    loaded = {}
    for key, filename in (("loader", "ordinary118_handoff.py"), ("binding", "HANDOFF-BINDING.json")):
        ref = ready.get(key)
        need(type(ref) is dict and set(ref) == {"path", "bytes", "sha256"}
             and ref["path"] == str(HANDOFF_ROOT / filename)
             and type(ref["bytes"]) is int and 0 < ref["bytes"] <= 1024 * 1024
             and type(ref["sha256"]) is str and re.fullmatch(r"[0-9a-f]{64}", ref["sha256"]),
             "complete closed118 " + key + " reference")
        raw = original(Path(ref["path"]), 1024 * 1024)
        need(len(raw) == ref["bytes"] and sha(raw) == ref["sha256"], "whole completed118 " + key)
        loaded[key] = raw
    module = types.ModuleType("_ordinary118_completed_handoff")
    module.__file__ = ready["loader"]["path"]
    exec(compile(loaded["loader"], module.__file__, "exec"), module.__dict__)
    return module.load_business_actor(binding_path)


def load_business_export(parent_actor, export_path, export_sha256, ready_path, ready_sha256):
    """Load one reviewed whole-source extension after the original completed handoff."""
    def original(path, expected_root):
        need(path.is_absolute() and path.resolve() == path and path.parent == expected_root,
             "one canonical completed business export member")
        before = path.lstat()
        need(stat.S_ISREG(before.st_mode) and before.st_nlink == 1 and 0 < before.st_size <= 1024 * 1024,
             "bounded complete single-link business export")
        raw = path.read_bytes()
        after = path.lstat()
        need(all(getattr(before, k) == getattr(after, k) for k in
                 ("st_dev", "st_ino", "st_uid", "st_mode", "st_nlink", "st_size", "st_mtime_ns", "st_ctime_ns")),
             "business export changed during full read")
        return raw

    need(export_path == BUSINESS_EXPORT_ROOT / "EXPORT.json"
         and type(export_sha256) is str and re.fullmatch(r"[0-9a-f]{64}", export_sha256),
         "explicit complete business export identity")
    raw = original(export_path, BUSINESS_EXPORT_ROOT)
    need(sha(raw) == export_sha256, "whole reviewed business export digest")
    export = decode(raw)
    need(export.get("schema") == "hepta.ordinary118.business-export.v1",
         "reviewed current118 whole-source business export")
    loaded = {}
    for key, path, root in (("loader", BUSINESS_EXPORT_ROOT / "business118_loader.py", BUSINESS_EXPORT_ROOT),
                            ("binding", BUSINESS_EXPORT_ROOT / "BUSINESS-BINDING.json", BUSINESS_EXPORT_ROOT),
                            ("parent_ready", ready_path, HANDOFF_ROOT)):
        row = export.get(key)
        need(type(row) is dict and set(row) == {"path", "bytes", "sha256"}
             and row["path"] == str(path) and type(row["bytes"]) is int and 0 < row["bytes"] <= 1024 * 1024
             and type(row["sha256"]) is str and re.fullmatch(r"[0-9a-f]{64}", row["sha256"]),
             "complete business export " + key + " reference")
        data = original(path, root)
        need(len(data) == row["bytes"] and sha(data) == row["sha256"], "whole business export " + key)
        loaded[key] = data
    need(ready_path == HANDOFF_ROOT / "READY.json" and sha(loaded["parent_ready"]) == ready_sha256,
         "business export derives from the same completed install and official recovery")
    module = types.ModuleType("_ordinary118_completed_business_export")
    module.__file__ = export["loader"]["path"]
    exec(compile(loaded["loader"], module.__file__, "exec"), module.__dict__)
    actor = module.load_business_actor(Path(export["binding"]["path"]), parent_actor)
    need(actor.ROOT == parent_actor.ROOT and actor.APK == parent_actor.APK
         and actor.SOURCE_MANIFEST_SHA == parent_actor.SOURCE_MANIFEST_SHA
         and actor.HOST_BOOT == parent_actor.HOST_BOOT and actor.PHONE_BOOT == parent_actor.PHONE_BOOT
         and actor.LOCK == parent_actor.LOCK and actor.LOCK_ID == parent_actor.LOCK_ID,
         "business extension retains the complete installed identity and original operation mutex")
    need(original(export_path, BUSINESS_EXPORT_ROOT) == raw, "business export unchanged after source-bound load")
    return actor


def state_read(o, session):
    need(session.is_absolute() and session.resolve() == session and session.is_dir()
         and o.ROOT in session.parents, "exact existing ordinary case directory")
    state = decode(o.regular(session / "STATE.json"))
    need(o.source_state_valid(state) and state.get("schema") == "hepta.ordinary-vd-operator.r18.v1"
         and state.get("apk_sha256") == o.APK and state.get("source_head") == o.HEAD
         and state.get("source_manifest_sha256") == o.SOURCE_MANIFEST_SHA
         and state.get("host_boot") == o.HOST_BOOT and state.get("phone_boot") == o.PHONE_BOOT,
         "current installed-source ordinary identity")
    need((state.get("target_package"), state.get("target_user")) in CASES.values(),
         "only current reviewed managed App instances")
    need(sha(state["owner"].encode()) == state.get("owner_sha256"), "original task owner")
    return state


def ordinary(o, argv):
    old = list(sys.argv)
    try:
        sys.argv[:] = [str(o.ROOT / "ordinary_vd.py")] + argv
        return o.main()
    finally:
        sys.argv[:] = old


def button(o, session, receipt_path, frame_sha, label):
    state = state_read(o, session)
    latest = state.get("latest_inspection")
    need(type(latest) is dict and latest.get("path") == str(receipt_path), "latest owned capture")
    receipt = decode(o.ref_read(latest))
    need(receipt["frame"]["sha256"] == frame_sha and sha(o.ref_read(receipt["frame"])) == frame_sha,
         "reviewed original owned PNG")
    ob = decode(o.ref_read(receipt["observation"]))
    nodes = [n for n in o.focused(ob, state) if n.get("text") == label
             and n.get("class") == "android.widget.Button"
             and all(n.get(k) is True for k in ("visible", "enabled", "clickable"))]
    need(len(nodes) == 1, "one observed enabled actual button")
    bounds = nodes[0].get("bounds")
    need(type(bounds) is str and re.fullmatch(r"[0-9]+ [0-9]+ [0-9]+ [0-9]+", bounds),
         "complete observed button bounds")
    l, t, r, b = map(int, bounds.split())
    need(0 <= l < r <= 720 and 0 <= t < b <= 1280, "owned display bounds")
    return (l + r) // 2, (t + b) // 2


class RawCollector:
    """Read only the exact task and explicitly referenced runtime generations."""
    def __init__(self, o, phone, directory, task):
        self.o, self.phone, self.directory, self.task = o, phone, directory, task
        self.files, self.memberships, self.absent_runs, self.references = [], {}, [], {}
        self.seen, self.queued, self.total = set(), set(), 0

    def path(self, path):
        need(path == "files/control-tasks/" + self.task or
             re.fullmatch(r"files/runs/[0-9a-f]{32}(?:/(?:vlm|requests)(?:/[0-9a-f]{32})?)?", path),
             "collection directory outside explicit task/runtime scope")

    def listing(self, path, optional=False):
        self.path(path)
        q = shlex.quote(path)
        nonce = sha(path.encode())[:24]
        script = ("if [ -d " + q + " ] && [ ! -L " + q + " ]; then find " + q +
                  " -mindepth 1 -maxdepth 1 -print; printf '\\nEND:" + nonce +
                  "\\n'; elif [ -e " + q + " ] || [ -L " + q + " ]; then exit 41; else exit 40; fi")
        self.phone.scripts.add(script)
        rc, raw = self.phone.command(["run-as", self.o.PKG, "sh", "-c", script],
                                     "collect-scoped-membership", allowed=(0, 40) if optional else (0,))
        if rc == 40:
            return None
        end = ("\nEND:" + nonce + "\n").encode()
        need(raw.endswith(end), "complete membership terminator")
        names = []
        for line in raw[:-len(end)].decode("utf-8", "strict").splitlines():
            need(line.startswith(path + "/"), "foreign directory member")
            n = line[len(path) + 1:]
            need(NAME.fullmatch(n) and n not in (".", ".."), "unsafe collection member")
            names.append(n)
        names.sort()
        need(len(names) <= 4096 and len(set(names)) == len(names), "bounded unique membership")
        need(self.memberships.setdefault(path, names) == names, "membership changed during read")
        return names

    def read(self, path):
        parent, name = path.rsplit("/", 1)
        self.path(parent)
        need(NAME.fullmatch(name) and name not in (".", ".."), "bounded file name")
        # The actor's default private read has a 4MiB cap. Original full census,
        # VLM logs and PNGs can be larger; this read remains bounded and readonly.
        q = shlex.quote(path)
        script = "test -f " + q + " && test ! -L " + q + " && head -c 33554433 " + q
        self.phone.scripts.add(script)
        _, raw = self.phone.command(["run-as", self.o.PKG, "sh", "-c", script], "collect-original-file")
        need(len(raw) <= 32 * 1024 * 1024, "original file exceeds collection bound")
        return raw

    def discover(self, value, source, depth=0):
        need(depth <= 40, "runtime reference nesting budget")
        if type(value) is dict:
            for key, item in value.items():
                if key in ("run_id", "model_run_id", "parent_model_run_id", "worker_generation", "logical_task_generation"):
                    if type(item) is str and ID.fullmatch(item):
                        self.queued.add(item)
                        self.references.setdefault(item, []).append({"source": source, "field": key})
                self.discover(item, source, depth + 1)
        elif type(value) is list:
            for item in value:
                self.discover(item, source, depth + 1)
        elif type(value) is str:
            m = re.fullmatch(r"(?:/data/(?:user/0|data)/org\.trillionnium\.hepta\.local/)?files/runs/([0-9a-f]{32})/[A-Za-z0-9_./-]+", value)
            if m and ".." not in value.split("/"):
                self.queued.add(m[1])
                self.references.setdefault(m[1], []).append({"source": source, "path": value})
        need(len(self.queued) <= 256, "bounded original task model generations")

    def directory_read(self, remote, relative, optional=False):
        names = self.listing(remote, optional)
        if names is None:
            self.absent_runs.append(remote)
            return
        for name in names:
            child = remote + "/" + name
            rel = relative / name
            is_run_root = re.fullmatch(r"files/runs/[0-9a-f]{32}", remote)
            is_request_parent = re.fullmatch(r"files/runs/[0-9a-f]{32}/(?:vlm|requests)", remote)
            if is_run_root and name in ("vlm", "requests") or is_request_parent and ID.fullmatch(name):
                self.directory_read(child, rel)
                continue
            need(not is_request_parent, "unexpected nested request identity")
            raw = self.read(child)
            self.total += len(raw)
            need(self.total <= 512 * 1024 * 1024 and len(self.files) < 8192, "whole collection budget")
            ref = put(self.directory / rel, raw)
            ref.update(remote_path=child, relative_path=rel.as_posix())
            self.files.append(ref)
            if name.endswith(".json"):
                self.discover(decode(raw), rel.as_posix())
        self.listing(remote)

    def run(self):
        self.directory_read("files/control-tasks/" + self.task, Path("task"))
        while self.queued - self.seen:
            generation = sorted(self.queued - self.seen)[0]
            self.seen.add(generation)
            self.directory_read("files/runs/" + generation, Path("runs") / generation, optional=True)
        for path in list(self.memberships):
            self.listing(path)
        # Full original bytes are re-read, not merely caller-side hashes.
        for ref in self.files:
            raw = self.read(ref["remote_path"])
            need(len(raw) == ref["bytes"] and sha(raw) == ref["sha256"], "original evidence changed during collection")
        return {"files": self.files, "memberships": self.memberships,
                "referenced_runtime_roots": self.references, "absent_runtime_roots": self.absent_runs,
                "total_bytes": self.total, "nested_vlm_and_mobi_originals_collected": True}


def collect(o, session):
    o.verify_install_binding()
    fd = os.open(o.LOCK, os.O_RDWR | os.O_NOFOLLOW)
    out = phone = state = None
    try:
        fcntl.flock(fd, fcntl.LOCK_EX | fcntl.LOCK_NB)
        state = state_read(o, session)
        out = session / ("original-collection-" + str(time.time_ns()))
        out.mkdir(mode=0o700)
        phone = o.Phone(out, fd, state)
        phone.lock_check()
        o.capture_wrapper(phone)
        phone.installed()
        reconcile = o.reconcile_start(phone, state, out)
        control_raw = phone.private("files/control-session.json")
        control = decode(control_raw)
        need(o.same_business(control, state), "current original task ownership")
        need(not any(control.get(k) is True for k in ("running", "pending")), "task still active; inspect current owned UI")
        task = state["business_task_id"]
        need(type(task) is str and ID.fullmatch(task), "actual original task ID")
        put(out / "CONTROL-BEFORE.json", control_raw)
        before = o.physical(phone, out, "before-original-collection", state)
        report = RawCollector(o, phone, out, task).run()
        final = decode((out / "task" / "result.json").read_bytes())
        need(final.get("task_id") == task, "same task final result")
        for key in ("status", "cleanup_known", "completion_verified", "goal_independently_verified", "external_model"):
            need(final.get(key) == control.get(key), "controller/final mismatch: " + key)
        need(phone.private("files/control-session.json") == control_raw, "control changed while collecting")
        after = o.physical(phone, out, "after-original-collection", state)
        put(out / "PHYSICAL-POWER-COMPARISON.json", o.power_equal(before, after, state))
        phone.installed()
        report.update(schema="hepta.ordinary-original-three-app-collection.v2", passed=True,
                      task_id=task, original_owner_sha256=state["owner_sha256"],
                      target_package=state["target_package"], target_user=state["target_user"],
                      apk_sha256=o.APK, source_manifest_sha256=o.SOURCE_MANIFEST_SHA,
                      outer_generation=state["generation"], outer_display_id=state["display_id"],
                      reconciliation=reconcile, terminal_status=final.get("status"),
                      app_completion_verified_claim=final.get("completion_verified"),
                      app_cleanup_known_claim=final.get("cleanup_known"),
                      business_qualified=False, local_native_receipts_verified=False,
                      pure_host_semantic_consumption_required=True, outer_cleanup_still_required=True,
                      physical_history_frozen=False, main_screen_inputs=0, cover_screen_inputs=0,
                      business_app_inputs_from_runner=0, automatic_retry=False)
        result = put(out / "RESULT.json", report)
        print(json.dumps({"result": result, "passed": True, "business_qualified": False}, ensure_ascii=False))
        return 0
    except BaseException as error:
        if out is not None:
            result = put(out / "FAILED.json", {"passed": False, "business_qualified": False,
                         "error": type(error).__name__ + ": " + str(error), "automatic_retry": False})
            print(json.dumps({"result": result, "passed": False}))
        raise
    finally:
        if phone is not None and state is not None:
            o.persist(session, state)
        os.close(fd)


def read_configuration(o, session):
    """Read the actual post-save preferences without adopting a saved choice."""
    o.verify_install_binding()
    fd = os.open(o.LOCK, os.O_RDWR | os.O_NOFOLLOW)
    out = None
    try:
        fcntl.flock(fd, fcntl.LOCK_EX | fcntl.LOCK_NB)
        state_raw = o.regular(session / "STATE.json")
        state = state_read(o, session)
        original_state = decode(state_raw)
        need(state == original_state, "unchanged original session before settings read")
        out = session / ("configuration-read-" + str(time.time_ns()))
        out.mkdir(mode=0o700)
        phone = o.Phone(out, fd, state)
        phone.lock_check()
        installed = phone.installed()
        control = phone.idle()
        paths = ("shared_prefs/background-auto-targets-v1.xml",
                 "shared_prefs/background-ui-choice-v1.xml",
                 "files/model/runtime-config.json")
        raws = {path: phone.private(path) for path in paths}
        refs = {path: put(out / Path(path).name, raw) for path, raw in raws.items()}
        snapshot = o.automatic_choice.snapshot(raws[paths[0]])
        background = o.preferences(raws[paths[1]])
        need(background.get("enabled") is True, "actual background preference must remain enabled")
        runtime = decode(raws[paths[2]])
        need(type(runtime) is dict, "complete runtime configuration object")
        for path in paths:
            need(phone.private(path) == raws[path], "settings changed during complete double read: " + path)
        need(phone.idle() == control, "controller changed during settings read")
        need(phone.installed() == installed, "installed identity changed during settings read")
        phone.lock_check()
        need(state == original_state and o.regular(session / "STATE.json") == state_raw,
             "read-only configuration must preserve the complete original session")
        result = put(out / "RESULT.json", {
            "schema": "hepta.ordinary118.readonly-configuration.v1", "passed": True,
            "installed_identity": installed, "original_state_sha256": sha(state_raw),
            "originals": refs, "automatic_snapshot": snapshot, "runtime_configuration": runtime,
            "background_enabled": True, "full_originals_double_read_equal": True,
            "original_session_unchanged": True, "phone_private_writes": 0,
            "main_screen_inputs": 0, "cover_screen_inputs": 0, "business_app_inputs": 0,
            "activity_launches": 0, "new_model_runs": 0, "grants_execution_authority": False,
            "business_qualified": False, "automatic_retry": False})
        print(json.dumps({"result": result, "passed": True,
                          "automatic_snapshot": snapshot, "grants_execution_authority": False}, ensure_ascii=False))
        return 0
    except BaseException as error:
        if out is not None:
            result = put(out / "FAILED.json", {"passed": False, "business_qualified": False,
                         "error": type(error).__name__ + ": " + str(error), "automatic_retry": False})
            print(json.dumps({"result": result, "passed": False}))
        raise
    finally:
        os.close(fd)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("command", choices=("create", "capture", "observe", "start", "cancel", "ui-tap", "ui-scroll", "collect", "release", "verify-cleanup", "read-configuration"))
    p.add_argument("--binding", type=Path, required=True)
    p.add_argument("--ready", type=Path, required=True)
    p.add_argument("--ready-sha256", required=True)
    p.add_argument("--business-export", type=Path)
    p.add_argument("--business-export-sha256")
    p.add_argument("--session", type=Path, required=True)
    p.add_argument("--case", choices=tuple(CASES))
    p.add_argument("--task-file", type=Path)
    p.add_argument("--automatic-list-sha256")
    p.add_argument("--automatic-instance-key")
    p.add_argument("--capture-receipt", type=Path)
    p.add_argument("--frame-sha256")
    p.add_argument("--node-text")
    p.add_argument("--node-id")
    p.add_argument("--business-seconds", type=int, default=300)
    for key in ("x", "y", "x2", "y2"):
        p.add_argument("--" + key, type=int)
    args = p.parse_args()
    o = load_actor(args.ready, args.ready_sha256, args.binding)
    need((args.business_export is None) == (args.business_export_sha256 is None),
         "business export path and complete digest must be supplied together")
    if args.business_export is not None:
        o = load_business_export(o, args.business_export, args.business_export_sha256,
                                args.ready, args.ready_sha256)
    base = ["--session", str(args.session)]
    if args.command == "read-configuration":
        return read_configuration(o, args.session)
    if args.command == "collect":
        return collect(o, args.session)
    if args.command == "create":
        need(args.case and args.task_file and args.automatic_list_sha256 and args.automatic_instance_key,
             "exact owner plus actual saved instance/list required")
        raw = o.regular(args.task_file, 4096)
        text = raw.decode("utf-8", "strict")
        need(text and text == text.strip() and not any(c in text for c in ("\0", "\r", "\n", "\ufeff")), "literal owner bytes")
        package, user = CASES[args.case]
        return ordinary(o, ["create"] + base + ["--task", text, "--target-package", package, "--target-user", str(user),
                        "--automatic-list-sha256", args.automatic_list_sha256, "--automatic-instance-key", args.automatic_instance_key])
    if args.command in ("start", "cancel"):
        need(args.capture_receipt and args.frame_sha256, "fresh reviewed owned capture required")
        label = "开始任务" if args.command == "start" else "停止"
        x, y = button(o, args.session, args.capture_receipt, args.frame_sha256, label)
        argv = ["tap"] + base + ["--capture-receipt", str(args.capture_receipt), "--frame-sha256", args.frame_sha256,
                                "--node-text", label, "--x", str(x), "--y", str(y), "--business-seconds", str(args.business_seconds)]
        if args.command == "start":
            argv.append("--start-task")
        return ordinary(o, argv)
    if args.command in ("ui-tap", "ui-scroll"):
        need(args.capture_receipt and args.frame_sha256 and args.x is not None and args.y is not None
             and (args.node_text is not None or args.node_id is not None), "reviewed actual settings node")
        need(args.node_text not in ("开始任务", "停止"), "dedicated Start/Stop command required")
        argv = ["tap" if args.command == "ui-tap" else "scroll"] + base + ["--capture-receipt", str(args.capture_receipt),
                "--frame-sha256", args.frame_sha256, "--x", str(args.x), "--y", str(args.y)]
        for name in ("node_text", "node_id", "x2", "y2"):
            value = getattr(args, name)
            if value is not None:
                argv += ["--" + name.replace("_", "-"), str(value)]
        return ordinary(o, argv)
    return ordinary(o, ["stop" if args.command == "release" else args.command] + base)


if __name__ == "__main__":
    raise SystemExit(main())
