/* A closed per-request structural tool input for pinned LFM3 and Qwen text
 * branches. Included after private IO/model-runtime, before prompt-evidence.
 * It supplies SDK messages only; it neither parses nor authorizes phone input. */
#define HEPTA_LFM3_TOOLS_SCHEMA "hepta.lfm3-general-tools.v1"
#define HEPTA_LFM3_TOOLS_MARKER "# " HEPTA_LFM3_TOOLS_SCHEMA "\n"
#define HEPTA_LFM3_TOOLS_MAGIC "HEPTA_LFM3_TOOLS_V1\n"
#define HEPTA_LFM3_FUNCTION "hepta_action"
typedef struct {
    const char *profile,*schema,*marker,*magic,*prefix,*key,*native_schema,*sdk_schema;
} HeptaToolDialect;
static const HeptaToolDialect hepta_lfm3_dialect={
    "lfm3-1.7b-qad-q4_0",HEPTA_LFM3_TOOLS_SCHEMA,HEPTA_LFM3_TOOLS_MARKER,HEPTA_LFM3_TOOLS_MAGIC,
    "<|im_start|>assistant\n<think></think>","lfm3_tools","hepta.lfm3-tools.native-template.v1","hepta.lfm3-sdk-tool-grammar.v1"};
static const HeptaToolDialect hepta_qwen35_dialect={
    "qwen3.5-4b-q4_0","hepta.qwen35-general-tools.v1","# hepta.qwen35-general-tools.v1\n","HEPTA_QWEN35_TOOLS_V1\n",
    "<|im_start|>assistant\n<think>\n\n</think>\n\n","qwen35_tools","hepta.qwen35-tools.native-template.v1","hepta.qwen35-sdk-tool-grammar.v1"};
static const HeptaToolDialect hepta_qwen35_compact_dialect={
    "qwen3.5-4b-q4_0","hepta.qwen35-general-tools.v2","# hepta.qwen35-general-tools.v2\n","HEPTA_QWEN35_TOOLS_V2\n",
    "<|im_start|>assistant\n<think>\n\n</think>\n\n","qwen35_tools","hepta.qwen35-tools.native-template.v2","hepta.qwen35-sdk-tool-grammar.v2"};
typedef struct {
    Input dialogue,policy;
    const HeptaToolDialect *dialect;
    bool enabled,prefix_verified,metadata_unchanged,auto_saved;
    char dialogue_path[PATH_MAX],policy_path[PATH_MAX],formatted_path[PATH_MAX],auto_path[PATH_MAX];
    char *fields[62],*auto_generation;
    size_t field_count,formatted_bytes,auto_bytes,auto_grammar_bytes,auto_generation_bytes;
    char tools_sha[65],formatted_sha[65],auto_sha[65],auto_grammar_sha[65],auto_generation_sha[65];
    int history,omitted,message_count,tool_results,auto_type,auto_triggers,auto_preserved;
    bool auto_lazy;
    geniex_ToolCall calls[8];
    geniex_LlmChatMessage messages[19];
} HeptaLfm3Tools;
static HeptaLfm3Tools hepta_lfm3_tools={.dialogue={.fd=-1},.policy={.fd=-1}};
static void hepta_lfm3_tools_close(void){
    input_free(&hepta_lfm3_tools.dialogue);input_free(&hepta_lfm3_tools.policy);
    for(size_t i=0;i<hepta_lfm3_tools.field_count;i++)free(hepta_lfm3_tools.fields[i]);
    free(hepta_lfm3_tools.auto_generation);
    memset(&hepta_lfm3_tools,0,sizeof(hepta_lfm3_tools));
    hepta_lfm3_tools.dialogue.fd=-1;hepta_lfm3_tools.policy.fd=-1;
}
static bool hepta_lfm3_path(const Options *o,const char *name,char output[PATH_MAX]){
    const char *slash=strrchr(o->prompt,'/');if(!slash)return false;
    size_t parent=(size_t)(slash-o->prompt),length=strlen(name);
    if(!parent||parent+length+2>PATH_MAX)return false;
    memcpy(output,o->prompt,parent);output[parent]='/';memcpy(output+parent+1,name,length+1);return true;
}
static bool hepta_lfm3_hex(const char *s,size_t count){
    if(!s||strlen(s)!=count)return false;
    for(size_t i=0;i<count;i++)if(!((s[i]>='0'&&s[i]<='9')||(s[i]>='a'&&s[i]<='f')))return false;
    return true;
}
static bool hepta_lfm3_decimal(const char *s,int max,int *value){
    if(!s||!*s||(s[0]=='0'&&s[1]))return false;
    int n=0;
    for(const char *p=s;*p;p++){if(*p<'0'||*p>'9'||n>(max-(*p-'0'))/10)return false;n=n*10+(*p-'0');if(n>max)return false;}
    *value=n;return true;
}
static char *hepta_lfm3_field(const unsigned char **cursor,const unsigned char *end,size_t maximum){
    const unsigned char *p=*cursor,*digits=p;size_t size=0;
    while(p<end&&*p>='0'&&*p<='9'){
        if(p-digits>=5||size>(65536u-(unsigned)(*p-'0'))/10u)return NULL;
        size=size*10u+(unsigned)(*p++-'0');
    }
    if(p==digits||p>=end||*p++!=':'||(p-digits>2&&digits[0]=='0')||size>maximum
            ||(size_t)(end-p)<=size||p[size]!='\n'||memchr(p,0,size)||!utf8(p,size))return NULL;
    char *value=malloc(size+1);if(!value)return NULL;memcpy(value,p,size);value[size]=0;
    *cursor=p+size+1;return value;
}
static bool hepta_lfm3_take(const unsigned char **cursor,const unsigned char *end,size_t maximum){
    HeptaLfm3Tools *t=&hepta_lfm3_tools;if(t->field_count>=62)return false;
    char *value=hepta_lfm3_field(cursor,end,maximum);if(!value)return false;
    t->fields[t->field_count++]=value;return true;
}
static bool hepta_lfm3_tools_prepare(const Options *o,const Input inputs[4],const char *task){
    HeptaLfm3Tools *t=&hepta_lfm3_tools;const HeptaToolDialect *dialect=NULL;
    if(inputs[2].bytes&&inputs[2].size>=strlen(hepta_lfm3_dialect.marker)
            &&!memcmp(inputs[2].bytes,hepta_lfm3_dialect.marker,strlen(hepta_lfm3_dialect.marker)))dialect=&hepta_lfm3_dialect;
    else if(inputs[2].bytes&&inputs[2].size>=strlen(hepta_qwen35_dialect.marker)
            &&!memcmp(inputs[2].bytes,hepta_qwen35_dialect.marker,strlen(hepta_qwen35_dialect.marker)))dialect=&hepta_qwen35_dialect;
    else if(inputs[2].bytes&&inputs[2].size>=strlen(hepta_qwen35_compact_dialect.marker)
            &&!memcmp(inputs[2].bytes,hepta_qwen35_compact_dialect.marker,strlen(hepta_qwen35_compact_dialect.marker)))dialect=&hepta_qwen35_compact_dialect;
    if(!dialect)return true;
    t->enabled=true;t->dialect=dialect;
    if(!task||!hepta_lfm3_hex(task,32)||!hepta_model_profile||strcmp(hepta_model_profile->id,dialect->profile)
            ||!inputs[0].bytes||!inputs[1].bytes||!hepta_lfm3_path(o,"tool-dialogue.txt",t->dialogue_path)
            ||!hepta_lfm3_path(o,"controller-grammar.gbnf",t->policy_path)
            ||!read_input(&t->dialogue,t->dialogue_path,65536u,true)||!read_input(&t->policy,t->policy_path,65536u,true))return false;
    const unsigned char *p=t->dialogue.bytes,*end=p+t->dialogue.size;size_t magic=strlen(dialect->magic);
    if((size_t)(end-p)<magic||memcmp(p,dialect->magic,magic))return false;
    p+=magic;
    const size_t limits[14]={64,32,32,64,64,128,64,64,64,64,24576,1600,2,1};
    for(size_t i=0;i<14;i++)if(!hepta_lfm3_take(&p,end,limits[i]))return false;
    char **f=t->fields;
    if(strcmp(f[0],dialect->schema)||strcmp(f[1],task)||!hepta_lfm3_hex(f[2],32)
            ||!hepta_lfm3_hex(f[3],64)||!hepta_lfm3_hex(f[4],64)||!*f[5]||!hepta_lfm3_hex(f[6],64)
            ||strcmp(f[7],inputs[2].digest)||strcmp(f[8],inputs[0].digest)||strcmp(f[9],inputs[1].digest)
            ||strcmp(f[6],t->policy.digest)||!*f[10]||!*f[11]
            ||!hepta_lfm3_decimal(f[12],20,&t->omitted)||!hepta_lfm3_decimal(f[13],8,&t->history)
            ||t->omitted+t->history>20)return false;
    char owner_sha[65];hash_bytes(f[11],strlen(f[11]),owner_sha);if(strcmp(owner_sha,f[3]))return false;
    hash_bytes(f[10],strlen(f[10]),t->tools_sha);
    size_t history_bytes=0;
    for(int i=0;i<t->history;i++){
        const size_t bounds[6]={32,32,16384,0,0,4096};
        for(size_t j=0;j<6;j++)if(!hepta_lfm3_take(&p,end,bounds[j]))return false;
        char **entry=&f[14+6*i];
        if(!hepta_lfm3_hex(entry[0],32)||!hepta_lfm3_hex(entry[1],32)||!strcmp(entry[0],o->id)
                ||!strcmp(entry[1],f[2])||strncmp(entry[2],"{\"decision\":",12)||entry[2][strlen(entry[2])-1]!='}'||!*entry[5])return false;
        for(int j=0;j<i;j++)if(!strcmp(entry[0],f[14+6*j]))return false;
        for(size_t j=0;j<6;j++)history_bytes+=strlen(entry[j]);
        if(history_bytes>6144u)return false;
    }
    if(end-p!=4||memcmp(p,"END\n",4))return false;
    t->messages[0]=(geniex_LlmChatMessage){.role="system",.content=(const char*)inputs[1].bytes};
    if(!t->history){
        t->messages[1]=(geniex_LlmChatMessage){.role="user",.content=(const char*)inputs[0].bytes};t->message_count=2;
    }else{
        t->messages[1]=(geniex_LlmChatMessage){.role="user",.content=f[11]};int count=2;
        for(int i=0;i<t->history;i++){
            char **entry=&f[14+6*i];
            t->calls[i]=(geniex_ToolCall){.id=entry[0],.name=HEPTA_LFM3_FUNCTION,.arguments=entry[2]};
            t->messages[count++]=(geniex_LlmChatMessage){.role="assistant",.content=entry[3],.reasoning_content=entry[4],.tool_calls=&t->calls[i],.tool_call_count=1};
            t->messages[count++]=(geniex_LlmChatMessage){.role="tool",.content=entry[5],.tool_call_id=entry[0],.tool_name=HEPTA_LFM3_FUNCTION};
        }
        t->messages[count++]=(geniex_LlmChatMessage){.role="tool",.content=(const char*)inputs[0].bytes,
                .tool_call_id=f[14+6*(t->history-1)],.tool_name=HEPTA_LFM3_FUNCTION};
        t->message_count=count;t->tool_results=t->history+1;
    }
    return true;
}
static int32_t hepta_lfm3_apply(geniex_LLM *llm,geniex_LlmApplyChatTemplateOutput *output){
    HeptaLfm3Tools *t=&hepta_lfm3_tools;
    geniex_LlmApplyChatTemplateInput in={.messages=t->messages,.message_count=t->message_count,.tools=t->fields[10],
            .enable_thinking=false,.add_generation_prompt=true,.parallel_tool_calls=false};
    return geniex_llm_apply_chat_template(llm,&in,output);
}
static bool hepta_lfm3_sdk_string(const char *value,size_t maximum,size_t *size){
    *size=value?strnlen(value,maximum+1u):0;
    return *size<=maximum&&(!value||utf8((const unsigned char*)value,*size));
}
/* Copy the SDK's actual auto grammar before its allocations are released. The
 * controller XML GBNF remains the sampler grammar, as for every controller
 * request; recording SDK metadata does not silently substitute its policy. */
static bool hepta_lfm3_capture_template(const Options *o,const char *prompt,size_t bytes,const geniex_ChatTemplateGrammar *g){
    HeptaLfm3Tools *t=&hepta_lfm3_tools;if(!t->enabled)return true;
    const char *suffix=t->dialect->prefix;
    size_t suffix_bytes=strlen(suffix),grammar_bytes=0,generation_bytes=0;
    if(!g||bytes<suffix_bytes||memcmp(prompt+bytes-suffix_bytes,suffix,suffix_bytes)
            ||!hepta_lfm3_path(o,"formatted-prompt.txt",t->formatted_path)
            ||!hepta_lfm3_path(o,"tool-sdk-grammar.json",t->auto_path)
            ||!hepta_lfm3_sdk_string(g->grammar,131072u,&grammar_bytes)
            ||!hepta_lfm3_sdk_string(g->generation_prompt,2048u,&generation_bytes)
            ||g->trigger_count<0||g->trigger_count>64||g->preserved_token_count<0||g->preserved_token_count>8192
            ||(g->trigger_count&&!g->triggers)||(g->preserved_token_count&&!g->preserved_tokens))return false;
    for(int32_t i=0;i<g->trigger_count;i++){
        size_t length;if(!hepta_lfm3_sdk_string(g->triggers[i].value,4096u,&length))return false;
    }
    char *data=NULL;size_t data_bytes=0;FILE *f=open_memstream(&data,&data_bytes);if(!f)return false;
    fprintf(f,"{\"schema\":\"%s\",\"grammar_type\":%d,\"lazy\":%s,\"grammar\":",t->dialect->sdk_schema,(int)g->grammar_type,g->lazy?"true":"false");
    json_string(f,g->grammar);fputs(",\"generation_prompt\":",f);json_string(f,g->generation_prompt);
    fputs(",\"triggers\":[",f);
    for(int32_t i=0;i<g->trigger_count;i++){
        if(i)fputc(',',f);
        fprintf(f,"{\"trigger_type\":%d,\"value\":",(int)g->triggers[i].trigger_type);
        json_string(f,g->triggers[i].value);fprintf(f,",\"token\":%" PRId32 "}",g->triggers[i].token);
    }
    fputs("],\"preserved_tokens\":[",f);
    for(int32_t i=0;i<g->preserved_token_count;i++){if(i)fputc(',',f);fprintf(f,"%" PRId32,g->preserved_tokens[i]);}
    fputs("]}\n",f);bool written=fflush(f)==0&&!ferror(f);if(fclose(f)!=0)written=false;
    Destination dest={.dir=-1,.fd=-1};bool ok=false;
    if(!written||!data||!data_bytes||data_bytes>1024u*1024u||!fence(PH_TEMPLATE))goto finish;
    if(!reserve_destination(&dest,t->auto_path,o->id)||!write_all(dest.fd,data,data_bytes)||!publish(&dest))goto finish;
    if(g->generation_prompt){t->auto_generation=strdup(g->generation_prompt);if(!t->auto_generation)goto finish;}
    t->formatted_bytes=bytes;hash_bytes(prompt,bytes,t->formatted_sha);
    t->auto_bytes=data_bytes;hash_bytes(data,data_bytes,t->auto_sha);
    t->auto_grammar_bytes=grammar_bytes;t->auto_generation_bytes=generation_bytes;
    if(g->grammar)hash_bytes(g->grammar,grammar_bytes,t->auto_grammar_sha);
    if(g->generation_prompt)hash_bytes(g->generation_prompt,generation_bytes,t->auto_generation_sha);
    t->auto_type=(int)g->grammar_type;t->auto_lazy=g->lazy;t->auto_triggers=g->trigger_count;t->auto_preserved=g->preserved_token_count;
    t->prefix_verified=true;t->auto_saved=true;ok=true;
finish:
    destination_close(&dest);free(data);return ok;
}
static bool hepta_lfm3_inputs_unchanged(void){
    HeptaLfm3Tools *t=&hepta_lfm3_tools;if(!t->enabled)return true;
    t->metadata_unchanged=input_unchanged(&t->dialogue)&&input_unchanged(&t->policy);
    return t->metadata_unchanged;
}
static void hepta_write_lfm3_tools(FILE *f){
    HeptaLfm3Tools *t=&hepta_lfm3_tools;if(!t->enabled)return;
    fprintf(f,"\"%s\":{\"schema\":\"%s\",\"dialogue_file\":",t->dialect->key,t->dialect->native_schema);json_string(f,t->dialogue_path[0]?t->dialogue_path:NULL);
    fputs(",\"dialogue_sha256\":",f);json_string(f,t->dialogue.digest[0]?t->dialogue.digest:NULL);fprintf(f,",\"dialogue_bytes\":%zu",t->dialogue.size);
    const char *keys[]={"task_id","observation_id","owner_sha256","target_sha256","background_generation","controller_grammar_sha256","transport_grammar_sha256"};
    for(size_t i=0;i<7;i++){fprintf(f,",\"%s\":",keys[i]);json_string(f,t->fields[i+1]);}
    fputs(",\"tools_json_sha256\":",f);json_string(f,t->tools_sha[0]?t->tools_sha:NULL);
    fprintf(f,",\"history_entries\":%d,\"history_omitted\":%d,\"message_count\":%d,\"assistant_tool_call_count\":%d,\"tool_result_count\":%d,\"enable_thinking\":false,\"parallel_tool_calls\":false,\"generation_prefix_verified\":%s,\"input_metadata_unchanged\":%s,\"formatted_prompt_file\":",t->history,t->omitted,t->message_count,t->history,t->tool_results,t->prefix_verified?"true":"false",t->metadata_unchanged?"true":"false");
    json_string(f,t->formatted_path[0]?t->formatted_path:NULL);fputs(",\"formatted_prompt_sha256\":",f);json_string(f,t->formatted_sha[0]?t->formatted_sha:NULL);
    fprintf(f,",\"formatted_prompt_bytes\":%zu,\"sdk_auto_grammar\":",t->formatted_bytes);
    if(!t->auto_saved)fputs("null",f);
    else{
        fputs("{\"file\":",f);json_string(f,t->auto_path);fputs(",\"sha256\":",f);json_string(f,t->auto_sha);
        fprintf(f,",\"bytes\":%zu,\"grammar_type\":%d,\"lazy\":%s,\"grammar_sha256\":",t->auto_bytes,t->auto_type,t->auto_lazy?"true":"false");
        json_string(f,t->auto_grammar_sha[0]?t->auto_grammar_sha:NULL);fprintf(f,",\"grammar_bytes\":%zu,\"generation_prompt\":",t->auto_grammar_bytes);json_string(f,t->auto_generation);
        fputs(",\"generation_prompt_sha256\":",f);json_string(f,t->auto_generation_sha[0]?t->auto_generation_sha:NULL);
        fprintf(f,",\"generation_prompt_bytes\":%zu,\"trigger_count\":%d,\"preserved_token_count\":%d}",t->auto_generation_bytes,t->auto_triggers,t->auto_preserved);
    }
    fputs(",\"sampler_grammar_source\":\"controller_xml_gbnf\"},",f);
}
