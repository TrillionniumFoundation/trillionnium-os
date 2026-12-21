package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Complete selected-display AX window set. One focused top application window
 * is selected, while every lower same-App window remains in the freshness seal.
 * Foreign overlays and input-method windows are refused, never dropped. */
final class GeneralAppWindowSet {
    final int selectedId,task,display;final String sha256,canonical;final JSONArray rows;
    private GeneralAppWindowSet(int id,int task,int display,JSONArray rows)throws Exception{
        selectedId=id;this.task=task;this.display=display;this.rows=rows;canonical=rows.toString();
        sha256=GeneralAppContract.sha(canonical.getBytes(StandardCharsets.UTF_8));
    }
    static GeneralAppWindowSet checked(JSONArray raw,int display,String pkg)throws Exception{
        GeneralAppContract.need(raw!=null&&raw.length()>0&&raw.length()<=8&&display>1&&pkg!=null,"GENERAL_APP_WINDOW_SET_UNSUPPORTED");
        List<JSONObject> values=new ArrayList<>();Set<Integer> ids=new HashSet<>();int task=-1,focused=0,active=0;JSONObject selected=null;
        for(int i=0;i<raw.length();i++){
            JSONObject row=raw.getJSONObject(i);int id=row.getInt("id"),t=row.getInt("task");
            GeneralAppContract.need(id>=0&&ids.add(id)&&row.getInt("display")==display&&t>0&&row.getInt("type")==1
                    &&pkg.equals(row.getString("package"))&&row.getBoolean("root_refreshed")&&row.getInt("root_window")==id,
                    "GENERAL_APP_WINDOW_OWNER_OR_TYPE");
            if(task<0)task=t;GeneralAppContract.need(task==t,"GENERAL_APP_WINDOW_TASK_SET_CHANGED");
            if(row.getBoolean("focused")){focused++;selected=row;}if(row.getBoolean("active"))active++;
            values.add(new JSONObject(row.toString()));
        }
        GeneralAppContract.need(focused==1&&active<=1,"GENERAL_APP_FOCUSED_WINDOW_AMBIGUOUS");
        int layer=selected.getInt("layer");for(JSONObject row:values)if(row.getInt("id")!=selected.getInt("id"))
            GeneralAppContract.need(row.getInt("layer")<layer&&!row.getBoolean("focused")&&!row.getBoolean("active"),"GENERAL_APP_LOWER_WINDOW_NOT_PASSIVE");
        Collections.sort(values,Comparator.comparingInt((JSONObject x)->x.optInt("layer")).reversed().thenComparingInt(x->x.optInt("id")));
        JSONArray rows=new JSONArray();for(JSONObject row:values)rows.put(row);
        return new GeneralAppWindowSet(selected.getInt("id"),task,display,rows);
    }
    boolean contains(int id){for(int i=0;i<rows.length();i++)if(rows.optJSONObject(i)!=null&&rows.optJSONObject(i).optInt("id",-1)==id)return true;return false;}
}
