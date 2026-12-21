package org.trillionnium.hepta.background;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** User-authored, deliberately bounded first task domain. Package installation
 * facts and protocol5 lifecycle receipts do not supply this instruction. */
public final class ExplicitReadTaskIntent {
    public static final String SCHEMA="hepta.explicit-read-task-intent.v1";
    public static final String CAPABILITY="selected_app_read_navigation.v1";
    private static final Pattern OWNER=Pattern.compile("\\s*(?:请)?(?:在所选(?:工作资料)?(?:应用|App|APP)中)?(浏览|打开|查看|搜索|查找)\\s*[“\"「『]([^”\"」』\\r\\n]{1,80})[”\"」』]\\s*(文件夹|目录|文件|资料)?[。.!]?\\s*");
    private static final Pattern ENGLISH=Pattern.compile("\\s*(browse folder|open folder|search for)\\s*\"([^\"\\r\\n]{1,80})\"[.]?\\s*",Pattern.CASE_INSENSITIVE);
    public final String owner,ownerSha256,kind,literal,sha256;
    private ExplicitReadTaskIntent(String owner,String kind,String literal){
        this.owner=owner;ownerSha256=ProfileIdentity.sha(owner.getBytes(StandardCharsets.UTF_8));
        this.kind=kind;this.literal=literal;
        sha256=ProfileIdentity.sha(SCHEMA+"\n"+ownerSha256+"\n"+kind+"\n"+literal.length()+":"+literal);
    }
    public static ExplicitReadTaskIntent parse(String owner){
        if(owner==null||owner.isEmpty()||owner.getBytes(StandardCharsets.UTF_8).length>1600||owner.indexOf('\0')>=0)
            throw new IllegalArgumentException("请填写明确的浏览或搜索指令，例如：浏览“下载”文件夹。");
        Matcher m=OWNER.matcher(owner);String verb,literal;
        if(m.matches()){verb=m.group(1);literal=m.group(2);
            if(!(verb.equals("搜索")||verb.equals("查找"))&&!("文件夹".equals(m.group(3))||"目录".equals(m.group(3))))
                throw new IllegalArgumentException("浏览任务需明确指定文件夹或目录；此入口不打开文件内容。");
        }
        else{m=ENGLISH.matcher(owner);if(!m.matches())throw new IllegalArgumentException("此入口目前接受浏览“目录名”或搜索“关键词”的只读任务。");verb=m.group(1).toLowerCase(Locale.ROOT);literal=m.group(2);}
        if(literal.trim().isEmpty()||!literal.equals(literal.trim())||literal.codePointCount(0,literal.length())>80||sensitive(literal))
            throw new IllegalArgumentException("只读任务的目录或关键词不能为空，且不能指向提交、发送或删除操作。");
        for(int n=0;n<literal.length();n++){char c=literal.charAt(n);if(Character.isISOControl(c)||Character.isSurrogate(c)&&
                (!Character.isHighSurrogate(c)||n+1>=literal.length()||!Character.isLowSurrogate(literal.charAt(++n))))
            throw new IllegalArgumentException("任务文字包含不完整字符。");}
        return new ExplicitReadTaskIntent(owner,verb.equals("搜索")||verb.equals("查找")||verb.equals("search for")?"search":"browse",literal);
    }
    public static String normalized(String text){return text==null?"":text.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    public boolean exactLiteral(String text){return normalized(literal).equals(normalized(text));}
    public static boolean sensitive(String text){String n=normalized(text);return n.matches(".*(?:付款|支付|下单|购买|转账|发送|删除|清空|格式化|卸载|分享|上传|授权|同意|确认订单|pay(?:ment)?|purchase|buy now|checkout|transfer|send|delete|erase|format|uninstall|share|upload|grant|allow).* ".trim());}
    public static boolean searchLabel(String text){String n=normalized(text);return n.equals("搜索")||n.equals("搜索文件")||n.equals("查找")||n.equals("搜索文件和文件夹")||n.equals("search")||n.equals("search files")||n.equals("search files and folders");}
    public static boolean backLabel(String text){String n=normalized(text);return n.equals("返回")||n.equals("向上导航")||n.equals("返回上一级")||n.equals("back")||n.equals("navigate up")||n.equals("up");}
}
