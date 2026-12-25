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
 * No screen text, model output or body normalization enters here. A missing
 * title may use the explicitly recorded prefix of a completely recognized
 * immutable new-note OWNER; the body is never rewritten. */
final class GeneralAppNoteFields {
    private static final String NAMES="标题|正文|内容|title|body";
    private static final Pattern QUOTED=Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])("+NAMES+")[ \\t]*(?:(?:设置为|设为|改为|为|是|[:：=])[ \\t]*)?"
                    +"(?:“([^”]{1,2048})”|\"([^\"]{1,2048})\")");
    // An unquoted title ends only at an explicit delimiter immediately
    // followed by a quoted body field. The original substrings stay literal.
    private static final Pattern INLINE_TITLE=Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(标题|title)[ \\t]*(?:设置为|设为|改为|为|是|[:：=])[ \\t]*"
                    +"([^\\r\\n，,；;“”‘’\"'「」『』]{1,2048})"
                    +"(?=[，,；;][ \\t]*(?:正文|内容|body)[ \\t]*(?:(?:设置为|设为|改为|为|是|[:：=])[ \\t]*)?[“\"])");
    private static final Pattern LINE=Pattern.compile(
            "(?im)^[ \\t]*("+NAMES+")[ \\t]*[:：=][ \\t]*([^\\r\\n]*)$");
    private static final Pattern OTHER_FIELD=Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(?:"+NAMES+")[ \\t]*(?:[:：=]|设置为|设为|改为|为|是)");
    private static final Pattern NEXT_FIELD=Pattern.compile(
            "(?i)^[ \\t]*(?:"+NAMES+")[ \\t]*(?:[:：=]|(?:设置为|设为|改为|为|是)?[ \\t]*[“\"]).*");
    private static final Pattern NEXT_INSTRUCTION=Pattern.compile(
            "(?i)^[ \\t]*(?:(?:请|please)[ \\t]*)?(?:保存|返回|重新打开|再次打开|再重新打开|核对|保留其他|不要|不得|不发送|不分享"
                    +"|save\\b|return\\b|reopen\\b|verify\\b|keep\\b|do not\\b).*");

    // A final standalone restriction on records that already exist is a
    // different scope from this Run's explicit new-note creation. Match only
    // this closed form; mixed objects, later clauses and conditional scope
    // keep the original global write prohibition below.
    // Closed NotallyX owner App clauses only. Do not obtain write authority
    // from an arbitrary catalogue label, screen text or a model proposal.
    private static final String NOTALLY_NAME="(?i:NotallyX|Notally|com\\.philkes\\.notallyx)";
    private static final Pattern NOTALLY_APP_PREFIX=Pattern.compile(
            "\\A(?:"+NOTALLY_NAME+"(?:APP|App|app|应用)?[ \\t]{0,8}[：:][ \\t]{0,8}"
                    +"|(?:请)?(?:帮我)?(?:在|用|使用|打开)[ \\t]{0,8}"+NOTALLY_NAME
                    +"(?:APP|App|app|应用)?[ \\t]{0,8}(?:(?:里|中|上)[ \\t]{0,8})?(?:[，,:：][ \\t]{0,8})?)");

    // A complete recognized navigation clause is not an instruction to edit
    // existing records. This view is used only by the Notally new-note scope
    // check; the original owner and its final existing-record restriction stay.
    private static final Pattern NOTALLY_REOPEN_NAVIGATION=Pattern.compile(
            "(?<=[。;；\\r\\n])保存后离开编辑页，[ \\t]*再从笔记列表重新打开，[ \\t]*逐字核对标题和正文[。;；][ \\t\\r\\n]*\\z");
    private static final String NOTALLY_INLINE_SAVE_TAIL="请保存这条新笔记，不改动旧笔记。";
    // These are complete original-user forms, not model-output grammars.
    // Delimiters, title/body spans, and all text outside those spans are exact.
    private static final Pattern NOTALLY_INLINE_NEW=Pattern.compile(
            "\\A帮我记一条[ \\t]{1,8}"+NOTALLY_NAME+"[ \\t]{1,8}备忘录[：:]标题[：:]"
                    +"([^\\r\\n；;“”\"'「」『』]{1,120})[；;]内容[：:]([^\\r\\n]{0,2047}。)"
                    +NOTALLY_INLINE_SAVE_TAIL+"[ \\t\\r\\n]*\\z");
    private static final Pattern NOTALLY_NAMED_NEW=Pattern.compile(
            "\\A在[ \\t]{1,8}"+NOTALLY_NAME+"[ \\t]{1,8}新建笔记，名称用“([^”]{1,2048})”，"
                    +"正文逐字填写“([^”]{1,2048})”。完成后从列表重开确认。[ \\t\\r\\n]*\\z");

    private static final Pattern OTHER_NOTE_EFFECT=Pattern.compile(
            "(?i)(?:已有|现有|原有|其他|其它|旧(?:的)?(?:笔记|备忘录)|修改|更改|编辑|重命名|改名|覆盖|替换"
                    +"|删除|移除|清空|清除|发送|发给|转发|分享|上传|发布|同步|支付|付款|购买|下单|转账"
                    +"|登录|注册|授权|同意|允许|安装|卸载"
                    +"|\\b(?:existing|previous|other|old|modify|edit|change|rename|overwrite|replace|delete|remove|erase|clear"
                    +"|send|share|upload|publish|sync|pay|purchase|buy|transfer|login|register|authorize|grant|install|uninstall)\\b)");

    private static final Pattern UNCLEAR_CREATION_SCOPE=Pattern.compile(
            "(?is)(?:如何|怎样|怎么|\\bhow[ \\t]+to\\b|如果|假如|除非|只有|仅当|否则|除了|除外|例外|包括|包含|算作|视为|当作"
                    +"|没有|并未|尚未|未曾|已经|已完成|例如|比如|举例|示例|例子|假设|取消|暂缓|稍后|等待|等我|待我"
                    +"|(?:确认|同意|批准|授权)(?:以)?后|[?？]"
                    +"|\\b(?:if|unless|until|after|before|when|once|example|already|previously|cancel|later|wait|without)\\b)");

    static final class Fields {
        final String title,body,command;
        final boolean ambiguous;
        private final boolean closedNotallyCreation;
        final NotesOwnerIntent.Result naturalOwner;
        final int titleSourceStartUtf16,titleSourceEndUtf16;
        Fields(String title,String body,String command,boolean ambiguous){this(title,body,command,ambiguous,false);}
        private Fields(String title,String body,String command,boolean ambiguous,boolean closedNotallyCreation){
            this(title,body,command,ambiguous,closedNotallyCreation,null,-1,-1);
        }
        private Fields(String title,String body,String command,boolean ambiguous,boolean closedNotallyCreation,
                       NotesOwnerIntent.Result naturalOwner,int titleStart,int titleEnd){
            this.title=title;this.body=body;this.command=command;this.ambiguous=ambiguous;
            this.closedNotallyCreation=closedNotallyCreation;this.naturalOwner=naturalOwner;
            titleSourceStartUtf16=titleStart;titleSourceEndUtf16=titleEnd;
        }
        /** Data provenance only; no tool, task or currentness authority is created. */
        java.util.Map<String,Object> sourceEvidence(String owner){
            if(naturalOwner==null)return null;
            naturalOwner.maskedOwnerForAuthority(owner); // Validates the exact parser-owned original.
            java.util.Map<String,Object> out=new java.util.LinkedHashMap<String,Object>();
            out.put("schema","hepta.general-note-owner-fields.v1");
            out.put("owner_sha256",org.trillionnium.hepta.background.GeneralAppContract.sha(owner.getBytes(StandardCharsets.UTF_8)));
            out.put("parser_schema",NotesOwnerIntent.SCHEMA);out.put("recognition",naturalOwner.recognition);
            out.put("source","immutable_owner");
            out.put("body_source_start_utf16",naturalOwner.bodyStartUtf16);out.put("body_source_end_utf16",naturalOwner.bodyEndUtf16);
            out.put("body_sha256",org.trillionnium.hepta.background.GeneralAppContract.sha(body.getBytes(StandardCharsets.UTF_8)));
            out.put("title_source","body_prefix");out.put("title_defaulted",true);out.put("title_rule",TITLE_PREFIX_RULE);
            out.put("title_source_start_utf16",titleSourceStartUtf16);out.put("title_source_end_utf16",titleSourceEndUtf16);
            out.put("title_sha256",org.trillionnium.hepta.background.GeneralAppContract.sha(title.getBytes(StandardCharsets.UTF_8)));
            out.put("owner_rewritten",false);out.put("body_rewritten",false);
            out.put("time_interpreted_as_reminder",false);out.put("grants_authority",false);
            return out;
        }
    }
    private static final class Field {
        final String name,value;final int start,end,valueStart;final boolean plain;
        Field(String name,String value,int start,int end,int valueStart,boolean plain){
            this.name=name;this.value=value;this.start=start;this.end=end;this.valueStart=valueStart;this.plain=plain;
        }
    }
    private GeneralAppNoteFields(){}


    /** Preserve the exact substrings of a fully matched original-user form.
     * The flag is constructed here only; neither a model response nor a screen
     * can supply it. Unknown/mixed/conditional suffixes cannot match these forms. */
    private static Fields closedNotallyFields(String owner){
        Matcher match=NOTALLY_INLINE_NEW.matcher(owner);boolean inline=match.matches();
        if(!inline){match=NOTALLY_NAMED_NEW.matcher(owner);if(!match.matches())return null;}
        String title=match.group(1),body=match.group(2);
        boolean valid=literal(title)&&literal(body)&&title.codePointCount(0,title.length())<=120;
        if(inline)valid&=!OTHER_FIELD.matcher(title).find()&&!OTHER_FIELD.matcher(body).find()
                &&owner.indexOf(NOTALLY_INLINE_SAVE_TAIL)==match.end(2)
                &&body.indexOf('“')<0&&body.indexOf('”')<0&&body.indexOf('"')<0&&body.indexOf('\'')<0
                &&body.indexOf('「')<0&&body.indexOf('」')<0&&body.indexOf('『')<0&&body.indexOf('』')<0;
        StringBuilder command=new StringBuilder(owner);
        for(int group=1;group<=2;group++){
            for(int i=match.start(group);i<match.end(group);i++)command.setCharAt(i,' ');
            if(!inline){command.setCharAt(match.start(group)-1,' ');command.setCharAt(match.end(group),' ');}
        }
        return new Fields(valid?title:null,valid?body:null,command.toString(),!valid,valid);
    }

    static Fields parse(String owner){
        if(owner==null)return new Fields(null,null,"",false);
        NotesOwnerIntent.Result completeSave=NotesOwnerIntent.parseGeneralSaveTitleBody(owner);
        if(completeSave!=null&&(completeSave.supported
                ||!NotesOwnerIntent.requiresGeneralNotallyTarget(owner)
                ||!"no_complete_explicit_save_title_body_reopen_request".equals(completeSave.reason))){
            if(!completeSave.supported)return new Fields(null,null,owner,true);
            return new Fields(completeSave.title,completeSave.body,
                    completeSave.maskedOwnerForAuthority(owner),false,true);
        }
        if(NotesOwnerIntent.requiresGeneralNotallyTarget(owner)){
            NotesOwnerIntent.Result named=NotesOwnerIntent.parseForGeneralApp(owner);
            if(!named.supported||!NotesOwnerIntent.GENERAL_NOTALLY_FORM.equals(named.recognition))
                return new Fields(null,null,owner,true);
            // Literal field extraction is not a target selection. The real
            // selected installation is checked before a General resource starts.
            return new Fields(named.title,named.body,named.maskedOwnerForAuthority(owner),false,true);
        }
        Fields closed=closedNotallyFields(owner);if(closed!=null)return closed;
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
        boolean inlineTitle=false;
        Matcher inline=INLINE_TITLE.matcher(owner);
        while(inline.find()){
            boolean covered=false;
            for(Field field:all)if(inline.start(1)>=field.start&&inline.start(1)<field.end){covered=true;break;}
            if(covered||!fieldBoundary(owner,inline.start(1)))continue;
            String value=inline.group(2);
            boolean valid=literal(value)&&singleTerminalClause(value)&&value.codePointCount(0,value.length())<=120
                    &&!OTHER_FIELD.matcher(value).find();
            Field field=new Field(inline.group(1),valid?value:null,inline.start(1),inline.end(2),inline.start(2),true);
            lines.add(field);all.add(field);inlineTitle=true;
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
        Field terminal=terminalBody(owner);
        if(terminal!=null){
            boolean covered=false;
            for(Field field:all)if(terminal.start>=field.start&&terminal.start<field.end){covered=true;break;}
            String value=terminal.value;
            if(!covered&&fieldBoundary(owner,terminal.start)&&literal(value)
                    &&!OTHER_FIELD.matcher(value).find()&&singleTerminalClause(value)){
                lines.add(terminal);all.add(terminal);
            }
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
        String command=commandText(owner,lines,all);
        if(inlineTitle&&!inlineNewCreation(command))ambiguous=true;
        Fields explicit=new Fields(titles==1?title:null,bodies==1?body:null,command,ambiguous);
        return naturalBodyFields(owner,explicit,titles);
    }

    static final String TITLE_PREFIX_RULE="body_prefix_to_first_separator_max24_scalars.v1";
    static final int TITLE_PREFIX_SCALARS=24;
    private static final String TITLE_SEPARATORS="，,。.!！?？;；\r\n";

    /** Reuse only complete, unqualified body-only creation forms. Explicit
     * title fields win. App-qualified/managed-profile contracts keep their
     * separate original target selection and are not widened by this bridge. */
    private static Fields naturalBodyFields(String owner,Fields explicit,int titles){
        if(titles!=0||explicit.title!=null)return explicit;
        NotesOwnerIntent.Result natural=NotesOwnerIntent.parse(owner);
        if(!natural.supported||!natural.saveAndReopenRequested||natural.draftOnly
                ||natural.title!=null||natural.requiredManagedProfile10||!unqualifiedBodyForm(natural.recognition)
                ||natural.bodyStartUtf16<0||natural.bodyEndUtf16>owner.length()
                ||!natural.body.equals(owner.substring(natural.bodyStartUtf16,natural.bodyEndUtf16)))return explicit;
        String title=bodyPrefixTitle(natural.body);
        if(!literal(title)||!literal(natural.body))return explicit;
        return new Fields(title,natural.body,explicit.command,false,false,natural,
                natural.bodyStartUtf16,natural.bodyStartUtf16+title.length());
    }
    private static boolean unqualifiedBodyForm(String form){
        return "natural_note_comma_prefix.v1".equals(form)||"natural_note_direct_prefix.v1".equals(form)
                ||"natural_new_note_direct_body.v1".equals(form)||"natural_note_prefix.v1".equals(form)
                ||"natural_note_destination.v1".equals(form)||"natural_note_suffix.v1".equals(form)
                ||"natural_new_note_body.v1".equals(form)||"natural_note_save_list_reopen.v2".equals(form)
                ||"quoted_note_prefix.v1".equals(form)||"quoted_new_note.v1".equals(form)
                ||"quoted_note_destination.v1".equals(form)||"quoted_note_suffix.v1".equals(form);
    }
    static String bodyPrefixTitle(String body){
        if(body==null)return null;
        int end=0,count=0;
        while(end<body.length()&&count<TITLE_PREFIX_SCALARS){
            int scalar=body.codePointAt(end);
            if(TITLE_SEPARATORS.indexOf(scalar)>=0)break;
            end+=Character.charCount(scalar);count++;
        }
        return body.substring(0,end); // Exact prefix; no trim, punctuation removal or body rewrite.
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
    /** Read the already data-masked command before its final existing-note
     * restriction. This temporary view never replaces OWNER, command or fields.
     * The original unprefixed/Moto contract stays unchanged. A new NotallyX
     * spelling must still be an immediate explicit creation without additional
     * record mutation or consequential effects. Actual installation and newly
     * created blank-editor/accepted-input/reopen bindings remain mandatory. */
    private static boolean creationBeforeExistingRestriction(String command){
        if(explicitNewNote(command))return true;
        Matcher prefix=NOTALLY_APP_PREFIX.matcher(command);
        if(!prefix.find())return false;
        String creation=command.substring(prefix.end());
        return notallyCreateStart(creation)&&explicitNewNote(creation)
                &&!OTHER_NOTE_EFFECT.matcher(NOTALLY_REOPEN_NAVIGATION.matcher(creation).replaceAll(" ")).find();
    }
    /** Preserve the original command and its existing-record restriction.
     * This temporary projection only answers whether ALL note writes are
     * forbidden. Actual actions still require the existing installation,
     * owned graph/node and Run-created blank-editor bindings. */
    private static String globalWriteCommand(Fields fields){
        String command=fields.command;
        if(fields.ambiguous||UNCLEAR_CREATION_SCOPE.matcher(command).find())return command;
        int existing=existingNotesTail(command);
        // A private, complete original-owner match already established one
        // explicit new-note request and its exact literal spans. Its recognized
        // reopen navigation is not an instruction to edit existing records.
        // Only the complete final existing-note restriction is scoped here;
        // the original owner, command and all action gates remain unchanged.
        if(existing<0||(!fields.closedNotallyCreation
                &&!creationBeforeExistingRestriction(command.substring(0,existing))))return command;
        StringBuilder global=new StringBuilder(command);
        for(int i=existing;i<command.length();i++)global.setCharAt(i,' ');
        return global.toString();
    }
    /** New inline spelling does not expand the existing write scope. Payload
     * masking has already removed both literal values from this command view. */
    private static boolean inlineNewCreation(String command){
        if(UNCLEAR_CREATION_SCOPE.matcher(command).find())return false;
        String scope=globalWriteCommand(new Fields(null,null,command,false));
        Matcher prefix=NOTALLY_APP_PREFIX.matcher(scope);
        String creation=prefix.find()?scope.substring(prefix.end()):scope;
        return explicitNewNote(creation)
                &&!OTHER_NOTE_EFFECT.matcher(NOTALLY_REOPEN_NAVIGATION.matcher(creation).replaceAll(" ")).find();
    }
    // The removed patterns used only ASCII case folding and [ \t] spaces.
    // These scanners keep UTF-16 offsets into the unchanged owner/command.
    private static int horizontalEnd(String text,int at){
        while(at<text.length()&&(text.charAt(at)==' '||text.charAt(at)=='\t'))at++;
        return at;
    }
    private static boolean asciiWord(char c){
        return c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='_';
    }
    private static int tokenEnd(String text,int at,String... tokens){
        for(String token:tokens){
            if(at<0||at+token.length()>text.length())continue;
            boolean same=true;
            for(int i=0;i<token.length();i++){
                char a=text.charAt(at+i),b=token.charAt(i);
                if(a>='A'&&a<='Z')a=(char)(a+('a'-'A'));
                if(b>='A'&&b<='Z')b=(char)(b+('a'-'A'));
                if(a!=b){same=false;break;}
            }
            if(same)return at+token.length();
        }
        return -1;
    }
    private static Field terminalBody(String owner){
        int line=Math.max(owner.lastIndexOf('\r'),owner.lastIndexOf('\n'))+1;
        for(int at=line;at<owner.length();at++){
            if(at>0&&asciiWord(owner.charAt(at-1)))continue;
            int nameEnd=tokenEnd(owner,at,"正文","内容","body");
            if(nameEnd<0)continue;
            int separator=tokenEnd(owner,horizontalEnd(owner,nameEnd),"设置为","设为","改为","为","是",":","：","=");
            if(separator<0)continue;
            int valueStart=horizontalEnd(owner,separator);
            return new Field(owner.substring(at,nameEnd),owner.substring(valueStart),
                    at,owner.length(),valueStart,true);
        }
        return null;
    }
    private static int chineseCreationVerbEnd(String text,int at){
        int end=tokenEnd(text,at,"请");
        if(end>=0)at=horizontalEnd(text,end);
        end=tokenEnd(text,at,"帮我");
        if(end>=0)at=horizontalEnd(text,end);
        return tokenEnd(text,at,"新建","创建","新增","添加");
    }
    private static int englishCreationVerbEnd(String text,int at){
        int end=tokenEnd(text,at,"please");
        if(end>=0){
            int space=horizontalEnd(text,end);if(space==end)return -1;at=space;
        }
        end=tokenEnd(text,at,"create","add");
        if(end<0)return -1;
        int space=horizontalEnd(text,end);
        return space==end?-1:space;
    }
    private static boolean creationDelimiter(String text,int at){
        if(at<0)return false;
        at=horizontalEnd(text,at);
        return at==text.length()||"，,。.!！;；:：".indexOf(text.charAt(at))>=0;
    }
    private static boolean explicitNewNote(String text){
        int start=horizontalEnd(text,0),at=start;
        int header=tokenEnd(text,at,"Moto");
        if(header>=0)header=tokenEnd(text,horizontalEnd(text,header),"笔记");
        else header=tokenEnd(text,at,"笔记","备忘录");
        if(header>=0&&header<text.length()&&"：:".indexOf(text.charAt(header))>=0)
            at=horizontalEnd(text,header+1);
        int verb=chineseCreationVerbEnd(text,at);
        if(verb>=0){
            at=horizontalEnd(text,verb);
            int one=tokenEnd(text,at,"一");if(one>=0)at=horizontalEnd(text,one);
            if(at<text.length()&&"条个则篇份".indexOf(text.charAt(at))>=0)at++;
            at=horizontalEnd(text,at);
            int test=tokenEnd(text,at,"测试");if(test>=0)at=test;
            int noun=tokenEnd(text,at,"笔记","备忘录");
            if(creationDelimiter(text,noun))return true;
        }
        at=englishCreationVerbEnd(text,start);
        if(at<0)return false;
        for(int i=0;i<3;i++){
            int word=tokenEnd(text,at,"a","one","new","test");
            if(word<0)break;
            int space=horizontalEnd(text,word);if(space==word)break;
            at=space;
        }
        int noun=tokenEnd(text,at,"note","memo");
        if(noun<0)return false;
        if(noun<text.length()&&(text.charAt(noun)=='s'||text.charAt(noun)=='S'))noun++;
        return creationDelimiter(text,noun);
    }
    private static boolean notallyCreateStart(String text){
        int at=horizontalEnd(text,0);
        return chineseCreationVerbEnd(text,at)>=0||englishCreationVerbEnd(text,at)>=0;
    }
    private static boolean existingNotesTailAt(String text,int start){
        int at=horizontalEnd(text,start),end=tokenEnd(text,at,"请");
        if(end>=0)at=horizontalEnd(text,end);
        end=tokenEnd(text,at,"不要","不得","禁止","不能","不允许","不可","勿","别","不");
        if(end<0)return false;
        at=horizontalEnd(text,end);
        end=tokenEnd(text,at,"修改","更改","编辑","删除");
        if(end<0)return false;at=end;
        for(int i=0;i<2;i++){
            int separator=tokenEnd(text,horizontalEnd(text,at),"或","和","以及","、");
            if(separator<0)break;
            end=tokenEnd(text,horizontalEnd(text,separator),"修改","更改","编辑","删除");
            if(end<0)return false;at=end;
        }
        end=tokenEnd(text,horizontalEnd(text,at),"已有","现有","原有","其他","其它");
        if(end<0)return false;at=end;
        if(at<text.length()&&text.charAt(at)=='的')at++;
        end=tokenEnd(text,horizontalEnd(text,at),"笔记","备忘录");
        if(end<0)return false;
        at=horizontalEnd(text,end);
        if(at<text.length()&&"。.!！;；".indexOf(text.charAt(at))>=0)at++;
        while(at<text.length()&&" \t\r\n".indexOf(text.charAt(at))>=0)at++;
        return at==text.length();
    }
    private static int existingNotesTail(String text){
        // A start is possible only at zero or after a sentence delimiter.
        // No delimiter occurs inside the fixed clause before its final tail.
        for(int at=0;at<text.length();at++)
            if((at==0||"\r\n。.!！?？;；,，".indexOf(text.charAt(at-1))>=0)
                    &&existingNotesTailAt(text,at))return at;
        return -1;
    }
    static boolean writeForbidden(Fields fields){
        if(fields==null)return false;
        String s=globalWriteCommand(fields);
        return s.matches("(?is).*(?:(?:不要|不得|禁止|不能|不允许|不可|无需|无须|勿|别|不(?!但|仅))[^\\r\\n。！？!?;；,，]{0,40}?(?:新建|创建|新增|添加|写入|写|填写|编辑|修改|更改|保存|记录)"
                +"|(?:只|仅|只需|仅需)\\s*(?:查看|看|浏览|读取|阅读|查询|查阅)|只读|read[- ]?only|view only|browse only|draft only"
                +"|(?:do[ \\t]+not|don['’]t|must[ \\t]+not|mustn['’]t|never|cannot|can['’]t|avoid)\\b[^\\r\\n.!?;,]{0,64}?\\b(?:create|add|write|edit|modify|change|save)\\b"
                +"|only[ \\t]+(?:read|view|browse)\\b"
                +"|no\\s+(?:writing|editing|changes|new\\s+(?:note|memo))).*");
    }
    static boolean writeRequested(Fields fields){
        if(fields==null||fields.ambiguous||writeForbidden(fields))return false;
        if(fields.naturalOwner!=null)return true;
        String s=fields.command;
        if(s.matches("(?is).*(?:如何|怎样|怎么|\\bhow[ \\t]+to\\b).*"))return false;
        if(fields.closedNotallyCreation)return true;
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
