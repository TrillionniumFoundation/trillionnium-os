#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <csignal>
#include <stdexcept>
#include <string>
#include <functional>
#include <initializer_list>
#include <sys/types.h>
static uint64_t test_now=1000000000ULL;
static uid_t test_uid=10001,test_euid=10001;
static pid_t test_ppid=321;
static volatile sig_atomic_t interrupted=0;
static uint64_t hv_now(){return test_now;}
static uid_t fake_getuid(){return test_uid;}
static uid_t fake_geteuid(){return test_euid;}
static pid_t fake_getppid(){return test_ppid;}
#define getuid fake_getuid
#define geteuid fake_geteuid
#define getppid fake_getppid
static void need(bool b,const char *s){if(!b)throw std::runtime_error(s);}
struct Failure:std::runtime_error{int code;Failure(int c,const char*s):std::runtime_error(s),code(c){}};
struct Request{
    pid_t parent=321;uid_t uid=10001;
    uint64_t began=1000000000ULL,deadline=10000000000ULL;
    std::string generation="host-unit",id="policy";
    mutable unsigned authoritative_checks=0;
    bool identities_valid=true;
    uint64_t check_cost=0;
    bool break_clock=false;
    void check()const{
        ++authoritative_checks;
        need(identities_valid,"host injected authority rejection");
        test_now+=check_cost;
        if(break_clock)test_now=0;
    }
/* HEPTA_EXACT_PRODUCTION_HASH_FENCE */

};
static unsigned assertions=0,cases=0;
#define ASSERT(x) do{++assertions;if(!(x)){std::fprintf(stderr,"ASSERT %d: %s\n",__LINE__,#x);std::exit(1);}}while(0)
static void reset(){test_now=1000000000ULL;test_uid=test_euid=10001;test_ppid=321;interrupted=0;}
template<class F>static void scenario(F f){reset();f();++cases;}
static bool throws(const std::function<void()>& f){try{f();return false;}catch(...){return true;}}
int main(){
    scenario([]{Request r;Request::HashFence f(r,"short");f.full();ASSERT(f.full_checks==1);ASSERT(Request::HashFence::progress(&f)==1);f.full();ASSERT(f.full_checks==2);ASSERT(!f.failed);});
    scenario([]{uint64_t total=0;for(unsigned count:{2266u,798u}){Request r;Request::HashFence f(r,"weights");f.full();for(unsigned i=0;i<count;++i){++test_now;ASSERT(Request::HashFence::progress(&f)==1);}f.full();ASSERT(f.callbacks==count);ASSERT(f.full_checks==count/16+2);total+=f.full_checks;}ASSERT(total==194);});
    scenario([]{Request r;Request::HashFence f(r,"sixteen");f.full();for(int i=0;i<15;++i)ASSERT(Request::HashFence::progress(&f)==1);ASSERT(r.authoritative_checks==1);ASSERT(Request::HashFence::progress(&f)==1);ASSERT(r.authoritative_checks==2);});
    scenario([]{Request r;Request::HashFence f(r,"eight-ms");f.full();test_now+=7999999;ASSERT(Request::HashFence::progress(&f)==1);ASSERT(f.full_checks==1);++test_now;ASSERT(Request::HashFence::progress(&f)==1);ASSERT(f.full_checks==2);});
    scenario([]{Request r;Request::HashFence f(r,"signal");f.full();interrupted=SIGTERM;ASSERT(Request::HashFence::progress(&f)==0);ASSERT(f.failed);interrupted=0;ASSERT(Request::HashFence::progress(&f)==0);ASSERT(throws([&]{f.full();}));});
    scenario([]{Request r;Request::HashFence f(r,"deadline-equal");f.full();test_now=r.deadline;ASSERT(Request::HashFence::progress(&f)==0);ASSERT(f.failed);ASSERT(r.deadline==10000000000ULL);});
    scenario([]{Request r;Request::HashFence f(r,"deadline-past");f.full();test_now=r.deadline+1;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"clock-zero");f.full();test_now=0;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"clock-backward");f.full();--test_now;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"uid");f.full();test_uid=10002;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"euid");f.full();test_euid=10002;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"parent");f.full();test_ppid=322;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;r.identities_valid=false;Request::HashFence f(r,"initial-unknown");ASSERT(throws([&]{f.full();}));ASSERT(f.failed);r.identities_valid=true;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"batch-unknown");f.full();r.identities_valid=false;for(int i=0;i<15;++i)ASSERT(Request::HashFence::progress(&f)==1);ASSERT(Request::HashFence::progress(&f)==0);ASSERT(f.failed);r.identities_valid=true;ASSERT(Request::HashFence::progress(&f)==0);});
    scenario([]{Request r;Request::HashFence f(r,"final-unknown");f.full();ASSERT(Request::HashFence::progress(&f)==1);r.identities_valid=false;ASSERT(throws([&]{f.full();}));ASSERT(f.failed);});
    scenario([]{Request r;Request::HashFence f(r,"final-signal");f.full();ASSERT(Request::HashFence::progress(&f)==1);interrupted=SIGINT;ASSERT(throws([&]{f.full();}));ASSERT(f.failed);});
    scenario([]{Request r;Request::HashFence f(r,"final-deadline");f.full();ASSERT(Request::HashFence::progress(&f)==1);test_now=r.deadline;ASSERT(throws([&]{f.full();}));ASSERT(f.failed);});
    scenario([]{Request r;Request::HashFence f(r,"full-overrun");r.check_cost=r.deadline-r.began;ASSERT(throws([&]{f.full();}));ASSERT(f.failed);});
    scenario([]{Request r;Request::HashFence f(r,"full-clock-loss");r.break_clock=true;ASSERT(throws([&]{f.full();}));ASSERT(f.failed);});
    scenario([]{Request r;r.check_cost=1234;Request::HashFence f(r,"duration");f.full();ASSERT(f.full_check_ns==1234);ASSERT(Request::HashFence::progress(&f)==1);f.full();ASSERT(f.full_check_ns==2468);});
    std::printf("{\"schema\":\"hepta.model-hash-fence-policy-unit.v1\",\"cases\":%u,\"assertions\":%u,\"passed\":true,\"authority_oracle\":\"explicit injected Request::check; not Android process qualification\",\"actual_1mib_hv_pin_implementation_tested_separately\":true,\"phone_contacted\":false,\"model_inference_performed\":false}\n",cases,assertions);
}
