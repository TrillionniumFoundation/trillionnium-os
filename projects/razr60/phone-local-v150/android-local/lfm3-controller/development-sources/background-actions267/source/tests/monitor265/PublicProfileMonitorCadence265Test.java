package org.trillionnium.hepta.background;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class PublicProfileMonitorCadence265Test {
    private static void need(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }
    private static final class Sleep {
        final long millis;
        final CountDownLatch wake = new CountDownLatch(1);
        Sleep(long millis) { this.millis = millis; }
    }
    private static final class ControlledWait implements PublicProfileMonitorCadence.Wait {
        final BlockingQueue<Sleep> sleeps = new LinkedBlockingQueue<>();
        public void pause(long millis) throws InterruptedException {
            need(millis > 0 && millis <= 100, "unbounded or busy wait");
            Sleep call = new Sleep(millis); sleeps.add(call);
            need(call.wake.await(2, TimeUnit.SECONDS), "test coordinator did not wake monitor");
        }
        Sleep next() throws Exception {
            Sleep call = sleeps.poll(2, TimeUnit.SECONDS);
            need(call != null, "monitor did not reach bounded wait"); return call;
        }
    }
    private static final class Probe implements AutoCloseable {
        final AtomicLong clock, completed;
        final AtomicBoolean stopped = new AtomicBoolean();
        final AtomicInteger due = new AtomicInteger();
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final ControlledWait wait = new ControlledWait();
        final Thread worker;
        Probe(long now, long last) {
            clock = new AtomicLong(now); completed = new AtomicLong(last);
            worker = new Thread(() -> {
                try {
                    if (PublicProfileMonitorCadence.awaitDue(clock::get, completed::get,
                            stopped::get, wait)) due.incrementAndGet();
                } catch (Throwable error) { failure.set(error); }
            }, "monitor265-test");
            worker.start();
        }
        void finished() throws Exception {
            worker.join(2000); need(!worker.isAlive(), "monitor did not finish");
        }
        public void close() throws Exception {
            stopped.set(true); worker.interrupt(); worker.join(2000);
            need(!worker.isAlive(), "monitor test leaked worker");
        }
    }
    private static void requestCompletionDuringSleep() throws Exception {
        try (Probe p = new Probe(10000, 10000)) {
            Sleep initial = p.wait.next(); need(initial.millis == 100, "original cadence changed");
            // A different thread completes the actual full request observation
            // while the monitor has already scheduled its prior interval.
            p.clock.set(10080); p.completed.set(10080);
            p.clock.set(10100); initial.wake.countDown();
            Sleep remaining = p.wait.next();
            need(remaining.millis == 80 && p.due.get() == 0, "duplicate monitor census after request completion");
            // An early/spurious wake must not turn a fresh read into permission.
            p.clock.set(10179); remaining.wake.countDown();
            Sleep last = p.wait.next(); need(last.millis == 1, "early wake not bounded");
            p.clock.set(10180); last.wake.countDown(); p.finished();
            need(p.due.get() == 1 && p.failure.get() == null, "monitor not due at original freshness bound");
            need(p.completed.get() == 10080, "scheduler fabricated a successful policy timestamp");
        }
    }
    private static void stalledRequestDoesNotSuppressMonitor() throws Exception {
        try (Probe p = new Probe(20000, 20000)) {
            Sleep first = p.wait.next();
            CountDownLatch requestEntered = new CountDownLatch(1), releaseRequest = new CountDownLatch(1);
            AtomicReference<Throwable> requestFailure = new AtomicReference<>();
            Thread request = new Thread(() -> {
                requestEntered.countDown();
                try { releaseRequest.await(2, TimeUnit.SECONDS); }
                catch (Throwable failure) { requestFailure.set(failure); }
                // Deliberately no successful policy read: never refresh completed.
            }, "blocked-request265-test");
            request.start();
            try {
                need(requestEntered.await(2, TimeUnit.SECONDS), "request did not start");
                p.clock.set(20100); first.wake.countDown(); p.finished();
                need(p.due.get() == 1 && p.failure.get() == null, "in-flight request suppressed independent monitor");
                // Advancing into the existing 1500ms watchdog window cannot be
                // hidden by the scheduler: its shared successful time is intact.
                p.clock.set(21501);
                need(p.completed.get() == 20000, "scheduling masked a stalled policy reader");
                need(p.clock.get() - p.completed.get() > 1500, "watchdog can no longer observe stalled reader");
            } finally { releaseRequest.countDown(); request.join(2000); }
            need(!request.isAlive() && requestFailure.get() == null, "request test leaked");
        }
    }
    private static void successfulRequestsMayCoalesceButNotStarve() throws Exception {
        try (Probe p = new Probe(30000, 30000)) {
            Sleep sleep = p.wait.next();
            long last = 30000;
            for (int i = 0; i < 8; i++) {
                last += 50; p.clock.set(last); p.completed.set(last);
                sleep.wake.countDown(); sleep = p.wait.next();
                need(p.due.get() == 0, "monitor duplicated a completed full request read");
            }
            p.clock.set(last + 100); sleep.wake.countDown(); p.finished();
            need(p.due.get() == 1 && p.failure.get() == null, "monitor starved after request traffic stopped");
            need(p.completed.get() == last, "scheduler refreshed successful policy time");
        }
    }
    private static void shutdownAndClockReversal() throws Exception {
        try (Probe p = new Probe(40000, 40000)) {
            Sleep sleep = p.wait.next(); p.stopped.set(true); sleep.wake.countDown(); p.finished();
            need(p.due.get() == 0 && p.failure.get() == null, "read admitted after shutdown");
        }
        try (Probe p = new Probe(50000, 50000)) {
            Sleep sleep = p.wait.next(); p.clock.set(49999); sleep.wake.countDown(); p.finished();
            need(p.due.get() == 0 && p.failure.get() instanceof IllegalStateException,
                    "reversed clock admitted a monitor read");
        }
        try (Probe p = new Probe(60000, 60001)) {
            p.finished(); need(p.failure.get() instanceof IllegalStateException,
                    "future successful timestamp hid a due monitor read");
        }
    }
    private static void requestCompletesWhileMonitorWaitsForGate() throws Exception {
        java.util.concurrent.locks.ReentrantLock gate = new java.util.concurrent.locks.ReentrantLock();
        AtomicLong clock = new AtomicLong(70100), completed = new AtomicLong(70000);
        AtomicInteger reads = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch dueBeforeGate = new CountDownLatch(1);
        gate.lock();
        Thread monitor = new Thread(() -> {
            try {
                boolean due = PublicProfileMonitorCadence.awaitDue(clock::get, completed::get,
                        () -> false, millis -> { throw new AssertionError("already due monitor slept"); });
                need(due, "monitor not scheduled"); dueBeforeGate.countDown();
                gate.lock();
                try {
                    if (PublicProfileMonitorCadence.due(clock.get(), completed.get())) reads.incrementAndGet();
                } finally { gate.unlock(); }
            } catch (Throwable error) { failure.set(error); }
        }, "queued-monitor265-test");
        try {
            monitor.start(); need(dueBeforeGate.await(2, TimeUnit.SECONDS), "monitor did not queue");
            // The request owns the same observation gate and finishes a real
            // complete policy read before releasing it to the monitor.
            clock.set(70120); completed.set(70120);
        } finally { gate.unlock(); }
        monitor.join(2000);
        need(!monitor.isAlive() && failure.get() == null, "queued monitor failed");
        need(reads.get() == 0, "monitor repeated the request read after waiting for its gate");
        clock.set(70220);
        need(PublicProfileMonitorCadence.due(clock.get(), completed.get()),
                "gate recheck suppressed a genuinely due monitor");
    }
    public static void main(String[] args) throws Exception {
        requestCompletionDuringSleep();
        stalledRequestDoesNotSuppressMonitor();
        successfulRequestsMayCoalesceButNotStarve();
        shutdownAndClockReversal();
        requestCompletesWhileMonitorWaitsForGate();
        System.out.println("PASS: 7 monitor cadence/concurrency/retirement scenarios; original 100ms freshness and stalled-reader visibility preserved");
    }
}
