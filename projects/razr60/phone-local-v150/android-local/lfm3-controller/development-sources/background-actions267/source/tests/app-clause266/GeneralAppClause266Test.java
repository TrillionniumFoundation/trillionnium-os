package org.trillionnium.hepta.local;

import org.json.JSONArray;
import org.json.JSONObject;

/** Exercises the production parser and full-catalogue projection, with no Android
 * calls or model/phone substitutes. Original Offer authority code is unchanged. */
public final class GeneralAppClause266Test {
    private static int assertions;
    private static final JSONArray cases=new JSONArray();
    private static void require(boolean condition,String message){
        assertions++;if(!condition)throw new AssertionError(message);
    }
    private static void match(String name,String owner,String label,boolean expected)throws Exception{
        require(GeneralAppAutoSelection.namesAtStart(owner,label)==expected,name);
        cases.put(new JSONObject().put("name",name).put("passed",true));
    }
    private static JSONObject row(String id,String label,String pkg)throws Exception{
        return new JSONObject().put("candidate_id",id).put("label",label).put("package",pkg);
    }
    private static void catalogue(String name,String owner,JSONArray catalogue,String scope,String... ids)throws Exception{
        String original=owner;
        GeneralAppAutoSelection.PromptCatalogue actual=new GeneralAppAutoSelection.PromptCatalogue(owner,catalogue.toString());
        require(scope.equals(actual.scope),name+" scope");
        require(actual.totalCount==catalogue.length(),name+" complete catalogue count");
        require(actual.candidateIds.size()==ids.length,name+" candidate count");
        JSONArray shown=new JSONArray(actual.json);
        require(shown.length()==ids.length,name+" JSON count");
        for(int i=0;i<ids.length;i++){
            require(ids[i].equals(actual.candidateIds.get(i)),name+" exact candidate order "+i);
            require(ids[i].equals(shown.getJSONObject(i).getString("candidate_id")),name+" JSON candidate "+i);
        }
        require(owner.equals(original),name+" original owner untouched");
        cases.put(new JSONObject().put("name",name).put("passed",true));
    }
    public static void main(String[] args)throws Exception{
        String actualFailure="计算器：计算137×29，并读出结果";
        if(args.length==1&&"baseline".equals(args[0])){
            match("installed265_bare_exact_clause_rejected",actualFailure,"计算器",false);
            match("installed265_verb_clause_supported","用计算器计算137×29，并读出结果","计算器",true);
            JSONArray c=new JSONArray().put(row("a000","计算器","example.calculator"))
                    .put(row("a001","备忘录","example.notes"));
            catalogue("installed265_bare_clause_did_not_narrow",actualFailure,c,"complete_catalogue","a000","a001");
            System.out.println(new JSONObject().put("status","PASSED").put("baseline_bug_reproduced",true)
                    .put("cases",cases).put("case_count",cases.length()).put("assertions",assertions).toString());
            return;
        }
        match("actual265_failure_now_matches",actualFailure,"计算器",true);
        match("ascii_colon","计算器:计算137×29","计算器",true);
        match("capital_APP_suffix","计算器APP：计算","计算器",true);
        match("title_App_suffix","计算器App：计算","计算器",true);
        match("lower_app_suffix","计算器app：计算","计算器",true);
        match("Chinese_app_suffix","计算器应用：计算","计算器",true);
        match("eight_horizontal_spaces","计算器 \t \t \t \t：计算","计算器",true);
        match("nine_horizontal_spaces_rejected","计算器         ：计算","计算器",false);
        match("package_exact_clause","com.example.calculator: calculate","com.example.calculator",true);
        match("regex_label_literal","A+B (Work)：open","A+B (Work)",true);
        match("supplementary_label_literal","笔记\uD83D\uDCDD：写下内容","笔记\uD83D\uDCDD",true);
        match("legacy_use","用计算器计算137×29，并读出结果","计算器",true);
        match("legacy_in","在计算器中计算137×29","计算器",true);
        match("legacy_use_full","使用计算器计算137×29","计算器",true);
        match("legacy_open","请帮我打开计算器，计算137×29","计算器",true);
        match("no_bare_implicit_match","计算器计算137×29","计算器",false);
        match("different_label_prefix","计算器专业版：计算","计算器",false);
        match("package_prefix_not_equal","com.example.calculator.pro: calculate","com.example.calculator",false);
        match("metadata_regex_not_executed","AAAB (Work)：open","A+B (Work)",false);
        match("mid_sentence_label_not_selector","请写下计算器：计算137×29","计算器",false);
        match("notes_body_not_selector","备忘录：写下“计算器：计算137×29”","计算器",false);
        match("leading_space_not_silently_trimmed"," 计算器：计算","计算器",false);
        match("leading_newline_not_silently_trimmed","\n计算器：计算","计算器",false);
        match("embedded_newline_not_separator","计算器\n：计算","计算器",false);
        match("unicode_normalization_not_invented","ＡＢＣ：查询","ABC",false);
        match("null_owner",null,"计算器",false);
        match("null_label",actualFailure,null,false);
        match("empty_label",actualFailure,"",false);
        JSONArray normal=new JSONArray().put(row("a000","计算器","example.calculator"))
                .put(row("a001","备忘录","example.notes")).put(row("a002","浏览器","example.browser"));
        catalogue("bare_clause_narrows_from_complete_catalogue",actualFailure,normal,"explicit_app_prefix","a000");
        catalogue("legacy_clause_preserved","用计算器计算137×29",normal,"explicit_app_prefix","a000");
        catalogue("notes_payload_does_not_override_named_app","备忘录：写下“计算器：计算137×29”",normal,"explicit_app_prefix","a001");
        catalogue("unnamed_goal_keeps_all_candidates","计算137×29，并读出结果",normal,"complete_catalogue","a000","a001","a002");
        JSONArray duplicate=new JSONArray().put(row("a000","计算器","example.calc.one"))
                .put(row("a001","计算器","example.calc.two")).put(row("a002","备忘录","example.notes"));
        catalogue("duplicate_labels_remain_ambiguous",actualFailure,duplicate,"explicit_app_prefix","a000","a001");
        catalogue("exact_package_can_disambiguate_duplicate_labels","example.calc.two: 计算137×29",duplicate,"explicit_app_prefix","a001");
        JSONArray components=new JSONArray().put(row("a000","计算器","example.calc"))
                .put(row("a001","计算器","example.calc"));
        catalogue("same_package_multiple_components_not_first_match",actualFailure,components,"explicit_app_prefix","a000","a001");
        System.out.println(new JSONObject().put("status","PASSED").put("cases",cases)
                .put("case_count",cases.length()).put("assertions",assertions)
                .put("production_parser",true).put("phone_operations",0).toString());
    }
}
