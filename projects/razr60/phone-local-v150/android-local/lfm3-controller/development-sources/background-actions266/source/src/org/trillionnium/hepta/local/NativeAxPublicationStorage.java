package org.trillionnium.hepta.local;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;

/** Private create-only storage for one actual C census. The held descriptor's
 * identity is recorded before writing, including on partial-write failure.
 * This type never opens an App, changes a lease or supplies an observation. */
final class NativeAxPublicationStorage implements NativeAxPublicationCensus.Storage {
    private final File directory;
    private final StructStat parent;

    NativeAxPublicationStorage(File directory) throws Exception {
        if (directory == null || !directory.getAbsoluteFile().equals(directory.getCanonicalFile()))
            throw new IOException("canonical original observation directory required");
        this.directory = directory;
        parent = Os.lstat(directory.getPath());
        if (!OsConstants.S_ISDIR(parent.st_mode) || parent.st_uid != android.os.Process.myUid()
                || (parent.st_mode & 0777) != 0700)
            throw new IOException("original same-app private observation directory required");
    }

    private void requireDirectory() throws Exception {
        if (!sameObject(parent, Os.lstat(directory.getPath())) || !directory.getAbsoluteFile().equals(directory.getCanonicalFile()))
            throw new IOException("original private observation directory changed");
    }

    @Override public NativeAxPublicationCensus.OwnedFile create(String leaf) throws Exception {
        if (leaf == null || !leaf.matches("[0-9a-f]{32}-native-ax-publication-census\\.json"))
            throw new IOException("original publication C filename required");
        requireDirectory();
        File path = new File(directory, leaf);
        FileDescriptor fd = Os.open(path.getPath(), OsConstants.O_WRONLY | OsConstants.O_CREAT
                | OsConstants.O_EXCL | OsConstants.O_NOFOLLOW | OsConstants.O_CLOEXEC, 0600);
        StructStat original = null;
        try {
            original = Os.fstat(fd);
            if (!OsConstants.S_ISREG(original.st_mode) || original.st_uid != android.os.Process.myUid()
                    || original.st_nlink != 1 || (original.st_mode & 0777) != 0600 || original.st_size != 0)
                throw new IOException("new private C descriptor identity differs");
            requireDirectory();
            if (!sameObject(original, Os.lstat(path.getPath()))) throw new IOException("new C path replaced");
            return new Owned(path, fd, original);
        } catch (Exception | Error failure) {
            try { Os.close(fd); } catch (Exception cleanup) { failure.addSuppressed(cleanup); }
            if (original != null) try { discardOwned(path, original); } catch (Exception cleanup) { failure.addSuppressed(cleanup); }
            throw failure;
        }
    }

    private final class Owned implements NativeAxPublicationCensus.OwnedFile {
        final File path;
        final StructStat original;
        FileDescriptor descriptor;
        MobiMindPrivateFiles.Read checked;
        boolean writeAttempted, discarded;
        Owned(File path, FileDescriptor descriptor, StructStat original) {
            this.path = path; this.descriptor = descriptor; this.original = original;
        }
        @Override public void write(byte[] value) throws Exception {
            if (discarded || writeAttempted || descriptor == null || value == null
                    || value.length == 0 || value.length > ObservationCaptureEvidence.MAX_RECEIPT_BYTES)
                throw new IOException("one bounded C write required");
            writeAttempted = true;
            Throwable primary = null;
            try {
                requireDirectory();
                if (!sameObject(original, Os.fstat(descriptor)) || !sameObject(original, Os.lstat(path.getPath())))
                    throw new IOException("owned C descriptor/path changed before write");
                int offset = 0;
                while (offset < value.length) {
                    int count = Os.write(descriptor, value, offset, value.length - offset);
                    if (count <= 0) throw new IOException("short complete C write");
                    offset += count;
                }
                Os.fsync(descriptor);
            } catch (Exception | Error failure) { primary = failure; throw failure; }
            finally {
                FileDescriptor held = descriptor; descriptor = null;
                try { Os.close(held); }
                catch (Exception | Error cleanup) { if (primary == null) throw cleanup; primary.addSuppressed(cleanup); }
            }
            MobiMindPrivateFiles.syncDirectory(directory);
        }
        @Override public byte[] read(int maximum) throws Exception {
            if (discarded || !writeAttempted || descriptor != null || checked != null)
                throw new IOException("one complete original C readback required");
            requireDirectory();
            checked = MobiMindPrivateFiles.read(path, maximum, true);
            if (!sameObject(original, checked.stat)) throw new IOException("C readback belongs to another inode");
            checked.unchangedPath();
            return checked.bytes;
        }
        @Override public void unchanged() throws Exception {
            if (discarded || checked == null || descriptor != null) throw new IOException("original C readback required");
            requireDirectory(); checked.unchangedPath();
        }
        @Override public void discard() throws Exception {
            if (discarded) return;
            discarded = true;
            Exception closeFailure = null;
            if (descriptor != null) {
                FileDescriptor held = descriptor; descriptor = null;
                try { Os.close(held); } catch (Exception failure) { closeFailure = failure; }
            }
            try { discardOwned(path, original); }
            catch (Exception failure) { if (closeFailure != null) failure.addSuppressed(closeFailure); throw failure; }
            if (closeFailure != null) throw closeFailure;
        }
    }

    private void discardOwned(File path, StructStat original) throws Exception {
        requireDirectory();
        StructStat current;
        try { current = Os.lstat(path.getPath()); }
        catch (ErrnoException missing) { if (missing.errno == OsConstants.ENOENT) return; throw missing; }
        if (!sameObject(original, current)) throw new IOException("refuse to unlink a replaced C path");
        Os.remove(path.getPath()); MobiMindPrivateFiles.syncDirectory(directory);
    }

    private static boolean sameObject(StructStat a, StructStat b) {
        return a.st_dev == b.st_dev && a.st_ino == b.st_ino && a.st_uid == b.st_uid
                && a.st_mode == b.st_mode && a.st_nlink == b.st_nlink;
    }
}
