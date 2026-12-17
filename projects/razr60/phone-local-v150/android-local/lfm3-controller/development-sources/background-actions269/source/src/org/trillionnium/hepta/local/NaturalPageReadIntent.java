package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Recognizes one current-page field request from immutable OWNER only.
 * It only supplies a smaller tool ceiling. App selection, live background
 * ownership and ObservedPageFacts still supply their existing checks; this
 * class supplies no navigation, field value or business completion claim. */
final class NaturalPageReadIntent {
    static final Set<String> TOOL_CEILING=Collections.unmodifiableSet(new TreeSet<String>(
            Arrays.asList("find_app","open","wait","done")));
    private static final String SPACE="[ ]*";
    private static final String POLITE="(?:(?:请帮我|帮我|请)"+SPACE+")?";
    // The leading app clause does not choose or discover an application.
    // Automatic selection still matches the owner's visibly saved vocabulary;
    // manual selection still owns its original explicit package binding.
    private static final String APP_NAME="[\\p{L}\\p{N}_. -]{1,64}?";
    private static final String APP_SUFFIX="(?:APP|App|app|应用)?";
    private static final String APP="(?:(?:在|用|使用)(?<locatedApp>"+APP_NAME+")"+APP_SUFFIX
            +"(?:里|中|上)"+SPACE+"[，,：:]?"+SPACE
            +"|打开(?<openedApp>"+APP_NAME+")"+APP_SUFFIX+"(?:[，,；;。]"+SPACE+"|后[，, ]*)"
            +"(?:然后|再|并)?"+SPACE+")?";
    private static final String READ="(?:读取|读出|读一下|读一读|查看|看看|告诉我)";
    private static final Pattern REQUEST=Pattern.compile("\\A"+POLITE+APP+"(?:只|仅)?"+READ+SPACE
            +"当前(?:页面|界面|屏幕)(?:上)?(?:"
            +"(?:(?:已经|已)?显示的|的)(?<field>[\\p{L}\\p{N}_ -]{1,32})"
            +"|(?<snippet>一(?:段|项|条)(?:已经|已)?显示的文字))"+SPACE
            +"(?<limits>(?:[。；;，,][^\\r\\n]{1,400})?)[。.!！?？]?"+SPACE+"\\z");
    private static final Pattern ADDITIONAL_OR_NEGATED=Pattern.compile(
            "然后|随后|接着|同时|顺便|另外|还要|并|再|和|及|与|或者|或|不|禁止|不得"
            +"|打开|启动|关闭|退出|点击|滑动|滚动|输入|提交|发送|购买|下单|结算|支付|付款|转账"
            +"|删除|清空|修改|添加|创建|新建|写入|保存|提醒|拨打|授权|登录|确认"
            +"|所有|全部|整个|整页|全文|摘要|总结|概括"
            +"|\\b(?:then|and|or|not|click|tap|swipe|type|submit|send|pay|purchase|order|delete|transfer|"
            +"launch|open|create|write|save|checkout)\\b",Pattern.CASE_INSENSITIVE);
    private static final Pattern APP_CONTROL=Pattern.compile(
            "然后|随后|接着|同时|顺便|另外|还要|并|再|和|及|与|或者|或|不要|禁止|不得"
            +"|打开|点击|输入|提交|下单|转账|删除|当前页面|当前屏幕|当前界面"
            +"|读取|读出|读一下|读一读|查看|看看|告诉我");

    private NaturalPageReadIntent(){}

    static boolean matches(String owner){
        if(owner==null||owner.length()>1600||owner.indexOf('\0')>=0
                ||owner.indexOf('\r')>=0||owner.indexOf('\n')>=0)return false;
        Matcher request=REQUEST.matcher(owner);
        if(!request.matches())return false;
        for(String name:new String[]{"locatedApp","openedApp"}){
            String app=request.group(name);
            if(app!=null&&APP_CONTROL.matcher(app).find())return false;
        }
        String field=request.group("field");
        if(field!=null){
            field=field.trim();
            if(field.isEmpty()||"的".equals(field)||ADDITIONAL_OR_NEGATED.matcher(field).find())return false;
            // The existing result protocol returns one complete retained field,
            // not all page text or a generated summary of an arbitrary page.
            if((field.contains("文字")||field.contains("内容"))
                    &&!field.matches("一(?:段|项|条)文字"))return false;
        }
        return TaskAuthorization.pageReadRestrictionsOnly(request.group("limits"));
    }
}
