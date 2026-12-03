#!/usr/bin/env python3
"""Hold the existing operator mutex for our separate no-UI diagnostic only.

This does not invoke a maintenance entry, acquire a retained-task claim, or
confer any business-action authority. It neither creates nor replaces the lock.
"""
import fcntl
import hashlib
import json
import os
from pathlib import Path
import runpy
import stat
import sys
import io
import re
import time

ROOT = Path('/home/qq/hepta-inference-probe-e57dd0181fd1-20261203-r4')
SCRIPT = ROOT / 'host_run_app_probe_r4.py'
SCRIPT_SHA = '61508c5b9fd38016584920a74da8de4faed77f84c91aa9f3efe71397f1ba8df2'
LOCK = Path('/home/qq/.local/state/hepta/razr-operation.lock')
LOCK_ID = (66306, 55364314)
HOST_BOOT = 'b1620269-aaef-43e7-bf47-bc6eb1c1a447'
AUTHOR = Path('/home/qq/hepta-razr-root1876-20261129/ordinary115-two-app-369b-r2/ordinary_vd.py')
AUTHOR_SHA = 'd32ec52b938b06e44f6fc64e8f8f7758fab78aeabbf4de626e4095aad92d432a'


def stamp(st):
    return (st.st_dev, st.st_ino, st.st_uid, st.st_gid, st.st_mode, st.st_nlink)


def main():
    request_text = sys.stdin.read()
    payload = json.loads(request_text)
    request_id = payload['request_id']
    assert re.fullmatch(r'[0-9a-f]{32}', request_id)
    lock_result = ROOT / ('OPERATION-LOCK-' + request_id + '-RESULT.json')
    assert not lock_result.exists(), 'This request already has a mutex result'
    initialization = payload.get('initialization_mode')
    assert initialization in ('production', 'isolated_v79')
    sys.stdin = io.StringIO(request_text)
    assert Path('/proc/sys/kernel/random/boot_id').read_text().strip() == HOST_BOOT
    assert AUTHOR.resolve() == AUTHOR and hashlib.sha256(AUTHOR.read_bytes()).hexdigest() == AUTHOR_SHA
    assert SCRIPT.resolve() == SCRIPT and hashlib.sha256(SCRIPT.read_bytes()).hexdigest() == SCRIPT_SHA
    assert LOCK.resolve() == LOCK
    before = LOCK.lstat()
    assert stat.S_ISREG(before.st_mode) and before.st_nlink == 1
    assert (before.st_dev, before.st_ino) == LOCK_ID
    assert before.st_uid == before.st_gid == os.getuid() == 1000
    assert stat.S_IMODE(before.st_mode) == 0o600
    fd = os.open(LOCK, os.O_RDWR | os.O_NOFOLLOW | os.O_CLOEXEC)
    acquired = False
    report = dict(schema='hepta.inference-only.existing-phone-mutex.v1',
                  host_boot=HOST_BOOT, lock_path=str(LOCK), lock_device=LOCK_ID[0],
                  lock_inode=LOCK_ID[1], lock_created=False, lock_rewritten=False,
                  script_sha256=SCRIPT_SHA, source_author_sha256=AUTHOR_SHA,
                  maintenance_entry_invoked=False, retained_cleanup_claimed=False,
                  acquired=False, request_id=request_id, initialization_mode=initialization,
                  started_monotonic_ns=time.monotonic_ns())
    code = 1
    try:
        assert stamp(os.fstat(fd)) == stamp(before)
        try:
            fcntl.flock(fd, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            report.update(reason='existing_operator_busy', phone_operations=0)
            return 75
        acquired = True
        assert stamp(os.fstat(fd)) == stamp(LOCK.lstat()) == stamp(before)
        report['acquired'] = True
        print(json.dumps(dict(stage='existing_phone_mutex_acquired',
                              lock_device=LOCK_ID[0], lock_inode=LOCK_ID[1])), flush=True)
        try:
            runpy.run_path(str(SCRIPT), run_name='__main__')
            code = 0
        except SystemExit as result:
            code = result.code if isinstance(result.code, int) else 1
        report['diagnostic_host_exit_code'] = code
        assert stamp(os.fstat(fd)) == stamp(LOCK.lstat()) == stamp(before)
        report['same_mutex_retained_through_diagnostic'] = True
        return code
    finally:
        if acquired:
            fcntl.flock(fd, fcntl.LOCK_UN)
        os.close(fd)
        report['released'] = acquired
        report['ended_monotonic_ns'] = time.monotonic_ns()
        with lock_result.open('x') as stream:
            json.dump(report, stream, indent=2)
            stream.write('\n')
        print(json.dumps(dict(stage='existing_phone_mutex_finished', **report)), flush=True)


if __name__ == '__main__':
    raise SystemExit(main())
