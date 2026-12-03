"""Same-process reuse of one pure, successful, complete immutable verifier.

The original verifier runs first, without replacing any reader or guard. Its
actual file opens and complete directory enumerations are recorded by an audit
observer. Every later reuse rereads every recorded file in full, recomputes its
SHA256, checks the complete descriptor before and after reading, and compares
the whole directory membership. There is no persistent cache, file-stat-only
shortcut, live-phone reader interception, or new source of authority.

This source is embedded verbatim in the independently derived core. The HOST
tests import it normally. All names are prefixed to avoid original globals.
"""
from pathlib import Path as _ReadReplayPath
import copy as _readreplay_copy
import fcntl as _readreplay_fcntl
import hashlib as _readreplay_hashlib
import os as _readreplay_os
import stat as _readreplay_stat
import sys as _readreplay_sys
import threading as _readreplay_threading
import time as _readreplay_time


class _CompleteReadReplay:
    _ATTRS = ('st_dev', 'st_ino', 'st_uid', 'st_gid', 'st_mode', 'st_nlink',
              'st_size', 'st_mtime_ns', 'st_ctime_ns')
    _LIMIT = 512 * 1024 * 1024

    def __init__(self, roots, same, explicit_sources):
        self._roots = tuple(_ReadReplayPath(p) for p in roots)
        self._same = same
        self._sources = tuple(str(_ReadReplayPath(p)) for p in explicit_sources)
        self._pid = _readreplay_os.getpid()
        self._thread = _readreplay_threading.get_ident()
        self._active = False
        self._in_hook = False
        self._validating = False
        self._recorded_files = {}
        self._recorded_dirs = {}
        self._recorded_identities = set()
        self._inventory = None
        self._memberships = None
        self._request = None
        self._proof = None
        self._metrics = []
        self._installed_hook = False

    @staticmethod
    def _need(value, message):
        if not value:
            raise ValueError('complete immutable replay: ' + message)

    @classmethod
    def _identity(cls, value):
        return tuple(getattr(value, k) for k in cls._ATTRS)

    def _path(self, value):
        self._need(type(value) is str, 'explicit absolute path required')
        p = _ReadReplayPath(value)
        self._need(p.is_absolute() and p.resolve(strict=True) == p,
                   'canonical path changed or contains a symlink')
        self._need(any(p == r or r in p.parents for r in self._roots),
                   'read is outside the closed immutable verifier roots')
        return p

    def _file_identity(self, path):
        p = self._path(path)
        a = p.lstat()
        self._need(_readreplay_stat.S_ISREG(a.st_mode) and a.st_nlink == 1
                   and 0 <= a.st_size <= self._LIMIT,
                   'bounded one-link regular original required')
        return self._identity(a)

    def _directory(self, path):
        p = self._path(path)
        a = p.lstat()
        self._need(_readreplay_stat.S_ISDIR(a.st_mode), 'directory kind changed')
        # A complete membership, including hidden names, inode and object type.
        with _readreplay_os.scandir(p) as entries:
            rows = sorted((e.name, e.inode(),
                           _readreplay_stat.S_IFMT(e.stat(follow_symlinks=False).st_mode))
                          for e in entries)
        z = p.lstat()
        self._need(self._identity(a) == self._identity(z),
                   'directory changed during complete enumeration')
        return (self._identity(a), tuple(rows))

    def _remember_file(self, path):
        if path in self._recorded_files:
            return
        identity = self._file_identity(path)
        self._recorded_files[path] = identity
        self._recorded_identities.add(identity)

    def _remember_dir(self, path):
        if path not in self._recorded_dirs:
            self._recorded_dirs[path] = self._directory(path)

    def _audit(self, event, args):
        if not self._active or self._in_hook:
            return
        self._need(_readreplay_os.getpid() == self._pid
                   and _readreplay_threading.get_ident() == self._thread,
                   'only the original verifier process and thread may record')
        self._in_hook = True
        try:
            if event in ('subprocess.Popen', 'os.system', 'os.posix_spawn',
                         'os.posix_spawnp', 'os.fork', 'os.forkpty', 'os.exec',
                         'os.kill', 'os.killpg', 'fcntl.flock') or event.startswith('socket.'):
                raise ValueError('complete immutable replay refuses process, network, phone or lock effects')
            if event == 'open':
                path, mode, flags = args
                self._need(not ((flags or 0) & (_readreplay_os.O_WRONLY | _readreplay_os.O_RDWR
                     | _readreplay_os.O_CREAT | _readreplay_os.O_TRUNC | _readreplay_os.O_APPEND)),
                     'original verifier must be read-only')
                if type(path) is int:
                    self._need(path >= 0 and self._identity(_readreplay_os.fstat(path)) in self._recorded_identities,
                               'descriptor-only read has no previously observed full original path')
                    self._need((_readreplay_fcntl.fcntl(path, _readreplay_fcntl.F_GETFL)
                                & _readreplay_os.O_ACCMODE) == _readreplay_os.O_RDONLY,
                               'recorded descriptor is not read-only')
                else:
                    self._need(type(path) in (str, bytes), 'explicit original path required')
                    self._remember_file(_readreplay_os.fsdecode(path))
            elif event in ('os.listdir', 'os.scandir'):
                self._need(type(args[0]) in (str, bytes), 'descriptor-only directory cannot enter the cache')
                self._remember_dir(_readreplay_os.fsdecode(args[0]))
            elif event in ('os.remove', 'os.rename', 'os.rmdir', 'os.link', 'os.symlink',
                           'os.chmod', 'os.chown', 'os.truncate', 'os.mkdir', 'os.utime'):
                raise ValueError('complete immutable replay refuses verifier mutation: ' + event)
        finally:
            self._in_hook = False

    def _whole_file(self, path, expected_identity, expected_sha=None):
        p = self._path(path)
        a = p.lstat()
        self._need(self._identity(a) == expected_identity,
                   'original descriptor changed before complete reread')
        self._need(_readreplay_stat.S_ISREG(a.st_mode) and a.st_nlink == 1
                   and 0 <= a.st_size <= self._LIMIT, 'original kind, links or size changed')
        fd = _readreplay_os.open(p, _readreplay_os.O_RDONLY | _readreplay_os.O_NOFOLLOW
                                | _readreplay_os.O_CLOEXEC)
        digest = _readreplay_hashlib.sha256()
        count = 0
        try:
            self._need(self._identity(_readreplay_os.fstat(fd)) == expected_identity,
                       'opened descriptor differs from the recorded original')
            while True:
                block = _readreplay_os.read(fd, 1024 * 1024)
                if not block:
                    break
                count += len(block)
                self._need(count <= self._LIMIT, 'original grew during complete reread')
                digest.update(block)
            self._need(self._identity(_readreplay_os.fstat(fd)) == expected_identity,
                       'open original changed during complete reread')
        finally:
            _readreplay_os.close(fd)
        z = p.lstat()
        self._need(self._identity(z) == expected_identity and count == a.st_size,
                   'original path or length changed during complete reread')
        actual = digest.hexdigest()
        self._need(expected_sha is None or actual == expected_sha,
                   'full original SHA256 changed')
        return {'path': path, 'bytes': count, 'sha256': actual, 'identity': expected_identity}

    def _check_directories(self, memberships):
        for path, value in memberships.items():
            self._need(self._directory(path) == value,
                       'complete original directory membership or identity changed')

    def _verify_inventory(self):
        self._check_directories(self._memberships)
        count = 0
        for path, row in self._inventory.items():
            checked = self._whole_file(path, row['identity'], row['sha256'])
            self._need(checked == row, 'whole original inventory member changed')
            count += checked['bytes']
        self._check_directories(self._memberships)
        return count

    def _clear(self):
        self._inventory = None
        self._memberships = None
        self._request = None
        self._proof = None

    def run(self, value, original):
        self._need(_readreplay_os.getpid() == self._pid
                   and _readreplay_threading.get_ident() == self._thread,
                   'cache never crosses a process or thread')
        self._need(not self._validating, 'recursive or concurrent cache entry refused')
        self._validating = True
        started = _readreplay_time.monotonic()
        first = self._inventory is None
        try:
            if not first:
                # The caller also executes the original bound request checks.
                # Reuse retains the exact original type-sensitive comparison.
                self._same(value, self._request, 'one original immutable request')
                byte_count = self._verify_inventory()
                proof = _readreplay_copy.deepcopy(self._proof)
            else:
                self._recorded_files = {}
                self._recorded_dirs = {}
                self._recorded_identities = set()
                self._request = _readreplay_copy.deepcopy(value)
                for source in self._sources:
                    self._remember_file(source)
                if not self._installed_hook:
                    _readreplay_sys.addaudithook(self._audit)
                    self._installed_hook = True
                self._active = True
                try:
                    proof = original(value)
                finally:
                    self._active = False
                self._same(value, self._request, 'original verifier did not alter its request')
                self._need(bool(self._recorded_files), 'successful verifier recorded no original inputs')
                self._check_directories(self._recorded_dirs)
                inventory = {path: self._whole_file(path, identity)
                             for path, identity in sorted(self._recorded_files.items())}
                self._check_directories(self._recorded_dirs)
                # Publication is last; failures above cannot create a cache.
                self._proof = _readreplay_copy.deepcopy(proof)
                self._inventory = inventory
                self._memberships = _readreplay_copy.deepcopy(self._recorded_dirs)
                byte_count = sum(row['bytes'] for row in inventory.values())
                proof = _readreplay_copy.deepcopy(self._proof)
            self._metrics.append({'initial_full_verifier': first,
                'wall_seconds': _readreplay_time.monotonic() - started,
                'whole_file_reads': len(self._inventory), 'whole_bytes_rehashed': byte_count,
                'complete_directories': len(self._memberships),
                'request_type_sensitive': True, 'proof_deep_copied': True,
                'persistent_cache_used': False, 'phone_operations': 0})
            return proof
        except BaseException:
            self._clear()
            raise
        finally:
            self._active = False
            self._validating = False

    def audit_summary(self):
        return _readreplay_copy.deepcopy({'schema': 'hepta.complete-read-replay-audit.v1',
            'same_process_only': True, 'has_verified_cache': self._inventory is not None,
            'files': list((self._inventory or {}).values()),
            'directory_memberships': self._memberships or {}, 'calls': self._metrics,
            'live_readers_modified': False, 'phone_operations': 0,
            'grants_start_or_input_authority': False})
