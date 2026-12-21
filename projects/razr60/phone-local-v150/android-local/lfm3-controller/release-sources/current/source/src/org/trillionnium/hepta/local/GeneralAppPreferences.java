package org.trillionnium.hepta.local;

import android.content.Context;
import android.system.Os;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppTarget;
import org.trillionnium.hepta.background.GeneralAppContract;
import org.trillionnium.hepta.background.ProfileInstallation;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.ExplicitProfileChoice;
import org.trillionnium.hepta.background.ExplicitProfileTarget;

/** Exact owner-selected installation; no fuzzy package resolution or personal
 * profile fallback. Catalogue entries alone grant no model/action authority. */
final class GeneralAppPreferences {
    private static final String FILE="general-app-choice.v1.json",SCHEMA="hepta.general-app-preference.v1";
    static boolean automatic(Context context){
        return context.getSharedPreferences("general-app-ui-v1",Context.MODE_PRIVATE).getBoolean("automatic_target",true);
    }
    static void automatic(Context context,boolean enabled){
        if(!context.getSharedPreferences("general-app-ui-v1",Context.MODE_PRIVATE).edit()
                .putBoolean("automatic_target",enabled).commit())
            throw new IllegalStateException("应用选择方式未能保存，请重试。");
    }
    static void requireMode(Context context,boolean expected){
        if(automatic(context)!=expected)throw new IllegalStateException("应用选择方式已变化，本次任务未继续。");
    }
    static final class Selection {
        final GeneralAppTarget choice;final ProfileInstallation target;
        Selection(GeneralAppTarget choice){if(choice==null)throw new IllegalArgumentException("selection missing");this.choice=choice;target=choice.installation;}
        String label(){return choice.label+" · 工作资料 "+target.profile.userId+" · "+target.packageName;}
        JSONObject json()throws Exception{return new JSONObject().put("schema",SCHEMA).put("selection_wire",choice.wire()).put("target_sha256",target.sha256);}
    }
    static final class Candidate {
        final ProfileTarget known;final ExplicitProfileChoice additional;
        Candidate(ProfileTarget known,ExplicitProfileChoice additional){this.known=known;this.additional=additional;}
        String label(){return (known==null?additional.label:known.appLabel())+" · 工作资料 10 · "+(known==null?additional.packageName:known.packageName);}
        Selection resolve(Context context)throws Exception{
            if(known!=null){ProfileCatalogueClient.requireCurrent(context,known);return new Selection(GeneralAppTarget.known(known));}
            return new Selection(GeneralAppTarget.additional(additional,ExplicitProfileCatalogueClient.resolve(context,additional)));
        }
    }
    static List<Candidate> catalogue(Context context)throws Exception{
        List<Candidate> rows=new ArrayList<>();
        for(ProfileTarget p:ProfileCatalogueClient.load(context))if(p.profile.userId==10)rows.add(new Candidate(p,null));
        for(ExplicitProfileChoice c:ExplicitProfileCatalogueClient.load(context))rows.add(new Candidate(null,c));
        return Collections.unmodifiableList(rows);
    }
    static void requireCurrent(Context context,Selection selected)throws Exception{
        requireSaved(context,selected);
        if(selected.choice.known())ProfileCatalogueClient.requireCurrent(context,(ProfileTarget)selected.target);
        else ExplicitProfileCatalogueClient.requireCurrent(context,selected.choice.additionalChoice,(ExplicitProfileTarget)selected.target);
        requireSaved(context,selected);
    }
    static Selection load(Context context)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);File f=new File(root.path,FILE);
        if(!MobiMindPrivateFiles.exists(f))return null;
        JSONObject j=GeneralAppContract.object(MobiMindPrivateFiles.read(f,49152,true).bytes);
        GeneralAppContract.keys(j,"schema","selection_wire","target_sha256");
        if(!SCHEMA.equals(j.getString("schema")))throw new IllegalStateException("通用应用选择格式不一致");
        Selection value=new Selection(GeneralAppTarget.fromWire(j.getString("selection_wire")));
        if(!value.target.sha256.equals(j.getString("target_sha256")))throw new IllegalStateException("所选应用身份摘要不一致");return value;
    }
    static void save(Context context,Selection selected)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);File destination=new File(root.path,FILE);
        File temporary=new File(root.path,FILE+"."+UUID.randomUUID()+".pending");
        MobiMindPrivateFiles.writeNew(temporary,selected.json().toString().getBytes(StandardCharsets.UTF_8));root.unchanged(context);
        Os.rename(temporary.getPath(),destination.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
    }
    static void requireSaved(Context context,Selection selected)throws Exception{
        Selection saved=load(context);
        if(selected==null||saved==null||!saved.choice.wire().equals(selected.choice.wire())||!saved.target.same(selected.target))
            throw new IllegalStateException("所选应用已变化，请重新选择应用后开始。");
    }
}
