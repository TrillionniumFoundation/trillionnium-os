package org.trillionnium.hepta.background;

/** A finite owner-selected initial task budget. It never renews an active lease. */
public final class GeneralAppBudget {
    public static final String SCHEMA="hepta.general-app-budget.v1";
    public static final GeneralAppBudget STANDARD=new GeneralAppBudget("standard_5m_20r",300000,20);
    public static final GeneralAppBudget EXTENDED=new GeneralAppBudget("extended_10m_40r",600000,40);
    public final String id,sha256;
    public final long ttlMs;
    public final int maxRounds;
    private GeneralAppBudget(String id,long ttlMs,int maxRounds){
        this.id=id;this.ttlMs=ttlMs;this.maxRounds=maxRounds;
        sha256=ProfileIdentity.sha(SCHEMA+"\n"+id+"\n"+ttlMs+"\n"+maxRounds);
    }
    public static GeneralAppBudget parse(String id){
        if(STANDARD.id.equals(id))return STANDARD;
        if(EXTENDED.id.equals(id))return EXTENDED;
        throw new IllegalArgumentException("请选择5分钟或10分钟的本次任务时限。");
    }
    public static boolean allowedTtl(long ttl){return ttl==STANDARD.ttlMs||ttl==EXTENDED.ttlMs;}
    /** The parsed broker configuration already binds the initial scope duration.
     * A large unrelated lease never becomes an extended General task. */
    static GeneralAppBudget fromBroker(BrokerProtocol.Config config)throws BrokerProtocol.Refusal{
        if(config==null)throw new BrokerProtocol.Refusal("GENERAL_APP_BUDGET_CONFIG_MISSING");
        if(!config.generalAppLease)return STANDARD;
        if(config.ttlMs==STANDARD.ttlMs)return STANDARD;
        if(config.ttlMs==EXTENDED.ttlMs)return EXTENDED;
        throw new BrokerProtocol.Refusal("GENERAL_APP_BUDGET_CONFIG_INVALID");
    }
    public String label(){return (ttlMs/60000)+"分钟 · 最多"+maxRounds+"轮";}
}
