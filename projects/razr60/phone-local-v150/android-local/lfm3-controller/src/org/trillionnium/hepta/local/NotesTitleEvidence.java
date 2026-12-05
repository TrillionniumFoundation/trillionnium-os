package org.trillionnium.hepta.local;

import java.util.LinkedHashMap;
import java.util.Map;
import org.trillionnium.hepta.background.FixedIntentTarget;
import org.trillionnium.hepta.background.FixedIntentTools;

/** Exact title evidence for the installed Moto Notes editor and saved list.
 * The original body provider must succeed first. These checks add no action,
 * do not normalize either value, and never infer persistence from an input API.
 */
public final class NotesTitleEvidence {
    public static final String SCHEMA="hepta.notes-title-evidence.v1";
    private static final String P=NotesCompletionEvidence.NOTES;
    private NotesTitleEvidence() {}

    public static final class Result {
        public final boolean available,matched;
        public final String nodeId,actionLabel,titleSha256,observedTitleSha256,sourcePath,missing,scope;
        private Result(boolean available,boolean matched,String node,String label,String expected,
                       String actual,String path,String missing,String scope) {
            this.available=available;this.matched=matched;nodeId=node;actionLabel=label;titleSha256=expected;
            observedTitleSha256=actual;sourcePath=path;this.missing=missing;this.scope=scope;
        }
        public Map<String,Object> evidence() {
            Map<String,Object> out=new LinkedHashMap<String,Object>();
            out.put("schema",SCHEMA);out.put("available",available);out.put("matched",matched);
            out.put("node_id",nodeId);out.put("expected_title_sha256",titleSha256);
            out.put("observed_title_sha256",observedTitleSha256);out.put("source_path",sourcePath);
            out.put("missing",missing);out.put("scope",scope);
            out.put("persistent_storage_bytes_verified",false);out.put("grants_tool_authority",false);
            return out;
        }
    }

    public static Result editor(NotesCompletionEvidence.Frame frame,String body,String title,
                                NotesCompletionEvidence.Installed installed) {
        final String scope="same_complete_note_editor_title_and_body";
        if(!validTitle(title))return absent("exact_bounded_owner_title_required",title,scope);
        if(!knownInstalled(installed))return absent("observed_single_notes_apk_required",title,scope);
        NotesCompletionEvidence.BodyEvidence bodyProof=NotesCompletionEvidence.editor(frame,body,installed);
        if(!bodyProof.matched)return absent("same_editor_complete_body_required",title,scope);
        NotesCompletionEvidence.Node header=null,context=null;int headers=0,contexts=0;
        for(NotesCompletionEvidence.Node node:frame.nodes) {
            if(!P.equals(node.packageName))continue;
            if((P+":id/title").equals(node.viewId)){header=node;headers++;}
            if("NoteEditor".equals(node.text)&&"android.webkit.WebView".equals(node.className)){
                context=node;contexts++;
            }
        }
        if(headers!=1||contexts!=1||header==null||context==null)
            return absent("unique_observed_notes_title_and_webview_required",title,scope);
        if(!header.enabled||header.password||header.editable||!header.clickable
                ||!"android.widget.TextView".equals(header.className)||!bounds(header)
                ||!path(header.nativeTreePath)||!sha(header.observedAppTreeSignature)
                ||!context.enabled||context.password||!bounds(context)||!path(context.nativeTreePath)
                ||!sha(context.observedAppTreeSignature)||header.bottom>context.top
                ||header.left<context.left||header.right>context.right)
            return absent("observed_title_toolbar_context_required",title,scope);
        for(NotesCompletionEvidence.Node other:frame.nodes)
            if(other!=header&&header.nativeTreePath.equals(other.nativeTreePath))
                return absent("unique_observed_title_tree_position_required",title,scope);
        boolean exact=title.equals(header.text);
        return new Result(true,exact,header.id,ObservedTargetLabels.project(header.label),hash(title),
                hash(header.text),header.nativeTreePath,exact?null:"current_editor_title_differs",scope);
    }

    public static Result list(NotesCompletionEvidence.Frame frame,String body,String title,
                              NotesCompletionEvidence.Installed installed) {
        final String scope="same_complete_saved_note_title_and_summary_sources";
        if(!validTitle(title))return absent("exact_bounded_owner_title_required",title,scope);
        if(!knownInstalled(installed)||!NotesCompletionEvidence.domain(frame,installed))
            return absent("same_observed_notes_installed_profile_required",title,scope);
        NotesCompletionEvidence.ListEvidence bodyProof=NotesCompletionEvidence.namedList(frame,body,title,installed).list;
        if(!bodyProof.matched)return absent(bodyProof.missing,title,scope);
        NotesCompletionEvidence.Node item=null;
        for(NotesCompletionEvidence.Node node:frame.nodes)
            if(bodyProof.item.nodeId.equals(node.id))item=node;
        if(item==null)return absent("same_body_list_item_missing",title,scope);
        ObservedChildText.Source titleSource=boundListTitleSource(item,bodyProof.sourcePath);
        if(titleSource==null)
            return absent("one_distinct_title_text_source_on_same_item_required",title,scope);
        boolean exact=hash(title).equals(titleSource.textSha256);
        return new Result(true,exact,item.id,bodyProof.item.label,hash(title),titleSource.textSha256,
                titleSource.descendantPath,exact?null:"saved_list_title_differs",scope);
    }

    /** Caller has validated the complete summary/child binding on this item. */
    static ObservedChildText.Source boundListTitleSource(NotesCompletionEvidence.Node item,String summaryPath){
        ObservedChildText.Source title=null;int count=0;
        for(ObservedChildText.Source source:item.childText.sources)
            if((P+":id/note_title").equals(source.viewId)){title=source;count++;}
        return count==1&&title!=null&&"text".equals(title.property)
                &&!title.descendantPath.equals(summaryPath)?title:null;
    }

    static boolean knownInstalled(NotesCompletionEvidence.Installed installed) {
        if(installed==null||!P.equals(installed.packageName)||installed.apkHashes==null
                ||installed.apkHashes.size()!=1
                ||!NotesCompletionEvidence.OBSERVED_BASE_APK_SHA256.equals(installed.apkHashes.get("base")))return false;
        if(installed.profileTarget==null)return installed.uid>=10000&&installed.uid<90000;
        try {
            org.trillionnium.hepta.background.ProfileNotesTarget.requireTarget(installed.profileTarget);
            return installed.uid==installed.profileTarget.fullUid&&P.equals(installed.profileTarget.packageName);
        } catch(RuntimeException invalid){return false;}
    }
    static boolean validTitle(String title) {
        if(title==null||title.length()>NotesOwnerIntent.MAX_TITLE_UTF16)return false;
        try{FixedIntentTools.forAction("notes.create").validatePayload(title);return true;}
        catch(IllegalArgumentException invalid){return false;}
    }
    private static boolean bounds(NotesCompletionEvidence.Node n) {
        return n.left>=0&&n.top>=0&&n.right>n.left&&n.bottom>n.top;
    }
    private static boolean path(String value) {
        return value!=null&&value.matches("0(?:/(?:0|[1-9][0-9]{0,5})){0,127}");
    }
    private static boolean sha(String value) {return value!=null&&value.matches("[0-9a-f]{64}");}
    private static String hash(String value) {return FixedIntentTarget.payloadSha256(value);}
    private static Result absent(String why,String title,String scope) {
        return new Result(false,false,null,null,validTitle(title)?hash(title):null,null,null,why,scope);
    }
}
