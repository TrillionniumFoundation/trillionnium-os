/* Review-only Mini4.7 exact-member retirement core. No main or transport.
 * This source is NOT an authorized Android executor. UNBOUND_HOOKS.c refuses
 * every authority/hash/ledger operation. The approved wrapper, Android kernel
 * support and hash provider remain unbound.
 * Never infer an atomic namespace transaction or future absence from a lease.
 */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>
#include "MINI47_PINS.h"

enum m47_result {
    M47_REFUSED_BEFORE_UNLINK = 10,
    M47_REMOVED_AND_RECORDED = 0,
    M47_UNCERTAIN_AFTER_ATTEMPT = 20
};
struct m47_fresh {
    struct stat app_files;
    struct stat model_root;
    struct stat parent;
    struct stat file;
};
struct m47_outcome {
    unsigned index;
    int intent_durable, unlink_attempted, unlink_returned;
    int directory_fsynced, original_name_absent, original_nlink_zero;
    int lease_closed, signal_count, error_number;
    enum m47_result result;
};
/* Integration obligations are described in PLAN.unbound.json.
 * These hooks MUST use the later-approved, fresh, exact operation binding.
 * In particular, they cannot accept a caller-authored true/false assertion
 * instead of actual installed/runtime/idle/lock/once evidence.
 */
extern int m47_require_bound_authority(void *, const char *, unsigned);
extern int m47_require_android_lease_environment(void *);
extern int m47_hash_same_fd(void *, int, char [65], int (*)(void *), void *);
extern int m47_append_intent_fsync(void *, const struct m47_pin *,
                                 const struct m47_fresh *, unsigned);
extern int m47_append_outcome_fsync(void *, const struct m47_outcome *);

static volatile sig_atomic_t break_count;
static int handler_initialized;
static double started;
static const double MAX_HOLD_SECONDS = 15.0;

static double mono(void) {
    struct timespec t;
    if (clock_gettime(CLOCK_MONOTONIC, &t)) return -1.0;
    return (double)t.tv_sec + (double)t.tv_nsec / 1e9;
}
static void lease_break(int n) {
    (void)n;
    if (break_count < 1000000) ++break_count;
}
static int fail(int e) { errno = e; return -1; }
static int same_file(const struct stat *a, const struct stat *b) {
    return a->st_dev == b->st_dev && a->st_ino == b->st_ino &&
        a->st_mode == b->st_mode && a->st_uid == b->st_uid &&
        a->st_gid == b->st_gid && a->st_nlink == b->st_nlink &&
        a->st_size == b->st_size &&
        a->st_mtim.tv_sec == b->st_mtim.tv_sec &&
        a->st_mtim.tv_nsec == b->st_mtim.tv_nsec &&
        a->st_ctim.tv_sec == b->st_ctim.tv_sec &&
        a->st_ctim.tv_nsec == b->st_ctim.tv_nsec;
}
static int same_dir(const struct stat *a, const struct stat *b) {
    return S_ISDIR(a->st_mode) && S_ISDIR(b->st_mode) &&
        a->st_dev == b->st_dev && a->st_ino == b->st_ino &&
        a->st_mode == b->st_mode && a->st_uid == b->st_uid &&
        a->st_gid == b->st_gid;
}
static int fd_dir_is(int fd, const struct stat *expected, int private_dir) {
    struct stat s;
    if (fstat(fd, &s)) return -1;
    if (!same_dir(&s, expected) || s.st_uid != geteuid() ||
        (private_dir && (s.st_mode & 07777) != 0700)) return fail(ESTALE);
    return 0;
}
static int chain_is(int app_files, int root, int parent,
                    const struct m47_fresh *fresh, const struct m47_pin *pin) {
    struct stat named, held;
    if (fd_dir_is(app_files, &fresh->app_files, 0) ||
        fd_dir_is(root, &fresh->model_root, 1) ||
        fd_dir_is(parent, &fresh->parent, 1) ||
        fstatat(app_files, "mobi047-model", &named, AT_SYMLINK_NOFOLLOW) ||
        fstat(root, &held) || !same_dir(&named, &held)) return fail(ESTALE);
    if (!strncmp(pin->relative, "experts-htp-tiled/", 18)) {
        if (fstatat(root, "experts-htp-tiled", &named, AT_SYMLINK_NOFOLLOW) ||
            fstat(parent, &held) || !same_dir(&named, &held)) return fail(ESTALE);
    } else {
        if (fstat(root, &named) || fstat(parent, &held) ||
            !same_dir(&named, &held)) return fail(ESTALE);
    }
    return 0;
}
struct lease_watch { int fd; };
static int watch(void *v) {
    struct lease_watch *w = (struct lease_watch *)v;
    double now = mono();
    if (now < 0 || started < 0 || now < started ||
        now - started >= MAX_HOLD_SECONDS || break_count)
        return fail(ETIMEDOUT);
    if (fcntl(w->fd, F_GETLEASE) != F_WRLCK) return fail(EBUSY);
    return 0;
}
static int meta_is(int fd, int parent, const char *name,
                   const struct m47_fresh *fresh, const struct m47_pin *pin) {
    struct stat f, p;
    if (fstat(fd, &f) || fstatat(parent, name, &p, AT_SYMLINK_NOFOLLOW))
        return -1;
    if (!S_ISREG(f.st_mode) || f.st_nlink != 1 ||
        f.st_uid != geteuid() || (f.st_mode & 07777) != 0600 ||
        f.st_size < 0 || (uint64_t)f.st_size != pin->bytes ||
        !same_file(&f, &p) || !same_file(&f, &fresh->file))
        return fail(ESTALE);
    return fd_dir_is(parent, &fresh->parent, 1);
}
static int install_signal_handler(void) {
    sigset_t blocked, pending;
    /* A blocked/pending SIGIO cannot establish an uninterrupted lease epoch. */
    if (sigprocmask(SIG_SETMASK, NULL, &blocked) || sigpending(&pending))
        return -1;
    if (sigismember(&blocked, SIGIO) != 0 ||
        sigismember(&pending, SIGIO) != 0) return fail(EBUSY);
    if (handler_initialized) return break_count ? fail(EBUSY) : 0;
    struct sigaction old, a;
    if (sigaction(SIGIO, NULL, &old)) return -1;
    if (old.sa_handler != SIG_DFL && old.sa_handler != SIG_IGN)
        return fail(EBUSY);
    memset(&a, 0, sizeof(a)); a.sa_handler = lease_break;
    sigemptyset(&a.sa_mask);
    if (sigaction(SIGIO, &a, NULL)) return -1;
    handler_initialized = 1;
    return 0;
}
/* app_files_fd is a freshly identity-verified App files directory FD, opened
 * component-by-component without symlinks by the future approved adapter.
 * fresh is from that same operation; historical UID/inode/time is inadmissible.
 * The wrapper must validate the entire exact 43-leaf layout before the first
 * call and stop after any refusal, unknown result or already-intended index.
 * Only one call may be active per process; MAX_HOLD_SECONDS is not extended.
 */
enum m47_result m47_retire_one(void *ctx, int app_files_fd, unsigned index,
                             const struct m47_fresh *fresh,
                             struct m47_outcome *out) {
    int root = -1, parent = -1, fd = -1, lease_set = 0;
    int saved_errno = 0;
    const char *name = NULL;
    const struct m47_pin *pin = NULL;
    struct stat post;
    struct lease_watch w;
    char digest[65] = {0};
    if (!out) { errno = EINVAL; return M47_REFUSED_BEFORE_UNLINK; }
    memset(out, 0, sizeof(*out)); out->index = index;
    out->result = M47_REFUSED_BEFORE_UNLINK;
    if (!fresh || index >= M47_PIN_COUNT) {
        out->error_number = EINVAL; return out->result;
    }
    pin = &M47_PINS[index];
    /* The unbound implementation always fails at this first gate. */
    if (m47_require_bound_authority(ctx, "before_open", index) ||
        m47_require_android_lease_environment(ctx) ||
        install_signal_handler() ||
        fd_dir_is(app_files_fd, &fresh->app_files, 0)) goto finish;
    root = openat(app_files_fd, "mobi047-model",
                  O_RDONLY | O_DIRECTORY | O_NOFOLLOW | O_CLOEXEC);
    if (root < 0) goto finish;
    if (!strncmp(pin->relative, "experts-htp-tiled/", 18)) {
        parent = openat(root, "experts-htp-tiled",
                        O_RDONLY | O_DIRECTORY | O_NOFOLLOW | O_CLOEXEC);
        name = pin->relative + 18;
    } else {
        parent = fcntl(root, F_DUPFD_CLOEXEC, 3);
        name = pin->relative;
    }
    if (parent < 0 || !name || strchr(name, '/') || !*name ||
        !strcmp(name, ".") || !strcmp(name, "..")) goto finish;
    if (chain_is(app_files_fd, root, parent, fresh, pin)) goto finish;
    fd = openat(parent, name, O_RDONLY | O_NOFOLLOW | O_CLOEXEC | O_NONBLOCK);
    if (fd < 0 || meta_is(fd, parent, name, fresh, pin)) goto finish;
    started = mono();
    if (started < 0 || break_count || fcntl(fd, F_SETOWN, getpid()) < 0 ||
        fcntl(fd, F_SETLEASE, F_RDLCK) < 0) goto finish;
    lease_set = 1;
    if (fcntl(fd, F_GETLEASE) != F_RDLCK ||
        fcntl(fd, F_SETLEASE, F_WRLCK) < 0) goto finish;
    w.fd = fd;
    if (watch(&w) || m47_hash_same_fd(ctx, fd, digest, watch, &w) ||
        strlen(digest) != 64 || strcmp(digest, pin->sha256) ||
        meta_is(fd, parent, name, fresh, pin) || watch(&w) ||
        chain_is(app_files_fd, root, parent, fresh, pin) ||
        m47_require_bound_authority(ctx, "before_intent", index) ||
        watch(&w)) goto finish;
    if (m47_append_intent_fsync(ctx, pin, fresh, index)) goto finish;
    out->intent_durable = 1;
    if (m47_require_bound_authority(ctx, "before_unlink", index) ||
        chain_is(app_files_fd, root, parent, fresh, pin) ||
        meta_is(fd, parent, name, fresh, pin) || watch(&w)) goto finish;
    out->unlink_attempted = 1;
    /* Exactly one name and one unlink; no rmdir, recursive walk or fallback. */
    if (unlinkat(parent, name, 0)) goto finish;
    out->unlink_returned = 1;
    if (fsync(parent)) goto finish;
    out->directory_fsynced = 1;
    errno = 0;
    if (fstatat(parent, name, &post, AT_SYMLINK_NOFOLLOW) == 0 ||
        errno != ENOENT) goto finish;
    out->original_name_absent = 1;
    if (fstat(fd, &post) || post.st_nlink != 0) goto finish;
    out->original_nlink_zero = 1;
    if (watch(&w) || chain_is(app_files_fd, root, parent, fresh, pin) ||
        m47_require_bound_authority(ctx, "after_unlink", index) || watch(&w)) goto finish;
    out->result = M47_REMOVED_AND_RECORDED;
finish:
    saved_errno = errno ? errno : EPROTO;
    if (lease_set && fcntl(fd, F_SETLEASE, F_UNLCK) < 0) {
        if (out->result == M47_REMOVED_AND_RECORDED) saved_errno = errno;
        out->result = M47_UNCERTAIN_AFTER_ATTEMPT;
    } else out->lease_closed = 1;
    if (fd >= 0 && close(fd)) out->result = M47_UNCERTAIN_AFTER_ATTEMPT;
    if (parent >= 0 && close(parent)) out->result = M47_UNCERTAIN_AFTER_ATTEMPT;
    if (root >= 0 && close(root)) out->result = M47_UNCERTAIN_AFTER_ATTEMPT;
    out->signal_count = (int)break_count;
    if (break_count && out->unlink_attempted)
        out->result = M47_UNCERTAIN_AFTER_ATTEMPT;
    if (out->unlink_attempted && out->result != M47_REMOVED_AND_RECORDED)
        out->result = M47_UNCERTAIN_AFTER_ATTEMPT;
    if (!out->unlink_attempted && out->result != M47_REMOVED_AND_RECORDED)
        out->result = M47_REFUSED_BEFORE_UNLINK;
    out->error_number = out->result == M47_REMOVED_AND_RECORDED ? 0 : saved_errno;
    /* An outcome append error is never retried and cannot certify deletion. */
    if (out->intent_durable && m47_append_outcome_fsync(ctx, out)) {
        out->error_number = errno ? errno : EIO;
        out->result = out->unlink_attempted ?
            M47_UNCERTAIN_AFTER_ATTEMPT : M47_REFUSED_BEFORE_UNLINK;
    }
    return out->result;
}
