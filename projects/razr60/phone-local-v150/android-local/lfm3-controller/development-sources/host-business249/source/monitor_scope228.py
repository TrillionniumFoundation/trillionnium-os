"""Pure HOST observation policy. No transport, process or task mutation."""
import json
import re

SECTIONS = ('live_tasks', 'internal', 'visible', 'hidden')
PKG = 'org.trillionnium.hepta.local'
SCHEMA = 'hepta.explicit-agent.concurrent-main-observation.v2'


def need(ok, message):
    if not ok:
        raise ValueError(message)


def java_main(argv):
    """Parse app_process launch prefix; never search arguments to main()."""
    i = 1
    while i < len(argv) and argv[i].startswith('-'):
        option = argv[i]; i += 1
        if option == '--':
            break
        if option in ('-cp', '-classpath'):
            if i >= len(argv):
                return None
            i += 1
    if i >= len(argv) or not argv[i].startswith('/'):
        return None
    i += 1  # The actual unused parent-dir argument.
    while i < len(argv):
        option = argv[i]; i += 1
        if option in ('--zygote', '--start-system-server'):
            return None
        if option == '--application' or option.startswith('--nice-name='):
            continue
        if option.startswith('--'):
            return None
        return option if re.fullmatch(r'[A-Za-z_$][A-Za-z0-9_$]*(?:\.[A-Za-z_$][A-Za-z0-9_$]*)+', option) else None
    return None


def worker_census(text, state, main_class, owner_required=True):
    lines = text.splitlines()
    need(text.endswith('\n') and lines and lines[0].split() == ['UID', 'PID', 'PPID', 'ARGS'],
         'complete process columns required')
    rows, busy, ambient, owner = [], [], [], []
    seen = set()
    for line in lines[1:]:
        if not line.strip():
            continue
        parts = line.split(None, 3)
        need(len(parts) == 4 and all(p.isdigit() for p in parts[:3]) and parts[3], 'malformed process inventory row')
        uid, pid, ppid = map(int, parts[:3])
        need(pid > 0 and pid not in seen, 'duplicate/invalid process PID'); seen.add(pid)
        argv = parts[3].split(); executable = argv[0].rsplit('/', 1)[-1]
        row = dict(uid=uid, pid=pid, ppid=ppid, argv=parts[3]); rows.append(row)
        java = executable in ('app_process', 'app_process32', 'app_process64')
        entry = java_main(argv) if java else None
        native = executable.startswith('libhepta_') or executable in ('llama-cli', 'llama-server', 'llama-bench', 'geniex-cli')
        hepta_entry = entry is not None and ('hepta' in entry.lower() or 'mobiinfer' in entry.lower())
        exact_owner = (uid == 0 and pid == state.get('pid') and java and len(argv) == 4
                       and argv[1:] == ['/system/bin', main_class, state.get('remote')])
        if java:
            row['java_main_class'] = entry
        if exact_owner:
            owner.append(row)
        elif native or hepta_entry or java and entry is None:
            row['worker_classification'] = 'native_or_hepta_entry' if native or hepta_entry else 'unknown_java_launch_prefix'
            busy.append(row)
        elif executable.startswith('org.hepta.') or executable.startswith(PKG + ':'):
            # Keep the existing ambient-App distinction; this is not an idle
            # proof for a renamed process or an authorization for any input.
            row['internal_inference_activity'] = 'unknown_not_claimed_idle'; ambient.append(row)
    need(type(owner_required) is bool and len(owner) == (1 if owner_required else 0),
         'the exact owned helper presence differs from this observation phase')
    if not owner_required:
        need(all(row['pid'] != state.get('pid') for row in rows), 'original helper PID still present; absence unverified')
    return dict(busy=busy, ambient_apps=ambient, owned_helper=owner[0] if owner else None, process_count=len(rows),
                classification='executable_and_actual_java_main_not_payload',
                census_does_not_prove_helper_startticks_or_generation=True,
                required_identity_gate='the frozen live policy must succeed in the same transaction before input')


def snapshot(value, state, target):
    need(type(value) is dict and value.get('schema') == 'hepta.fresh-recovery-task-census.v1'
         and value.get('kernel_boot_id') == state['phone_boot']
         and value.get('historic_identity_reconstructed') is False, 'fresh complete task census domain required')
    need(type(target) is dict and target.get('user') == 10 and type(target.get('uid')) is int
         and target['uid'] // 100000 == 10, 'bound selected user/UID required')
    for key in ('recents_sha256', 'activities_sha256'):
        need(re.fullmatch(r'[0-9a-f]{64}', str(value.get(key))) is not None, 'complete census raw reference missing')
    tokens, owners = {}, {}
    for section in SECTIONS:
        rows = value.get(section)
        need(type(rows) is dict and len(rows) <= 4096, 'complete bounded task section required')
        for key, row in rows.items():
            need(type(key) is str and key.isdigit() and type(row) is dict
                 and type(row.get('task_id')) is int and row['task_id'] == int(key), 'task identity incomplete')
            token = row.get('dump_task_token')
            need(type(token) is str and re.fullmatch(r'[0-9a-f]+', token) is not None
                 and tokens.get(key, token) == token and owners.get(token, key) == key, 'task token identity incomplete or reused')
            tokens[key] = token; owners[token] = key
            names = [row.get('base_component'), row.get('activity_component')]
            names += [a.get('component') for a in row.get('activities', [])]
            package = any(type(n) is str and n.startswith(target['package'] + '/') for n in names)
            affinity = row.get('affinity')
            need(not (row.get('full_uid') == target['uid']
                      or type(affinity) is str and affinity.startswith(str(target['uid']) + ':')
                      or package and row.get('user_id') == target['user']), 'selected target task/Recent remains')
            need(not package or type(row.get('user_id')) is int, 'selected package task user unknown')
    own = value['live_tasks'].get(str(state['task']['task_id']))
    need(own is not None and own.get('dump_task_token') == state['task']['dump_task_token']
         and own.get('display_id') == state['display_id'] and state['display_id'] > 1,
         'controller task changed or escaped')
    return value


def unrelated_physical(value):
    """A complete live user-0 App/Recents join, never action authority.
    Unproved, detached, fragment and mixed containers retain exact comparison.
    """
    live, internal = value['live_tasks'], value['internal']; eligible = {}
    for key, current in live.items():
        row = internal.get(key)
        if row is None or current.get('user_id') != 0 or current.get('display_id') not in (0, 1):
            continue
        uid, base, activity = row.get('full_uid'), row.get('base_component'), row.get('activity_component')
        if type(uid) is not int or not 10000 <= uid < 90000 or uid == 10481:
            continue
        if type(base) is not str or type(activity) is not str or '/' not in base or '/' not in activity:
            continue
        package = base.split('/')[0]
        if package != activity.split('/')[0] or 'hepta' in package.lower() or package == 'org.trillionnium.owneropen':
            continue
        if row.get('user_id') != 0 or row.get('last_display_id') != current['display_id']:
            continue
        if (row.get('dump_task_token') != current.get('dump_task_token')
                or row.get('affinity') != str(uid) + ':' + package or current.get('affinity') != row.get('affinity')
                or current.get('observed_fragments')):
            continue
        parent = current.get('parent_task_id')
        if row.get('root_task_id') != (current['task_id'] if parent is None else parent):
            continue
        activities = current.get('activities')
        if type(activities) is not list or not activities:
            continue
        tokens = set(); complete = True
        for a in activities:
            token = a.get('dump_activity_token')
            complete &= (type(a.get('component')) is str and a['component'].startswith(package + '/')
                         and a.get('user_id') == 0 and a.get('task_id') == current['task_id']
                         and type(token) is str and re.fullmatch(r'[0-9a-f]+', token) is not None and token not in tokens)
            tokens.add(token)
        if not complete:
            continue
        if key in value['visible'] and value['visible'][key] != row:
            continue
        hidden = value['hidden'].get(key)
        if hidden is not None and hidden != {k: row[k] for k in ('task_id', 'dump_task_token', 'affinity')}:
            continue
        eligible[key] = ('app', current['task_id'], current['dump_task_token'], uid,
                         current['display_id'], row['root_task_id'], package, row['affinity'])
    for unused in range(len(live)):
        added = False
        for key, current in live.items():
            if key in eligible or key in internal or current.get('user_id') != 0 or current.get('display_id') not in (0, 1):
                continue
            if current.get('activities') != [] or current.get('observed_fragments'):
                continue
            children = [(k, v) for k, v in live.items() if v.get('parent_task_id') == current['task_id']]
            if not children or any(k not in eligible or v.get('display_id') != current['display_id'] for k, v in children):
                continue
            if key in value['visible'] or key in value['hidden']:
                continue
            eligible[key] = ('container', current['task_id'], current.get('dump_task_token'), current['display_id'],
                             current.get('parent_task_id'), current.get('affinity'))
            added = True
        if not added:
            break
    return eligible


def same_owner_physical_fragment_apps(census):
    """Prove an unrelated physical App from this census; not action authority."""
    sections = ('live_tasks', 'internal', 'visible', 'hidden')
    proved = {}
    for key, current in census['live_tasks'].items():
        fragments, row = current.get('observed_fragments'), census['internal'].get(key)
        if (type(fragments) is not list or not fragments or type(row) is not dict
                or 'parent_task_id' not in current or current['parent_task_id'] is not None
                or type(current.get('task_id')) is not int
                or type(current.get('user_id')) is not int or current['user_id'] != 0
                or type(row.get('user_id')) is not int or row['user_id'] != 0
                or type(current.get('display_id')) is not int or current['display_id'] not in (0, 1)
                or type(row.get('root_task_id')) is not int
                or type(row.get('last_display_id')) is not int):
            continue
        uid, base = row.get('full_uid'), row.get('base_component')
        if type(uid) is not int or type(base) is not str or '/' not in base:
            continue
        package = base.split('/')[0]
        fragment_tokens = []
        for fragment in fragments:
            if (type(fragment) is not dict or set(fragment) != {'token', 'uid', 'process'}
                    or type(fragment['uid']) is not int or fragment['uid'] != uid
                    or fragment['process'] != package or type(fragment['token']) is not str
                    or re.fullmatch('[0-9a-f]+', fragment['token']) is None):
                break
            fragment_tokens.append(fragment['token'])
        if len(fragment_tokens) != len(fragments):
            continue
        activities = current.get('activities')
        if (type(activities) is not list or not activities
                or any(type(a) is not dict or type(a.get('user_id')) is not int or a['user_id'] != 0
                       or type(a.get('task_id')) is not int or a['task_id'] != current['task_id']
                       for a in activities)):
            continue
        normalized = dict(census, live_tasks=dict(census['live_tasks']))
        normalized['live_tasks'][key] = dict(current, observed_fragments=[])
        identity = unrelated_physical(normalized).get(key)
        if identity is None or identity[0] != 'app':
            continue
        tokens = [current['dump_task_token']] + fragment_tokens
        tokens += [a['dump_activity_token'] for a in activities]
        if len(set(tokens)) != len(tokens):
            continue
        if any(other != key and any(r.get(field) == current['task_id']
                                   for field in ('task_id', 'root_task_id', 'parent_task_id'))
               for section in sections for other, r in census[section].items()):
            continue
        proved[key] = identity
    return proved


def require_same_owner_fragment_interval(before, after, before_apps, after_apps):
    """Check only identities touched by this observation exception.

    All live/Recent rows participate. No synthetic empty census, baseline
    replacement, phone input or retirement is inferred by this function.
    """
    relevant = set()
    for census, apps in ((before, before_apps), (after, after_apps)):
        for key in apps:
            row = census['live_tasks'][key]
            relevant.add(row['dump_task_token'])
            relevant.update(a['dump_activity_token'] for a in row['activities'])
            relevant.update(f['token'] for f in row['observed_fragments'])
    if not relevant:
        return {'examined_tokens': 0, 'shared_tokens': 0, 'scope': 'proved_fragment_apps_only'}

    # A retired/replaced App must not leave an otherwise eligible child whose
    # parent/root still names it, even if none of its string tokens survived.
    for key in set(before_apps) | set(after_apps):
        task_id = int(key)
        for census in (before, after):
            for section in ('live_tasks', 'internal', 'visible', 'hidden'):
                for other, row in census[section].items():
                    need(other == key or not any(row.get(field) == task_id for field in
                         ('task_id', 'root_task_id', 'parent_task_id')),
                         'same-owner fragment task retains an unproved cross-task parent/root reference')

    def field(row, name):
        if name not in row:
            return ('missing', '')
        value = row[name]
        return (type(value).__name__, json.dumps(value, sort_keys=True, separators=(',', ':'), ensure_ascii=False))

    def package(row, name):
        value = row.get(name)
        return ('package', value.split('/')[0]) if type(value) is str and '/' in value else field(row, name)

    def index(census):
        owners = {}
        def context(key):
            live, recent = census['live_tasks'].get(key, {}), census['internal'].get(key, {})
            return ((key in census['live_tasks']), key,
                    field(live, 'task_id'), field(live, 'user_id'), field(live, 'display_id'),
                    field(live, 'parent_task_id'), field(live, 'affinity'),
                    field(recent, 'user_id'), field(recent, 'full_uid'), field(recent, 'root_task_id'),
                    field(recent, 'last_display_id'), field(recent, 'affinity'), package(recent, 'base_component'))
        def add(token, owner):
            need(type(token) is str and re.fullmatch('[0-9a-f]+', token) is not None,
                 'fragment interval contains an unknown identity token')
            if token in relevant:
                owners.setdefault(token, set()).add(owner)
        for section in ('live_tasks', 'internal', 'visible', 'hidden'):
            for key, row in census[section].items():
                add(row['dump_task_token'], ('task',) + context(key))
        for key, row in census['live_tasks'].items():
            owner = context(key)
            activities, fragments = row.get('activities'), row.get('observed_fragments', [])
            need(type(activities) is list and type(fragments) is list,
                 'fragment interval requires complete activity and fragment identity lists')
            for activity in activities:
                need(type(activity) is dict, 'fragment interval activity identity unknown')
                add(activity.get('dump_activity_token'), ('activity',) + owner
                    + (field(activity, 'task_id'), field(activity, 'user_id'), field(activity, 'component')))
            for fragment in fragments:
                need(type(fragment) is dict, 'fragment interval organizer identity unknown')
                add(fragment.get('token'), ('fragment',) + owner
                    + (field(fragment, 'uid'), field(fragment, 'process')))
        need(all(len(values) == 1 for values in owners.values()),
             'same-owner fragment token has multiple task/activity/fragment owners')
        return {token: next(iter(values)) for token, values in owners.items()}

    old, current = index(before), index(after)
    need(relevant <= set(old) | set(current), 'proved fragment identity missing from complete interval')
    for token in set(old) & set(current):
        need(old[token] == current[token], 'same-owner fragment token identity changed or migrated')
    return {'examined_tokens': len(relevant), 'shared_tokens': len(set(old) & set(current)),
            'scope': 'proved_fragment_apps_only'}



def protected_tasks(value, state, eligible):
    excluded = set(eligible) | {str(state['task']['task_id'])}
    return {section: {key: row for key, row in value[section].items() if key not in excluded} for section in SECTIONS}


def require_concurrent_interval(before, after, state, target):
    snapshot(before, state, target); snapshot(after, state, target)
    a, b = unrelated_physical(before), unrelated_physical(after)
    fa, fb = same_owner_physical_fragment_apps(before), same_owner_physical_fragment_apps(after)
    a.update(fa); b.update(fb)
    prior_tokens = {row['dump_task_token']: key for section in SECTIONS for key, row in before[section].items()}
    for section in SECTIONS:
        for key, row in after[section].items():
            need(prior_tokens.get(row['dump_task_token'], key) == key, 'a previous task token reappeared as another task ID')
    for key in set(a) & set(b):
        need(a[key] == b[key], 'unrelated physical task token/UID/root/package identity changed')
    fragment_interval = require_same_owner_fragment_interval(before, after, fa, fb)
    need(protected_tasks(before, state, a) == protected_tasks(after, state, b),
         'nonphysical, unknown or unproved task projection changed; preserve evidence for ROOT review')
    own = str(state['task']['task_id'])
    changed = {section: sorted(key for key in set(before[section]) | set(after[section])
                               if key != own and before[section].get(key) != after[section].get(key)) for section in SECTIONS}
    need(all(set(ids) <= set(a) | set(b) for ids in changed.values()), 'task change outside proved physical set')
    return dict(schema=SCHEMA, protected_noncontroller_scope_unchanged=True,
                whole_noncontroller_projection_unchanged=not any(changed.values()),
                before_proved_physical_ids=sorted(a), after_proved_physical_ids=sorted(b),
                same_owner_fragment_ids_before=sorted(fa), same_owner_fragment_ids_after=sorted(fb),
                same_owner_fragment_token_continuity=fragment_interval,
                observed_unrelated_physical_changes=changed, unknown_rows_ignored=False,
                task_mutation_authority=False, main_screen_input_authority=False,
                missing_dormant_or_fragment_proof_remains_strict=True)


# Automatic routing has no selected target before the real App reply.
# These distinct functions retain every census/owner/token/protected-task check;
# they do not synthesize a UID or weaken the original selected-target helpers.
def unselected_snapshot(value, state):
    need(type(value) is dict and value.get('schema') == 'hepta.fresh-recovery-task-census.v1'
         and value.get('kernel_boot_id') == state['phone_boot']
         and value.get('historic_identity_reconstructed') is False, 'fresh complete task census domain required')
    for key in ('recents_sha256', 'activities_sha256'):
        need(re.fullmatch(r'[0-9a-f]{64}', str(value.get(key))) is not None, 'complete census raw reference missing')
    tokens, owners = {}, {}
    for section in SECTIONS:
        rows = value.get(section)
        need(type(rows) is dict and len(rows) <= 4096, 'complete bounded task section required')
        for key, row in rows.items():
            need(type(key) is str and key.isdigit() and type(row) is dict
                 and type(row.get('task_id')) is int and row['task_id'] == int(key), 'task identity incomplete')
            token = row.get('dump_task_token')
            need(type(token) is str and re.fullmatch(r'[0-9a-f]+', token) is not None
                 and tokens.get(key, token) == token and owners.get(token, key) == key, 'task token identity incomplete or reused')
            tokens[key] = token; owners[token] = key
    own = value['live_tasks'].get(str(state['task']['task_id']))
    need(own is not None and own.get('dump_task_token') == state['task']['dump_task_token']
         and own.get('display_id') == state['display_id'] and state['display_id'] > 1,
         'controller task changed or escaped')
    return value


def require_unselected_interval(before, after, state):
    unselected_snapshot(before, state); unselected_snapshot(after, state)
    a, b = unrelated_physical(before), unrelated_physical(after)
    fa, fb = same_owner_physical_fragment_apps(before), same_owner_physical_fragment_apps(after)
    a.update(fa); b.update(fb)
    prior_tokens = {row['dump_task_token']: key for section in SECTIONS for key, row in before[section].items()}
    for section in SECTIONS:
        for key, row in after[section].items():
            need(prior_tokens.get(row['dump_task_token'], key) == key, 'a previous task token reappeared as another task ID')
    for key in set(a) & set(b):
        need(a[key] == b[key], 'unrelated physical task token/UID/root/package identity changed')
    fragment_interval = require_same_owner_fragment_interval(before, after, fa, fb)
    need(protected_tasks(before, state, a) == protected_tasks(after, state, b),
         'nonphysical, unknown or unproved task projection changed; preserve evidence for ROOT review')
    own = str(state['task']['task_id'])
    changed = {section: sorted(key for key in set(before[section]) | set(after[section])
                               if key != own and before[section].get(key) != after[section].get(key)) for section in SECTIONS}
    need(all(set(ids) <= set(a) | set(b) for ids in changed.values()), 'task change outside proved physical set')
    return dict(schema=SCHEMA, protected_noncontroller_scope_unchanged=True,
                whole_noncontroller_projection_unchanged=not any(changed.values()),
                before_proved_physical_ids=sorted(a), after_proved_physical_ids=sorted(b),
                same_owner_fragment_ids_before=sorted(fa), same_owner_fragment_ids_after=sorted(fb),
                same_owner_fragment_token_continuity=fragment_interval,
                observed_unrelated_physical_changes=changed, unknown_rows_ignored=False,
                task_mutation_authority=False, main_screen_input_authority=False,
                missing_dormant_or_fragment_proof_remains_strict=True)

