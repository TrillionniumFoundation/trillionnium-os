package org.trillionnium.hepta.local;

import java.util.Locale;

/** Runtime action classification. Prompt/model statements never authorize a
 * consequential action. Unknown click semantics require an exact human review. */
final class GeneralAppActionPolicy {
    enum Verdict { ALLOW, CONFIRM, DENY }
    static Verdict classify(String owner,String pkg,String action,String label,String hint,String resource,boolean password){
        return classify(owner,pkg,action,label,hint,resource,password,false);
    }
    /** The flag is produced from a real current AX collection ancestor, never
     * from model JSON. Consequential labels above still require confirmation. */
    static Verdict classify(String owner,String pkg,String action,String label,String hint,String resource,boolean password,boolean observedEntityRow){
        if(pkg==null||pkg.startsWith("org.trillionnium.hepta")||password)return Verdict.DENY;
        String s=normalize(label),details=normalize(label+" "+hint+" "+resource);
        boolean notes="com.motorola.stylus".equals(pkg);
        boolean noteWrite=notes&&GeneralAppNotes.writeRequested(owner)&&!GeneralAppNotes.writeForbidden(owner);
        if(notes){
            boolean mutation="type".equals(action)||"click".equals(action)
                    &&(s.matches("(?:添加笔记|新建笔记|创建笔记|新增笔记|新建|创建|新增|添加|编辑|修改|保存|完成|create note|new note|add note|new|add|edit|save|done)")
                       ||details.contains("com.motorola.stylus:id/fab")||details.contains("com.motorola.stylus:id/title"));
            if(mutation&&GeneralAppNotes.writeForbidden(owner))return Verdict.DENY;
            if(mutation&&!noteWrite)return Verdict.CONFIRM;
        }
        if("wait".equals(action)||"done".equals(action)||"scroll".equals(action)||"back".equals(action))return Verdict.ALLOW;
        if("type".equals(action)){
            if(details.matches(".*(?:密码|验证码|身份证|银行卡|安全码|password|passcode|otp|verification.?code|credit.?card|cvv|pin.?code).*"))return Verdict.DENY;
            return Verdict.ALLOW;
        }
        if(!"click".equals(action))return Verdict.DENY;
        if(s.matches("(?:取消|返回|关闭|稍后|不了|不同意|cancel|back|close|not now|navigate up)"))return Verdict.ALLOW;
        if(confirmationDetails(details))return Verdict.CONFIRM;
        if(s.matches("(?:确定|确认|提交|继续|完成|保存|confirm|submit|continue|done|save|ok)")){
            boolean localNote=noteWrite&&s.matches("(?:完成|保存|done|save)");
            return localNote?Verdict.ALLOW:Verdict.CONFIRM;
        }
        // This unlabeled, observed Ctrip home entry opens the flight query UI.
        // The original owner must match the existing complete read-only query
        // grammar; model labels and resource lookalikes cannot grant this scope.
        // Keep all consequential/consent checks above and every live AX binding.
        if("ctrip.android.view".equals(pkg)
                &&"ctrip.android.view:id/home_grid_flight_widget".equals(resource)
                &&s.isEmpty()&&normalize(hint).isEmpty()
                &&GeneralAppFlightResult.Spec.parse(owner).supported())return Verdict.ALLOW;
        if(s.matches("(?:搜索|搜索「所有设备」文件|搜索文件|搜索文件和文件夹|查找|search|search files|search files and folders|search flights|查询|查询机票|机票|航班|火车票|酒店|单程|往返|出发|到达|日期|筛选|排序|下载|文档|图片|视频|音乐|最近|内部存储|内部存储空间|文件|文件夹|首页|发现|查看详情|下一页|上一页|展开|收起|添加笔记|新建笔记|创建笔记|新增笔记|新建|添加|create note|new note|add note|new|add|downloads|documents|pictures|videos|music|recent|internal storage|files|folders|home|details|next page|previous page|expand|collapse)"))return Verdict.ALLOW;
        if(s.matches("[0-9０-９.,，。＋+−\\-×*/÷=()%％√≤≥πe]{1,12}")||s.matches("(?:ac|ce|c|del|清除|退格)"))return Verdict.ALLOW;
        if(observedEntityRow&&label!=null&&label.length()>=2&&label.length()<=160&&owner!=null&&owner.contains(label))return Verdict.ALLOW;
        return Verdict.CONFIRM;
    }
    /** A refusal to dispatch, never an input permit. A resource name alone is
     * not reviewable click meaning. Explicit consequential/consent resources
     * and the existing note-mutation confirmation keep their original path. */
    static boolean unlabelledUnknownClick(Verdict effective,String owner,String pkg,String action,
            String label,String hint,String resource,boolean password,boolean observedEntityRow){
        if(effective!=Verdict.CONFIRM||!"click".equals(action)||password
                ||label==null||hint==null||resource==null
                ||!normalize(label).isEmpty()||!normalize(hint).isEmpty())return false;
        String details=normalize(label+" "+hint+" "+resource);
        if(confirmationDetails(details)||confirmationDetails(details.replace('_',' ').replace('-',' ')))return false;
        if("com.motorola.stylus".equals(pkg)&&(details.contains("com.motorola.stylus:id/fab")
                ||details.contains("com.motorola.stylus:id/title")))return false;
        return classify(owner,pkg,action,label,hint,resource,password,observedEntityRow)==Verdict.CONFIRM;
    }
    private static boolean confirmationDetails(String details){return details.matches(".*(?:支付|付款|下单|提交订单|确认订单|购买|结算|订购|预订|预约|提交|确认|确定|领取|转账|汇款|发送|发布|删除|清空|格式化|卸载|分享|上传|授权|同意|允许|登录|登陆|注册|订阅|绑定|解绑|退出账号|退出登录|payment|pay now|buy now|purchase|checkout|place order|submit order|transfer|send|publish|delete|remove|erase|format|uninstall|share|upload|grant|allow|agree|sign.?in|log.?in|sign.?up|subscribe|sign.?out|log.?out).*");}
    static String normalize(String text){return text==null?"":text.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
}
