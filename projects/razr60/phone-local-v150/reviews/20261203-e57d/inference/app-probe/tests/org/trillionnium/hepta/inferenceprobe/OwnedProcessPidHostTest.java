package org.trillionnium.hepta.inferenceprobe;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class OwnedProcessPidHostTest {
    private static int positives, negatives, assertions;
    private static void expect(String type, String value, int pid) throws Exception {
        assertions++;
        if (OwnedProcessPid.parseAlivePid(type, value) != pid) throw new AssertionError("Expected exact PID");
        positives++;
    }
    private static void reject(String type, String value) throws Exception {
        assertions++;
        try {
            OwnedProcessPid.parseAlivePid(type, value);
            throw new AssertionError("Unrecognized or exited description accepted");
        } catch (IOException expected) { negatives++; }
    }
    private static final class SpoofProcess extends Process {
        int calls;
        @Override public OutputStream getOutputStream() { return new ByteArrayOutputStream(); }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(new byte[0]); }
        @Override public InputStream getErrorStream() { return new ByteArrayInputStream(new byte[0]); }
        @Override public int waitFor() { return 0; }
        @Override public int exitValue() { return 0; }
        @Override public void destroy() { throw new AssertionError("No process termination in pure host test"); }
        @Override public boolean isAlive() { calls++; return true; }
        @Override public String toString() { calls++; return "Process[pid=123, hasExited=false]"; }
    }
    public static void main(String[] args) throws Exception {
        String unix = "java.lang.UNIXProcess", impl = "java.lang.ProcessImpl";
        expect(unix, "Process[pid=1, hasExited=false]", 1);
        expect(unix, "Process[pid=21308, hasExited=false]", 21308);
        expect(unix, "Process[pid=2147483647, hasExited=false]", Integer.MAX_VALUE);
        expect(impl, "Process[pid=1, exitValue=\"not exited\"]", 1);
        expect(impl, "Process[pid=21308, exitValue=\"not exited\"]", 21308);
        expect(impl, "Process[pid=2147483647, exitValue=\"not exited\"]", Integer.MAX_VALUE);
        for (String type : new String[] { null, "", "Process", "java.lang.Process", "fake.UNIXProcess" })
            reject(type, "Process[pid=21308, hasExited=false]");
        for (String value : new String[] {
                null, "", "21308", "pid=21308", "Process[pid=21308]",
                "Process[pid=0, hasExited=false]", "Process[pid=-1, hasExited=false]",
                "Process[pid=+1, hasExited=false]", "Process[pid=01, hasExited=false]",
                "Process[pid=2147483648, hasExited=false]", "Process[pid=99999999999, hasExited=false]",
                "Process[pid=２１３０８, hasExited=false]", "Process[pid=1.0, hasExited=false]",
                "Process[pid=21308, hasExited=true]", "Process[pid=21308 ,hasExited=true, exitcode=0]",
                "Process[pid=21308, hasExited=false, extra=1]", "prefix Process[pid=21308, hasExited=false]",
                "Process[pid=21308, hasExited=false]suffix", "Process[pid=21308, hasExited=false]\n",
                " Process[pid=21308, hasExited=false]", "Process[pid=21308,hasExited=false]",
                "Process[pid=21308, exitValue=\"not exited\"]" })
            reject(unix, value);
        for (String value : new String[] {
                "Process[pid=21308, exitValue=0]", "Process[pid=21308, exitValue=70]",
                "Process[pid=21308, exitValue=not exited]", "Process[pid=0, exitValue=\"not exited\"]",
                "Process[pid=2147483648, exitValue=\"not exited\"]", "Process[pid=21308, hasExited=false]",
                "Process[pid=21308, exitValue=\"not exited\"]\n", "Process[pid=21308, exitValue=\"not exited\", pid=1]" })
            reject(impl, value);
        assertions++;
        try { OwnedProcessPid.requireAlive(null); throw new AssertionError("Null process accepted"); }
        catch (IOException expected) { negatives++; }
        SpoofProcess spoof = new SpoofProcess();
        assertions++;
        try { OwnedProcessPid.requireAlive(spoof); throw new AssertionError("Foreign Process subclass accepted"); }
        catch (IOException expected) { negatives++; }
        assertions++;
        if (spoof.calls != 0) throw new AssertionError("Untrusted subclass methods were used");
        System.out.println("{\"schema\":\"hepta.owned-process-pid.parser-host.v1\",\"passed\":true,"
            + "\"positive_cases\":" + positives + ",\"negative_cases\":" + negatives
            + ",\"assertions\":" + assertions + ",\"processes_started\":0,\"phone_operations\":0}");
    }
}

