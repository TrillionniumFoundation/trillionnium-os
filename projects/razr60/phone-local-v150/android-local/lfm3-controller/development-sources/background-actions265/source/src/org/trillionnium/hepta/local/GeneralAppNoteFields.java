package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Literal note fields from the original owner instruction only.
 * Quoted fields may contain newlines. Unquoted fields occupy a labelled line,
 * or a single terminal body clause after an explicit field boundary. An
 * unlabelled continuation is ambiguous and is not silently truncated.
 * No screen text, model output, normalization or default value enters here. */
final class GeneralAppNoteFields {
    private static final String NAMES="标题|正文|内容|title|body";
    private static final Pattern QUOTED=Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])("+NAMES+")[ \\t]*(?:(?:设置为|设为|改为|为|是|[:：=])[ \\t]*)?"
                    +"(?:“([^”]{1,2048})”|\"([^\"]{1,2048})\")");
    private static final Pattern LINE=Pattern.compile(
            "(?im)^[ \\t]*("+NAMES+")[ \\t]*[:：=][ \\t]*([^\\r\\n]*)$");
    private static final Pattern TERMINAL_BODY=Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(正文|内容|body)[ \\t]*(?:设置为|设为|改为|为|是|[:：=])[ \\t]*([^\\r\\n]*)\\z");
    private static final Pattern OTHER_FIELD=Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(?:"+NAMES+")[ \\t]*(?:[:：=]|设置为|设为|改为|为|是)");
    private static final Pattern NEXT_FIELD=Pattern.compile(
            "(?i)^[ \\t]*(?:"+NAMES+")[ \\t]*(?:[:：=]|(?:设置为|设为|改为|为|是)?[ \\t]*[“\"]).*");
    private static final Pattern NEXT_INSTRUCTION=Pattern.compile(
            "(?i)^[ \\t]*(?:(?:请|please)[ \\t]*)?(?:保存|返回|重新打开|再次打开|再重新打开|核对|保留其他|不要|不得|不发送|不分享"
                    +"|save\\b|return\\b|reopen\\b|verify\\b|keep\\b|do not\\b).*");

    static final class Fields {
        final String title,body,command;
        final boolean ambiguous;
        Fields(String title,String body,String command,boolean ambiguous){
            this.title=title;this.body=body;this.command=command;this.ambiguous=ambiguous;
        }
    }
    private static final class Field {
        final String name,value;final int start,end,valueStart;final boolean plain;
        Field(String name,String value,int start,int end,int valueStart,boolean plain){
            this.name=name;this.value=value;this.start=start;this.end=end;this.valueStart=valueStart;this.plain=plain;
        }
    }
    private GeneralAppNoteFields(){}

    static Fields parse(String owner){
        if(owner==null)return new Fields(null,null,"",false);
        List<Field> lines=new ArrayList<>(),all=new ArrayList<>();
        Matcher line=LINE.matcher(owner);
        while(line.find()){
            String value=line.group(2);boolean plain=!value.startsWith("“")&&!value.startsWith("\"");
            Field field=new Field(line.group(1),value,line.start(1),line.end(),line.start(2),plain);lines.add(field);
            if(plain){
                boolean valid=literal(value)&&!OTHER_FIELD.matcher(value).find()&&clearLineBoundary(owner,line.end());
                all.add(new Field(field.name,valid?value:null,field.start,field.end,field.valueStart,true));
            }
        }
        Matcher quote=QUOTED.matcher(owner);
        while(quote.find()){
            boolean inPlainValue=false;
            for(Field field:lines)if(field.plain&&quote.start()>=field.valueStart&&quote.start()<field.end){inPlainValue=true;break;}
            if(inPlainValue)continue;
            String value=quote.group(2)==null?quote.group(3):quote.group(2);
            all.add(new Field(quote.group(1),literal(value)?value:null,quote.start(1),quote.end(),quote.start(1),false));
        }
        for(Field field:lines)if(!field.plain){
            boolean matched=false,insideValue=false;
            for(Field parsed:all)if(!parsed.plain){
                if(parsed.start==field.start)matched=true;
                else if(field.start>parsed.start&&field.start<parsed.end)insideValue=true;
            }
            if(!matched&&!insideValue)all.add(new Field(field.name,null,field.start,field.end,field.valueStart,false));
        }
        // Preserve the existing generic Notes command, for example
        // "新建一条备忘录，内容是明天带上资料。". Accept only a terminal
        // single clause; later sentences or fields remain ambiguous. Never
        // turn the body itself into write authority or trim its punctuation.
        Matcher terminal=TERMINAL_BODY.matcher(owner);
        while(terminal.find()){
            boolean covered=false;
            for(Field field:all)if(terminal.start(1)>=field.start&&terminal.start(1)<field.end){covered=true;break;}
            String value=terminal.group(2);
            if(covered||!fieldBoundary(owner,terminal.start(1))||!literal(value)
                    ||OTHER_FIELD.matcher(value).find()||!singleTerminalClause(value))continue;
            Field field=new Field(terminal.group(1),value,terminal.start(1),terminal.end(),terminal.start(2),true);
            lines.add(field);all.add(field);
        }
        String title=null,body=null;int titles=0,bodies=0;boolean ambiguous=false;
        for(Field field:all){
            // A labelled line inside a quoted multiline payload is literal data.
            boolean insideValue=false;
            for(Field outer:all)if(!outer.plain&&outer!=field&&field.start>outer.start&&field.start<outer.end){insideValue=true;break;}
            if(insideValue)continue;
            if(field.value==null)ambiguous=true;
            if("标题".equals(field.name)||"title".equalsIgnoreCase(field.name)){titles++;title=field.value;}
            else{bodies++;body=field.value;}
        }
        // A labelled value outside the accepted quoted/whole-line forms is
        // ambiguous data, not command text containing a write verb.
        Matcher marker=OTHER_FIELD.matcher(owner);
        while(marker.find()){
            boolean covered=false;
            for(Field field:all)if(marker.start()>=field.start&&marker.end()<=field.end){covered=true;break;}
            if(!covered)ambiguous=true;
        }
        ambiguous|=titles>1||bodies>1;
        return new Fields(titles==1?title:null,bodies==1?body:null,
                commandText(owner,lines,all),ambiguous);
    }
    /** Project the command without treating quoted data or unquoted labelled
     * field values as authority to write. This never replaces the original
     * OWNER or changes the literal payload. An unclosed quotation or ambiguous
     * explicit field grants no write intent. */
    private static String commandText(String owner,List<Field> lines,List<Field> all){
        StringBuilder masked=new StringBuilder(owner);
        for(Field line:lines)if(line.plain){
            boolean nested=false;
            for(Field outer:all)if(!outer.plain&&line.start>outer.start&&line.start<outer.end){nested=true;break;}
            if(!nested)for(int i=line.valueStart;i<line.end;i++)masked.setCharAt(i,' ');
        }
        Matcher unsupported=OTHER_FIELD.matcher(owner);
        while(unsupported.find()){
            boolean covered=false;
            for(Field field:all)if(unsupported.start()>=field.start&&unsupported.end()<=field.end){covered=true;break;}
            if(!covered){
                int end=unsupported.end();
                while(end<owner.length()&&"\r\n。！？!?;；".indexOf(owner.charAt(end))<0)end++;
                for(int i=unsupported.end();i<end;i++)masked.setCharAt(i,' ');
            }
        }
        char close=0;
        for(int i=0;i<masked.length();i++){
            char c=masked.charAt(i);
            if(close==0){
                boolean apostrophe=c=='\''&&i>0&&i+1<masked.length()
                        &&Character.isLetter(masked.charAt(i-1))&&Character.isLetter(masked.charAt(i+1));
                if(!apostrophe&&(c=='“'||c=='‘'||c=='"'||c=='\''||c=='「'||c=='『')){
                    close=c=='“'?'”':c=='‘'?'’':c=='「'?'」':c=='『'?'』':c;masked.setCharAt(i,' ');
                }
            }else{masked.setCharAt(i,' ');if(c==close)close=0;}
        }
        return close==0?masked.toString():"";
    }
    static boolean writeForbidden(Fields fields){
        if(fields==null)return false;
        String s=fields.command;
        return s.matches("(?is).*(?:(?:不要|不得|禁止|不能|不允许|不可|无需|无须|勿|别|不(?!但|仅))[^\\r\\n。！？!?;；,，]{0,40}?(?:新建|创建|新增|添加|写入|写|填写|编辑|修改|更改|保存|记录)"
                +"|(?:只|仅|只需|仅需)\\s*(?:查看|看|浏览|读取|阅读|查询|查阅)|只读|read[- ]?only|view only|browse only|draft only"
                +"|(?:do[ \\t]+not|don['’]t|must[ \\t]+not|mustn['’]t|never|cannot|can['’]t|avoid)\\b[^\\r\\n.!?;,]{0,64}?\\b(?:create|add|write|edit|modify|change|save)\\b"
                +"|only[ \\t]+(?:read|view|browse)\\b"
                +"|no\\s+(?:writing|editing|changes|new\\s+(?:note|memo))).*");
    }
    static boolean writeRequested(Fields fields){
        if(fields==null||fields.ambiguous||writeForbidden(fields))return false;
        String s=fields.command;
        if(s.matches("(?is).*(?:如何|怎样|怎么|\\bhow[ \\t]+to\\b).*"))return false;
        return s.matches("(?is).*(?:(?:新建|创建|新增|添加|保存|写(?:入|下)?)[ \\t]*(?:一[ \\t]*)?(?:条|个|则|篇|份)?[ \\t]*(?:测试)?(?:笔记|备忘录)(?![ \\t]*(?:的|了|过))"
                +"|(?:记下|记录一下)[^\\r\\n。！？!?;；]{0,32}?(?:笔记|备忘录)"
                +"|\\b(?:create|write|add|save)[ \\t]+(?:(?:a|one|new|test)[ \\t]+){0,3}(?:note|memo)s?\\b).*");
    }
    private static boolean literal(String value){
        if(value==null||value.isEmpty()||value.trim().isEmpty()||value.length()>2048
                ||value.getBytes(StandardCharsets.UTF_8).length>4096)return false;
        for(int i=0;i<value.length();i++)if(Character.isISOControl(value.charAt(i))&&value.charAt(i)!='\n'&&value.charAt(i)!='\t'&&value.charAt(i)!='\r')return false;
        return true;
    }
    private static boolean fieldBoundary(String owner,int start){
        int p=start;while(p>0&&(owner.charAt(p-1)==' '||owner.charAt(p-1)=='\t'))p--;
        return p==0||"\r\n，,；;。！？!?".indexOf(owner.charAt(p-1))>=0;
    }
    private static boolean singleTerminalClause(String value){
        int end=value.length();while(end>0&&(value.charAt(end-1)==' '||value.charAt(end-1)=='\t'))end--;
        for(int i=0;i<end;i++){
            char c=value.charAt(i);
            if("“”‘’\"'「」『』".indexOf(c)>=0||"，,；;".indexOf(c)>=0)return false;
            if("。！？.!?".indexOf(c)>=0&&i!=end-1)return false;
        }
        return end>0;
    }
    private static boolean clearLineBoundary(String owner,int end){
        int p=end;
        while(p<owner.length()){
            if(owner.charAt(p)=='\r')p++;
            if(p<owner.length()&&owner.charAt(p)=='\n')p++;
            if(p==owner.length())return true;
            int q=p;while(q<owner.length()&&owner.charAt(q)!='\r'&&owner.charAt(q)!='\n')q++;
            String next=owner.substring(p,q);
            if(!next.trim().isEmpty())return NEXT_FIELD.matcher(next).matches()||NEXT_INSTRUCTION.matcher(next).matches();
            p=q;
        }
        return true;
    }
}
