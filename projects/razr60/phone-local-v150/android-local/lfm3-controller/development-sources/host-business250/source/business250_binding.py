"""Actual246 automatic business binding; HOST-only preparation.

The signed ordinary bundle, truthful maintenance installation and completed
finite recovery are separate mandatory originals. A passed maintenance install
does not establish idle readiness. No historic installation schema is invented.
Phone admission remains the original ordinary controller's fresh require_idle.
"""
import argparse
import importlib.util
from pathlib import Path
import re
import sys
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent))
import controller250_contract as c
import business_cases228 as cases
import calculator228_contract as calculator
import notally_notes228_contract as notally

sys.dont_write_bytecode = True
SOURCE = Path(__file__).resolve().parent
ROOT = SOURCE.parent
SCHEMA = 'hepta250.business.ordinary-plan.v1'
need, encode, sha, obj = c.need, c.encode, c.sha, c.obj
regular, ref, read_ref = c.regular, c.reference, c.read
_driver = None
_driver_ref = None
SMOKE_TARGETS = frozenset(["com.android.contacts","com.android.dialer","com.android.messaging","com.baidu.BaiduMap","com.baidu.searchbox","com.dragon.read","com.icoolme.android.weather","com.jingdong.app.mall","com.lenovo.club.app","com.lenovo.leos.appstore","com.lenovo.lfh.smartscanner","com.lenovo.octopus","com.lenovo.xbb","com.lenovoimage.MotoZXPrint","com.moto.redteamobile.roaming","com.motorola.aitranslation","com.motorola.audiorecorder","com.motorola.callassistantui","com.motorola.camera5","com.motorola.cn.calculator","com.motorola.cn.calendar","com.motorola.cn.compass","com.motorola.cn.deskclock","com.motorola.cn.dicegame","com.motorola.cn.gallery","com.motorola.cn.lrhealth","com.motorola.cn.wallet","com.motorola.createwithai","com.motorola.deviceshield","com.motorola.dolby.dolbyui","com.motorola.gamehub","com.motorola.mobiledesktop","com.motorola.musicbox","com.motorola.myfavorite","com.motorola.play","com.motorola.stylus","com.mt.mtxx.mtxx","com.netease.cloudmusic","com.philkes.notallyx","com.qiyi.video","com.sina.weibo","com.smile.gifmaker","com.ss.android.article.news","com.ss.android.lark","com.ss.android.ugc.aweme","com.tencent.mm","com.tencent.qqmusic","com.xiaomi.shop","com.xingin.xhs","com.youku.phone","com.zui.browser","com.zui.filemanager","ctrip.android.view","tv.danmaku.bili"])

# Exact integrated246 implementation: reviewed General text-contract changes
# update Grammar and Session; all remaining listed product sources are unchanged.
# Versioned pure oracle modules retain their original wire contracts.
REVIEWED_PRODUCT_SOURCES={'src/org/trillionnium/hepta/local/DecisionGrammar.java': 'f9890681e8b85e6c4ec535fef093af6daa8e4ebe2c44b794adf253fc6497cd8e', 'src/org/trillionnium/hepta/local/GeneralAppAutoSelection.java': '2ccbc502a4421634eecac1f8471369c2b3639b9d706b7083aa10b92c3d0495ca', 'src/org/trillionnium/hepta/local/GeneralAppPreferences.java': '12aeb29410c9053b44969eb4e03b95e414fe30f4a470f1d98fd24acd38c569b9', 'src/org/trillionnium/hepta/local/GeneralAppSession.java': '92fb1cdb8f63c791f154a4b81005363433867244989b16c6fe54f7398261c2ee', 'src/org/trillionnium/hepta/local/LocalModelEngine.java': '3a8ca53ec387587cb435204b1ba2877358df6738da35ba94005ceee8bdfb9784', 'src/org/trillionnium/hepta/local/MainActivity.java': 'bbc24535a8151abaf58cccc415706c80865baff7d55e33c00ebf18b9e2cdefd6', 'src/org/trillionnium/hepta/local/OwnedGenerationScope.java': '57ce6743d9cb0ad1e92127483bd2c6567523e1eff815468113980ec2fb52203b', 'src/org/trillionnium/hepta/local/WarmTaskLateRecovery.java': '3466795bbf74702040ff84531c8cf12fb9ff492c10f3428a09eebab1de41f1f8', 'src/org/trillionnium/hepta/local/GeneralAppObservation.java': '3aeaf61141bc2809fad6133a7443d96e1fb58dd4fa8efe07d572f04b770ace45', 'src/org/trillionnium/hepta/local/GeneralAppActionHistory.java': '4d493445ad883e74745d5003fbd7e7978775c3065943997039fa46bd6ecd5f1c', 'src/org/trillionnium/hepta/local/GeneralAppCalculatorKeys.java': 'd163324b0ee9a5245cf02437e71a614e54e64fbdc4b7f437e3e67d6798445cd1', 'src/org/trillionnium/hepta/local/GeneralAppResource.java': '2b38222e1d610af8c57b27b35fc7b98494edfdfc604ebca20a7716cda9d136e2'}

def require_reviewed_product(manifest):
    need(type(manifest) is dict and all(manifest.get(path) == digest
         for path, digest in REVIEWED_PRODUCT_SOURCES.items()),
         'actual signed250 automatic-route/model implementation differs from the reviewed source')
    return manifest


def source_refs():
    return {p.name: {k: v for k, v in ref(p).items() if k != 'path'}
            for p in sorted(SOURCE.glob('*.py'))}


def sources(plan=None):
    path = ROOT / 'SOURCE-MANIFEST.json'
    value = obj(regular(path))
    need(value == dict(schema='hepta250.business.sources.v1', sources=source_refs()),
         'complete reviewed standalone business source closure differs')
    row = ref(path)
    if plan is not None:
        need(plan.get('source_manifest') == row, 'PLAN business sources changed')
    return row


def case_spec(case_id, profile, note_code=None, package=None):
    if case_id == cases.SMOKE:
        need(note_code is None and package in SMOKE_TARGETS, 'one observed user10 launcher from the frozen 54-App inventory required')
        return cases.case(case_id, profile, package=package), None
    need(package is None, 'package parameter belongs only to the read-only App smoke case')
    need(case_id == notally.CASE or note_code is None, 'note code belongs only to the Notes case')
    if case_id == calculator.CASE:
        goal = calculator.goal(dict(schema=calculator.REVISION + '.goal', model_profile=profile))
        return calculator.case_spec(cases, goal), goal
    if case_id == notally.CASE:
        goal = notally.goal(dict(schema=notally.REVISION + '.goal', model_profile=profile, note_code=note_code))
        return notally.case_spec(cases, goal), goal
    need(note_code is None, 'note code belongs only to the Notes case')
    need(case_id in (cases.CTRIP, cases.SHOPPING),
         'only reviewed Calculator, Notally note, Ctrip query and price query cases are active')
    return cases.case(case_id, profile), None


def validate_case(plan):
    spec, goal = case_spec(plan.get('case_id'), plan.get('expected_profile'),
                          (plan.get('scope_goal') or {}).get('note_code'),
                          plan.get('target_package') if plan.get('case_id') == cases.SMOKE else None)
    need(all(plan.get(k) == v for k, v in spec.items()) and plan.get('scope_goal') == goal,
         'exact owner, target, runtime or requested result scope differs')
    need(plan.get('selection_mode') == 'automatic' and plan.get('automatic_routing_required') is True
         and plan.get('target_is_posthoc_oracle_only') is True,
         'actual local model selection must be verified after Start; expected App is only an oracle')
    return spec, goal


def parent_context(plan, execute):
    bundle_ref, install_ref = plan['ordinary_bundle'], plan['installed_result']
    read_ref(bundle_ref)
    bundle = c.load_bundle(Path(bundle_ref['path']), bundle_ref['sha256'])
    signed = obj(read_ref(bundle['signed_result']))
    require_reviewed_product(obj(read_ref(signed['source_manifest'])))
    need(plan.get('target') == dict(source_manifest=signed['source_manifest']),
         'actual signed250 production source manifest differs')
    read_ref(install_ref)
    unused, installed, unused_inventory = c.load_install(
        Path(install_ref['path']), install_ref['sha256'], bundle)
    recovery_ref=plan['recovery_completion']
    read_ref(recovery_ref)
    c.load_recovery_completion(Path(recovery_ref['path']),recovery_ref['sha256'],bundle,install_ref)
    root = Path(bundle['root'])
    driver = ref(root / 'source/ordinary_task_driver.py')
    need(plan.get('installed') == installed and plan.get('controller_driver') == driver
         and plan.get('helper_dex') == bundle['helper'], 'actual250 installed/controller binding differs')
    session_root = root / 'source/sessions'
    session = Path(plan['controller_session'])
    need(plan.get('controller_session_root') == str(session_root)
         and session.is_absolute() and session.resolve() == session
         and session.parent == session_root and re.fullmatch('[A-Za-z0-9][A-Za-z0-9._-]{0,95}', session.name),
         'one fresh exact standalone controller session required')
    return sys.modules[__name__], plan


def load_context(path, digest, execute):
    raw = regular(path, 196608)
    need(re.fullmatch('[0-9a-f]{64}', digest) and sha(raw) == digest, 'exact reviewed PLAN SHA required')
    plan = obj(raw)
    need(plan.get('schema') == SCHEMA and plan.get('phone_operator') == 'root'
         and plan.get('automatic_retry') is False and plan.get('direct_model_worker_execution') is False
         and plan.get('host_business_app_input') is False
         and plan.get('fresh_phone_readiness_claimed') is False,
         'normal UI root-owned business PLAN required')
    sources(plan)
    validate_case(plan)
    common, parent = parent_context(plan, execute)
    return plan, common, parent


def load_driver(plan):
    global _driver, _driver_ref
    parent_context(plan, True)
    row = plan['controller_driver']
    read_ref(row)
    if _driver is None:
        spec = importlib.util.spec_from_file_location('_hepta236_business_ordinary', row['path'])
        value = importlib.util.module_from_spec(spec)
        sys.modules[spec.name] = value
        spec.loader.exec_module(value)
        read_ref(row)
        value.load_protocol()
        original_phone = value.Phone
        expected = dict(plan['installed'])
        class Installed250Phone(original_phone):
            def installed(self):
                actual = super().installed()
                need(actual == expected, 'fresh phone installation differs from actual INSTALL250')
                return actual
        value.Phone = Installed250Phone
        _driver, _driver_ref = value, row
    need(_driver_ref == row, 'a process cannot switch ordinary driver source')
    return _driver


def prepare(bundle_path, bundle_sha, install_path, install_sha, recovery_path, recovery_sha, case_id, profile, session_name, note_code=None, package=None):
    bundle = c.load_bundle(bundle_path, bundle_sha)
    unused, installed, unused_inventory = c.load_install(install_path, install_sha, bundle)
    c.load_recovery_completion(recovery_path,recovery_sha,bundle,ref(install_path))
    spec, goal = case_spec(case_id, profile, note_code, package)
    signed = obj(read_ref(bundle['signed_result']))
    session_root = Path(bundle['root']) / 'source/sessions'
    session = session_root / session_name
    need(not session.exists(), 'prepare before this fresh case controller exists')
    value = dict(spec, schema=SCHEMA, scope_goal=goal, source_manifest=sources(),
        ordinary_bundle=ref(bundle_path), installed_result=ref(install_path), recovery_completion=ref(recovery_path), installed=installed,
        target=dict(source_manifest=signed['source_manifest']),
        controller_driver=ref(Path(bundle['root']) / 'source/ordinary_task_driver.py'),
        helper_dex=bundle['helper'], controller_session=str(session), controller_session_root=str(session_root),
        selection_mode='automatic', automatic_routing_required=True, target_is_posthoc_oracle_only=True, phone_operator='root',
        automatic_retry=False, direct_model_worker_execution=False, host_business_app_input=False,
        fresh_phone_readiness_claimed=False)
    validate_case(value)
    parent_context(value, False)
    return value


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--binding', type=Path, required=True)
    p.add_argument('--binding-sha256', required=True)
    p.add_argument('--install-result', type=Path, required=True)
    p.add_argument('--install-sha256', required=True)
    p.add_argument('--recovery-result',type=Path,required=True)
    p.add_argument('--recovery-sha256',required=True)
    p.add_argument('--case', choices=(calculator.CASE, notally.CASE, cases.CTRIP, cases.SHOPPING, cases.SMOKE), required=True)
    p.add_argument('--profile', choices=cases.PROFILES, required=True)
    p.add_argument('--session-name', required=True)
    p.add_argument('--note-code')
    p.add_argument('--package')
    p.add_argument('--output', type=Path, required=True)
    a = p.parse_args()
    need(a.output.is_absolute() and a.output.resolve() == a.output and not a.output.exists(),
         'new absolute HOST PLAN output required')
    value = prepare(a.binding, a.binding_sha256, a.install_result, a.install_sha256,
                    a.recovery_result,a.recovery_sha256,a.case, a.profile, a.session_name, a.note_code, a.package)
    c.put(a.output, value)
    print(encode(dict(passed=True, plan=ref(a.output), phone_operations=0,
        business_pass_claimed=False, readiness_claimed=False)).decode(), end='')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
