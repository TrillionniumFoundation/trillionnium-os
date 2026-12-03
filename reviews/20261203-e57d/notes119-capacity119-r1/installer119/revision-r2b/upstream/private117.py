"""Unchanged reviewed stat11/private-root primitives; no process/phone entry."""
import datetime,hashlib,re,shlex,stat
PKG='org.trillionnium.hepta.local';UID=10481
HEX=re.compile('[0-9a-f]{64}')
def need(v,m):
 if not v:raise ValueError(m)
def sha(b):return hashlib.sha256(b).hexdigest()

def private_root_script():
    # Observe the actual run-as relative root and its absolute object identity.
    # Java Main independently resolves Context.getFilesDir(); this shell reading
    # does not assert that two mount aliases have one unique canonical spelling.
    candidates = ('/data/data/'+PKG+'/files','/data/user/0/'+PKG+'/files')
    return ('[ -d files ] && [ ! -L files ] || exit 51; '
        'hepta_root=$(readlink -f files) || exit 52; '
        'case "$hepta_root" in '+candidates[0]+'|'+candidates[1]+') ;; *) exit 53 ;; esac; '
        '[ -d "$hepta_root" ] && [ ! -L "$hepta_root" ] || exit 54; '
        "printf 'HEPTA-M111-FILES-ROOT-1\\n%s\\n' \"$hepta_root\"; "
        "stat -c '%u %f %d %i' files || exit 55; "
        'readlink -f "$hepta_root" || exit 56; '
        "stat -c '%u %f %d %i' \"$hepta_root\" || exit 57; "
        "stat -c '%u %f %d %i' files || exit 58; "
        "printf 'HEPTA-M111-FILES-ROOT-END-1\\n'")


def parse_private_root(raw):
    need(type(raw) is bytes and len(raw) <= 4096 and raw.endswith(b'\n'), 'complete private-root observation required')
    lines = raw.decode('ascii').splitlines()
    need(len(lines) == 7 and lines[0] == 'HEPTA-M111-FILES-ROOT-1' and lines[-1] == 'HEPTA-M111-FILES-ROOT-END-1',
        'private-root framing differs')
    path = lines[1]
    need(path == lines[3] and path in ('/data/data/'+PKG+'/files','/data/user/0/'+PKG+'/files'),
        'actual same-package canonical files root required')
    def metadata(line):
        fields = line.split()
        need(len(fields) == 4 and re.fullmatch('[0-9]+',fields[0]) and re.fullmatch('[0-9a-fA-F]+',fields[1])
            and fields[2].isdigit() and fields[3].isdigit(), 'complete private root uid/mode/device/inode required')
        uid, mode, device, inode = int(fields[0]),int(fields[1],16),int(fields[2]),int(fields[3])
        need(uid == UID and stat.S_ISDIR(mode) and device > 0 and inode > 0, 'actual private root type/owner/object differs')
        return dict(path=path,uid=uid,device=device,inode=inode,mode=mode)
    values = [metadata(lines[i]) for i in (2,4,5)]
    need(values[0] == values[1] == values[2], 'relative and actual canonical private roots are not the same unchanged object')
    return values[0]


def parse_stat_header(raw, body_sha, allowed_mode=0o100600):
    """Real nanoseconds from toybox stat, checked against epoch seconds."""
    need(type(raw) is bytes and b'\n' not in raw and len(raw) <= 1024, 'one complete metadata header required')
    fields = raw.decode('ascii').split('\t')
    need(len(fields) == 11 and all(re.fullmatch('[0-9]+', fields[i]) for i in (0, 1, 3, 4, 5, 6, 7, 8))
        and re.fullmatch('[0-9a-fA-F]+', fields[2]), 'complete stat fields required')
    owner, permissions, mode, links, size, device, inode, mtime, ctime = (
        int(fields[0]), int(fields[1], 8), int(fields[2], 16), *map(int, fields[3:9]))
    need(owner == UID and links == 1 and size >= 0 and device > 0 and inode > 0
        and mode == allowed_mode and stat.S_ISREG(mode) and mode & 0o7777 == permissions,
        'actual private owner/type/mode/link/device/inode differs')
    def nanos(text, seconds):
        m = re.fullmatch(r'(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2})\.(\d{9}) ([+-]\d{4})', text)
        need(m is not None, 'actual nanosecond timestamp required; synthetic fixture clocks forbidden')
        observed = datetime.datetime.strptime(m[1] + ' ' + m[3], '%Y-%m-%d %H:%M:%S %z')
        need(int(observed.timestamp()) == seconds and seconds >= 0, 'stat formatted and epoch clocks disagree')
        return int(m[2])
    need(type(body_sha) is str and HEX.fullmatch(body_sha), 'complete file digest required')
    return dict(bytes=size, sha256=body_sha, device=device, inode=inode, uid=owner, mode=mode, nlink=links,
        mtime_seconds=mtime, mtime_nanos=nanos(fields[9], mtime), ctime_seconds=ctime, ctime_nanos=nanos(fields[10], ctime))


def private_script(relative, maximum, hash_only=False):
    need(type(relative) is str and re.fullmatch(r'files/[A-Za-z0-9_./-]+', relative)
        and all(x and x not in ('.', '..') for x in relative.split('/')), 'canonical private relative path required')
    need(type(maximum) is int and 0 < maximum <= 64*1024*1024, 'fixed private size bound required')
    q = shlex.quote
    parents = ['/'.join(relative.split('/')[:n]) for n in range(1, len(relative.split('/')))]
    checks = ' '.join(q(p) for p in parents)
    fmt = '%u\t%a\t%f\t%h\t%s\t%d\t%i\t%Y\t%Z\t%y\t%z'
    statcmd = 'stat -c ' + q(fmt) + ' ' + q(relative)
    body = 'sha256sum ' + q(relative) if hash_only else 'head -c ' + str(maximum + 1) + ' ' + q(relative)
    return ('for hepta_parent in ' + checks + '; do [ -d "$hepta_parent" ] && [ ! -L "$hepta_parent" ] || exit 41; done; '
        'if [ -f ' + q(relative) + ' ] && [ ! -L ' + q(relative) + ' ]; then '
        'hepta_meta=$(' + statcmd + ') || exit 42; printf \'HEPTA-M111-PRIVATE-1\\n%s\\n\' "$hepta_meta"; '
        + body + ' || exit 43; printf \'\\nHEPTA-M111-PRIVATE-END-1\\n\'; ' + statcmd + '; '
        'elif [ -e ' + q(relative) + ' ] || [ -L ' + q(relative) + ' ]; then exit 41; else exit 40; fi')


def parse_private(raw, relative, maximum, hash_only=False, allowed_mode=0o100600):
    magic = b'HEPTA-M111-PRIVATE-1\n'
    need(raw.startswith(magic), 'private read framing missing')
    header, newline, body = raw[len(magic):].partition(b'\n')
    need(newline, 'private metadata incomplete')
    ending = b'\nHEPTA-M111-PRIVATE-END-1\n' + header + b'\n'
    need(body.endswith(ending), 'private object metadata changed while reading')
    value = body[:-len(ending)]
    if hash_only:
        m = re.fullmatch(rb'([0-9a-f]{64})  ' + re.escape(relative.encode()) + rb'\n', value)
        need(m is not None, 'complete private hash-only observation required')
        digest = m[1].decode()
    else:
        need(len(value) <= maximum, 'private complete byte limit exceeded')
        digest = sha(value)
    descriptor = parse_stat_header(header, digest, allowed_mode)
    need(descriptor['bytes'] <= maximum and (hash_only or descriptor['bytes'] == len(value)), 'private bytes/metadata disagree')
    return (None if hash_only else value), descriptor

