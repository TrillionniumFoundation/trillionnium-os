package org.trillionnium.hepta.inferenceprobe;

import android.system.ErrnoException;
import android.system.OsConstants;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Accept only a missing /proc read followed by natural exit of the held child.
 * Call only after full live child identity/context binding, at the /proc monitor
 * read site. No signal, process scan, or PID-based termination is performed. */
final class MissingProcExit {
    enum Operation { OPEN, READ, READLINK }
    /** Created only at the explicit Os read sites; no exception message parsing. */
    static final class Failure extends Exception {
        private static final long serialVersionUID = 1L;
        final int pid, errno;
        final Operation operation;
        final ErrnoException error;
        Failure(int pid, Operation operation, ErrnoException error) {
            super("Process observation failed: pid=" + pid + " operation=" + operation, error);
            this.pid = pid; this.operation = operation; this.error = error;
            this.errno = error == null ? 0 : error.errno;
        }
    }
    static boolean confirm(java.lang.Process owned, AtomicBoolean cancelled, int boundPid, Failure failure)
            throws InterruptedException {
        if (owned == null || cancelled == null || failure == null || cancelled.get()) return false;
        if (boundPid <= 0 || failure.pid != boundPid || failure.operation == null || failure.error == null) return false;
        if (failure.errno != OsConstants.ENOENT && failure.errno != OsConstants.ESRCH) return false;
        if (!owned.waitFor(250, TimeUnit.MILLISECONDS)) return false;
        if (cancelled.get() || owned.isAlive()) return false;
        try { owned.exitValue(); }
        catch (IllegalThreadStateException stillAlive) { return false; }
        return !cancelled.get() && !owned.isAlive();
    }
    private MissingProcExit() {}
}

