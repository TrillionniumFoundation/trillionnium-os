#pragma once
// A bounded Qwen4 text/tool dialect. This file has no Android effects or model loader.
#include <nlohmann/json.hpp>
#include <algorithm>
#include <array>
#include <functional>
#include <map>
#include <set>
#include <stdexcept>
#include <string>
#include <vector>

namespace hepta_qwen4 {
using J=nlohmann::ordered_json;
using Hash=std::function<std::string(const std::string &)>;
inline constexpr const char * schema="hepta.qwen4-general-tools.v1";
inline constexpr const char * magic="HEPTA_QWEN4_TOOLS_V1\n";
inline constexpr const char * marker="# hepta.qwen4-general-tools.v1\n";
inline constexpr const char * open="<tool_call>\n<function=hepta_action>\n<parameter=decision>\n";
inline constexpr const char * close="\n</parameter>\n</function>\n</tool_call>";
inline constexpr const char * prefix="<|im_start|>assistant\n<think></think>";
inline const std::array<std::string,6> controls={"<|im_start|>","<|im_end|>","<think>","</think>","<tool_call>","</tool_call>"};
inline void need(bool ok,const char *why){if(!ok)throw std::invalid_argument(why);}
inline bool hex(const std::string&s,size_t n){return s.size()==n&&std::all_of(s.begin(),s.end(),[](char c){return (c>='0'&&c<='9')||(c>='a'&&c<='f');});}
inline J json(const std::string&s){
    need(!s.empty()&&s.size()<=65536&&s.find('\0')==std::string::npos,"bounded Qwen4 JSON");
    std::map<int,std::set<std::string>> keys;
    return J::parse(s,[&](int d,J::parse_event_t e,J&v){
        need(d<=24,"Qwen4 JSON depth");
        if(e==J::parse_event_t::object_start)keys[d+1].clear();
        if(e==J::parse_event_t::key)need(keys[d].insert(v.get<std::string>()).second,"duplicate Qwen4 JSON key");
        return true;
    });
}
struct Bound {
    std::string task,observation,owner_sha,target,generation,controller_grammar_sha,transport_grammar_sha,prompt_sha,system_sha;
};
struct Segment {std::string text,tag;bool special=false;};
struct Prior {std::array<std::string,6> fields;J arguments,result;};
struct Dialogue {
    Bound bound;std::string owner,tools_text;J tools,messages;
    std::vector<Prior>history;size_t omitted=0;
};
class Wire {
    const std::string&s;size_t at;
public:
    explicit Wire(const std::string&v):s(v),at(std::char_traits<char>::length(magic)){
        need(s.size()<=65536&&s.rfind(magic,0)==0,"independent Qwen4 wire magic required");
    }
    std::string field(size_t maximum=65536){
        size_t start=at,n=0;while(at<s.size()&&s[at]>='0'&&s[at]<='9'){
            need(at-start<6&&n<=(maximum-static_cast<size_t>(s[at]-'0'))/10,"wire length overflow");n=n*10+s[at++]-'0';
        }
        need(at>start&&!(at-start>1&&s[start]=='0')&&at<s.size()&&s[at++]==':'&&n<=maximum&&n<s.size()-at,"canonical bounded wire field");
        auto value=s.substr(at,n);at+=n;need(s[at++]=='\n'&&value.find('\0')==std::string::npos,"wire delimiter or NUL");return value;
    }
    void end(){need(s.substr(at)=="END\n","exact Qwen4 packet termination");}
};
inline size_t count(const std::string&s,size_t maximum){
    need(!s.empty()&&s.size()<=2&&!(s.size()>1&&s[0]=='0'),"canonical history count");size_t n=0;
    for(char c:s){need(c>='0'&&c<='9',"numeric history count");n=n*10+c-'0';}need(n<=maximum,"history count bound");return n;
}
inline std::string literal(const std::string&s){
    std::string out="\"";for(char c:s){switch(c){case '\\':out+="\\\\";break;case '"':out+="\\\"";break;case '\n':out+="\\n";break;case '\r':out+="\\r";break;case '\t':out+="\\t";break;default:out+=c;}}return out+'"';
}
inline Dialogue parse(const std::string&packet,const Bound&b,const std::string&prompt,const std::string&system,
        const std::string&policy,const std::string&transport,const Hash&sha){
    need(sha&&hex(b.task,32)&&hex(b.owner_sha,64)&&hex(b.target,64)&&!b.observation.empty()&&!b.generation.empty(),"task/observation binding required");
    Wire wire(packet);Dialogue d;d.bound=b;
    std::array<std::string,14>f;for(auto&v:f)v=wire.field();
    need(f[0]==schema&&f[1]==b.task&&f[2]==b.observation&&f[3]==b.owner_sha&&f[4]==b.target&&f[5]==b.generation
        &&f[6]==b.controller_grammar_sha&&f[7]==b.transport_grammar_sha&&f[8]==b.prompt_sha&&f[9]==b.system_sha,
        "Qwen4 packet differs from original task/observation/grammar/prompt");
    need(sha(policy)==f[6]&&sha(transport)==f[7]&&sha(prompt)==f[8]&&sha(system)==f[9]&&sha(f[11])==b.owner_sha,"original input SHA differs");
    const std::string wrapper=std::string(marker)+"root ::= "+literal(open)+" decision "+literal(close)+"\ndecision ::= ";
    need(policy.rfind("root ::= ",0)==0&&transport.rfind(wrapper,0)==0,"Qwen4 controller XML wrapper required");
    d.tools_text=f[10];d.tools=json(f[10]);d.owner=f[11];d.omitted=count(f[12],20);const size_t n=count(f[13],8);
    need(d.owner.size()>0&&d.owner.size()<=1600&&d.tools_text.size()<=24576&&n+d.omitted<=20,"bounded owner/tools/history");
    need(d.tools.is_array()&&d.tools.size()==1&&d.tools[0].at("type")=="function","exactly one typed tool");
    const auto&fn=d.tools[0].at("function");const auto&params=fn.at("parameters");
    need(fn.at("name")=="hepta_action"&&params.at("type")=="object"&&params.at("additionalProperties")==false
        &&params.at("required")==J::array({"decision"})&&params.at("properties").size()==1
        &&params.at("properties").at("decision").at("type")=="object","decision is one typed object, never a JSON string");
    const auto current=json(prompt);need(current.at("owner")==d.owner&&current.at("observation_id")==b.observation,"current prompt identity differs");
    size_t bytes=0;std::set<std::string>runs;
    for(size_t i=0;i<n;i++){
        Prior p;for(auto&v:p.fields){v=wire.field(6144);bytes+=v.size();}need(bytes<=6144,"bounded actual accepted suffix");
        need(hex(p.fields[0],32)&&runs.insert(p.fields[0]).second&&!p.fields[1].empty(),"unique prior model/observation");
        p.arguments=json(p.fields[2]);p.result=json(p.fields[5]);
        need(p.arguments.is_object()&&p.arguments.size()==1&&p.arguments.at("decision").is_object(),"typed historical decision");
        const auto&a=p.arguments.at("decision");const auto&r=p.result;
        need(a.at("observation_id")==p.fields[1]&&a.at("package")==current.at("package")
            &&r.at("schema")=="hepta.qwen4-accepted-tool-result.v1"&&r.at("task_id")==b.task&&r.at("owner_sha256")==b.owner_sha
            &&r.at("generation")==b.generation&&r.at("target_sha256")==b.target&&r.at("source_observation_id")==p.fields[1]
            &&r.at("model_run_id")==p.fields[0]&&r.at("action")==a.at("action")&&r.at("accepted")==true
            &&r.at("business_success_verified")==false&&hex(r.at("returned_receipt_sha256").get<std::string>(),64),"actual accepted-result history binding");
        need(p.fields[3].empty()&&p.fields[4].empty(),"this nonthinking typed producer has no hidden assistant content");d.history.push_back(std::move(p));
    }
    wire.end();d.messages=J::array({{{"role","system"},{"content",system}}});
    if(n){
        d.messages.push_back({{"role","user"},{"content",d.owner}});
        for(const auto&p:d.history){
            J call={{"type","function"},{"id",p.fields[0]},{"function",{{"name","hepta_action"},{"arguments",p.arguments}}}};
            d.messages.push_back({{"role","assistant"},{"content",""},{"reasoning_content",""},{"tool_calls",J::array({call})}});
            d.messages.push_back({{"role","tool"},{"tool_call_id",p.fields[0]},{"content",p.fields[5]}});
        }
    }
    d.messages.push_back({{"role","user"},{"content",prompt}});return d;
}
// Mirrors the documented Qwen4 text-only segment boundaries. The runtime must
// also compare the joined bytes with the actual GGUF's SDK-rendered template.
inline std::string spaced(const J&j){
    if(j.is_object()){std::string s="{";bool first=true;for(auto it=j.begin();it!=j.end();++it){if(!first)s+=", ";first=false;s+=J(it.key()).dump()+": "+spaced(it.value());}return s+"}";}
    if(j.is_array()){std::string s="[";bool first=true;for(const auto&v:j){if(!first)s+=", ";first=false;s+=spaced(v);}return s+"]";}
    need(!j.is_number_float(),"typed action/schema subset has no floating-point serializer ambiguity");return j.dump(-1,' ',false);
}
inline std::vector<Segment> render(const Dialogue&d){
    std::vector<Segment>s;auto add=[&](const std::string&text,bool special,const char*tag){if(!text.empty())s.push_back({text,tag,special});};
    add("<|im_start|>system\n",true,"sys/role");add("Reasoning effort is set to off.",false,"sys/content");add("\n\n",true,"sys/sep");
    add("# Tools\n\nYou may call one or more functions to assist with the user query.\n\nYou are provided with function signatures within <tools></tools> XML tags:\n<tools>\n",true,"tools/prose");
    for(const auto&t:d.tools){add(spaced(t),false,"tools/schema");add("\n",true,"tools/sep");}
    add("</tools>\n\nIf you choose to call a function, use exactly this format:\n",true,"tools/prose2");
    add("<tool_call>\n",true,"tools/ex");
    add("<function={function-name}>\n<parameter={parameter-name}>\n{parameter-value}\n</parameter>\n</function>\n",false,"tools/ex");
    add("</tool_call>",true,"tools/ex");add("<|im_end|>\n",true,"sys/role");
    for(const auto&m:d.messages){
        const std::string role=m.at("role");need(role=="system"||role=="user"||role=="tool"||role=="assistant","bounded message roles");
        add("<|im_start|>"+role+"\n",true,"message/role");
        if(role=="assistant"){
            need(m.at("content")==""&&m.at("reasoning_content")=="","bounded actual assistant state");
            add("<think>",true,"asst/think");add("</think>",true,"asst/think");
            const auto&calls=m.at("tool_calls");need(calls.size()==1,"one actual historical tool call");
            const auto&fn=calls[0].at("function");const auto&args=fn.at("arguments");
            need(fn.at("name")=="hepta_action"&&args.is_object()&&args.size()==1&&args.at("decision").is_object(),"typed historical function arguments");
            add("<tool_call>\n",true,"tc/open");
            add("<function=hepta_action>\n<parameter=decision>\n"+spaced(args.at("decision"))+"\n</parameter>\n</function>\n",false,"tc/body");
            add("</tool_call>",true,"tc/close");add("<|im_end|>",true,"asst/role");add("\n",true,"asst/role");
        }else{
            add(m.at("content").get<std::string>(),false,"message/content");
            add(role=="tool"?"\n<|im_end|>\n":"<|im_end|>\n",true,"message/role");
        }
    }
    add("<|im_start|>assistant\n",true,"gen");add("<think>",true,"gen");add("</think>",true,"gen");return s;
}
inline std::string joined(const std::vector<Segment>&s){std::string out;for(const auto&p:s){need(out.size()+p.text.size()<=262144,"formatted prompt bound");out+=p.text;}return out;}
inline void require_sdk_match(const std::vector<Segment>&s,const std::string&actual){
    need(joined(s)==actual&&actual.size()>=std::char_traits<char>::length(prefix)
        &&actual.compare(actual.size()-std::char_traits<char>::length(prefix),std::string::npos,prefix)==0,
        "actual pinned GGUF SDK template differs from bounded Qwen4 segment renderer");
}
using Tokens=std::vector<int32_t>;
using Tokenize=std::function<Tokens(const std::string&,bool)>;
inline Tokens tokenize_segments(const std::vector<Segment>&s,const std::map<std::string,int32_t>&ids,const Tokenize&tokenize){
    need(ids.size()==controls.size(),"six actual GGUF controls required");std::set<int32_t>unique;
    for(const auto&name:controls){
        const int32_t id=ids.at(name);need(id>=0&&unique.insert(id).second,"unique loaded vocabulary IDs");
        need(tokenize(name,true)==Tokens{id},"loaded special tokenizer differs from fully hashed GGUF IDs");
        const auto plain=tokenize(name,false);need(std::find(plain.begin(),plain.end(),id)==plain.end(),"data can inject a control token");
    }
    Tokens result;for(const auto&p:s){
        auto one=tokenize(p.text,p.special);need(!one.empty()&&result.size()+one.size()<=8192,"full segmented input exceeds context; no truncation");
        if(!p.special)for(int32_t id:one)need(!unique.count(id),"ordinary input data produced protocol token");
        result.insert(result.end(),one.begin(),one.end());
    }return result;
}
inline J normalized_decision(const std::string&raw){
    const size_t a=std::char_traits<char>::length(open),b=std::char_traits<char>::length(close);
    need(raw.size()<=16384&&raw.size()>a+b&&raw.compare(0,a,open)==0&&raw.compare(raw.size()-b,b,close)==0,"one exact Qwen4 tool XML response required");
    auto decision=json(raw.substr(a,raw.size()-a-b));need(decision.is_object(),"decision must be an object, not encoded text");return decision;
}
struct TokenEvent {int32_t decoded,id;};
inline void validate_control_events(const std::string&raw,const std::vector<TokenEvent>&events,int32_t total,
        const std::map<std::string,int32_t>&ids,const std::function<bool(int32_t)>&eog,const std::function<bool(int32_t)>&special){
    normalized_decision(raw);need(events.size()>=3&&events.front().decoded==1&&events.front().id==ids.at("<tool_call>"),"generated open control identity");
    int32_t last=0;size_t end=events.size();
    for(size_t i=0;i<events.size();i++){
        const auto&e=events[i];need(e.decoded>last&&e.decoded<=total,"monotonic actual sampled-token events");last=e.decoded;
        if(eog(e.id)){need(i+1==events.size(),"EOS only at final event");end=i;}
        else if(special(e.id))need((i==0&&e.id==ids.at("<tool_call>"))||(i>0&&e.id==ids.at("</tool_call>")&&i+2>=events.size()),"unexpected generated protocol token");
    }
    need(last==total&&end>1&&events[end-1].id==ids.at("</tool_call>"),"generated close control identity and complete terminal index");
    // Events can omit ordinary incomplete-UTF8 tokens in the upstream streaming
    // API. Never label this vector as a complete generated-token sequence.
}
} // namespace hepta_qwen4
