package org.trillionnium.hepta.inferenceprobe;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** PID source bound to one held public Process object; /proc still proves identity.
 * Accepted descriptions are the closed alive forms in AOSP libcore UNIXProcess
 * and ProcessImpl. This class never scans processes or reads hidden fields.
 */
final class OwnedProcessPid {
    private static final String UNIX = "java.lang.UNIXProcess";
    private static final String IMPL = "java.lang.ProcessImpl";
    private static final Pattern UNIX_ALIVE = Pattern.compile(
        "Process\\[pid=([1-9][0-9]{0,9}), hasExited=false\\]");
    private static final Pattern IMPL_ALIVE = Pattern.compile(
        "Process\\[pid=([1-9][0-9]{0,9}), exitValue=\"not exited\"\\]");

    static final class Bound {
        final int pid;
        final String implementation, description;
        private Bound(int pid, String implementation, String description) {
            this.pid = pid;
            this.implementation = implementation;
            this.description = description;
        }
    }

    static Bound requireAlive(Process held) throws IOException {
        if (held == null) throw new IOException("Held Process is required");
        Class<?> implementation = held.getClass();
        String name = implementation.getName();
        if ((!UNIX.equals(name) && !IMPL.equals(name)) ||
                implementation.getClassLoader() != Process.class.getClassLoader())
            throw new IOException("Unrecognized platform Process implementation; identity inconclusive");
        if (!held.isAlive()) throw new IOException("Held Process exited before PID binding; identity inconclusive");
        String description = held.toString();
        int pid = parseAlivePid(name, description);
        if (!held.isAlive()) throw new IOException("Held Process exited during PID binding; identity inconclusive");
        return new Bound(pid, name, description);
    }

    static int parseAlivePid(String implementation, String description) throws IOException {
        Pattern pattern;
        if (UNIX.equals(implementation)) pattern = UNIX_ALIVE;
        else if (IMPL.equals(implementation)) pattern = IMPL_ALIVE;
        else throw new IOException("Unrecognized Process class");
        if (description == null || description.length() > 96)
            throw new IOException("Missing or oversized Process description");
        Matcher match = pattern.matcher(description);
        if (!match.matches()) throw new IOException("Unrecognized or exited Process description; identity inconclusive");
        long pid;
        try { pid = Long.parseLong(match.group(1)); }
        catch (NumberFormatException invalid) { throw new IOException("Invalid Process PID", invalid); }
        if (pid < 1 || pid > Integer.MAX_VALUE) throw new IOException("Process PID outside positive int range");
        return (int) pid;
    }

    private OwnedProcessPid() {}
}

