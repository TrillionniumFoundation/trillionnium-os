"""Collect pending-update data through the frozen 238 read-only transport.

The original 238 inventory remains unchanged. A separate DTO records its origin.
This adapter has no install, recovery or UI entry; the caller must separately
qualify live resource absence and the signed product before any package update.
"""
import copy
import hashlib
import re

ORIGINAL_SCHEMA = 'hepta238.app-data-inventory.v1'

def need(value, message):
    if not value:
        raise ValueError(message)

def label_ok(label):
    need(type(label) is str and re.fullmatch(r'[a-z][a-z0-9-]{0,47}', label),
         'bounded observation label required')

def observation_boundary(c, phone, started_sequence):
    boundary = c.authority_boundary()
    need(type(phone.sequence) is int and phone.sequence > started_sequence >= 0,
         'original transport command counter did not advance')
    boundary['module_phone_operations'] = phone.sequence - started_sequence
    return boundary

def scope(c, policy):
    c.validate_policy(policy)
    root = 'files/general-app-v1/' + policy['task_id']
    protected = frozenset((c.JOURNAL, c.CONTROL, c.RUNTIME,
                           root + '/RESULT.json', root + '/task-owner.json'))
    absent = frozenset(c.OTHER_PENDING) | {c.CONTROL + '.bak', c.CONTROL + '.new'}
    paths = sorted(protected | absent | {c.LATCH})
    need(0 < len(paths) <= 128 and not (protected & absent), 'bounded disjoint scope required')
    return protected, absent, paths

def collect_protected(m, c, phone, policy, label):
    """Reuse the registered stdin protocol and the original A/F decoder."""
    label_ok(label)
    protected, absent, paths = scope(c, policy)
    started_sequence = phone.sequence
    phone.lock_check()
    need(phone.readonly_pending is None, 'another registered read is pending')
    payload = m.request_frame(m.reader_api(), [{p: 'body' for p in paths}])
    argv = ['run-as', m.APP, 'sh', '-c', m.read_script(m.reader_api(), phone.reader)]
    request_path = phone.output / (label + '-INPUT.frame')
    m.put(request_path, payload)
    request = m.ref(request_path)
    command_label = label + '-private'
    phone.readonly_pending = dict(argv=argv, label=command_label, input=payload, input_ref=request)
    try:
        raw = phone.read(argv, command_label, 30, read_input=payload)
    finally:
        phone.readonly_pending = None
    phone.lock_check()
    command = copy.deepcopy(phone.last_observation)
    need(type(command) is dict and set(command) == {'command', 'stdout'}, 'missing read receipt')
    need(m.read_ref(command['stdout']) == raw, 'original private stream differs')
    record = c.strict_object(m.read_ref(command['command']))
    need(record.get('exit_code') == 0 and record.get('stdout') == command['stdout']
         and record.get('stdin') == request and record.get('automatic_retry') is False,
         'registered original private command did not complete')
    bodies, entries = m.parse_idle_frame(raw, paths)
    need(all(bodies[p] is None and entries[p] is None for p in absent),
         'another pending marker or control transaction is present')
    owner = 'files/general-app-v1/' + policy['task_id'] + '/task-owner.json'
    need(all(bodies[p] is not None and entries[p] is not None for p in protected - {owner}),
         'a mandatory protected file is missing')
    for index, path in enumerate(paths):
        if bodies[path] is not None:
            target = phone.output / (label + '-protected-%03d.bin' % index)
            m.put(target, bodies[path]); entries[path]['original'] = m.ref(target)
    snapshot = dict(schema='hepta.pending-protected-observation.v1', entries=entries,
                    reader=phone.reader, request=request, original_command=command,
                    exact_238_request_and_frame_parser=True, automatic_retry=False,
                    phone_private_writes=0, **observation_boundary(c, phone, started_sequence))
    target = phone.output / (label + '-protected-observation.json')
    m.put(target, snapshot)
    return dict(bodies=bodies, entries=entries, reference=m.ref(target))

def entry_projection(entries):
    return {p: None if row is None else {k: copy.deepcopy(v) for k, v in row.items()
                                       if k != 'original'} for p, row in entries.items()}

def verify_origin(m, c, value, reference, hashed):
    saved = c.strict_object(m.read_ref(reference))
    need(saved == value, 'returned inventory differs from immutable original receipt')
    need(saved.get('schema') == ORIGINAL_SCHEMA and saved.get('complete') is True
         and saved.get('content_hashed') is hashed and saved.get('secret_body_exported') is False
         and saved.get('known_capability_paths_metadata_only') is True
         and saved.get('collection_method') == 'complete_names_batched_stat_hash_stat.v1'
         and saved.get('inventory_entry_cap') == 65536
         and saved.get('excluded_android_managed_paths') == ['cache', 'code_cache', 'lib'],
         'original complete 238 inventory contract differs')
    commands = saved.get('original_commands')
    need(type(commands) is dict and set(commands) == {
        'names-before', 'stat-before', 'hashes', 'symlinks', 'names-after', 'stat-after'},
        'full original command map is required')
    need(type(commands['stat-before']) is list and commands['stat-before']
         and type(commands['stat-after']) is list and commands['stat-after']
         and type(commands['hashes']) is list
         and (bool(commands['hashes']) if hashed else not commands['hashes'])
         and type(commands['symlinks']) is list, 'complete command coverage required')
    rows = [commands['names-before'], commands['names-after']]
    rows += commands['stat-before'] + commands['hashes'] + commands['stat-after']
    for link in commands['symlinks']:
        need(type(link) is dict and set(link) == {'path', 'original'}, 'symlink receipt differs')
        rows.append(link['original'])
    for row in rows:
        need(type(row) is dict and set(row) == {'command', 'stdout'}, 'command binding differs')
        record = c.strict_object(m.read_ref(row['command']))
        need(record.get('exit_code') == 0 and record.get('stdout') == row['stdout']
             and record.get('automatic_retry') is False, 'original inventory command failed')
        m.read_ref(row['stdout']); m.read_ref(record['stderr'])
    need(saved.get('source') == commands['stat-after'][-1], 'final inventory source differs')
    return saved

def inventory_dto(m, c, value, reference, policy):
    """New explicit DTO; the original receipt is not rewritten or relabelled."""
    saved = verify_origin(m, c, value, reference, True)
    dto = copy.deepcopy(saved)
    dto['schema'] = 'hepta239.pending-inventory.v1'
    dto['adapter_origin'] = dict(schema='hepta238-to-pending-inventory-adaptation.v1',
                                 original_schema=ORIGINAL_SCHEMA,
                                 original_receipt=copy.deepcopy(reference),
                                 original_receipt_unchanged=True, **c.authority_boundary())
    c.validate_inventory(dto, policy)
    return dto

def join_protected(c, policy, snapshot, inventory):
    unused_protected, unused_absent, paths = scope(c, policy)
    entries = inventory['entries']
    need(set(snapshot['bodies']) == set(snapshot['entries']) == set(paths),
         'protected read coverage differs')
    for path in paths:
        row, body = snapshot['entries'][path], snapshot['bodies'][path]
        if row is None:
            need(body is None and path not in entries, 'absent path appeared in inventory')
            continue
        actual = entries.get(path)
        need(type(actual) is dict and actual.get('kind') == 'file'
             and actual.get('metadata') == row['metadata']
             and actual.get('sha256') == row['sha256'] == hashlib.sha256(body).hexdigest(),
             'protected body or nine-field identity differs from inventory: ' + path)

def make_context(c, policy, installed, snapshot, inventory):
    protected, unused_absent, unused_paths = scope(c, policy)
    pins = {}
    for path in sorted(protected):
        row = snapshot['entries'][path]
        pins[path] = (dict(status='ABSENT') if row is None else
                      dict(status='PRESENT', file=copy.deepcopy(row['original']),
                           phone_stat7={k: row['metadata'][k] for k in c.STAT7_KEYS}))
    prefix = 'files/general-app-v1/' + policy['task_id'] + '/'
    children = {path[len(prefix):]: 'file' if row['kind'] == 'metadata_only' else row['kind']
                for path, row in inventory['entries'].items()
                if path.startswith(prefix) and '/' not in path[len(prefix):]}
    context = dict(schema='hepta239.pending-preservation-context.v1',
                   serial=policy['serial'], phone_boot=policy['phone_boot'], uid=policy['uid'],
                   task_id=policy['task_id'], generation=policy['generation'],
                   installed_before=copy.deepcopy(installed), protected_files=pins,
                   task_inventory=children)
    return c.validate_context(context, policy)

def collect(m, c, phone, policy, expected_installed, label, baseline_context=None):
    """Bracket full inventory by protected reads and full metadata recheck.

    Post-update collection supplies the frozen context and new qualified package
    identity. Preservation pins stay bound to the old context. Neither a saved
    framework sample nor this receipt grants live quiescence authority.
    """
    label_ok(label)
    c.validate_policy(policy)
    started_sequence = phone.sequence
    need(all(expected_installed.get(k) == policy[k] for k in ('serial', 'phone_boot', 'uid')),
         'expected installation must keep original App identity and boot')
    phone.lock_check()
    actual = phone.installed(label + '-installed-before')
    need(actual == expected_installed, 'installed identity differs before inventory')
    before = collect_protected(m, c, phone, policy, label + '-before')
    value, reference = phone.inventory(label + '-inventory', True)
    dto = inventory_dto(m, c, value, reference, policy)
    checked, checkref = phone.inventory(label + '-metadata-recheck', False)
    verify_origin(m, c, checked, checkref, False)
    need(m.project_metadata(value) == m.project_metadata(checked),
         'persistent metadata changed during full inventory recheck')
    after = collect_protected(m, c, phone, policy, label + '-after')
    need(before['bodies'] == after['bodies']
         and entry_projection(before['entries']) == entry_projection(after['entries']),
         'protected bytes or metadata changed around full inventory')
    join_protected(c, policy, before, dto)
    join_protected(c, policy, after, dto)
    context = (make_context(c, policy, actual, before, dto) if baseline_context is None else
               c.validate_context(copy.deepcopy(baseline_context), policy))
    c.validate_pending_inventory(dto, context, policy)
    need(phone.installed(label + '-installed-after') == actual,
         'installed identity changed during observation')
    phone.lock_check()
    dto_path = phone.output / (label + '-inventory-DTO.json')
    m.put(dto_path, dto)
    context_path = phone.output / (label + '-context.json')
    m.put(context_path, context)
    result = dict(schema='hepta.pending-observation-adapter.v1', collection_passed=True,
                  installed=actual, original_238_inventory=reference,
                  original_238_metadata_recheck=checkref, adapted_inventory=m.ref(dto_path),
                  context=m.ref(context_path), protected_before=before['reference'],
                  protected_after=after['reference'], protected_files_count=5,
                  full_inventory_entries=len(dto['entries']), original_inventory_unchanged=True,
                  all_nine_protected_metadata_fields_cross_checked=True,
                  phone_private_writes=0, install_calls=0, automatic_retry=False,
                  **observation_boundary(c, phone, started_sequence))
    result_path = phone.output / (label + '-COLLECTION.json')
    m.put(result_path, result)
    return dict(inventory=dto, context=context, result=result, reference=m.ref(result_path))

def compare_collections(m, c, before, after, policy):
    """Required cross-update comparison of every field in the full inventory.

    A successful post-update collection alone cannot establish preservation.
    This comparison checks content, membership and all nine metadata fields,
    including mode and gid that are outside the context's historical stat7.
    """
    for collection in (before, after):
        result = c.strict_object(m.read_ref(collection['reference']))
        need(result == collection['result'] and result.get('collection_passed') is True,
             'collection result differs from immutable receipt')
        need(c.strict_object(m.read_ref(result['context'])) == collection['context'],
             'collection context differs from immutable receipt')
        need(c.strict_object(m.read_ref(result['adapted_inventory'])) == collection['inventory'],
             'collection inventory differs from immutable receipt')
        origin = collection['inventory'].get('adapter_origin', {})
        need(origin.get('original_schema') == ORIGINAL_SCHEMA
             and origin.get('original_receipt') == result['original_238_inventory'],
             'collection original 238 receipt binding differs')
        original = c.strict_object(m.read_ref(result['original_238_inventory']))
        need(original.get('schema') == ORIGINAL_SCHEMA
             and original.get('entries') == collection['inventory']['entries'],
             'adaptation changed original inventory entries')
    need(before['context'] == after['context'], 'post-update context must keep frozen baseline pins')
    comparison = c.compare_saved_pending(before['inventory'], after['inventory'], before['context'], policy)
    comparison['before_collection'] = copy.deepcopy(before['reference'])
    comparison['after_collection'] = copy.deepcopy(after['reference'])
    comparison['cross_update_all_nine_metadata_fields_compared'] = True
    return comparison
