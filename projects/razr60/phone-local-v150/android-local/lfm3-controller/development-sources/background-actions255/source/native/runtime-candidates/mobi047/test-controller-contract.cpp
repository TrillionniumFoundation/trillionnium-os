#include "controller-contract.h"
#include <cassert>
#include <iostream>
#include <limits>

using namespace hepta_mobi;

template<class Function> void rejects(Function function) {
    bool rejected = false;
    try { function(); } catch (const std::exception &) { rejected = true; }
    assert(rejected);
}

int main() {
    const std::string task(32, '1'), generation(32, '2'), lease(64, 'a');
    Binding b;
    b.task_id=task; b.worker_generation=generation; b.request_id=std::string(32,'b');
    b.observation_sha256=std::string(64,'c'); b.grammar_sha256=std::string(64,'d');
    b.display_lease_sha256=lease; b.display_id=18; b.request_sequence=1;
    rejects([&]{RequestGate invalid(task,generation,0,lease);});
    rejects([&]{RequestGate invalid(task,generation,1,lease);});
    rejects([&]{RequestGate invalid(task,generation,-1,lease);});
    rejects([&]{RequestGate invalid(task,generation,18,"");});
    RequestGate gate(task,generation,18,lease);
    assert(gate.owns(task,generation) && !gate.owns(task,std::string(32,'3')));
    auto changed=b; changed.worker_generation=std::string(32,'3');
    rejects([&]{gate.admit(changed,115,256,2048);});
    changed=b; changed.display_id=0; rejects([&]{gate.admit(changed,115,256,2048);});
    changed=b; changed.display_lease_sha256=std::string(64,'e'); rejects([&]{gate.admit(changed,115,256,2048);});
    changed=b; changed.grammar_sha256.clear(); rejects([&]{gate.admit(changed,115,256,2048);});
    changed=b; changed.observation_sha256.clear(); rejects([&]{gate.admit(changed,115,256,2048);});
    rejects([&]{gate.admit(b,5000,256,2048);});
    rejects([&]{gate.admit(b,std::numeric_limits<size_t>::max(),256,2048);});
    rejects([&]{gate.admit(b,1537,256,2048);});
    gate.admit(b,1536,256,2048);
    rejects([&]{gate.admit(b,115,256,2048);});
    changed=b; changed.request_sequence=2; rejects([&]{gate.admit(changed,115,256,2048);});
    changed.request_id=std::string(32,'e'); gate.admit(changed,115,256,2048);
    gate.close(); changed.request_id=std::string(32,'f'); changed.request_sequence=3;
    rejects([&]{gate.admit(changed,115,256,2048);});
    RequestGate full(task,generation,18,lease);
    full.admit(b,5000,256,8192);
    std::cout << "PASS controller gate: virtual display, owner, sequence, request reuse, exact context and terminal rejection\n";
}
