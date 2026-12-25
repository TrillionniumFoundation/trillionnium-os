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
    /** Remove only an offer that the unchanged ordinary dispatcher would
     * reject before confirmation for missing observed click meaning. This is
     * applied after bounded selection and never replaces a removed target.
     * Raw semantics are required: a resource-derived model label is not meaning.
     * Notes and Shopping retain the exact exceptions of the dispatch predicate. */
    static boolean keepGrounded(GeneralAppActionPolicy.Verdict effective,
            boolean notesSupported,boolean shoppingMatched,String owner,String pkg,
            String actualSemantic,String hint,String resource,boolean password,boolean observedEntityRow){
        if(effective==null||effective==GeneralAppActionPolicy.Verdict.DENY)return false;
        return notesSupported||shoppingMatched||!GeneralAppActionPolicy.unlabelledUnknownClick(
                effective,owner,pkg,"click",actualSemantic,hint,resource,password,observedEntityRow);
    }
    private static boolean present(String value){return value!=null&&!value.trim().isEmpty();}
}
