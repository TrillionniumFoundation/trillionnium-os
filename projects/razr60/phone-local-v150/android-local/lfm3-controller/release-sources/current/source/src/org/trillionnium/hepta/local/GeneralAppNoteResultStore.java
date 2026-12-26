package org.trillionnium.hepta.local;

import android.content.Context;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Bounded reads of this Hepta user's immutable records. Never opens another App's storage. */
final class GeneralAppNoteResultStore {
    private GeneralAppNoteResultStore(){}
    static final int MAX_DIRECTORIES=8192,MAX_TASKS=64,MAX_RESULTS=8,MAX_BYTES=16*1024*1024;
    static final long MAX_SCAN_MILLIS=2000L;
    static final class Entry {
        final GeneralAppVerifiedNote note;final long recordedWallMillis;
        Entry(GeneralAppVerifiedNote note,long time){this.note=note;recordedWallMillis=time;}
    }
    static final class Listing {
        final List<Entry> entries;final int inspected,unavailable;final boolean limited;
        Listing(List<Entry> entries,int inspected,int unavailable,boolean limited){
            this.entries=Collections.unmodifiableList(new ArrayList<Entry>(entries));this.inspected=inspected;this.unavailable=unavailable;this.limited=limited;
        }
    }
    private static final class Candidate {
        final File directory;final long modified;
        Candidate(File directory,long modified){this.directory=directory;this.modified=modified;}
    }
    static Listing readRecent(Context context)throws Exception {
        int uid=android.os.Process.myUid();if(uid<10000||uid>=90000)throw new IOException("当前资料中没有可展示的个人 Hepta 任务记录");
        File files=context.getFilesDir().getCanonicalFile();Dir filesIdentity=new Dir(files,uid,false);
        File root=new File(files,"general-app-v1");
        if(!MobiMindPrivateFiles.exists(root)){filesIdentity.unchanged();return new Listing(Collections.<Entry>emptyList(),0,0,false);}
        Dir rootIdentity=new Dir(root,uid,true);List<Candidate> candidates=new ArrayList<Candidate>();int seen=0;
        long scanStarted=android.os.SystemClock.elapsedRealtime();boolean limited=false;
        try(DirectoryStream<Path> paths=Files.newDirectoryStream(root.toPath())){
            for(Path path:paths){
                if(seen>=MAX_DIRECTORIES||android.os.SystemClock.elapsedRealtime()-scanStarted>=MAX_SCAN_MILLIS){limited=true;break;}
                seen++;
                File directory=path.toFile();if(!directory.getName().matches("[0-9a-f]{32}"))continue;
                try{new Dir(directory,uid,true);File terminal=new File(directory,"RESULT.json");StructStat st=Os.lstat(terminal.getPath());
                    if(OsConstants.S_ISREG(st.st_mode)&&st.st_uid==uid&&st.st_nlink==1&&(st.st_mode&0777)==0600)
                        candidates.add(new Candidate(directory,st.st_mtime*1000L));
                }catch(Exception unavailable){/* Partial/failed records are never relabelled as a saved note. */}
            }
        }
        rootIdentity.unchanged();filesIdentity.unchanged();
        Collections.sort(candidates,new Comparator<Candidate>(){public int compare(Candidate a,Candidate b){int time=Long.compare(b.modified,a.modified);return time!=0?time:a.directory.getName().compareTo(b.directory.getName());}});
        List<Entry> results=new ArrayList<Entry>();int inspected=0,unavailable=0;long[] remaining={MAX_BYTES};
        for(Candidate candidate:candidates){
            if(inspected>=MAX_TASKS||results.size()>=MAX_RESULTS||remaining[0]<=0){limited=true;break;}
            inspected++;
            try{PrivateSource source=new PrivateSource(candidate.directory,uid,remaining,files);
                GeneralAppVerifiedNote note=GeneralAppVerifiedNote.read(candidate.directory.getName(),uid,source);source.finish();
                results.add(new Entry(note,candidate.modified));
            }catch(Exception incomplete){unavailable++;}
        }
        return new Listing(results,inspected,unavailable,limited);
    }
    private static final class Dir {
        final File path;final StructStat stat;
        Dir(File path,int uid,boolean privateMode)throws Exception {
            if(!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("note result directory is not canonical");
            StructStat st=Os.lstat(path.getPath());if(!OsConstants.S_ISDIR(st.st_mode)||st.st_uid!=uid||(privateMode&&(st.st_mode&0777)!=0700))throw new IOException("note result directory identity");
            this.path=path;stat=st;
        }
        void unchanged()throws Exception {
            StructStat now=Os.lstat(path.getPath());
            if(stat.st_dev!=now.st_dev||stat.st_ino!=now.st_ino||stat.st_uid!=now.st_uid||stat.st_mode!=now.st_mode
                    ||!path.getAbsoluteFile().equals(path.getCanonicalFile()))throw new IOException("note result directory changed");
        }
    }
    private static final class PrivateSource implements GeneralAppVerifiedNote.Source {
        final Dir directory,filesRoot;final int uid;final long[] remaining;
        final List<MobiMindPrivateFiles.Read> reads=new ArrayList<MobiMindPrivateFiles.Read>();
        final List<Dir> modelDirectories=new ArrayList<Dir>();
        private int recordReads,ordinaryReads,mini15Reads;private boolean modelReadStarted;
        PrivateSource(File path,int uid,long[] remaining,File files)throws Exception {
            directory=new Dir(path,uid,true);filesRoot=new Dir(files,uid,false);this.uid=uid;this.remaining=remaining;
            if(!directory.path.getParentFile().getParentFile().equals(filesRoot.path))throw new IOException("note files root changed");
        }
        public byte[] read(String name,int maximum)throws Exception {
            if(recordReads++>=11||maximum<1||maximum>1048576||!allowedName(name)||remaining[0]<=0)throw new IOException("note result read bound");
            directory.unchanged();File path=new File(directory.path,name);if(!path.getParentFile().equals(directory.path))throw new IOException("note result path");
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,(int)Math.min(maximum,remaining[0]),true);
            remaining[0]-=read.bytes.length;reads.add(read);directory.unchanged();return read.bytes;
        }
        public byte[] readOrdinary(String name,int maximum)throws Exception {
            if(ordinaryReads++>=244||maximum<1||maximum>1048576||!allowedOrdinaryName(name)||remaining[0]<=0)
                throw new IOException("ordinary note read bound");
            directory.unchanged();File path=new File(directory.path,name);
            if(!path.getParentFile().equals(directory.path))throw new IOException("ordinary note path");
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,(int)Math.min(maximum,remaining[0]),true);
            remaining[0]-=read.bytes.length;reads.add(read);directory.unchanged();return read.bytes;
        }
        public byte[] readMini15(String worker,String name,int maximum)throws Exception {
            if(mini15Reads++>=600||worker==null||!worker.matches("[0-9a-f]{32}")||!allowedMini15Name(name)
                    ||maximum<1||maximum>1048576||remaining[0]<=0)throw new IOException("Mini15 note model read bound");
            directory.unchanged();filesRoot.unchanged();
            Dir runs=new Dir(new File(filesRoot.path,"runs"),uid,false);
            Dir run=new Dir(new File(runs.path,worker),uid,true);
            modelDirectories.add(runs);modelDirectories.add(run);
            File parent=run.path;String leaf=name;
            if(name.startsWith("requests/")){
                String[] parts=name.split("/",-1);Dir requests=new Dir(new File(run.path,"requests"),uid,true);
                Dir request=new Dir(new File(requests.path,parts[1]),uid,true);
                modelDirectories.add(requests);modelDirectories.add(request);parent=request.path;leaf=parts[2];
            }
            File path=new File(parent,leaf);
            if(!path.getParentFile().equals(parent))throw new IOException("Mini15 exact model file path");
            MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path,(int)Math.min(maximum,remaining[0]),true);
            remaining[0]-=read.bytes.length;reads.add(read);
            directory.unchanged();filesRoot.unchanged();runs.unchanged();run.unchanged();return read.bytes;
        }
        public byte[] readLiteRtTerminal(String task,String receiptSha,int maximum)throws Exception {
            if(modelReadStarted||task==null||!task.matches("[0-9a-f]{32}")||!task.equals(directory.path.getName())
                    ||receiptSha==null||!receiptSha.matches("[0-9a-f]{64}")
                    ||maximum!=GeneralAppNoteModelCleanup.MAX_TERMINAL_BYTES)
                throw new IOException("exact current note model record required");
            modelReadStarted=true;directory.unchanged();filesRoot.unchanged();
            // LiteRT's original writer uses mkdirs; require canonical App ownership,
            // without mutating historical directory permissions.
            Dir models=new Dir(new File(filesRoot.path,"litert021-runs"),uid,false);
            Dir run=new Dir(new File(models.path,task),uid,false);
            modelDirectories.add(models);modelDirectories.add(run);
            byte[] matched=null;int entries=0,terminals=0;
            try(DirectoryStream<Path> paths=Files.newDirectoryStream(run.path.toPath())){
                for(Path path:paths){
                    if(++entries>64)throw new IOException("note model directory read bound");
                    if(!allowedLiteRtTerminalName(path.getFileName().toString()))continue;
                    if(++terminals>4||remaining[0]<=0)throw new IOException("note model terminal read bound");
                    directory.unchanged();filesRoot.unchanged();models.unchanged();run.unchanged();
                    MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(path.toFile(),(int)Math.min(maximum,remaining[0]),true);
                    remaining[0]-=read.bytes.length;reads.add(read);
                    if(receiptSha.equals(GeneralAppVerifiedNote.sha(read.bytes))){
                        if(matched!=null)throw new IOException("ambiguous original note model terminal");
                        matched=read.bytes;
                    }
                }
            }
            directory.unchanged();filesRoot.unchanged();models.unchanged();run.unchanged();
            if(matched==null)throw new IOException("original note model terminal not found");
            return matched;
        }
        void finish()throws Exception {for(MobiMindPrivateFiles.Read read:reads)read.unchangedPath();
            for(Dir model:modelDirectories)model.unchanged();directory.unchanged();filesRoot.unchanged();}

    }
    static boolean allowedOrdinaryName(String name){return name!=null&&(
            "RESOURCE-RESULT.json".equals(name)||"final-journal.json".equals(name)
            ||name.matches("(?:observation|model|grounding-rejection)-[0-9a-f]{32}\\.json")
            ||name.matches("attempt-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(?:claim|result)\\.json")
            ||name.matches("edit-rpc-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.json"));}
    static boolean allowedMini15Name(String name){return name!=null&&(
            name.matches("(?:minicpm5-moe15b-(?:task-pending|task-terminal|worker-terminal|terminal)|native-ready-frame)\\.json")
            ||"app-launch.json".equals(name)||"worker-generation.identity".equals(name)||"control.ndjson".equals(name)
            ||name.matches("generation-cleanup-[0-9a-f]{32}\\.json")
            ||name.matches("requests/[0-9a-f]{32}/(?:app-receipt\\.json|app-delivery\\.json|app-pending\\.json|app-run\\.json|receipt\\.json|raw\\.txt|formatted-prompt\\.txt|input-ids\\.json|prompt\\.txt|system\\.txt|grammar\\.gbnf|observation\\.json|owner\\.txt|display-lease\\.txt)"));}
    static boolean allowedLiteRtTerminalName(String name){return name!=null&&name.matches("terminal-[0-9a-f]{32}\\.json");}
    static boolean allowedName(String name){return "task-owner.json".equals(name)||"RESULT.json".equals(name)
            ||name!=null&&(name.matches("(?:notally|moto-notes)-(?:plan|workflow)-[0-9a-f]{32}\\.json")
            ||name.matches("observation-[0-9a-f]{32}\\.json")
            ||name.matches("attempt-[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.result\\.json"));}
}
