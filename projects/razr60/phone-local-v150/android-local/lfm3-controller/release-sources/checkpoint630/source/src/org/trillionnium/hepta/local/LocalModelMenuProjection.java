package org.trillionnium.hepta.local;

/** A read-only projection of the existing runtime menu.
 * File presence is display metadata, never model admission or verification.
 * The original index remains the only profile/compute/mode identity. */
final class LocalModelMenuProjection {
    private final int sourceCount,hidden;
    private final int[] indices;
    private LocalModelMenuProjection(int sourceCount,int hidden,int[] indices){
        this.sourceCount=sourceCount;this.hidden=hidden;this.indices=indices;
    }
    static LocalModelMenuProjection create(boolean[] filesPresent,int current,boolean advanced){
        if(filesPresent==null||filesPresent.length==0||filesPresent.length>64
                ||current<-1||current>=filesPresent.length)
            throw new IllegalArgumentException("invalid runtime menu snapshot");
        int[] order=new int[filesPresent.length];int count=0;
        if(current>=0)order[count++]=current;
        for(int i=0;i<filesPresent.length;i++)if(i!=current&&filesPresent[i])order[count++]=i;
        int hidden=filesPresent.length-count;
        if(advanced)for(int i=0;i<filesPresent.length;i++)if(i!=current&&!filesPresent[i])order[count++]=i;
        return new LocalModelMenuProjection(filesPresent.length,hidden,java.util.Arrays.copyOf(order,count));
    }
    int size(){return indices.length;}
    int hiddenCount(){return hidden;}
    int sourceIndex(int visible){
        if(visible<0||visible>=indices.length)throw new IllegalArgumentException("model row outside current menu");
        return indices[visible];
    }
    int visibleIndex(int source){
        if(source<0||source>=sourceCount)return -1;
        for(int i=0;i<indices.length;i++)if(indices[i]==source)return i;
        return -1;
    }
}
