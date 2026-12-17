package org.trillionnium.hepta.local;

import org.trillionnium.hepta.background.ProfileInstallation;

/** Exact observed arithmetic keys in the verified Motorola installation.
 * This class creates no action and never approves an unknown App or control. */
final class GeneralAppCalculatorKeys {
    private static final String PACKAGE="com.motorola.cn.calculator";
    private static final String BASE="82b3399dcc5aa3c6c54f8eac65221a61a1aadb9420031bf2cd90a7523541e1e8";
    private static final String SIGNER="c463fa2a0351086dd6328d9daf6218146ee1651521c1cb6b4c538f85eeec7a3c";
    static boolean allows(ProfileInstallation target,String action,GeneralAppObservation.Node node){
        if(target==null||node==null||!"click".equals(action)||!supported(target))return false;
        if(!node.visible||!node.enabled||!node.clickable||node.editable||node.password||node.scrollable
                ||node.checkable||node.children!=0||!node.actions.contains(16)||!node.hint.isEmpty())return false;
        if("android.widget.Button".equals(node.clazz))
            return (PACKAGE+":id/op_positive_negative").equals(node.resource)
                    &&"+/−".equals(node.text)&&"正负".equals(node.description);
        if(!"android.widget.ImageButton".equals(node.clazz)||!node.text.isEmpty())return false;
        return (PACKAGE+":id/op_mul").equals(node.resource)&&"乘".equals(node.description)
                ||(PACKAGE+":id/eq").equals(node.resource)&&"等于".equals(node.description)
                ||(PACKAGE+":id/op_add").equals(node.resource)&&"加".equals(node.description)
                ||(PACKAGE+":id/op_sub").equals(node.resource)&&"减".equals(node.description)
                ||(PACKAGE+":id/op_div").equals(node.resource)&&"除".equals(node.description)
                ||(PACKAGE+":id/op_percent").equals(node.resource)&&"百分号".equals(node.description)
                ||(PACKAGE+":id/del").equals(node.resource)&&"删除".equals(node.description);
    }
    private static boolean supported(ProfileInstallation target){
        return PACKAGE.equals(target.packageName)&&(PACKAGE+"/"+PACKAGE+".Calculator").equals(target.component)
                &&target.versionCode==601500&&target.fullUid==1010383
                &&target.profile.userId==10&&target.profile.serial==10&&target.profile.parentUserId==0
                &&target.apkHashes.size()==1&&BASE.equals(target.apkHashes.get("base"))
                &&target.signerSha256.size()==1&&target.signerSha256.contains(SIGNER);
    }
    private GeneralAppCalculatorKeys(){}
}
