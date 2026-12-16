package org.trillionnium.hepta.displayprobe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipFile;

/** Authored clocks and sink I/O, with a fixed-DEX semantic fixture. No Android. */
public final class PolicyPublicationRetryRegression {
    static int assertions;
    static final List<String> cases = new ArrayList<>();
    static final String NONCE = "f1675e56-6e47-4527-a866-80a6e4fb517c";
    interface Check { void run() throws Exception; }
    static void need(boolean value, String why) {
        assertions++; if (!value) throw new AssertionError(why);
    }
    static void rejects(Check check, String why) throws Exception {
        boolean rejected = false;
        try { check.run(); } catch (Exception expected) { rejected = true; }
        need(rejected, why);
    }
    static void test(String name, Check check) throws Exception {
        check.run(); cases.add(name);
    }
    static final class Clock implements PolicyObservationExchange.Clock {
        long now = 1000;
        public long elapsedRealtime() { return now; }
    }
    static final class Stop implements PolicyObservationExchange.StopFlag {
        boolean value;
        public boolean stopping() { return value; }
    }
    static final class Rig {
        final Clock clock = new Clock();
        final Stop stop = new Stop();
        final PolicyObservationExchange exchange;
        final PolicyObservationExchange.Request request;
        Rig() { this(20000); }
        Rig(long lifetime) {
            exchange = new PolicyObservationExchange(clock, stop, lifetime);
            request = exchange.observeRequest(NONCE);
            sample();
        }
        void sample() {
            clock.now++;
            long start = exchange.beginFullRead();
            clock.now += 3;
            exchange.completeFullRead(start, clock.now, "{\"authored_fixture\":true}");
        }
        PolicyPublicationRetry.Attempt prepare() {
            PolicyPublicationRetry.Attempt a = PolicyPublicationRetry.prepare(exchange, request);
            need(a != null, "fresh original publication claimed"); return a;
        }
        boolean writing() { return PolicyObservationExchange.Request.access$200(request).get(); }
    }
    static final class Sink implements PolicyObservationExchange.Sink {
        final Rig rig;
        long stageAt = -1, commitAt = -1, afterCommitAt = -1;
        boolean stageStop, stageError, discardError, commitError, commitFalse;
        boolean temporary, visible;
        int stages, commits, discards, retracts, publications;
        PolicyObservationExchange.Publication last;
        Sink(Rig rig) { this.rig = rig; }
        public void stageAndSync(PolicyObservationExchange.Publication p) throws Exception {
            stages++; last = p; temporary = true;
            if (stageAt >= 0) rig.clock.now = stageAt;
            if (stageStop) rig.stop.value = true;
            if (stageError) throw new IOException("authored stage failure");
        }
        public boolean commit(PolicyObservationExchange.Publication p,
                PolicyObservationExchange.Current current) throws Exception {
            commits++;
            if (commitAt >= 0) rig.clock.now = commitAt;
            if (commitError) throw new IOException("authored rename failure");
            if (!current.allowed() || commitFalse) return false;
            need(temporary, "atomic rename requires complete temporary");
            temporary = false; visible = true; publications++;
            if (afterCommitAt >= 0) rig.clock.now = afterCommitAt;
            return true;
        }
        public void discard(PolicyObservationExchange.Publication p) throws Exception {
            discards++;
            if (discardError) throw new IOException("authored discard failure");
            temporary = false;
        }
        public void retract(PolicyObservationExchange.Publication p) {
            retracts++; visible = false;
        }
    }
    static void runCases() throws Exception {
        test("baseline_stale_stage_consumes_original_request", () -> {
            Rig r = new Rig(); Sink s = new Sink(r);
            PolicyObservationExchange.Publication p = r.exchange.prepare(r.request);
            s.stageAt = p.sample.startedElapsedMs + 1501;
            need(!r.exchange.write(p, s), "original write refuses stale sample");
            need(r.writing(), "old writing claim remains occupied");
            r.exchange.finish(r.request); // Exact old writer's unconditional finish.
            need(r.exchange.activeRequest() == null && s.publications == 0, "old request lost without publication");
            need(r.clock.now < r.request.deadlineElapsedMs, "failure before original deadline");
        });
        test("fresh_first_publication", () -> {
            Rig r = new Rig(); Sink s = new Sink(r);
            need(PolicyPublicationRetry.write(r.exchange, r.prepare(), s) == PolicyPublicationRetry.Outcome.PUBLISHED, "one fresh publication");
            need(s.publications == 1 && s.visible && !s.temporary, "complete visible response");
            need(r.exchange.activeRequest() == r.request && r.writing(), "caller retains original finalization ownership");
            r.exchange.finish(r.request);
            need(r.exchange.activeRequest() == null, "one final finish");
            rejects(() -> r.exchange.observeRequest(NONCE), "completed nonce replay rejected");
        });
        test("stale_before_stage_same_nonce_fresh_retry", () -> {
            Rig r = new Rig(); Sink s = new Sink(r);
            PolicyPublicationRetry.Attempt a = r.prepare();
            r.clock.now = r.exchange.latestSample().startedElapsedMs + 1501;
            need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.RETRY_FRESH_SAMPLE, "pre-stage retry");
            need(s.stages == 0 && s.commits == 0 && s.discards == 0, "no new filesystem call before stage");
            need(!r.writing() && r.exchange.activeRequest() == r.request, "same request released for a new sample");
            need(PolicyPublicationRetry.prepare(r.exchange, r.request) == null, "old stale sample cannot be selected again");
            r.sample(); Sink fresh = new Sink(r);
            need(PolicyPublicationRetry.write(r.exchange, r.prepare(), fresh) == PolicyPublicationRetry.Outcome.PUBLISHED, "new complete sample publishes");
            need(fresh.last.request == r.request && fresh.last.request.nonce.equals(NONCE)
                    && fresh.last.request.deadlineElapsedMs == 6000, "original request identity and deadline retained");
        });
        test("stale_after_stage_discards_then_fresh_retry", () -> {
            Rig r = new Rig(); Sink s = new Sink(r);
            PolicyPublicationRetry.Attempt a = r.prepare();
            s.stageAt = r.exchange.latestSample().startedElapsedMs + 1501;
            need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.RETRY_FRESH_SAMPLE, "after-stage retry");
            need(s.stages == 1 && s.discards == 1 && s.commits == 0 && !s.temporary, "discard completes before rearm");
            long oldSeq = s.last.sample.sequence;
            r.sample(); Sink fresh = new Sink(r);
            need(PolicyPublicationRetry.write(r.exchange, r.prepare(), fresh) == PolicyPublicationRetry.Outcome.PUBLISHED, "second sample publishes");
            need(fresh.last.sample.sequence > oldSeq && s.publications + fresh.publications == 1, "strictly newer sample and one response");
        });
        test("old_attempt_cannot_rearm_later_claim", () -> {
            Rig r = new Rig(); Sink s = new Sink(r);
            PolicyPublicationRetry.Attempt old = r.prepare();
            s.stageAt = r.exchange.latestSample().startedElapsedMs + 1501;
            need(PolicyPublicationRetry.write(r.exchange, old, s) == PolicyPublicationRetry.Outcome.RETRY_FRESH_SAMPLE, "first retry");
            r.sample(); PolicyPublicationRetry.Attempt next = r.prepare();
            rejects(() -> PolicyPublicationRetry.write(r.exchange, old, new Sink(r)), "single-use old attempt");
            need(r.writing(), "new claim remains occupied");
            need(PolicyPublicationRetry.write(r.exchange, next, new Sink(r)) == PolicyPublicationRetry.Outcome.PUBLISHED, "new claim still valid");
        });
        test("different_exchange_and_thread_rejected", () -> {
            Rig r = new Rig(), other = new Rig(); PolicyPublicationRetry.Attempt a = r.prepare();
            rejects(() -> PolicyPublicationRetry.write(other.exchange, a, new Sink(other)), "different exchange");
            AtomicReference<Throwable> error = new AtomicReference<>();
            Thread t = new Thread(() -> { try { PolicyPublicationRetry.write(r.exchange, a, new Sink(r)); }
                catch (Throwable e) { error.set(e); } });
            t.start(); t.join(); need(error.get() instanceof IllegalArgumentException, "different writer thread");
            need(PolicyPublicationRetry.write(r.exchange, a, new Sink(r)) == PolicyPublicationRetry.Outcome.PUBLISHED, "wrong-scope attempts do not consume actual owner token");
        });
        test("exact_sample_age_1500_vs1501", () -> {
            for (int age : new int[]{1500, 1501}) {
                Rig r = new Rig(); Sink s = new Sink(r); PolicyPublicationRetry.Attempt a = r.prepare();
                s.stageAt = r.exchange.latestSample().startedElapsedMs + age;
                PolicyPublicationRetry.Outcome o = PolicyPublicationRetry.write(r.exchange, a, s);
                need(o == (age == 1500 ? PolicyPublicationRetry.Outcome.PUBLISHED : PolicyPublicationRetry.Outcome.RETRY_FRESH_SAMPLE), "original exact sample boundary");
                need(s.publications == (age == 1500 ? 1 : 0), "stale sample never visible");
            }
        });
        test("original_request_deadline_before_and_after_stage", () -> {
            for (boolean before : new boolean[]{true, false}) {
                Rig r = new Rig(); Sink s = new Sink(r); PolicyPublicationRetry.Attempt a = r.prepare();
                if (before) r.clock.now = r.request.deadlineElapsedMs; else s.stageAt = r.request.deadlineElapsedMs;
                need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.UNPUBLISHED_FINAL, "exact original request deadline");
                need(r.writing() && s.publications == 0, "expired claim not rearmed");
                r.exchange.finishExpired(r.request);
                need(r.exchange.activeRequest() == null, "original expiry finalization");
            }
        });
        test("original_lifetime_and_stop", () -> {
            Rig life = new Rig(3000); Sink ls = new Sink(life); PolicyPublicationRetry.Attempt la = life.prepare(); ls.stageAt = 3000;
            need(PolicyPublicationRetry.write(life.exchange, la, ls) == PolicyPublicationRetry.Outcome.UNPUBLISHED_FINAL, "lifetime cutoff");
            need(life.writing() && ls.publications == 0, "lifetime never rearmed");
            for (boolean before : new boolean[]{true, false}) {
                Rig r = new Rig(); Sink s = new Sink(r); PolicyPublicationRetry.Attempt a = r.prepare();
                if (before) r.stop.value = true; else s.stageStop = true;
                need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.UNPUBLISHED_FINAL, "stop does not rearm");
                need(s.publications == 0 && r.writing(), "cancelled attempt makes no response");
            }
        });
        test("clock_rollback_never_rearms", () -> {
            Rig r = new Rig(); Sink s = new Sink(r); PolicyPublicationRetry.Attempt a = r.prepare();
            s.stageAt = r.request.observedElapsedMs - 1;
            need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.UNPUBLISHED_FINAL, "rollback rejected");
            need(r.writing() && s.publications == 0, "rollback cannot unlock claim");
        });
        test("stage_and_discard_failures", () -> {
            Rig stage = new Rig(); Sink ss = new Sink(stage); ss.stageError = true; PolicyPublicationRetry.Attempt sa = stage.prepare();
            rejects(() -> PolicyPublicationRetry.write(stage.exchange, sa, ss), "stage IOException");
            need(stage.writing() && ss.publications == 0, "stage exception no rearm");
            Rig discard = new Rig(); Sink ds = new Sink(discard); PolicyPublicationRetry.Attempt da = discard.prepare();
            ds.stageAt = discard.exchange.latestSample().startedElapsedMs + 1501; ds.discardError = true;
            rejects(() -> PolicyPublicationRetry.write(discard.exchange, da, ds), "discard IOException");
            need(discard.writing() && ds.publications == 0 && ds.temporary, "failed discard cannot unlock claim");
        });
        test("commit_entered_false_or_throws_is_final", () -> {
            Rig r = new Rig(); Sink s = new Sink(r); PolicyPublicationRetry.Attempt a = r.prepare();
            s.commitAt = r.exchange.latestSample().startedElapsedMs + 1501;
            need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.UNPUBLISHED_FINAL, "commit-entered current refusal final");
            need(s.commits == 1 && s.publications == 0 && r.writing(), "no retry after commit entry");
            Rig io = new Rig(); Sink ios = new Sink(io); ios.commitError = true; PolicyPublicationRetry.Attempt ioa = io.prepare();
            rejects(() -> PolicyPublicationRetry.write(io.exchange, ioa, ios), "rename IOException");
            need(io.writing() && ios.publications == 0, "rename failure does not rearm");
        });
        test("late_rename_retracted_never_retries", () -> {
            Rig r = new Rig(); Sink s = new Sink(r); PolicyPublicationRetry.Attempt a = r.prepare();
            s.afterCommitAt = r.exchange.latestSample().startedElapsedMs + 1501;
            need(PolicyPublicationRetry.write(r.exchange, a, s) == PolicyPublicationRetry.Outcome.UNPUBLISHED_FINAL, "post-rename age failure final");
            need(s.publications == 1 && s.retracts == 1 && !s.visible && r.writing(), "one retract, no second publication");
        });
        test("consistently_slow_stage_ends_at_original_deadline", () -> {
            Rig r = new Rig(); int attempts = 0, published = 0;
            while (!r.exchange.expired(r.request)) {
                Sink s = new Sink(r); s.stageAt = r.exchange.latestSample().startedElapsedMs + 1501;
                PolicyPublicationRetry.Outcome o = PolicyPublicationRetry.write(r.exchange, r.prepare(), s);
                attempts++; published += s.publications;
                if (o != PolicyPublicationRetry.Outcome.RETRY_FRESH_SAMPLE) break;
                r.sample();
            }
            need(attempts == 4 && published == 0, "finite original-budget exhaustion");
            need(r.request.observedElapsedMs == 1000 && r.request.deadlineElapsedMs == 6000, "no renewal");
            need(r.exchange.expired(r.request), "request remains expired");
        });
        test("fresh_timestamp_without_complete_post_request_sample_rejected", () -> {
            Clock c = new Clock(); Stop s = new Stop(); PolicyObservationExchange e = new PolicyObservationExchange(c, s, 20000);
            long start = e.beginFullRead(); c.now += 3; e.completeFullRead(start, c.now, "{}");
            PolicyObservationExchange.Request r = e.observeRequest(NONCE);
            need(PolicyPublicationRetry.prepare(e, r) == null, "pre-request full sample not reusable");
        });
        test("second_attempt_while_claimed_is_unavailable", () -> {
            Rig r = new Rig(); PolicyPublicationRetry.Attempt first = r.prepare();
            need(PolicyPublicationRetry.prepare(r.exchange, r.request) == null, "single original writing claim");
            need(PolicyPublicationRetry.write(r.exchange, first, new Sink(r)) == PolicyPublicationRetry.Outcome.PUBLISHED, "first untouched");
        });
    }
    static String hash(byte[] bytes) throws Exception {
        StringBuilder b = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(bytes)) b.append(String.format(Locale.ROOT,"%02x",v&255));
        return b.toString();
    }
    static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
    public static void main(String[] args) throws Exception {
        need(args.length == 3, "actual adapter JAR, SHA256 and new output required");
        Path jar = Paths.get(args[0]).toRealPath(), output = Paths.get(args[2]);
        byte[] originalJar = Files.readAllBytes(jar);
        need(hash(originalJar).equals(args[1]), "actual adapter JAR hash");
        for (Class<?> type : new Class<?>[]{PolicyPublicationRetry.class, PolicyPublicationRetry.Attempt.class,
                PolicyPublicationRetry.Outcome.class, PolicyPublicationRetry.TrackedSink.class}) {
            need(Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(jar), "actual adapter class origin");
        }
        try (ZipFile z = new ZipFile(jar.toFile())) {
            List<String> entries = new ArrayList<>();
            z.stream().forEach(e -> entries.add(e.getName()));
            need(entries.size() == 4 && entries.stream().allMatch(n -> n.matches("org/trillionnium/hepta/displayprobe/PolicyPublicationRetry(?:\\$(?:Attempt|Outcome|TrackedSink))?\\.class")), "only actual new adapter classes, no ABI/reference shadows");
        }
        runCases();
        need(Arrays.equals(originalJar, Files.readAllBytes(jar)), "actual adapter JAR unchanged");
        StringBuilder names = new StringBuilder("[");
        for (String name : cases) { if (names.length() > 1) names.append(','); names.append(quote(name)); }
        names.append(']');
        String report = "{\"schema\":\"hepta.policy-publication-retry-host-regression.v1\",\"passed\":true,"
                + "\"actual_adapter_jar\":{\"path\":" + quote(jar.toString()) + ",\"bytes\":" + originalJar.length + ",\"sha256\":" + quote(args[1]) + "},"
                + "\"cases\":" + cases.size() + ",\"assertions\":" + assertions + ",\"case_names\":" + names + ","
                + "\"clock_and_sink\":\"authored inert fixtures\",\"exchange_fixture\":\"semantic fixture recovered from fixed fe888 DEX; not production recompilation\","
                + "\"fixed_dex_executed\":false,\"android_api_executed\":false,\"phone_operations\":0,\"production_abi_stubs_packaged\":false}\n";
        Files.write(output, report.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE_NEW);
        System.out.print(report);
    }
}
