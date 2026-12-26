package org.trillionnium.hepta.local;

import android.os.ParcelFileDescriptor;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;

/** App-held stdout pipe. Process.destroy() may close its own streams, not this reader. */
final class Mini5MoeControlPipe implements AutoCloseable {
    private final Mini5MoeContract.Task task;
    private final ParcelFileDescriptor read,write;
    private final FileDescriptor readFd,writeFd;
    private final int readNumber,writeNumber;
    private final StructStat identity;
    private final File target;
    private ProcessBuilder builder;
    private boolean writerCloseAttempted,readerTransferred,closed;

    Mini5MoeControlPipe(Mini5MoeContract.Task task)throws Exception {
        require(task!=null&&task.uid==android.os.Process.myUid()
                &&task.parentPid==android.os.Process.myPid(),"actual App task required for control pipe");
        this.task=task;
        ParcelFileDescriptor[] pair=openPair();read=pair[0];write=pair[1];
        try {
            readFd=read.getFileDescriptor();writeFd=write.getFileDescriptor();
            readNumber=read.getFd();writeNumber=write.getFd();
            identity=Os.fstat(readFd);target=new File("/proc/self/fd/"+writeNumber);verifyPair();
        }
        catch(Exception failure){try{close();}catch(IOException close){failure.addSuppressed(close);}throw failure;}
    }
    private static ParcelFileDescriptor[] openPair()throws IOException {
        ParcelFileDescriptor[] pair=ParcelFileDescriptor.createPipe();
        if(pair!=null&&pair.length==2&&pair[0]!=null&&pair[1]!=null&&pair[0]!=pair[1])return pair;
        IOException failure=new IOException("one owned pipe pair required");
        if(pair!=null)for(int i=0;i<pair.length;i++)if(pair[i]!=null){
            boolean prior=false;for(int j=0;j<i;j++)prior|=pair[i]==pair[j];
            if(!prior)try{pair[i].close();}catch(IOException close){failure.addSuppressed(close);}
        }
        throw failure;
    }
    private static void require(boolean value,String message)throws IOException {
        if(!value)throw new IOException(message);
    }
    private void currentParent()throws IOException {
        require(task.uid==android.os.Process.myUid()&&task.parentPid==android.os.Process.myPid(),
                "control pipe App lifetime differs");
    }
    private void verify(FileDescriptor fd,int number,int access)throws Exception {
        currentParent();StructStat now=Os.fstat(fd);
        require(number>=3&&OsConstants.S_ISFIFO(now.st_mode)&&now.st_uid==task.uid&&now.st_nlink==1
                &&now.st_dev==identity.st_dev&&now.st_ino==identity.st_ino&&now.st_mode==identity.st_mode
                &&now.st_uid==identity.st_uid&&now.st_gid==identity.st_gid&&now.st_nlink==identity.st_nlink,
                "held App control pipe identity differs");
        int flags=Os.fcntlInt(fd,OsConstants.F_GETFL,0);
        require((flags&OsConstants.O_ACCMODE)==access&&(flags&OsConstants.O_NONBLOCK)==0
                &&(Os.fcntlInt(fd,OsConstants.F_GETFD,0)&OsConstants.FD_CLOEXEC)!=0,
                "held control pipe access or close-on-exec differs");
    }
    private void verifyPair()throws Exception {
        require(!closed&&!writerCloseAttempted&&!readerTransferred&&readNumber!=writeNumber
                &&read.getFd()==readNumber&&write.getFd()==writeNumber,"control pipe was already consumed");
        verify(readFd,readNumber,OsConstants.O_RDONLY);verify(writeFd,writeNumber,OsConstants.O_WRONLY);
    }
    void redirect(ProcessBuilder actual)throws Exception {
        require(builder==null&&actual!=null&&actual.redirectInput()==ProcessBuilder.Redirect.PIPE
                &&actual.redirectOutput()==ProcessBuilder.Redirect.PIPE&&!actual.redirectErrorStream(),
                "original private process channel configuration required");
        verifyPair();actual.redirectOutput(target);builder=actual;
    }
    InputStream reader(ProcessBuilder actual,Process process,Mini5MoeContract.Task original)throws Exception {
        require(builder!=null&&actual==builder&&process!=null&&original==task
                &&actual.redirectInput()==ProcessBuilder.Redirect.PIPE&&!actual.redirectErrorStream()
                &&actual.redirectOutput().type()==ProcessBuilder.Redirect.Type.WRITE
                &&target.equals(actual.redirectOutput().file()),"exact launched task control pipe required");
        verifyPair();
        // ProcessBuilder has duplicated this held write end for the child. Close
        // our copy once so only the child's actual close can produce reader EOF.
        writerCloseAttempted=true;write.close();verify(readFd,readNumber,OsConstants.O_RDONLY);
        InputStream result=new ParcelFileDescriptor.AutoCloseInputStream(read);
        readerTransferred=true;return result;
    }
    @Override public void close()throws IOException {
        if(closed)return;closed=true;IOException failure=null;
        if(!writerCloseAttempted){writerCloseAttempted=true;try{write.close();}catch(IOException error){failure=error;}}
        if(!readerTransferred)try{read.close();}catch(IOException error){if(failure==null)failure=error;else failure.addSuppressed(error);}
        if(failure!=null)throw failure;
    }
}
