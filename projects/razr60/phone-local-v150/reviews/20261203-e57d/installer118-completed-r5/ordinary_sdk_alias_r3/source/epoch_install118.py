"""Actual118 same-signature update; the unchanged114/112/111 baseline remains historical."""
import binding_core118 as b
from binding_core118 import need,sha,encoded,decode,regular,ref,read_ref,obj,put,nested_refs,is_hash
PKG = 'org.trillionnium.hepta.local'
SERIAL = 'ZY22LS7WZT'
UID = 10481
HEAD = None
APK=None
PHONE_READY=None
SOURCE_MANIFEST_SHA=None
CERT = b.CERT
PHONE_BOOT = 'af20f640-b8ed-48e4-9b12-e826497ebec8'
HOST_BOOT = 'b1620269-aaef-43e7-bf47-bc6eb1c1a447'
BASELINE_REF=None

def require_bound():
    need(PHONE_READY is True and HEAD is None and is_hash(APK) and is_hash(SOURCE_MANIFEST_SHA)
         and type(b.SOURCE_MANIFEST_REF) is dict and SOURCE_MANIFEST_SHA == b.SOURCE_MANIFEST_REF['sha256']
         and type(BASELINE_REF) is dict, '118 actual installation is SOURCE_ONLY / UNBOUND')

def identity():
    require_bound()
    return dict(source_head=None,source_manifest_sha256=SOURCE_MANIFEST_SHA,apk_sha256=APK,
                signer_sha256=CERT,uid=UID,serial=SERIAL,phone_boot=PHONE_BOOT,host_boot=HOST_BOOT)

def validate_baseline(value):
    require_bound()
    need(value == obj(BASELINE_REF), 'only the pinned actual 111 baseline is accepted')
    need(type(value) is dict and set(value) == {'schema','identity','request','verification',
         'current_idle_verified','grants_start_or_input_authority','prior_terminal_is_118_success_evidence'}
         and value['schema'] == 'hepta.root1876.diagnostic118.actual-baseline.v1', 'closed actual 118 baseline required')
    checked = b.verify_request(obj(value['request']))
    expected = dict(schema='hepta.root1876.diagnostic118.actual-baseline.v1',identity=identity(),
                    request=value['request'],verification=checked,current_idle_verified=False,
                    grants_start_or_input_authority=False,prior_terminal_is_118_success_evidence=False)
    need(checked['identity'] == identity() and value == expected, 'actual installed source/artifact baseline differs')
    return checked

COLLECTION_MANIFEST_SHA = None

def require_collection_binding():
    require_bound()
    raise RuntimeError('Use the actual118 read-only task archive and separately qualified production goal/model validators; legacy collection acceptance is unbound')
