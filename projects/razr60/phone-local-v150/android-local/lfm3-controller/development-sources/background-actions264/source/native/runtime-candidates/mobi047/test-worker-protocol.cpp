#include "worker-protocol.h"
#include <cassert>
#include <iostream>
#include <functional>
using namespace hepta_mobi;
static size_t checks=0;
static void rejected(const std::function<void()> & f) {
    bool failed=false;try{f();}catch(const std::exception&){failed=true;}
    assert(failed);++checks;
}
int main() {
    Options o;o.task_id=std::string(32,'1');o.worker_generation=std::string(32,'2');
    o.display_lease_sha256=std::string(64,'a');o.display_id=77;o.context_tokens=8192;
    Json run{{"schema",control_schema},{"op","run"},{"task_id",o.task_id},
        {"worker_generation",o.worker_generation},{"request_id",std::string(32,'3')},
        {"request_sequence",1},{"observation_sha256",std::string(64,'b')},
        {"grammar_sha256",std::string(64,'c')},{"display_id",77},{"display_lease_sha256",o.display_lease_sha256},
        {"prompt_sha256",std::string(64,'d')},{"system_sha256",std::string(64,'e')},{"max_tokens",256},{"timeout_ms",240000}};
    auto normal=parse_control(run.dump());assert(normal==run);++checks;
    for(auto it=run.begin();it!=run.end();++it){auto missing=run;missing.erase(it.key());rejected([&]{parse_control(missing.dump());});}
    auto extra=run;extra["arbitrary_model_path"]="/tmp/x";rejected([&]{parse_control(extra.dump());});
    auto duplicated=run.dump();duplicated.insert(1,"\"op\":\"run\",");rejected([&]{parse_control(duplicated);});
    rejected([&]{parse_control(std::string(4097,' '));});
    rejected([&]{parse_control("[]");});
    for(const char* field:{"request_sequence","display_id","max_tokens","timeout_ms"}){
        for(const Json& invalid:{Json(1.0),Json("1"),Json(true),Json(-1),Json(UINT64_MAX)}){
            auto changed=run;changed[field]=invalid;ProtocolAdmission gate(o);
            rejected([&]{gate.admit(changed,false);});
        }
    }
    for(const char* field:{"request_id","observation_sha256","grammar_sha256","prompt_sha256","system_sha256",
                          "task_id","worker_generation","display_lease_sha256"}){
        auto changed=run;changed[field]="foreign";ProtocolAdmission gate(o);rejected([&]{gate.admit(changed,false);});
    }
    for(int display:{0,1,76}){auto changed=run;changed["display_id"]=display;ProtocolAdmission gate(o);rejected([&]{gate.admit(changed,false);});}
    ProtocolAdmission gate(o);rejected([&]{gate.admit(run,true);});
    auto first=gate.admit(run,false);assert(first.binding.request_sequence==1);++checks;
    rejected([&]{gate.admit(run,false);});
    auto same_id=run;same_id["request_sequence"]=2;rejected([&]{gate.admit(same_id,false);});
    auto next=run;next["request_sequence"]=2;next["request_id"]=std::string(32,'4');gate.admit(next,false);++checks;
    gate.close();next["request_sequence"]=3;next["request_id"]=std::string(32,'5');rejected([&]{gate.admit(next,false);});
    for(const char* op:{"cancel","close"}){
        Json control{{"schema",control_schema},{"op",op},{"task_id",o.task_id},{"worker_generation",o.worker_generation}};
        auto parsed=parse_control(control.dump());ProtocolAdmission p(o);p.owns(parsed);++checks;
        parsed["worker_generation"]=std::string(32,'f');rejected([&]{p.owns(parsed);});
        parsed["request_id"]=std::string(32,'6');rejected([&]{parse_control(parsed.dump());});
    }
    std::cout<<"PASS "<<checks<<" strict private IPC cases; replay, foreign ownership, cover/main, bounds, cancellation identity\n";
}
