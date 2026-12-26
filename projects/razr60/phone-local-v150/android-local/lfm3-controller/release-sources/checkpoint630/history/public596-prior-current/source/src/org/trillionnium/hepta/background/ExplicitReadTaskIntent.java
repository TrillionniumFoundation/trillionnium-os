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
    public final String owner,ownerSha256,kind,literal,sha256;
    private ExplicitReadTaskIntent(String owner,String kind,String literal){
        this.owner=owner;ownerSha256=ProfileIdentity.sha(owner.getBytes(StandardCharsets.UTF_8));
        this.kind=kind;this.literal=literal;
        sha256=ProfileIdentity.sha(SCHEMA+"\n"+ownerSha256+"\n"+kind+"\n"+literal.length()+":"+literal);
    }
    public static ExplicitReadTaskIntent parse(String owner){
        if(owner==null||owner.isEmpty()||owner.getBytes(StandardCharsets.UTF_8).length>1600||owner.indexOf('\0')>=0)
            throw new IllegalArgumentException("请填写明确的浏览或搜索指令，例如：浏览“下载”文件夹。");
        String[] parsed=chineseOwner(owner);String verb,literal;
        if(parsed!=null){verb=parsed[0];literal=parsed[1];
            if(!(verb.equals("搜索")||verb.equals("查找"))&&!("文件夹".equals(parsed[2])||"目录".equals(parsed[2])))
                throw new IllegalArgumentException("浏览任务需明确指定文件夹或目录；此入口不打开文件内容。");
        }
        else{parsed=englishOwner(owner);if(parsed==null)throw new IllegalArgumentException("此入口目前接受浏览“目录名”或搜索“关键词”的只读任务。");verb=parsed[0].toLowerCase(Locale.ROOT);literal=parsed[1];}
        if(literal.trim().isEmpty()||!literal.equals(literal.trim())||literal.codePointCount(0,literal.length())>80||sensitive(literal))
            throw new IllegalArgumentException("只读任务的目录或关键词不能为空，且不能指向提交、发送或删除操作。");
        for(int n=0;n<literal.length();n++){char c=literal.charAt(n);if(Character.isISOControl(c)||Character.isSurrogate(c)&&
                (!Character.isHighSurrogate(c)||n+1>=literal.length()||!Character.isLowSurrogate(literal.charAt(++n))))
            throw new IllegalArgumentException("任务文字包含不完整字符。");}
        return new ExplicitReadTaskIntent(owner,verb.equals("搜索")||verb.equals("查找")||verb.equals("search for")?"search":"browse",literal);
    }

    private static int readSpaceEnd(String text,int at){
        while(at<text.length()){
            char c=text.charAt(at);
            if(c!=' '&&c!='\t'&&c!='\n'&&c!='\r'&&c!='\f'&&c!=11)break;
            at++;
        }
        return at;
    }
    private static int readTokenEnd(String text,int at,String... words){
        for(String word:words)if(text.startsWith(word,at))return at+word.length();
        return -1;
    }
    private static int readLiteralEnd(String text,int at,String closers){
        int count=0;
        while(at<text.length()&&closers.indexOf(text.charAt(at))<0){
            char c=text.charAt(at);if(c=='\r'||c=='\n')return -1;
            at+=Character.charCount(text.codePointAt(at));if(++count>80)return -1;
        }
        return count>0&&at<text.length()?at:-1;
    }
    /** Same complete original grammar, including mixed quote pairs and the
     * original ASCII regex whitespace. Literal payload bytes are untouched. */
    private static String[] chineseOwner(String text){
        int at=readSpaceEnd(text,0);
        if(at<text.length()&&text.charAt(at)=='请')at++;
        int header=readTokenEnd(text,at,"在所选工作资料应用中","在所选工作资料App中","在所选工作资料APP中",
                "在所选应用中","在所选App中","在所选APP中");
        if(header>=0)at=header;
        int verbEnd=readTokenEnd(text,at,"浏览","打开","查看","搜索","查找");
        if(verbEnd<0)return null;
        String verb=text.substring(at,verbEnd);at=readSpaceEnd(text,verbEnd);
        if(at==text.length()||"“\"「『".indexOf(text.charAt(at))<0)return null;
        int literalStart=at+1,literalEnd=readLiteralEnd(text,literalStart,"”\"」』");
        if(literalEnd<0)return null;
        String literal=text.substring(literalStart,literalEnd);
        at=readSpaceEnd(text,literalEnd+1);
        int suffix=readTokenEnd(text,at,"文件夹","目录","文件","资料");
        String kind=suffix<0?null:text.substring(at,suffix);
        if(suffix>=0)at=suffix;
        if(at<text.length()&&"。.!".indexOf(text.charAt(at))>=0)at++;
        return readSpaceEnd(text,at)==text.length()?new String[]{verb,literal,kind}:null;
    }
    private static boolean asciiReadWord(String text,int at,String word){
        if(at+word.length()>text.length())return false;
        for(int i=0;i<word.length();i++){
            char c=text.charAt(at+i);if(c>='A'&&c<='Z')c=(char)(c+('a'-'A'));
            if(c!=word.charAt(i))return false;
        }
        return true;
    }
    private static String[] englishOwner(String text){
        int at=readSpaceEnd(text,0),verbEnd=-1;
        for(String word:new String[]{"browse folder","open folder","search for"})
            if(asciiReadWord(text,at,word)){verbEnd=at+word.length();break;}
        if(verbEnd<0)return null;
        String verb=text.substring(at,verbEnd);at=readSpaceEnd(text,verbEnd);
        if(at==text.length()||text.charAt(at)!='"')return null;
        int literalStart=at+1,literalEnd=readLiteralEnd(text,literalStart,"\"");
        if(literalEnd<0)return null;
        String literal=text.substring(literalStart,literalEnd);at=literalEnd+1;
        if(at<text.length()&&text.charAt(at)=='.')at++;
        return readSpaceEnd(text,at)==text.length()?new String[]{verb,literal,null}:null;
    }

    /** Additional General-only syntax after the original selected installation is
     * resolved. The explicit-agent parser above and all action policy are unchanged. */
    public static ExplicitReadTaskIntent parseSelected(String owner,GeneralAppTarget selected){
        if(selected==null||selected.installation==null||selected.installation.profile.userId!=10)
            throw new IllegalArgumentException("READ_SELECTED_TARGET_REQUIRED");
        try{return parse(owner);}catch(IllegalArgumentException outsideOriginalGrammar){/* Bounded extension below. */}
        if(owner==null||owner.isEmpty()||owner.getBytes(StandardCharsets.UTF_8).length>1600||owner.indexOf('\0')>=0
                ||owner.indexOf('\n')>=0||owner.indexOf('\r')>=0)
            throw new IllegalArgumentException("READ_SELECTED_OWNER_INVALID");
        String names="(?:"+Pattern.quote(selected.label)+"|"+Pattern.quote(selected.installation.packageName)+")";
        Matcher prefix=Pattern.compile("[ \\t]*(?:请)?(?:帮我)?(?:使用|在|用)[ \\t]{0,8}"+names
                +"(?:APP|App|app|应用)?(?:中|里|上)?[ \\t]{0,8}(.+?)[ \\t]*").matcher(owner);
        if(!prefix.matches())throw new IllegalArgumentException("READ_SELECTED_APP_PREFIX_MISMATCH");
        String no="不(?:播放|收藏|分享|下载|关注|订阅|购买|下单|支付)";
        String restriction="(?:只|仅)(?:查看|浏览)(?:搜索)?结果(?:[，,][ \\t]*"+no+"(?:[、，,][ \\t]*"+no+"){0,8})?";
        Matcher body=Pattern.compile("((?:浏览|打开|查看|搜索|查找)[ \\t]{0,8}[“\\\"「『][^”\\\"」』\\r\\n]{1,80}[”\\\"」』][ \\t]{0,8}(?:文件夹|目录|文件|资料)?"
                +"|(?:搜索|查找)[ \\t]{0,8}[\\p{L}\\p{N}_+\\-]{1,80})(?:[，,][ \\t]*("+restriction+"))?[。.!]?")
                .matcher(prefix.group(1));
        if(!body.matches())throw new IllegalArgumentException("READ_SELECTED_ACTION_UNSUPPORTED");
        String action=body.group(1);
        Matcher bare=Pattern.compile("(?:搜索|查找)[ \\t]{0,8}([\\p{L}\\p{N}_+\\-]{1,80})").matcher(action);
        if(bare.matches()){
            String literal=bare.group(1);
            if(literal.matches(".*(?:然后|之后|同时|并|再|且|播放|收藏|分享|下载|关注|订阅).*"))
                throw new IllegalArgumentException("READ_SELECTED_UNQUOTED_AMBIGUOUS");
            action="搜索“"+literal+"”";
        }
        ExplicitReadTaskIntent parsed=parse(action);
        if(body.group(2)!=null&&!"search".equals(parsed.kind))
            throw new IllegalArgumentException("READ_SELECTED_RESTRICTION_KIND");
        // Hash the complete immutable owner, including App prefix and restrictions.
        return new ExplicitReadTaskIntent(owner,parsed.kind,parsed.literal);
    }
    public static String normalized(String text){return text==null?"":text.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    public boolean exactLiteral(String text){return normalized(literal).equals(normalized(text));}
    public static boolean sensitive(String text){String n=normalized(text);return n.matches(".*(?:付款|支付|下单|购买|转账|发送|删除|清空|格式化|卸载|分享|上传|授权|同意|确认订单|pay(?:ment)?|purchase|buy now|checkout|transfer|send|delete|erase|format|uninstall|share|upload|grant|allow).* ".trim());}
    public static boolean searchLabel(String text){String n=normalized(text);return n.equals("搜索")||n.equals("搜索文件")||n.equals("查找")||n.equals("搜索文件和文件夹")||n.equals("search")||n.equals("search files")||n.equals("search files and folders");}
    public static boolean backLabel(String text){String n=normalized(text);return n.equals("返回")||n.equals("向上导航")||n.equals("返回上一级")||n.equals("back")||n.equals("navigate up")||n.equals("up");}
}
