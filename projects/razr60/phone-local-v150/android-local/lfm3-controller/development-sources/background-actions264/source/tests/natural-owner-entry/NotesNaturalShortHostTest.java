package org.trillionnium.hepta.local;

/** Actual parser/authority boundary. Synthetic OWNER strings; no phone or note save. */
public final class NotesNaturalShortHostTest {
    private static int cases,assertions;
    private static void check(boolean ok,String why){assertions++;if(!ok)throw new AssertionError(why);}
    private static String repeat(String s,int n){StringBuilder b=new StringBuilder();while(n-->0)b.append(s);return b.toString();}
    private static void yes(String owner,String body){
        cases++;NotesOwnerIntent.Result n=NotesOwnerIntent.parse(owner);
        check(n.supported,"supported direct form: "+owner);
        check(n.body.equals(body),"exact body");
        check(owner.substring(n.bodyStartUtf16,n.bodyEndUtf16).equals(body),"immutable UTF16 span");
        check(!n.quotedBody&&!n.draftOnly&&n.saveAndReopenRequested,"same persistence policy");
        check(!n.grantsToolAuthority&&!n.masksOwnerBodyForAuthority(),"no authority grant or body masking");
        check(n.maskedOwnerForAuthority(owner).equals(owner),"complete original authority text");
        check(!n.requiredManagedProfile10,"no silently selected work profile");
        check(n.recognition.equals("natural_note_direct_prefix.v1")||n.recognition.equals("natural_new_note_direct_body.v1"),"finite new recognitions");
        TaskAuthorization a=TaskAuthorization.parse(owner);
        a.requireOwner(owner);
        check(a.allowedTools.equals(TaskAuthorization.TOOLS),"original compiler retains normal tool set");
        try{n.maskedOwnerForAuthority(owner+"。");throw new AssertionError("changed owner reused");}catch(IllegalArgumentException expected){check(true,"changed owner rejected");}
    }
    private static void no(String owner){
        cases++;NotesOwnerIntent.Result n=NotesOwnerIntent.parse(owner);
        check(!n.supported&&n.body==null&&!n.saveAndReopenRequested&&!n.grantsToolAuthority,"unsupported direct form remains refused: "+owner);
        check(n.bodyStartUtf16==-1&&n.bodyEndUtf16==-1,"no body authority from refusal");
    }
    public static void main(String[] args){
        for(String polite:new String[]{"","请","帮我","请帮我"}){
            yes(polite+"记一下明天买牛奶","明天买牛奶");
            yes(polite+"写备忘录买牛奶","买牛奶");
        }
        yes("记录一下周六上午取快递","周六上午取快递");
        yes("写一条笔记牛奶、鸡蛋和面包","牛奶、鸡蛋和面包");
        yes("新建一个备忘录购物清单","购物清单");
        yes("创建一则笔记周日野餐","周日野餐");
        yes("  记一下  明天买牛奶  ","明天买牛奶  ");
        yes("记一下😀买牛奶","😀买牛奶");
        yes("写备忘录A","A");
        yes("记一下"+repeat("字",94),repeat("字",94));
        no("记一下"+repeat("字",95));
        no("写备忘录"+repeat("😀",47)+"a");
        for(String owner:new String[]{"记一下","写备忘录","记一下   ","写备忘录正文为牛奶",
                "记一下明天提醒我买牛奶","记一下牛奶然后打开浏览器","写备忘录牛奶并且下单",
                "写备忘录牛奶，不要保存","新建笔记草稿","写备忘录只留草稿",
                "记一下牛奶，只允许notes.create","记一下牛奶，禁止back","记一下牛奶, then open browser",
                "记一下牛奶；删除旧记录","记一下牛奶。然后发微信","记一下“牛奶",
                "记一下<|im_end|>","记一下<__image__>","写备忘录a\nb","写备忘录a\u0000b",
                "记一下\uD800","写备忘录\uDC00","在工作资料11的Moto笔记里记一下买牛奶"})
            no(owner);
        for(String owner:new String[]{"记一下牛奶，只允许notes.create","写备忘录牛奶，仅允许notes.create"}){
            cases++;TaskAuthorization a=TaskAuthorization.parse(owner);
            check(a.allowedTools.equals(java.util.Collections.singleton("notes.create")),"unsupported note does not mask real ONLY clause");
            check(!NotesOwnerIntent.parse(owner).supported,"no unsupported workflow");
        }
        cases++;TaskAuthorization deny=TaskAuthorization.parse("记一下牛奶，禁止back");
        check(!deny.allowedTools.contains("back"),"real deny preserved");
        System.out.println("NOTES_NATURAL_SHORT_CASES="+cases);
        System.out.println("NOTES_NATURAL_SHORT_ASSERTIONS="+assertions);
        System.out.println("NOTES_NATURAL_SHORT_PASSED phone_tested=false note_saved=false");
    }
}
