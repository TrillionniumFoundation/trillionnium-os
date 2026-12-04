"""Exact proof copy for the independent cleanup + calendar Controller merge.

The returned historical bytes are used only by the existing StageA whole-source
assertion. The execution guard is extracted and compiled from the current source.
No production file, accepted runtime predicate, or phone authority is changed.
"""
from pathlib import Path
import hashlib
import types

RELATIVE = 'src/org/trillionnium/hepta/local/LocalTaskController.java'
CURRENT = (331838, '6895d3de323174d08915201bfa52c912e11da308235305d8a7c6656d03f15af0')
CALENDAR = (331737, '12a977045c993412011ce0872e9dd5b9a45b492019b1b2e5deb4a0245c255654')
BASE = (331085, 'a29c72bf62650407822371222018e19da814bbd12534cddb5d3bacbfa98deba5')
CLEANUP = (331186, 'aca1a72a1033863b80cca1bbf3193abc4d5e39fa67ca5bfa1fc6344f8bb17d08')
HELPER = ('tests/native-calendar-projection/production_predecessor.py', 1858,
          '427658f930f56ade2486a3c319389cb500da006f31685875b97cee8ec08944ff')
DELTA = ('tests/native-calendar-projection/CALENDAR-PRODUCTION-DELTA.json', 14288,
         'd7440351847a97b045c4a117350a466986fef161e968cf71b2107df2520785ae')
SEAMS = (
    (b'            boolean publicProfile=raw.has("public_foreign_recent_history")||raw.has("recents_absence_scope");\n',
     b'            boolean publicProfile=raw.has("public_foreign_recent_history")||raw.has("recents_absence_scope");\n'
     b'            JSONObject fieldView=BackgroundSession.profileCleanupFieldView(raw,publicProfile);\n'),
    (b'            java.util.Iterator<String> keys=raw.keys();while(keys.hasNext())actual.add(keys.next());\n',
     b'            java.util.Iterator<String> keys=fieldView.keys();while(keys.hasNext())actual.add(keys.next());\n'),
)

def identity(raw):
    if type(raw) is not bytes:
        raise TypeError('complete original source bytes required')
    return len(raw), hashlib.sha256(raw).hexdigest()

def need(ok, message):
    if not ok:
        raise ValueError(message)

def pinned(root, spec):
    path = Path(root) / spec[0]
    raw = path.read_bytes()
    need(identity(raw) == spec[1:], 'exact original calendar proof input differs')
    return raw, dict(path=str(path), bytes=len(raw), sha256=identity(raw)[1])

def cleanup_transform(raw, inverse):
    for before, after in reversed(SEAMS) if inverse else SEAMS:
        old, new = (after, before) if inverse else (before, after)
        need(raw.count(old) == 1, 'exact independent cleanup seam differs')
        raw = raw.replace(old, new, 1)
    return raw

def historical_stage_guard_source(root, raw):
    original = identity(raw)
    if original == CLEANUP:
        return raw, dict(schema='hepta.stagea-calendar-merge-proof.v1', proof_copy_only=True,
                         original_cleanup_source=True, current_bytes=original[0],
                         current_sha256=original[1], historical_bytes=original[0],
                         historical_sha256=original[1], production_written=False)
    need(original == CURRENT, 'exact complete integrated Controller source required')
    helper_raw, helper_ref = pinned(root, HELPER)
    delta_raw, delta_ref = pinned(root, DELTA)
    calendar = cleanup_transform(raw, True)
    need(identity(calendar) == CALENDAR, 'whole calendar-only Controller inverse differs')
    helper = types.ModuleType('reviewed_calendar_merge_predecessor')
    helper.__file__ = helper_ref['path']
    exec(compile(helper_raw, helper.__file__, 'exec'), helper.__dict__)
    baseline = helper.predecessor(RELATIVE, calendar)
    need(identity(baseline) == BASE, 'whole original78 Controller inverse differs')
    historical = cleanup_transform(baseline, False)
    need(identity(historical) == CLEANUP, 'whole reviewed cleanup-only Controller differs')
    need(pinned(root, HELPER)[0] == helper_raw and pinned(root, DELTA)[0] == delta_raw,
         'original calendar proof inputs changed')
    return historical, dict(schema='hepta.stagea-calendar-merge-proof.v1', proof_copy_only=True,
        original_cleanup_source=False, current_bytes=original[0], current_sha256=original[1],
        calendar_bytes=CALENDAR[0], calendar_sha256=CALENDAR[1],
        original78_bytes=BASE[0], original78_sha256=BASE[1],
        historical_bytes=CLEANUP[0], historical_sha256=CLEANUP[1],
        original_calendar_helper=helper_ref, original_calendar_delta=delta_ref,
        production_written=False, actual_guard_must_be_extracted_from_current_source=True)
