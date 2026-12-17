#include <algorithm>
#include <cstdint>
#include <iostream>
#include <set>
#include <stdexcept>
#include <string>
#include <vector>
@PRODUCTION_POLICY@
using namespace resident_v2_policy;
static int checks=0,cases=0;
static void check(bool yes,const char *why){++checks;if(!yes)throw std::runtime_error(why);}
template<class F>static void reject(F f,const char *why){bool refused=false;try{f();}catch(const std::exception&){refused=true;}check(refused,why);}
static const std::string gen(32,'a'),task(32,'b'),req(32,'c'),nonce(32,'d'),sha(64,'e');
static std::string run_line(unsigned seq=1,std::string rid=req,std::string n=nonce){
    return "RUN_V2 "+gen+" "+task+" "+rid+" "+std::to_string(seq)+" "+n+" "+sha;
}
static Command run(unsigned seq=1,std::string rid=req,std::string n=nonce){return parse(run_line(seq,rid,n),gen,task);}
static Command close(unsigned seq,uint64_t deadline){return parse("CLOSE_V2 "+gen+" "+task+" "+std::to_string(seq)+" "+std::to_string(deadline),gen,task);}
static Counts complete(unsigned n){
    Counts c;c.model_hash_rounds=c.runtime_hash_rounds=n;c.model_loads=c.vision_loads=1;
    c.contexts_created=c.contexts_freed=c.bitmaps_created=c.bitmaps_freed=n;
    c.chunks_created=c.chunks_freed=c.samplers_created=c.samplers_freed=n;return c;
}
int main(){
 try{
    {++cases;const auto c=run();check(c.kind==Command::Run,"run kind");check(c.sequence==1,"seq");
     check(c.request==req&&c.nonce==nonce&&c.manifest_sha==sha,"input binding");
     auto end=close(0,1000);check(end.kind==Command::Close&&end.sequence==0&&end.close_deadline==1000,"close exact");}
    {++cases;for(const auto&s:std::vector<std::string>{""," "," "+run_line(),run_line()+" ",run_line()+" extra",
      "RUN_V2  "+gen+" "+task+" "+req+" 1 "+nonce+" "+sha,
      run_line()+"\n",run_line()+"\r",run_line()+"\t",std::string(257,'a')}){
       reject([&]{parse(s,gen,task);},"malformed frame accepted");}
     std::string s=run_line();s[3]=char(0);reject([&]{parse(s,gen,task);},"NUL accepted");
     s=run_line();s[3]=char(200);reject([&]{parse(s,gen,task);},"nonASCII accepted");}
    {++cases;reject([&]{parse(run_line(),task,gen);},"foreign owner");
     reject([&]{parse(run_line(),gen,gen);},"colliding owner");
     reject([&]{run(0);},"zero seq");reject([&]{run(65);},"too many seq");
     for(const auto&s:std::vector<std::string>{"01","-1","+1","1x","18446744073709551616"})
       reject([&]{parse("RUN_V2 "+gen+" "+task+" "+req+" "+s+" "+nonce+" "+sha,gen,task);},"bad number");
     reject([&]{run(1,gen);},"request=gen");reject([&]{run(1,task);},"request=task");
     reject([&]{run(1,req,req);},"nonce=request");reject([&]{run(1,req,gen);},"nonce=gen");
     reject([&]{run(1,req,std::string(32,'G'));},"uppercase id");
     reject([&]{parse("RUN_V2 "+gen+" "+task+" "+req+" 1 "+nonce+" "+std::string(64,'z'),gen,task);},"bad digest");}
    {++cases;Cycle c;c.start(run(),1000,100);check(c.phase()==Cycle::Running&&c.pending()==1&&c.deadline()==1000,"original active state");
     reject([&]{c.start(run(2,std::string(32,'1'),std::string(32,'2')),2000,200);},"overlap renewed deadline");
     check(c.deadline()==1000&&c.sequence()==0,"refused overlap altered original");
     c.begin_retirement(800);c.retire(complete(1),true,900);check(c.phase()==Cycle::Idle&&c.pending()==0&&c.sequence()==1,"retired idle");
     check(c.deadline()==1000,"retirement renewed deadline");
     c.start(run(2,std::string(32,'1'),std::string(32,'2')),3000,1100);c.begin_retirement(1200);c.retire(complete(2),true,1300);
     c.begin_close(close(2,5000),1400);c.closed(1600);check(c.phase()==Cycle::Closed,"real close state");}
    {++cases;for(uint64_t now:{uint64_t(1000),uint64_t(1001)}){
      Cycle c;c.start(run(),1000,100);reject([&]{c.begin_retirement(now);},"late retire");
      check(c.deadline()==1000&&c.sequence()==0,"late changed deadline");
      Cycle d;d.start(run(),1000,100);d.begin_retirement(800);reject([&]{d.retire(complete(1),true,now);},"late publication");
      check(d.sequence()==0,"late accepted");
     }
     Cycle c;reject([&]{c.start(run(),100,100);},"equal original deadline");
     reject([&]{c.start(run(),120000000101ULL,100);},"excessive original deadline");
     c.start(run(),1000,100);c.check(500);reject([&]{c.check(499);},"backward clock");}
    {++cases;for(int missing=0;missing<12;++missing){
      Cycle c;c.start(run(),1000,100);c.begin_retirement(500);Counts x=complete(1);
      uint32_t *fields[]={&x.model_hash_rounds,&x.runtime_hash_rounds,&x.model_loads,&x.vision_loads,
        &x.contexts_created,&x.contexts_freed,&x.bitmaps_created,&x.bitmaps_freed,
        &x.chunks_created,&x.chunks_freed,&x.samplers_created,&x.samplers_freed};
      *fields[missing]=0;reject([&]{c.retire(x,true,600);},"incomplete resources/hash accepted");
      check(c.sequence()==0&&c.phase()==Cycle::Retiring,"partial accepted");
     }
     Cycle c;c.start(run(),1000,100);c.begin_retirement(500);
     reject([&]{c.retire(complete(1),false,600);},"callback not detached");
     Counts reused=complete(1);reused.contexts_created=reused.contexts_freed=0;
     reject([&]{c.retire(reused,true,600);},"reused context accepted");}
    {++cases;Cycle c;c.start(run(),1000,100);c.begin_retirement(500);c.retire(complete(1),true,600);
     reject([&]{c.start(run(),2000,1100);},"replayed seq");
     reject([&]{c.start(run(3,std::string(32,'1'),std::string(32,'2')),2000,1100);},"skipped seq");
     reject([&]{c.start(run(2,req,std::string(32,'2')),2000,1100);},"reused request id");
     reject([&]{c.start(run(2,std::string(32,'1'),nonce),2000,1100);},"reused nonce");}
    {++cases;Cycle c;c.start(run(),1000,100);
     reject([&]{c.begin_close(close(0,2000),200);},"close active");
     c.begin_retirement(400);c.retire(complete(1),true,500);
     reject([&]{c.begin_close(close(0,2000),600);},"close wrong seq");
     reject([&]{c.begin_close(close(1,600),600);},"close expired");
     reject([&]{c.begin_close(close(1,24000000601ULL),600);},"extended close");
     c.begin_close(close(1,2000),600);reject([&]{c.closed(2000);},"close after original grace");}
    {++cases;Cycle c;c.fail();reject([&]{c.start(run(),1000,100);},"failed task restarted");
     reject([&]{c.begin_close(close(0,1000),100);},"failed task forged orderly close");
     reject([&]{c.retire(complete(1),true,100);},"failed task retired request");
     Cycle empty;empty.begin_close(close(0,1000),100);empty.closed(200);check(empty.phase()==Cycle::Closed,"no-request owned close");}
    {++cases;Cycle c;for(unsigned n=1;n<=64;++n){
      std::string id(32,'c'),tok(32,'d');const char hex[]="0123456789abcdef";
      id[30]=hex[n>>4];id[31]=hex[n&15];tok[30]=hex[n>>4];tok[31]=hex[n&15];
      const uint64_t start=1000*n;c.start(run(n,id,tok),start+900,start);
      c.begin_retirement(start+100);c.retire(complete(n),true,start+200);
      check(c.sequence()==n,"sequence counter");
     }check(c.sequence()==64,"bounded maximum");}
    std::cout<<"{\"passed\":true,\"cases\":"<<cases<<",\"checks\":"<<checks
      <<",\"actual_production_policy_executed\":true,\"sdk_resources_executed\":false,\"phone_contacted\":false}\n";
    return 0;
 }catch(const std::exception&e){std::cerr<<e.what()<<"\n";return 1;}
}
