package org.trillionnium.hepta.local;

import android.content.Context;
import android.system.Os;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.json.JSONObject;
import org.trillionnium.hepta.background.ExplicitProfileChoice;
import org.trillionnium.hepta.background.ExplicitProfileTarget;
import org.trillionnium.hepta.background.ExplicitReadOnlyContract;

/** Separate ordinary preference. It cannot be loaded by the legacy automatic-target resolver. */
final class ExplicitProfilePreferences {
    private static final String FILE="explicit-profile-choice.v2.json",SCHEMA="hepta.explicit-profile-preference.v2";
    static final class Selection {
        final ExplicitProfileChoice choice;final ExplicitProfileTarget target;
        Selection(ExplicitProfileChoice choice,ExplicitProfileTarget target){choice.requireTarget(target);this.choice=choice;this.target=target;}
        JSONObject json()throws Exception{return new JSONObject().put("schema",SCHEMA).put("capability",ExplicitProfileTarget.CAPABILITY)
                .put("choice_wire",choice.wire()).put("target_wire",target.wire()).put("target_sha256",target.sha256);}
    }
    static Selection load(Context context)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);File f=new File(root.path,FILE);
        if(!MobiMindPrivateFiles.exists(f))return null;
        JSONObject j=ExplicitReadOnlyContract.object(MobiMindPrivateFiles.read(f,32768,true).bytes);
        ExplicitReadOnlyContract.keys(j,"schema","capability","choice_wire","target_wire","target_sha256");
        if(!SCHEMA.equals(j.getString("schema"))||!ExplicitProfileTarget.CAPABILITY.equals(j.getString("capability")))throw new IllegalStateException("应用选择格式不一致");
        Selection value=new Selection(ExplicitProfileChoice.fromWire(j.getString("choice_wire")),ExplicitProfileTarget.fromWire(j.getString("target_wire")));
        if(!value.target.sha256.equals(j.getString("target_sha256")))throw new IllegalStateException("应用身份摘要不一致");return value;
    }
    static void save(Context context,Selection selected)throws Exception{
        QualificationScopeConfig.FilesRoot root=new QualificationScopeConfig.FilesRoot(context);File file=new File(root.path,FILE);
        File temporary=new File(root.path,FILE+"."+UUID.randomUUID().toString()+".pending");
        MobiMindPrivateFiles.writeNew(temporary,selected.json().toString().getBytes(StandardCharsets.UTF_8));root.unchanged(context);
        Os.rename(temporary.getPath(),file.getPath());MobiMindPrivateFiles.syncDirectory(root.path);
    }
    static void requireSaved(Context context,Selection selected)throws Exception{
        Selection actual=load(context);if(actual==null||!actual.choice.wire().equals(selected.choice.wire())||!actual.target.same(selected.target))
            throw new IllegalStateException("所选应用已变化，请重新选择");
    }
}
