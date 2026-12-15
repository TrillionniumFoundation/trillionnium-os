"""Pure confirmation-time join of an active owned App, fresh task census and
original complete AX window proofs. This is observation scope only. Terminal
absence, the ordinary controller, physical guards and App dispatch stay intact.
"""
import hashlib
import re
import struct
import monitor_scope228 as base

SCHEMA = 'hepta228.notally-active-owned-observation.v1'
UUID = re.compile('[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}')
HASH = re.compile('[0-9a-f]{64}')
TOKEN = re.compile('[0-9a-f]+')
need = base.need


def number(value, minimum=0):
    need(type(value) is int and minimum <= value <= (1 << 63) - 1, 'exact bounded integer required')
    return value


def component(value):
    need(type(value) is str and value.count('/') == 1, 'complete App component required')
    package, name = value.split('/')
    need(re.fullmatch('[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+', package)
         and re.fullmatch('[A-Za-z_$.][A-Za-z0-9_.$]*', name), 'App component syntax differs')
    return package + '/' + (package + name if name.startswith('.') else name)


def window_join(e, binding, lease, observation):
    """Join original producer evidence; serialized tokens are never permits.
    The original proof may have expired while awaiting human review. Fresh
    task census is checked separately, and the App must obtain fresh original
    window proofs and graphs again when it consumes its approval nonce.
    """
    target = binding['target']
    need(lease['state'] == 'ACTIVE' and lease['spawn_attempted'] is True
         and lease['launch_attempted'] is True and lease['model_begin_attempted'] is True
         and lease['model_cleanup'] is None, 'only the active running owner may await confirmation')
    response = lease['last_response']
    need(type(response) is dict and response.get('ok') is True and response.get('state') == 'ACTIVE'
         and response.get('expires_elapsed_ms') == lease['expires_elapsed_ms']
         and response.get('profile_current_identity_verified') is True
         and response.get('public_scope_admission_retired') is False
         and response.get('public_scope_closing') is False, 'active original root response required')
    e.result_identity(observation, 'hepta.general-app-observation.v1', lease)
    need(observation['owner_sha256'] == lease['owner_sha256'] == binding['instruction_sha256']
         and observation['authorization_sha256'] == lease['authorization_sha256']
         and observation['target_sha256'] == lease['target_sha256'] == target['sha256']
         and observation['display_id'] == lease['display_id'] > 1
         and observation.get('complete') is True and observation.get('requires_fresh_action_validation') is True
         and observation.get('physical_input_count') == 0, 'original owned observation context differs')
    e._complete_nodes(observation, target)
    started = number(observation['started_elapsed_ms'])
    finished = number(observation['finished_elapsed_ms'], started)
    need(lease['created_elapsed_ms'] <= started <= finished < lease['expires_elapsed_ms'],
         'observation is outside the original task lifetime')
    keys = {'schema','source','generation','target_identity_sha256','proof_id','task_token_id',
            'display_id','window_id','task_id','parent_task_id','user_id','user_serial','full_uid',
            'observed_elapsed_ms','expires_elapsed_ms','proof_sha256',
            'serialized_token_is_authority','grants_action_authority'}
    proof_values = []
    for key in ('window_before', 'window_after'):
        proof = observation.get(key)
        need(type(proof) is dict and set(proof) == keys
             and proof['schema'] == 'hepta.profile-window-ownership.v1'
             and proof['source'] == 'observed_accessibility_task_id_and_fresh_privileged_leaf'
             and proof['generation'] == lease['generation']
             and proof['target_identity_sha256'] == target['sha256']
             and proof['serialized_token_is_authority'] is False
             and proof['grants_action_authority'] is False, 'original complete root window proof required')
        for name in ('generation','task_token_id','proof_id'):
            need(type(proof[name]) is str and UUID.fullmatch(proof[name]), 'root window identity malformed')
        for name in ('target_identity_sha256','proof_sha256'):
            need(type(proof[name]) is str and HASH.fullmatch(proof[name]), 'root window digest malformed')
        pairs = (('display_id','display_id'), ('window_id','window_id'), ('task_id','task_id_android'))
        for name, field in pairs:
            need(number(proof[name]) == number(observation[field]), 'AX and privileged task/window differ')
        for name, field in (('user_id','user'),('user_serial','serial'),('full_uid','uid')):
            need(number(proof[name]) == target[field], 'root window installation user/UID differs')
        parent = number(proof['parent_task_id'], 1)
        need(parent != proof['task_id'] and proof['task_id'] > 0 and proof['display_id'] > 1,
             'one distinct owned parent and App leaf required')
        at, expiry = number(proof['observed_elapsed_ms']), number(proof['expires_elapsed_ms'])
        need(started <= at <= finished < expiry <= at + 10000, 'original window proof did not cover its AX capture')
        def utf(value):
            raw = value.encode('ascii', 'strict')
            need(len(raw) < 65536, 'bounded canonical proof field')
            return struct.pack('>H', len(raw)) + raw
        raw = b''.join(utf(proof[name]) for name in
                      ('schema','generation','target_identity_sha256','proof_id','task_token_id'))
        raw += b''.join(struct.pack('>i', proof[name]) for name in
                        ('display_id','window_id','task_id','parent_task_id','user_id'))
        raw += struct.pack('>qiqq', proof['user_serial'], proof['full_uid'], at, expiry)
        need(hashlib.sha256(raw).hexdigest() == proof['proof_sha256'], 'original canonical root proof digest differs')
        proof_values.append(proof)
    first, last = proof_values
    need(first['task_token_id'] == last['task_token_id']
         and first['parent_task_id'] == last['parent_task_id']
         and first['observed_elapsed_ms'] <= last['observed_elapsed_ms'],
         'original AX capture crossed owned task identities')
    return dict(schema=SCHEMA + '.owner', owner_task_id=lease['task_id'], generation=lease['generation'],
        owner_sha256=lease['owner_sha256'], authorization_sha256=lease['authorization_sha256'],
        target_sha256=target['sha256'], display_id=observation['display_id'],
        leaf_task_id=observation['task_id_android'], root_task_id=last['parent_task_id'],
        window_id=observation['window_id'], retained_task_token_id=last['task_token_id'],
        window_before=first, window_after=last, original_lease_expires_elapsed_ms=lease['expires_elapsed_ms'],
        observation_only=True, grants_action_authority=False)


def selected(row, target):
    names = [row.get('base_component'), row.get('activity_component')]
    names += [a.get('component') for a in row.get('activities', [])]
    package = any(type(name) is str and name.startswith(target['package'] + '/') for name in names)
    need(not package or type(row.get('user_id')) is int, 'selected package has unknown user')
    affinity = row.get('affinity')
    return (row.get('full_uid') == target['uid']
            or type(affinity) is str and affinity.startswith(str(target['uid']) + ':')
            or package and row.get('user_id') == target['user'])


def owned_projection(census, state, target, owner):
    base.unselected_snapshot(census, state)
    need(type(target) is dict and target['user'] == 10 and type(target['uid']) is int
         and target['uid'] // 100000 == 10 and 10000 <= target['uid'] % 100000 < 90000,
         'exact user10 full installation UID required')
    need(owner.get('schema') == SCHEMA + '.owner' and owner.get('target_sha256') == target['sha256']
         and owner.get('observation_only') is True and owner.get('grants_action_authority') is False,
         'same original observation owner required')
    root_id, leaf_id, display = (number(owner[k], 1) for k in ('root_task_id','leaf_task_id','display_id'))
    need(display > 1 and display != state['display_id'] and root_id != leaf_id
         and state['task']['task_id'] not in (root_id, leaf_id), 'business and controller displays/tasks must be distinct')
    ids = {str(root_id), str(leaf_id)}
    live = census['live_tasks']
    root, leaf = live.get(str(root_id)), live.get(str(leaf_id))
    need(type(root) is dict and type(leaf) is dict, 'current original App root/leaf is absent')
    need({key for key,row in live.items() if row.get('display_id') == display} == ids,
         'another or missing task exists on the owned business display')
    need(root.get('parent_task_id') is None and root.get('user_id') == 0
         and root.get('display_id') == display and root.get('activities') == []
         and root.get('observed_fragments', []) == [] and root.get('affinity') is None,
         'owned root is not the original empty user0 container')
    affinity = str(target['uid']) + ':' + target['package']
    need(leaf.get('parent_task_id') == root_id and leaf.get('user_id') == target['user']
         and leaf.get('display_id') == display and leaf.get('affinity') == affinity
         and leaf.get('observed_fragments', []) == [], 'owned leaf escaped or has unproved fragments')
    activities = leaf.get('activities')
    need(type(activities) is list and 1 <= len(activities) <= 128, 'complete bounded owned App activities required')
    activity_tokens = set()
    for row in activities:
        need(type(row) is dict and row.get('user_id') == target['user']
             and row.get('task_id') == leaf_id and component(row.get('component')).startswith(target['package'] + '/')
             and type(row.get('dump_activity_token')) is str and TOKEN.fullmatch(row['dump_activity_token'])
             and row['dump_activity_token'] not in activity_tokens, 'foreign or ambiguous owned activity')
        activity_tokens.add(row['dump_activity_token'])
    recent = census['internal'].get(str(leaf_id))
    need(type(recent) is dict and recent.get('full_uid') == target['uid']
         and recent.get('user_id') == target['user'] and recent.get('root_task_id') == root_id
         and recent.get('last_display_id') == display and recent.get('affinity') == affinity
         and recent.get('dump_task_token') == leaf['dump_task_token']
         and component(recent.get('base_component')) == component(target['component'])
         and component(recent.get('activity_component')).startswith(target['package'] + '/'),
         'current owned App/Recent full UID, root, launcher or token differs')
    need(all(str(root_id) not in census[s] for s in ('internal','visible','hidden')),
         'empty owned container unexpectedly appears in Recents')
    visible, hidden = census['visible'].get(str(leaf_id)), census['hidden'].get(str(leaf_id))
    need(visible is None or visible == recent, 'owned visible Recent differs')
    need(hidden is None or hidden == {k: recent[k] for k in ('task_id','dump_task_token','affinity')},
         'owned hidden Recent differs')
    for section in base.SECTIONS:
        for key,row in census[section].items():
            need(not selected(row,target) or key == str(leaf_id), 'selected App has a task outside the exact active leaf')
            if key not in ids:
                need(not any(row.get(field) in (root_id,leaf_id) for field in
                             ('task_id','parent_task_id','root_task_id')), 'foreign task references the owned root/leaf')
    identity = dict(owner_task_id=owner['owner_task_id'],generation=owner['generation'],
        target_sha256=target['sha256'],display_id=display,user_id=target['user'],full_uid=target['uid'],
        root_task_id=root_id,root_dump_task_token=root['dump_task_token'],
        leaf_task_id=leaf_id,leaf_dump_task_token=leaf['dump_task_token'],
        affinity=affinity,base_component=component(recent['base_component']),
        retained_task_token_id=owner['retained_task_token_id'])
    return ids, identity


def token_owners(census, relevant):
    """Do not allow retained task/activity tokens to migrate to another owner."""
    result = {}
    def add(token, identity):
        if token not in relevant:
            return
        previous = result.get(token)
        need(previous is None or previous == identity, 'owned token has multiple task/activity/fragment owners')
        result[token] = identity
    for section in base.SECTIONS:
        for key,row in census[section].items():
            add(row['dump_task_token'], ('task', key))
    for key,row in census['live_tasks'].items():
        for activity in row.get('activities', []):
            add(activity.get('dump_activity_token'), ('activity', key, activity.get('task_id'),
                activity.get('user_id'), activity.get('component')))
        for fragment in row.get('observed_fragments', []):
            add(fragment.get('token'), ('fragment', key, fragment.get('uid'), fragment.get('process')))
    return result


def interval(before, after, state, before_owned, after_owned):
    a, b = base.unrelated_physical(before), base.unrelated_physical(after)
    fa, fb = base.same_owner_physical_fragment_apps(before), base.same_owner_physical_fragment_apps(after)
    a.update(fa); b.update(fb)
    prior_tokens = {row['dump_task_token']:key for section in base.SECTIONS for key,row in before[section].items()}
    for section in base.SECTIONS:
        for key,row in after[section].items():
            need(prior_tokens.get(row['dump_task_token'],key) == key, 'a previous task token reappeared as another task ID')
    for key in set(a) & set(b):
        need(a[key] == b[key], 'unrelated physical task identity changed')
    fragments = base.require_same_owner_fragment_interval(before,after,fa,fb)
    def protected(census, physical, owned):
        excluded = set(physical) | set(owned) | {str(state['task']['task_id'])}
        return {section:{key:row for key,row in census[section].items() if key not in excluded}
                for section in base.SECTIONS}
    need(protected(before,a,before_owned) == protected(after,b,after_owned),
         'nonphysical, unknown or unproved task projection changed outside the exact active owner')
    changed = {section:sorted(key for key in set(before[section]) | set(after[section])
                             if key != str(state['task']['task_id'])
                             and before[section].get(key) != after[section].get(key)) for section in base.SECTIONS}
    allowed = set(a) | set(b) | set(before_owned) | set(after_owned)
    need(all(set(keys) <= allowed for keys in changed.values()), 'task change outside proved physical/active-owned scope')
    relevant = set()
    for census, owned in ((before,before_owned),(after,after_owned)):
        for key in owned:
            row = census['live_tasks'][key]
            relevant.add(row['dump_task_token'])
            relevant.update(x['dump_activity_token'] for x in row['activities'])
    old, new = token_owners(before,relevant), token_owners(after,relevant)
    for token in set(old) & set(new):
        need(old[token] == new[token], 'owned task/activity token migrated or changed identity')
    return dict(schema=SCHEMA,protected_noncontroller_nonowner_scope_unchanged=True,
        before_owned_ids=sorted(before_owned),after_owned_ids=sorted(after_owned),
        before_proved_physical_ids=sorted(a),after_proved_physical_ids=sorted(b),
        same_owner_fragment_token_continuity=fragments,observed_changes=changed,
        unknown_rows_ignored=False,task_mutation_authority=False,main_screen_input_authority=False,
        original_terminal_absence_policy_unchanged=True)


def require_started_interval(before, after, state, target, owner):
    base.snapshot(before,state,target)
    ids, identity = owned_projection(after,state,target,owner)
    need(all(key not in before[section] for section in base.SECTIONS for key in ids),
         'active task IDs existed before the original Start')
    for section in base.SECTIONS:
        for row in before[section].values():
            need(not any(str(row.get(field)) in ids for field in ('parent_task_id','root_task_id')),
                 'pre-Start task references the claimed new owner')
    proof = interval(before,after,state,set(),ids)
    proof.update(active_owned_identity=identity,selected_target_absent_before_Start=True)
    return proof


def require_active_interval(before, after, state, target, owner):
    a, old = owned_projection(before,state,target,owner)
    b, new = owned_projection(after,state,target,owner)
    need(old == new, 'the active root/leaf identity changed during confirmation')
    proof = interval(before,after,state,a,b)
    proof.update(active_owned_identity=new,selected_target_absent_before_Start=False)
    return proof

