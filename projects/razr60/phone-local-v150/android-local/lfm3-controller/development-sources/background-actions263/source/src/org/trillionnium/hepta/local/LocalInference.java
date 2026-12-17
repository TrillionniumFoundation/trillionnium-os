package org.trillionnium.hepta.local;

import java.io.File;

/** An in-process, on-device inference boundary. No networking or HTTP contract. */
public interface LocalInference {
    LocalRuntimeConfig configuration();
    /** A visual adapter receives only the controller's immutable current frame. */
    default boolean acceptsObservedImage() { return false; }
    /** A text worker may additionally require the actual original planning evidence. */
    default boolean requiresObservedBinding() { return false; }
    /** An explicit observation probe always ends before action parsing/dispatch. */
    default boolean modelOutputDispatchAllowed() { return true; }
    /** Includes native exit and generation cleanup after the original request deadline. */
    default long requestCompletionGraceMillis() { return 17000L; }
    /** Persist the actual returned effect for the same task and accepted model
     * round. This is evidence only, never a request to repeat or authorize input. */
    default void recordAcceptedEffect(String taskId,String modelRunId,byte[] originalEffect)throws Exception{
        throw new IllegalArgumentException("this adapter has no task-bound accepted-effect evidence sink");
    }
    /** A live, read-only controller/service ownership check; a copied frame cannot supply it. */
    interface Currentness { void requireCurrent() throws Exception; }
    /** Live owner/display binding for model loading only. It contains no AX,
     * screenshot, action, node or dispatch authority and has no JSON decoder. */
    final class CurrentTask {
        public final String taskId,ownerSha256,backgroundGeneration,packageName,displayLeaseSha256;
        public final int displayId;
        public final long taskDeadlineElapsedMillis;
        private final byte[] ownerEvidence,leaseEvidence;
        private final Currentness currentness;
        public CurrentTask(String taskId,String ownerSha256,String backgroundGeneration,String packageName,
                int displayId,long deadline,byte[] owner,Currentness currentness){
            if(taskId==null||!taskId.matches("[0-9a-f]{32}")||ownerSha256==null||!ownerSha256.matches("[0-9a-f]{64}")
                    ||backgroundGeneration==null||backgroundGeneration.isEmpty()||backgroundGeneration.length()>128
                    ||packageName==null||packageName.isEmpty()||packageName.length()>256||displayId<=1||deadline<=0
                    ||owner==null||owner.length==0||owner.length>1600||currentness==null
                    ||!ownerSha256.equals(hash(owner)))
                throw new IllegalArgumentException("actual original owner and owned virtual-display task required");
            this.taskId=taskId;this.ownerSha256=ownerSha256;this.backgroundGeneration=backgroundGeneration;
            this.packageName=packageName;this.displayId=displayId;taskDeadlineElapsedMillis=deadline;
            ownerEvidence=owner.clone();this.currentness=currentness;
            StringBuilder lease=new StringBuilder("hepta.mobi047.display-binding.v1\n");
            for(String field:new String[]{taskId,ownerSha256,backgroundGeneration,Integer.toString(displayId)})
                lease.append(field.length()).append(':').append(field).append('\n');
            leaseEvidence=lease.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            displayLeaseSha256=hash(leaseEvidence);
        }
        public byte[] taskOwnerEvidence(){return ownerEvidence.clone();}
        public byte[] displayLeaseEvidence(){return leaseEvidence.clone();}
        public void requireCurrent()throws Exception{currentness.requireCurrent();}
        private static String hash(byte[] raw){
            try{StringBuilder out=new StringBuilder(64);
                for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(raw))
                    out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
                return out.toString();
            }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
        }
    }
    /** A recorded READY observation, never a model response or an action permit. */
    final class PreparedTask {
        public final String taskId,workerGeneration,receiptSha256;
        public final int receiptBytes;
        public final long preparedElapsedMillis;
        public PreparedTask(String taskId,String workerGeneration,String receiptSha256,int receiptBytes,long preparedElapsedMillis){
            TaskCleanup.requireTaskId(taskId);TaskCleanup.requireTaskId(workerGeneration);
            if(taskId.equals(workerGeneration)||receiptSha256==null||!receiptSha256.matches("[0-9a-f]{64}")
                    ||receiptBytes<=0||receiptBytes>65536||preparedElapsedMillis<=0)
                throw new IllegalArgumentException("bounded original preparation receipt required");
            this.taskId=taskId;this.workerGeneration=workerGeneration;this.receiptSha256=receiptSha256;
            this.receiptBytes=receiptBytes;this.preparedElapsedMillis=preparedElapsedMillis;
        }
    }
    interface PreparationCallback {
        void onReady(PreparedTask preparation);
        void onFailure(String message,boolean cleanupKnown);
    }
    /** Explicit cold preparation under the original task deadline; no prompt or RUN. */
    default Handle prepareTask(CurrentTask task,long absoluteDeadlineElapsedMillis,PreparationCallback callback){
        throw new IllegalArgumentException("this adapter does not support task-bound preparation");
    }
    /** Original text/AX planning evidence. This does not claim a new screenshot or freshness. */
    final class CurrentObservation {
        public final String taskId,ownerSha256,observationId,backgroundGeneration,packageName,
                observationSha256,displayLeaseSha256;
        public final int displayId;
        public final long taskDeadlineElapsedMillis;
        private final byte[] observation,ownerEvidence,leaseEvidence;
        private final Currentness currentness;
        public CurrentObservation(String taskId,String ownerSha256,String observationId,String backgroundGeneration,
                String packageName,int displayId,long deadline,byte[] observation,byte[] owner,Currentness currentness){
            if(taskId==null||!taskId.matches("[0-9a-f]{32}")||ownerSha256==null||!ownerSha256.matches("[0-9a-f]{64}")
                    ||observationId==null||observationId.isEmpty()||observationId.length()>128
                    ||backgroundGeneration==null||backgroundGeneration.isEmpty()||backgroundGeneration.length()>128
                    ||packageName==null||packageName.isEmpty()||packageName.length()>256||displayId<=1||deadline<=0
                    ||observation==null||observation.length==0||observation.length>1048576
                    ||owner==null||owner.length==0||owner.length>1600||currentness==null
                    ||!ownerSha256.equals(hash(owner)))
                throw new IllegalArgumentException("actual owned virtual-display planning evidence required");
            this.taskId=taskId;this.ownerSha256=ownerSha256;this.observationId=observationId;
            this.backgroundGeneration=backgroundGeneration;this.packageName=packageName;this.displayId=displayId;
            taskDeadlineElapsedMillis=deadline;this.observation=observation.clone();ownerEvidence=owner.clone();
            this.currentness=currentness;observationSha256=hash(this.observation);
            // Length-delimited fields prevent ambiguities. The live callback supplies authority;
            // this stable digest only binds the same task/display lease across native rounds.
            StringBuilder lease=new StringBuilder("hepta.mobi047.display-binding.v1\n");
            for(String field:new String[]{taskId,ownerSha256,backgroundGeneration,Integer.toString(displayId)})
                lease.append(field.length()).append(':').append(field).append('\n');
            leaseEvidence=lease.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            displayLeaseSha256=hash(leaseEvidence);
        }
        public byte[] observationEvidence(){return observation.clone();}
        public byte[] taskOwnerEvidence(){return ownerEvidence.clone();}
        public byte[] displayLeaseEvidence(){return leaseEvidence.clone();}
        public void requireCurrent()throws Exception{currentness.requireCurrent();}
        private static String hash(byte[] raw){
            try{StringBuilder out=new StringBuilder(64);
                for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(raw))
                    out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
                return out.toString();
            }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
        }
    }
    final class CurrentFrame {
        public final File image;
        public final String taskId, ownerSha256, observationId, backgroundGeneration,
                packageName, imageSha256;
        public final int width, height, displayId, windowId, rotation;
        public final long capturedElapsedMillis;
        private final byte[] taskOwnerEvidence;
        private final Currentness currentness;
        public CurrentFrame(File image,String taskId,String ownerSha256,String observationId,
                String backgroundGeneration,String packageName,String imageSha256,
                int width,int height,int displayId,int windowId,int rotation,long capturedElapsedMillis,
                byte[] taskOwnerEvidence) {
            this(image,taskId,ownerSha256,observationId,backgroundGeneration,packageName,imageSha256,
                    width,height,displayId,windowId,rotation,capturedElapsedMillis,taskOwnerEvidence,null);
        }
        public CurrentFrame(File image,String taskId,String ownerSha256,String observationId,
                String backgroundGeneration,String packageName,String imageSha256,
                int width,int height,int displayId,int windowId,int rotation,long capturedElapsedMillis,
                byte[] taskOwnerEvidence,Currentness currentness) {
            if(image==null||taskId==null||!taskId.matches("[0-9a-f]{32}")
                    ||ownerSha256==null||!ownerSha256.matches("[0-9a-f]{64}")
                    ||imageSha256==null||!imageSha256.matches("[0-9a-f]{64}")
                    ||observationId==null||observationId.isEmpty()||observationId.length()>128
                    ||backgroundGeneration==null||backgroundGeneration.isEmpty()||backgroundGeneration.length()>128
                    ||packageName==null||packageName.isEmpty()||packageName.length()>256
                    ||width<=0||height<=0||width>8192||height>8192||(long)width*height>24000000L
                    ||displayId<=0||windowId<0||rotation<0||rotation>3||capturedElapsedMillis<=0
                    ||taskOwnerEvidence==null||taskOwnerEvidence.length==0||taskOwnerEvidence.length>1600)
                throw new IllegalArgumentException("a complete original background frame is required");
            this.image=image;this.taskId=taskId;this.ownerSha256=ownerSha256;
            this.observationId=observationId;this.backgroundGeneration=backgroundGeneration;
            this.packageName=packageName;this.imageSha256=imageSha256;this.width=width;this.height=height;
            this.displayId=displayId;this.windowId=windowId;this.rotation=rotation;
            this.capturedElapsedMillis=capturedElapsedMillis;
            this.taskOwnerEvidence=taskOwnerEvidence.clone();
            this.currentness=currentness;
        }
        public byte[] taskOwnerEvidence(){return taskOwnerEvidence.clone();}
        public void requireCurrent() throws Exception {
            if(currentness==null)throw new IllegalStateException("current frame has no live ownership check");
            currentness.requireCurrent();
        }
    }
    /** Reserve one model slot. Loading starts only at an explicit task-bound
     * preparation or at the first legacy bound request. */
    default void beginTask(String taskId) { }
    default void cancelTask() { }
    /** Called on the controller worker before publishing a task terminal. */
    default TaskCleanup endTask() { return TaskCleanup.noWorker(); }
    /** Finish only the captured task; a prior task's receipt cannot describe a new task. */
    default TaskCleanup endTask(String expectedTaskId) {
        TaskCleanup.requireTaskId(expectedTaskId);
        return TaskCleanup.requireTask(expectedTaskId,endTask());
    }
    final class TaskCleanup {
        public final boolean cleanupKnown, processStarted, processExitObserved, receiptValid;
        public final Integer exitCode;
        public final String generation, taskId, receiptSha256;
        public TaskCleanup(boolean cleanupKnown,boolean started,boolean exited,Integer code,
                           String generation,String taskId,boolean receiptValid,String receiptSha256) {
            this.cleanupKnown=cleanupKnown;this.processStarted=started;this.processExitObserved=exited;
            this.exitCode=code;this.generation=generation;this.taskId=taskId;
            this.receiptValid=receiptValid;this.receiptSha256=receiptSha256;
        }
        static TaskCleanup noWorker() { return new TaskCleanup(true,false,false,null,null,null,true,null); }
        static TaskCleanup noWorker(String taskId) {
            requireTaskId(taskId);
            return new TaskCleanup(true,false,false,null,null,taskId,true,null);
        }
        static void requireTaskId(String taskId) {
            if(taskId==null||!taskId.matches("[0-9a-f]{32}"))
                throw new IllegalArgumentException("exact task identity required for model cleanup");
        }
        static TaskCleanup requireTask(String expectedTaskId,TaskCleanup proof) {
            requireTaskId(expectedTaskId);
            if(proof==null)throw new IllegalStateException("model cleanup proof missing");
            if(expectedTaskId.equals(proof.taskId))return proof;
            // Only the legacy empty sentinel is task-neutral. Unknown cleanup or
            // any worker/receipt identity must never be relabelled as this task.
            if(proof.taskId==null&&proof.cleanupKnown&&!proof.processStarted&&!proof.processExitObserved
                    &&proof.exitCode==null&&proof.generation==null&&proof.receiptValid&&proof.receiptSha256==null)
                return noWorker(expectedTaskId);
            throw new IllegalStateException("model cleanup belongs to a different or unbound task");
        }
    }
    interface Handle { void cancel(); }
    interface Callback {
        /** A sealed request may retain its task-owned worker. endTask proves final cleanup. */
        void onSuccess(String rawText, String runId);
        /** CleanupKnown is false when process termination could not be established. */
        void onFailure(String message, boolean cleanupKnown);
    }
    Handle generate(String originalPrompt, String systemPrompt, File currentImage,
                    DecisionGrammar controllerGrammar, int maximumTokens, long timeoutMillis, Callback callback);
    default Handle generateObserved(String originalPrompt,String systemPrompt,CurrentFrame frame,
                    DecisionGrammar controllerGrammar,int maximumTokens,long timeoutMillis,Callback callback) {
        if(frame!=null)throw new IllegalArgumentException("this inference adapter does not accept images");
        return generate(originalPrompt,systemPrompt,null,controllerGrammar,maximumTokens,timeoutMillis,callback);
    }
    default Handle generateBound(String originalPrompt,String systemPrompt,CurrentObservation observation,
                    DecisionGrammar controllerGrammar,int maximumTokens,long timeoutMillis,Callback callback){
        throw new IllegalArgumentException("this adapter does not consume a bound text observation");
    }
}
