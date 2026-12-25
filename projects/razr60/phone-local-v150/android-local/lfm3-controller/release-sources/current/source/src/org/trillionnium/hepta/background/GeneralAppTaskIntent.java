package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;

/** Original user instruction for the selected-App agent. Screen content never
 * changes this record or supplies a new user instruction. */
public final class GeneralAppTaskIntent {
    public static final String SCHEMA="hepta.general-app-intent.v1";
    public static final String BUDGET_SCHEMA="hepta.general-app-intent.v2";
    public static final String CAPABILITY="selected_owned_app_agent.v1";
    public final String owner,ownerSha256,sha256;
    public final GeneralAppBudget budget;
    public final boolean explicitBudget;
    private GeneralAppTaskIntent(String owner,GeneralAppBudget selected){
        this.owner=owner;ownerSha256=ProfileIdentity.sha(owner.getBytes(StandardCharsets.UTF_8));
        explicitBudget=selected!=null;budget=selected==null?GeneralAppBudget.STANDARD:selected;
        sha256=ProfileIdentity.sha(explicitBudget?BUDGET_SCHEMA+"\n"+ownerSha256+"\n"+budget.sha256:SCHEMA+"\n"+ownerSha256);
    }
    public static GeneralAppTaskIntent parse(String owner){return parseInternal(owner,null);}
    public static GeneralAppTaskIntent parse(String owner,GeneralAppBudget budget){
        if(budget==null)throw new IllegalArgumentException("本次任务时限缺失。");
        return parseInternal(owner,budget);
    }
    private static GeneralAppTaskIntent parseInternal(String owner,GeneralAppBudget budget){
        if(owner==null||owner.trim().isEmpty()||owner.getBytes(StandardCharsets.UTF_8).length>4096)
            throw new IllegalArgumentException("请填写本次所选应用要完成的任务（最多 4096 UTF-8 字节）。");
        for(int n=0;n<owner.length();n++){
            char c=owner.charAt(n);
            if(Character.isISOControl(c)&&c!='\n'&&c!='\r'&&c!='\t'||Character.isSurrogate(c)&&
                    (!Character.isHighSurrogate(c)||n+1>=owner.length()||!Character.isLowSurrogate(owner.charAt(++n))))
                throw new IllegalArgumentException("任务包含不完整或不支持的字符。");
        }
        return new GeneralAppTaskIntent(owner,budget);
    }
    public static String normalized(String text){return ExplicitReadTaskIntent.normalized(text);}
    public static boolean backLabel(String text){return ExplicitReadTaskIntent.backLabel(text);}
}
