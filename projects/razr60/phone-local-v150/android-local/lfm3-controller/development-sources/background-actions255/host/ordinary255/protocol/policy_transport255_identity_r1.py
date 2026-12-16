"""Bound single-shell identity checks and framed policy reads; no device effects at import."""
import base64
import json
import math
import re
import shlex
import time
import uuid


def need(value, message):
    if not value:
        raise RuntimeError(message)


def guard(serial, boot):
    need(re.fullmatch(r'[A-Za-z0-9]+', serial) and
         re.fullmatch(r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}', boot), 'fixed physical identity malformed')
    return ('[ "$(getprop ro.serialno)" = '+shlex.quote(serial)+' ] || exit 97; '
            '[ "$(cat /proc/sys/kernel/random/boot_id)" = '+shlex.quote(boot)+' ] || exit 98; ')


def install(o, successor_ref):
    """Keep dynamic original allow(), wire(), lock, deadline and input-token checks."""
    original_command = o.Phone.command
    original_policy = o.owned.current_policy
    original_init = o.Phone.__init__
    need(not getattr(o, '_bounded_policy_transport', False), 'transport adapter already attached')

    def command(self, cmd, label, timeout=20, allowed=(0,)):
        need(type(cmd) is list and cmd and all(type(x) is str and '\0' not in x for x in cmd), 'command argv malformed')
        deadline = getattr(self, 'input_deadline', None) if cmd[0] == 'input' else None
        if cmd[0] == 'input':
            need(type(deadline) in (int, float) and time.monotonic() < deadline, 'fresh final input deadline required')
        self.allow(cmd)
        script = guard(o.SERIAL, o.PHONE_BOOT) + 'exec ' + shlex.join(cmd)
        return self.wire(['shell', '-T', script], label, timeout, allowed, deadline)

    def current_policy(phone, state, out, m, label):
        return policy(phone, state, out, m, label, o)

    def initialize(self, *args, **kwargs):
        original_init(self, *args, **kwargs)
        o.put(self.out/'TRANSPORT-ADAPTER.json', o.encoded(successor_ref))

    o.Phone.__init__ = initialize
    o.Phone.command = command
    o.owned.current_policy = current_policy
    o._bounded_policy_transport = True
    o._bounded_policy_transport_ref = successor_ref
    return {'original_command': original_command, 'original_current_policy': original_policy}


def batch_script(commands, serial, boot, nonce, first_index=0):
    need(re.fullmatch(r'[0-9a-f]{32}', nonce), 'batch nonce malformed')
    need(type(first_index) is int and 0 <= first_index <= 6, 'batch initial index malformed')
    lines = ['set -u']
    for index, cmd in enumerate(commands, first_index):
        tag = 'HEPTA_BATCH_'+nonce+'_'+str(index)
        lines += ["printf '%s\\n' "+shlex.quote(tag),
                  '( '+guard(serial, boot)+shlex.join(cmd)+
                  "; hepta_rc=$?; printf '\\000HEPTA_RC_"+nonce+"_%s\\n' \"$hepta_rc\"; ) | base64",
                  "printf '\\n%s\\n' "+shlex.quote('END_'+tag)]
    return '\n'.join(lines)


def parse_batch(raw, count, nonce):
    need(isinstance(raw, bytes) and len(raw) <= 2*1024*1024, 'batch output exceeds bound')
    cursor = 0
    result = []
    for index in range(count):
        tag = ('HEPTA_BATCH_'+nonce+'_'+str(index)).encode()
        start = tag+b'\n'
        need(raw[cursor:cursor+len(start)] == start, 'batch header/order missing')
        cursor += len(start)
        end = b'\nEND_'+tag+b'\n'
        stop = raw.find(end, cursor)
        need(stop >= cursor, 'batch trailer missing')
        encoded = raw[cursor:stop].replace(b'\n', b'').replace(b'\r', b'')
        payload = base64.b64decode(encoded, validate=True)
        trailer = re.search(rb'\x00HEPTA_RC_'+nonce.encode()+rb'_([0-9]{1,3})\n$', payload)
        need(trailer is not None and int(trailer[1]) <= 255, 'batch return code missing or identity guard failed')
        result.append((int(trailer[1]), payload[:trailer.start()]))
        cursor = stop+len(end)
    need(cursor == len(raw), 'unframed batch data')
    return result


def install_successor(o, successor_ref):
    """Explicit same-session replacement of policy reading, never the input path."""
    need(getattr(o, '_bounded_policy_transport', False)
         and not getattr(o, '_clock_policy_transport', False), 'original bounded adapter required once')
    original_policy = o.owned.current_policy
    original_init = o.Phone.__init__
    def current_policy(phone, state, out, m, label):
        return policy(phone, state, out, m, label, o)
    def initialize(self, *args, **kwargs):
        original_init(self, *args, **kwargs)
        o.put(self.out/'CLOCK-TRANSPORT-ADAPTER.json', o.encoded(successor_ref))
    o.Phone.__init__ = initialize
    o.owned.current_policy = current_policy
    o._bounded_policy_transport_ref = successor_ref
    o._clock_policy_transport = True
    return {'original_current_policy': original_policy}


def coalesced_identity_script(commands, serial, boot, nonce):
    """Read the same six bound identity records through one existing su call.

    This changes transport process startup only. Each record retains its own
    serial/boot guard and complete original frame, including both terminal
    reads. There are no writes, input events, signals or clock adjustments.
    """
    need(isinstance(commands, list) and len(commands) == 6,
         'complete owned identity command list required')
    terminal, created = commands[:2]
    need(isinstance(terminal, list) and len(terminal) == 2 and terminal[0] == 'cat'
         and re.fullmatch(r'/data/local/tmp/hepta-vdisplay-profile-[0-9a-f]{32}/terminal\.json', terminal[1]),
         'owned terminal path required')
    remote = terminal[1].rsplit('/', 1)[0]
    need(created == ['cat', remote + '/created.json'] and commands[5] == terminal,
         'same owned directory and terminal bracket required')
    plain = [terminal, created]
    pid = None
    for cmd, leaf in zip(commands[2:5], ('stat', 'status', 'cmdline')):
        need(isinstance(cmd, list) and len(cmd) == 5
             and cmd[:4] == ['run-as', 'org.trillionnium.hepta.local', 'su', '-c']
             and isinstance(cmd[4], str), 'original owned helper identity reader required')
        inner = shlex.split(cmd[4])
        need(len(inner) == 2 and inner[0] == 'cat', 'one read-only identity leaf required')
        match = re.fullmatch(r'/proc/([1-9][0-9]*)/' + leaf, inner[1])
        need(match is not None and 1 < int(match[1]) <= 2147483647,
             'exact helper PID and identity leaf required')
        current = int(match[1])
        need(pid is None or current == pid, 'one helper PID required')
        pid = current
        plain.append(inner)
    plain.append(terminal)
    script = batch_script(plain, serial, boot, nonce, first_index=1)
    return shlex.join(['run-as', 'org.trillionnium.hepta.local', 'su', '-c', script])


def response_identity_script(response_command, identity_commands, serial, boot, nonce, request):
    """Substring presence only avoids unnecessary reads; host JSON decides the nonce."""
    need(len(identity_commands) == 6 and re.fullmatch('[0-9a-f]{32}', nonce)
         and re.fullmatch(r'[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}', request),
         'response/identity batch identity malformed')
    tag = 'HEPTA_BATCH_'+nonce+'_0'
    capture = ('hepta_response_b64=$( ( '+guard(serial, boot)+shlex.join(response_command)+
               "; hepta_rc=$?; printf '\\000HEPTA_RC_"+nonce+"_%s\\n' \"$hepta_rc\"; ) | base64 )")
    # Capture base64, not JSON: shell substitution cannot discard original trailing
    # newlines or NUL bytes. The response plus status is decoded only by the host.
    lines = ['set -u', capture, "printf '%s\\n' "+shlex.quote(tag),
             "printf '%s\\n' \"$hepta_response_b64\"",
             "printf '\\n%s\\n' "+shlex.quote('END_'+tag),
             "if printf '%s' \"$hepta_response_b64\" | base64 -d | grep -F -q "+shlex.quote(request)+"; then"]
    lines += [coalesced_identity_script(identity_commands, serial, boot, nonce)]
    lines += ['fi']
    return '\n'.join(lines)


def parse_response_identity(raw, nonce):
    need(isinstance(raw, bytes), 'response/identity transport must be bytes')
    last = ('\nEND_HEPTA_BATCH_'+nonce+'_6\n').encode()
    # The parser still verifies every header, return code, delimiter and complete
    # byte cursor. No partial 2..6-frame response or unframed trailer is accepted.
    return parse_batch(raw, 7 if raw.endswith(last) else 1, nonce)


def policy(phone, state, out, m, label, o):
    owned = o.owned
    remote = state.get('remote')
    need(type(state.get('display_id')) is int and state['display_id'] > 1 and phone.outer_display == state['display_id'],
         'policy display binding missing')
    request = str(uuid.uuid4())
    request_script = owned.policy_request_script(remote, request)
    deadline = time.monotonic()+5
    m.put(out/(label+'-request.json'), m.encoded(dict(policy_request_id=request, generation=state['generation'],
        display_id=state['display_id'], request_host_monotonic=time.monotonic(), acceptance_deadline_host_monotonic=deadline,
        hard_wall_return_bound_claimed=False, device_request_time_is_helper_observed=True,
        phone_input_authority_added=False, transport_adapter=o._bounded_policy_transport_ref)))
    def command(argv, name, allowed=(0,)):
        remaining = deadline-time.monotonic()
        need(remaining > 0, 'original five-second policy request deadline exhausted')
        return phone.command(argv, name, timeout=remaining, allowed=allowed)
    phone.scripts.add(request_script)
    command(['sh','-c',request_script], label+'-request')
    pid = state['pid']
    need(type(pid) is int and pid > 1, 'helper pid malformed')
    commands = [
        ['cat',remote+'/terminal.json'], ['cat',remote+'/created.json'],
        *[['run-as',m.PKG,'su','-c',shlex.join(['cat','/proc/'+str(pid)+'/'+name])]
          for name in ('stat','status','cmdline')],
        ['cat',remote+'/terminal.json']]
    phone.scripts.add('cat /proc/uptime')
    for cmd in commands:
        phone.allow(cmd)
    response_command = ['head','-c','131073',remote+'/policy-observation.json']
    poll_commands = [response_command] + commands
    polls = 0
    while time.monotonic() < deadline:
        polls += 1
        phone.allow(response_command)
        # The first complete frame is always retained. Only a nonce substring
        # hint enables the remaining read-only identity frames. Acceptance still
        # requires exact JSON nonce equality and the complete original parser.
        nonce = uuid.uuid4().hex
        script = response_identity_script(response_command, commands, o.SERIAL, o.PHONE_BOOT, nonce, request)
        started = time.monotonic()
        need(started < deadline, 'original five-second policy request deadline exhausted')
        _, raw = phone.wire(['shell','-T',script], label+'-response-identity-batch-'+str(polls),
                            timeout=deadline-started, deadline=deadline)
        rows = parse_response_identity(raw, nonce)
        code, response = rows[0]
        need(code in (0,1), 'policy response read or identity guard failed')
        if code == 0 and response:
            need(len(response) <= 131072, 'policy response exceeds complete receipt bound')
            value = json.loads(response)
            if value.get('policy_request_id') == request:
                need(len(rows) == 7, 'matching policy nonce lacks the complete identity batch')
                identity_rows = rows[1:]
                replay_rows = list(zip(commands[:5],identity_rows[:5]))
                class Replay:
                    def command(self, argv, name, timeout=20, allowed=(0,)):
                        need(replay_rows, 'unexpected policy identity replay command')
                        wanted, result = replay_rows.pop(0)
                        need(argv == wanted and result[0] in allowed, 'policy identity replay order/exit differs')
                        return result
                owned.helper_identity(Replay(),state,out,m,label)
                need(not replay_rows, 'policy identity replay incomplete')
                need(identity_rows[5][0] == 1, 'helper stopped while its policy response was read')
                # Keep the independent final clock RTT and conservative upper
                # bound exactly as before. Identity time is not subtracted or
                # counted twice, and no device/host clock synchronization is assumed.
                clock_started = time.monotonic()
                _, clock_raw = command(['sh','-c','cat /proc/uptime'], label+'-device-elapsed')
                clock_received = time.monotonic()
                match = re.fullmatch(rb'([0-9]+)\.([0-9]{2}) [0-9]+\.[0-9]{2}\n',clock_raw)
                need(match is not None, 'complete device elapsed clock unavailable')
                upper = int(match[1])*1000+int(match[2])*10+10
                now_upper = lambda: upper+math.ceil((time.monotonic()-clock_started)*1000)
                owned.policy_response_valid(value,state,request,now_upper())
                m.put(out/(label+'.json'),response)
                m.put(out/(label+'-batch-evidence.json'),m.encoded(dict(schema='hepta.policy-transport-response-identity-batch-separate-clock.v1',
                    transport_adapter=o._bounded_policy_transport_ref, request_id=request, batch_id=nonce,
                    original_parser_replayed=True, atomic_snapshot_claimed=False,
                    commands=[dict(argv=c,exit_code=r[0],bytes=len(r[1]),sha256=m.sha(r[1])) for c,r in zip(poll_commands,rows)],
                    response_identity_coalesced=True,response_precedes_identity=True,
                    nonce_substring_grants_only_additional_reads=True,
                    response_polls=polls,request_count=1,original_deadline_seconds=5,maximum_sample_age_ms=1500,
                    clock_command=['sh','-c','cat /proc/uptime'],clock_raw_sha256=m.sha(clock_raw),
                    clock_host_started_monotonic=clock_started,clock_host_received_monotonic=clock_received,
                    clock_upper_base_ms=upper,pre_clock_identity_duration_added_again=False,
                    original_lifetime_extended=False,input_authority_added=False)))
                need(time.monotonic() < deadline, 'policy evidence persistence exceeded the original request deadline')
                owned.policy_response_valid(value,state,request,now_upper())
                return value
        time.sleep(min(.05,max(0,deadline-time.monotonic())))
    raise RuntimeError('matching fresh full policy response not observed within original five-second request')
