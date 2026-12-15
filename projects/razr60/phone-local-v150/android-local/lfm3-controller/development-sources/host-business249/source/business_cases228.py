"""Pure HOST case declarations; no installed identity or phone capability."""
import hashlib
import re

PROFILES = ('qwen3.5-4b-q4_0', 'lfm3-1.7b-qad-q4_0', 'lfm2.5-8b-a1b-q4_0', 'minicpm47-35b-a3b-mobi047')
NOTES = 'notes-save-reopen'
CTRIP = 'general-ctrip-20261220-beijing-shanghai'
SHOPPING = 'general-xiaomi-ax3000t-price'
SMOKE = 'general-selected-home-smoke'
CTRIP_OWNER = '在携程查询2026-12-20北京到上海单程机票，1名成人，读取真实航班和票价。只查询，不预订、不提交订单、不支付。'
SHOPPING_OWNER = '在小米商城查看AX3000T价格'


def need(value, message):
    if not value:
        raise ValueError(message)


def runtime(profile):
    need(profile in PROFILES, 'one configured local text profile required')
    return dict(schema='hepta.local-runtime.v2', model_profile=profile, compute='npu', context_tokens=8192, threads=4)


def notes_instruction(title, body):
    need(type(title) is str and re.fullmatch(r'Hepta218本机测试-[0-9a-f]{12}', title), 'unique218 harmless note title required')
    need(body == '这是一条本机模型后台验收笔记。核对码：' + title.rsplit('-', 1)[1] + '。', 'exact harmless note body required')
    return ('在已选的工作资料 Moto笔记应用新建一条测试笔记。标题为“' + title + '”，正文为“' + body +
            '”。保存后返回笔记列表，再重新打开标题完全相同的这条笔记，读取并核对标题和正文都与上述内容一致，然后报告完成。保留其他笔记。')


def smoke_instruction(package):
    need(type(package) is str and re.fullmatch(r'[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+', package), 'exact launcher package required')
    return ('请使用 ' + package + '，只读取当前页面可见的导航栏目名称。只允许打开、等待、结束。'
            '如果当前页面要求登录，只报告需要登录并停止；否则在最终 summary 中仅输出一个 JSON 字符串数组，'
            '数组成员是当前页面原样可见的导航栏目名称。不修改设置、不发送消息、不购买。')


def case(case_id, profile, note_suffix=None, package=None):
    selected = runtime(profile)
    if case_id == NOTES:
        need(type(note_suffix) is str and re.fullmatch('[0-9a-f]{12}', note_suffix), 'new note suffix required')
        title = 'Hepta218本机测试-' + note_suffix
        note = dict(title=title, body='这是一条本机模型后台验收笔记。核对码：' + note_suffix + '。')
        target, route, instruction = 'com.motorola.stylus', 'general', notes_instruction(**note)
        acceptance = 'accepted local-model edits, save/leave, unique exact-title reopen, fresh title/body AX readback, cleanup'
    elif case_id == CTRIP:
        target, route, instruction, note = 'ctrip.android.view', 'general', CTRIP_OWNER, None
        acceptance = 'General App local-model query; success requires a separately qualified route/date/adult/flight/fare oracle; native Ctrip proof is not reused'
    elif case_id == SHOPPING:
        target, route, instruction, note = 'com.xiaomi.shop', 'general', SHOPPING_OWNER, None
        acceptance = 'current complete AX3000T search-card displayed price; no stock, SKU, checkout, order or payment claim'
    else:
        need(case_id == SMOKE, 'unknown business case')
        target, route, instruction, note = package, 'general', smoke_instruction(package), None
        acceptance = 'owned launch, complete AX, exact local-model visible-label report, zero business input attempts, cleanup'
    return dict(case_id=case_id, route=route, target_package=target, target_user=10, instruction=instruction,
        instruction_sha256=hashlib.sha256(instruction.encode()).hexdigest(), test_note=note,
        expected_profile=profile, expected_compute='npu', compute='npu', expected_runtime=selected,
        acceptance_scope=acceptance, order_or_payment_claimed=False)


def validate_case(value):
    expected = case(value.get('case_id'), value.get('expected_profile'),
        (value.get('test_note') or {}).get('title', '').rsplit('-', 1)[-1] if value.get('case_id') == NOTES else None,
        value.get('target_package') if value.get('case_id') == SMOKE else None)
    need(all(value.get(k) == v for k, v in expected.items()), 'complete exact case/profile/runtime/owner binding differs')
    return expected
