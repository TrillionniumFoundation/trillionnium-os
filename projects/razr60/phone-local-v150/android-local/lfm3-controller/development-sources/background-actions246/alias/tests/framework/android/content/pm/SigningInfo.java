package android.content.pm;
public class SigningInfo {public Signature[] values;public SigningInfo(Signature[] s){values=s.clone();}public Signature[] getApkContentsSigners(){return values.clone();}}
