package org.trillionnium.hepta.local;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.trillionnium.hepta.background.WindowOwnership;

/** Real JVM files exercise the production C lifecycle. Storage is an explicit
 * test I/O adapter, not a fake Android runtime or a source of App authority.
 * The complete existing SDK118 capture validator is loaded unchanged. */
public final class NativeAxPublicationCensusHostTest {
    interface Work { void run() throws Exception; }
    static int assertions;
    static final List<String> cases = new ArrayList<String>();
    static Path out;
    static void yes(boolean value, String why) { assertions++; if (!value) throw new AssertionError(why); }
    static void test(String name, Work work) throws Exception {
        try { work.run(); cases.add(name); } catch (Throwable failure) { throw new AssertionError(name, failure); }
    }
    static void no(Work work) throws Exception {
        boolean refused = false;
        try { work.run(); } catch (IllegalArgumentException | IOException | IllegalStateException expected) { refused = true; }
        yes(refused, "expected explicit refusal");
    }
    static Object call(String name, Class<?>[] types, Object... values) throws Exception {
        Method method = NativeAxConsumersHostTest.class.getDeclaredMethod(name, types);
        method.setAccessible(true); return method.invoke(null, values);
    }
    @SuppressWarnings("unchecked") static Map<String,Object> map(Object value) { return (Map<String,Object>) value; }
    static Object copy(Object value) {
        if (value instanceof Map) { Map<String,Object> result = new LinkedHashMap<String,Object>();
            for (Map.Entry<?,?> e : ((Map<?,?>) value).entrySet()) result.put((String) e.getKey(), copy(e.getValue())); return result; }
        if (value instanceof List) { List<Object> result = new ArrayList<Object>(); for (Object x : (List<?>) value) result.add(copy(x)); return result; }
        return value;
    }
    static final class Fixture {
        final Map<String,Object> receipt, census, start, completed;
        final byte[] ab;
        final ObservationCaptureEvidence original;
        Fixture() throws Exception {
            WindowOwnership profile = (WindowOwnership) call("profile", new Class<?>[]{int.class,String.class}, 1010250,
                    "33333333-3333-3333-3333-333333333333");
            Map<String,Object> binding = map(call("binding", new Class<?>[]{WindowOwnership.class}, profile));
            receipt = map(call("receipt", new Class<?>[]{Map.class}, binding));
            ab = ObservationCaptureEvidence.nativeAxBytes(receipt);
            original = ObservationCaptureEvidence.fromSealedNativeAx(receipt, ab, ObservationCaptureEvidence.hash(ab));
            census = map(call("census", new Class<?>[]{Map.class,long.class,long.class}, binding, 300L, 320L));
            start = map(call("watermark", new Class<?>[0])); completed = map(copy(start));
            start.put("events", 1L); start.put("content", 1L); completed.put("events", 2L); completed.put("content", 2L);
        }
        NativeAxPublicationCensus value() { return value(census,start,completed,280L,330L); }
        NativeAxPublicationCensus value(Map<String,Object> c, Map<String,Object> s, Map<String,Object> e, long persisted, long endpoint) {
            return new NativeAxPublicationCensus(original,c,s,e,persisted,endpoint);
        }
    }
    static final class Io implements NativeAxPublicationCensus.Storage {
        final Path directory;
        final String failure;
        int created, discarded;
        Path file;
        Io(String name, String failure) throws Exception {
            directory = out.resolve(name); Files.createDirectory(directory, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
            this.failure = failure;
        }
        @Override public NativeAxPublicationCensus.OwnedFile create(String leaf) throws Exception {
            file = directory.resolve(leaf);
            final FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE, StandardOpenOption.CREATE_NEW);
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
            final Object key = Files.getAttribute(file,"unix:ino",LinkOption.NOFOLLOW_LINKS);
            created++;
            return new NativeAxPublicationCensus.OwnedFile() {
                byte[] accepted;
                boolean removed;
                void same() throws IOException {
                    if (!key.equals(Files.getAttribute(file,"unix:ino",LinkOption.NOFOLLOW_LINKS))) throw new IOException("test inode changed");
                }
                @Override public void write(byte[] value) throws Exception {
                    try {
                        if ("partial_write".equals(failure)) { channel.write(ByteBuffer.wrap(value,0,7)); throw new IOException("injected partial write"); }
                        ByteBuffer buffer = ByteBuffer.wrap(value); while (buffer.hasRemaining()) channel.write(buffer);
                        if ("fsync".equals(failure)) throw new IOException("injected fsync failure");
                        channel.force(true);
                    } finally { channel.close(); }
                }
                @Override public byte[] read(int maximum) throws Exception {
                    if ("read".equals(failure)) throw new IOException("injected read failure");
                    same(); byte[] result = Files.readAllBytes(file); yes(result.length <= maximum,"actual bounded read");
                    accepted = result.clone(); if ("corrupt_read".equals(failure)) result[result.length-1] ^= 1; return result;
                }
                @Override public void unchanged() throws Exception {
                    same(); if ("unchanged".equals(failure)) throw new IOException("injected identity recheck failure");
                    if (!Arrays.equals(accepted,Files.readAllBytes(file))) throw new IOException("test complete file changed");
                }
                @Override public void discard() throws Exception {
                    if (removed) return; removed = true; channel.close(); same(); Files.delete(file); discarded++;
                }
            };
        }
    }
    static String leaf() { char[] c = new char[32]; Arrays.fill(c,'b'); return new String(c)+"-native-ax-publication-census.json"; }
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("exact SDK118 and new output directory required");
        Path sdk = Paths.get(args[0]).toRealPath(); out = Paths.get(args[1]); Files.createDirectory(out);
        yes(sdk.equals(Paths.get(ObservationCaptureEvidence.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()),
                "complete unchanged production capture class from actual SDK118");
        test("actual_original_C_roundtrip_keeps_AB_and_clocks", () -> {
            Fixture f = new Fixture(); NativeAxPublicationCensus c = f.value(); Io io = new Io("roundtrip",null); c.persist(io);
            yes(io.file.getFileName().toString().equals(leaf()),"exact original observation filename");
            byte[] raw = Files.readAllBytes(io.file);
            yes(Arrays.equals(raw,ObservationCaptureEvidence.canonicalBytes(f.census)),"complete original C bytes");
            Map<String,Object> p = map(c.capture().evidence().get("publication_recheck"));
            yes(ObservationCaptureEvidence.hash(raw).equals(p.get("complete_census_sha256")),"source and persisted digest");
            yes(Long.valueOf(220).equals(p.get("original_captured_elapsed_ms")),"original capture clock");
            yes(Long.valueOf(280).equals(p.get("receipt_persisted_elapsed_ms")),"original AB persisted clock");
            yes(f.original.receiptSha256.equals(c.capture().receiptSha256),"AB hash preserved");
            f.original.requirePersistedBytes(f.ab); yes(!f.original.publicationRechecked(),"original AB object unchanged");
            yes(Boolean.FALSE.equals(c.evidence().get("grants_action_authority")),"no action authority");
            c.requireUnchanged(); c.close(); yes(!Files.exists(io.file)&&io.discarded==1,"unpublished file removed");
        });
        test("published_C_survives_only_original_transfer", () -> {
            Fixture f=new Fixture();NativeAxPublicationCensus c=f.value();Io io=new Io("published",null);c.persist(io);c.requireUnchanged();c.publish();
            no(()->c.publish());c.close();c.close();yes(Files.exists(io.file)&&io.discarded==0,"published artifact retained");
        });
        test("no_capture_or_transfer_before_readback", () -> {
            NativeAxPublicationCensus c=new Fixture().value();no(()->c.capture());no(()->c.evidence());no(()->c.publish());no(()->c.requireUnchanged());c.close();
        });
        test("one_attempt_and_no_retry_after_closed", () -> {
            NativeAxPublicationCensus c=new Fixture().value();Io io=new Io("once",null);c.persist(io);no(()->c.persist(io));c.close();no(()->c.persist(io));yes(io.created==1,"no second write");
        });
        test("C_source_is_frozen_before_write", () -> {
            Fixture f=new Fixture();NativeAxPublicationCensus c=f.value();byte[] expected=ObservationCaptureEvidence.canonicalBytes(f.census);
            map(f.census.get("identity")).put("display_id",0);Io io=new Io("frozen",null);c.persist(io);
            yes(Arrays.equals(expected,Files.readAllBytes(io.file)),"mutated caller cannot change C");c.close();
        });
        for (String fault : Arrays.asList("partial_write","fsync","read","corrupt_read","unchanged")) {
            test("unpublished_cleanup_after_"+fault, () -> {
                NativeAxPublicationCensus c=new Fixture().value();Io io=new Io(fault,fault);no(()->c.persist(io));
                yes(io.created==1&&io.discarded==1&&!Files.exists(io.file),"same owned partial C removed");
                no(()->c.capture());no(()->c.persist(io));c.close();yes(io.discarded==1,"cleanup idempotent");
            });
        }
        test("preexisting_C_is_never_overwritten_or_removed", () -> {
            NativeAxPublicationCensus c=new Fixture().value();Io io=new Io("exists",null);Path occupied=io.directory.resolve(leaf());
            byte[] prior="preexisting different writer".getBytes(StandardCharsets.UTF_8);Files.write(occupied,prior,StandardOpenOption.CREATE_NEW);
            no(()->c.persist(io));yes(io.created==0&&io.discarded==0&&Arrays.equals(prior,Files.readAllBytes(occupied)),"create-only ownership boundary");
        });
        test("changed_C_after_readback_refuses_publication", () -> {
            NativeAxPublicationCensus c=new Fixture().value();Io io=new Io("latechange",null);c.persist(io);
            Files.write(io.file,"changed".getBytes(StandardCharsets.UTF_8));no(()->c.requireUnchanged());c.close();yes(!Files.exists(io.file),"same inode cleanup");
        });
        test("replaced_path_is_not_owned_cleanup_target", () -> {
            NativeAxPublicationCensus c=new Fixture().value();Io io=new Io("replacement",null);c.persist(io);Path held=io.file.resolveSibling("original-held");
            Files.move(io.file,held);byte[] other="replacement".getBytes(StandardCharsets.UTF_8);Files.write(io.file,other,StandardOpenOption.CREATE_NEW);
            no(()->c.requireUnchanged());no(()->c.close());yes(Arrays.equals(other,Files.readAllBytes(io.file)),"replacement not deleted");
            no(()->c.close());yes(io.discarded==0,"unknown cleanup stays refused and is not retried");
            yes(Files.exists(held),"unknown renamed original is reported unresolved, never guessed");
        });
        for (String field : Arrays.asList("identity","nodes","reported_windows","window","profile_owner")) {
            test("complete_"+field+"_must_equal_original", () -> {
                Fixture f=new Fixture();Map<String,Object> c=map(copy(f.census));
                if ("nodes".equals(field)) map(((List<?>)c.get(field)).get(0)).put("text","changed");
                else map(c.get(field)).put("synthetic_change",true);
                no(()->f.value(c,f.start,f.completed,280,330));
            });
        }
        for (String field : Arrays.asList("complete","truncated","visited","pending","node_budget_omissions","child_slots_omitted","text_budget_omissions")) {
            test("incomplete_"+field+"_refused", () -> {
                Fixture f=new Fixture();Map<String,Object> c=map(copy(f.census));c.put(field,"complete".equals(field)?false:"truncated".equals(field)?true:"visited".equals(field)?2:1);
                no(()->f.value(c,f.start,f.completed,280,330));
            });
        }
        test("original_AB_and_request_clock_bounds_preserved", () -> {
            Fixture f=new Fixture();no(()->f.value(f.census,f.start,f.completed,249,330));
            no(()->f.value(f.census,f.start,f.completed,301,330));no(()->f.value(f.census,f.start,f.completed,280,319));
            no(()->f.value(f.census,f.start,f.completed,280,12000));
        });
        for (String field : Arrays.asList("unknown","boundary","events","content")) {
            test("late_uncovered_"+field+"_refused", () -> {
                Fixture f=new Fixture();Map<String,Object> end=map(copy(f.completed));end.put(field,9L);no(()->f.value(f.census,f.start,end,280,330));
            });
        }
        test("second_publication_recheck_refused", () -> {
            Fixture f=new Fixture();ObservationCaptureEvidence sealed=f.original.withPublicationRecheck(f.census,f.start,f.completed,280,330);
            no(()->new NativeAxPublicationCensus(sealed,f.census,f.start,f.completed,280,330));
        });
        test("large_or_non_integral_C_refused", () -> {
            Fixture f=new Fixture();Map<String,Object> c=map(copy(f.census));c.put("unsupported_clock",1.25);no(()->f.value(c,f.start,f.completed,280,330));
            c.remove("unsupported_clock");char[] big=new char[ObservationCaptureEvidence.MAX_RECEIPT_BYTES];Arrays.fill(big,'x');c.put("padding",new String(big));
            no(()->f.value(c,f.start,f.completed,280,330));
        });
        Map<String,Object> result=new LinkedHashMap<String,Object>();result.put("schema","hepta.candidate119.publication-c-host.v1");
        result.put("all_pass",true);result.put("cases",cases.size());result.put("assertions",assertions);result.put("names",cases);
        result.put("phone_operations",0);result.put("business_verified",false);result.put("actual_sdk118_capture_validator",true);
        result.put("android_ports",new ArrayList<Object>());result.put("io_adapter","explicit Java NIO real-files host implementation of new private Storage interface");
        result.put("android_os_storage_executed",false);result.put("production_service_dispatch_tested",false);
        System.out.println(new JSONObject(result).toString());
    }
}
