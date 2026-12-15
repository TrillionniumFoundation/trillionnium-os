package android.content.pm;
public class Signature {private final byte[] data;public Signature(byte[] b){data=b.clone();}public byte[] toByteArray(){return data.clone();}}
