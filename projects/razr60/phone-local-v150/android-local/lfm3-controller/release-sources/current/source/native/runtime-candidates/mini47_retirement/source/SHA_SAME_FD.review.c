/* REVIEW ONLY: full SHA-256 adapter for the exact-member retirement core.
 * No main, path opening, lease acquisition, identity assertion or unlink.
 * This supplies only m47_hash_same_fd. The four authority/environment/ledger
 * hooks remain unbound; UNBOUND_HOOKS.c is not a link partner for this file
 * because it deliberately defines the same hash symbol as ENOTSUP.
 *
 * Use the pinned, unchanged sha256-dispatch.h from the frozen final566 source.
 * It preserves portable SHA-256 plus its own runtime HWCAP gate. Do not enable
 * +crypto globally, substitute Android private libcrypto, or cache a digest.
 */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
#include "MINI47_PINS.h"
#include "sha256-dispatch.h"

_Static_assert(sizeof(off_t) >= 8, "exact full-file reader requires 64-bit off_t");

static int m47_hash_error(char out[65], int error) {
    if (out) memset(out, 0, 65);
    errno = error ? error : EIO;
    return -1;
}
static int m47_hash_same_stat(const struct stat *a, const struct stat *b) {
    return a->st_dev == b->st_dev && a->st_ino == b->st_ino &&
        a->st_mode == b->st_mode && a->st_uid == b->st_uid &&
        a->st_gid == b->st_gid && a->st_nlink == b->st_nlink &&
        a->st_size == b->st_size &&
        a->st_mtim.tv_sec == b->st_mtim.tv_sec &&
        a->st_mtim.tv_nsec == b->st_mtim.tv_nsec &&
        a->st_ctim.tv_sec == b->st_ctim.tv_sec &&
        a->st_ctim.tv_nsec == b->st_ctim.tv_nsec;
}
static int m47_hash_known_size(off_t bytes) {
    if (bytes < 0) return 0;
    for (unsigned i = 0; i < M47_PIN_COUNT; ++i)
        if ((uint64_t)bytes == M47_PINS[i].bytes) return 1;
    return 0;
}
int m47_hash_same_fd(void *ctx, int fd, char out[65],
                    int (*check)(void *), void *watch_context) {
    struct stat before, after;
    unsigned char buffer[65536], extra;
    off_t offset = 0;
    Sha256 hash;
    int flags;
    (void)ctx;
    if (!out) return m47_hash_error(NULL, EINVAL);
    memset(out, 0, 65);
    if (fd < 0 || !check) return m47_hash_error(out, EINVAL);
    if (check(watch_context)) return m47_hash_error(out, errno);
    if (fstat(fd, &before)) return m47_hash_error(out, errno);
    flags = fcntl(fd, F_GETFL);
    if (flags < 0) return m47_hash_error(out, errno);
    if (!S_ISREG(before.st_mode) || before.st_nlink != 1 ||
        before.st_uid != geteuid() || (before.st_mode & 07777) != 0600 ||
        (flags & O_ACCMODE) != O_RDONLY || !m47_hash_known_size(before.st_size))
        return m47_hash_error(out, ESTALE);
    /* Size is only an additional screen. The caller still binds this FD to
     * the exact compiled index/path/inode and compares the full digest. */
    sha_init(&hash);
    while (offset < before.st_size) {
        off_t remaining = before.st_size - offset;
        size_t want = remaining < (off_t)sizeof(buffer) ?
            (size_t)remaining : sizeof(buffer);
        if (check(watch_context)) return m47_hash_error(out, errno);
        ssize_t got = pread(fd, buffer, want, offset);
        if (got < 0) return m47_hash_error(out, errno); /* EINTR also refuses. */
        if (got == 0 || (size_t)got > want) return m47_hash_error(out, EIO);
        if (check(watch_context)) return m47_hash_error(out, errno);
        sha_update(&hash, buffer, (size_t)got);
        offset += (off_t)got;
        if (check(watch_context)) return m47_hash_error(out, errno);
    }
    if (check(watch_context)) return m47_hash_error(out, errno);
    ssize_t tail = pread(fd, &extra, 1, before.st_size);
    if (tail < 0) return m47_hash_error(out, errno);
    if (tail != 0) return m47_hash_error(out, ESTALE);
    if (check(watch_context)) return m47_hash_error(out, errno);
    if (fstat(fd, &after)) return m47_hash_error(out, errno);
    /* atime may change because these are real reads; ctime/mtime may not. */
    if (!m47_hash_same_stat(&before, &after)) return m47_hash_error(out, ESTALE);
    sha_finish(&hash, out);
    if (check(watch_context)) return m47_hash_error(out, errno);
    return 0;
}
