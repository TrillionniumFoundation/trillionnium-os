package org.trillionnium.hepta.local;

/** A model menu filter, not an action policy or an input permit. The caller
 * applies this after its original bounded candidate selection, so dropping an
 * unknown container cannot admit another previously unoffered control. */
final class GeneralAppAutonomousClickMenu {
    private GeneralAppAutonomousClickMenu(){}
    static boolean keep(GeneralAppActionPolicy.Verdict policy,int children,String actualSemantic,
            String text,String description,String hint,String resource){
        if(policy==null||children<0||policy==GeneralAppActionPolicy.Verdict.DENY)return false;
        if(policy!=GeneralAppActionPolicy.Verdict.CONFIRM||children==0)return true;
        return present(actualSemantic)||present(text)||present(description)||present(hint)||present(resource);
    }
    private static boolean present(String value){return value!=null&&!value.trim().isEmpty();}
}
