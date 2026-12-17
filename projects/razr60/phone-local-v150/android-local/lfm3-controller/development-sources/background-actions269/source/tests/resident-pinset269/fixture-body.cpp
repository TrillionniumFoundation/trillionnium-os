struct Input { struct stat before{}; char digest[65]{}; bool unchanged=true; };
bool hv_unchanged(const Input *input){return input&&input->unchanged;}
struct Held { std::string path; Input input; };
const Profile *lfm_profile(){
    for(const auto &p:profiles)if(!std::strcmp(p.id,"lfm3-vl-2b-qad-q4_0"))return &p;
    throw std::runtime_error("actual LFM3 profile unavailable");
}
struct Request {
    std::string native_dir="/fixture/native",files="/fixture/files";
    const Profile *profile=lfm_profile();
    std::vector<std::unique_ptr<Held>> held;
    std::vector<Held *> task_held;
    Held *model=nullptr,*projector=nullptr;
    int checks=0;
    Held *pin(const std::string &base,const Pin &pin,bool model_file){
        const size_t n=sizeof(runtime_pins)/sizeof(runtime_pins[0]);
        size_t index=n+2;
        for(size_t i=0;i<n;++i)if(&pin==&runtime_pins[i])index=i;
        if(&pin==&profile->model)index=n;
        if(&pin==&profile->projector)index=n+1;
        need(index<n+2&&model_file==(index>=n),"fixture accepts only actual manifest/profile pin objects");
        need(base==(model_file?files+"/"+profile->directory:native_dir),"actual producer path changed");
        auto h=std::make_unique<Held>();h->path=base+"/"+pin.name;
        h->input.before.st_dev=7;h->input.before.st_ino=100+index;
        h->input.before.st_size=static_cast<off_t>(pin.bytes);
        std::strcpy(h->input.digest,pin.sha);
        Held *result=h.get();held.push_back(std::move(h));return result;
    }
    void check(){++checks;}
};
struct SessionFields {
    std::string native_dir="/fixture/native",files="/fixture/files";
    const Profile *profile=lfm_profile();
    std::vector<std::unique_ptr<Held>> retained;
    int checks=0;
    void check(){++checks;}
};
// PRODUCTION_FUNCTIONS_INSERTED_HERE
// PRODUCTION_PRODUCER_INSERTED_HERE
int assertions=0;
void check(bool value,const char *why){++assertions;if(!value)throw std::runtime_error(why);}
template<class F> void refused(F action,const std::string &message){
    try{action();}catch(const std::runtime_error &e){check(std::string(e.what())==message,"wrong production refusal");return;}
    throw std::runtime_error("invalid pin cohort was accepted");
}
std::vector<std::string> cases;
template<class F> void run_case(const char *name,F action){action();cases.emplace_back(name);}
void cold_ok(){
    CandidateSession s;Request r;auto fresh=production_fresh(r);
    Held *model=fresh[9],*projector=fresh[10];s.bind_pins(r,fresh);
    check(s.retained.size()==11&&r.held.empty()&&r.task_held.size()==11,"all11 held inputs transferred");
    check(r.model==model&&r.projector==projector&&r.model!=r.projector,"actual model9/projector10 selected");
    check(r.model->path.find(r.profile->model.name)!=std::string::npos
        &&r.projector->path.find(r.profile->projector.name)!=std::string::npos,"selected correct model/profile assets");
    check(r.checks==1&&s.checks==1,"existing post-binding checks retained");
}
void hot_ok(){
    CandidateSession s;Request first;auto a=production_fresh(first);s.bind_pins(first,a);
    Request next;for(const auto &h:s.retained)next.task_held.push_back(h.get());auto b=production_fresh(next);
    s.bind_pins(next,b);
    check(s.retained.size()==11&&next.held.size()==11&&next.task_held.size()==11,"hot original and fresh descriptor cohorts retained");
    check(next.model==first.model&&next.projector==first.projector,"hot uses original verified held descriptors");
    check(next.checks==1&&s.checks==2,"hot post-binding checks retained");
}
template<class M> void cold_refused(M mutate,const char *message){
    CandidateSession s;Request r;auto f=production_fresh(r);mutate(r,f);
    refused([&]{s.bind_pins(r,f);},message);
    check(s.retained.empty()&&r.model==nullptr&&r.projector==nullptr,"invalid cold membership cannot bind model");
}
template<class M> void hot_refused(M mutate,const char *message){
    CandidateSession s;Request first;auto a=production_fresh(first);s.bind_pins(first,a);
    Request r;for(const auto &h:s.retained)r.task_held.push_back(h.get());auto f=production_fresh(r);
    mutate(s,r,f);refused([&]{s.bind_pins(r,f);},message);
    check(r.model==nullptr&&r.projector==nullptr&&r.checks==0,"invalid hot identity cannot rebind model");
}
int main(int argc,char **argv){
    try{
        const size_t actual=sizeof(runtime_pins)/sizeof(runtime_pins[0]);
        check(actual==9,"real production runtime manifest must have9 entries");
        if(argc==2&&!std::strcmp(argv[1],"baseline")){
            BaselineSession s;Request r;auto f=production_fresh(r);
            check(f.size()==11,"unchanged actual producer produces9 runtime plus2 model assets");
            refused([&]{s.bind_pins(r,f);},"complete resident runtime/model pin set required");
            check(s.retained.empty()&&r.model==nullptr&&r.projector==nullptr,"baseline fails before model binding");
            std::cout<<"{\"passed\":true,\"baseline_failure_reproduced\":true,\"error\":\"complete resident runtime/model pin set required\",\"runtime_pins\":9,\"fresh_pins\":11,\"assertions\":"<<assertions<<"}\n";return 0;
        }
        need(argc==2&&!std::strcmp(argv[1],"candidate"),"explicit fixture mode required");
        run_case("complete_real_manifest_cold_bind",cold_ok);
        run_case("complete_real_manifest_hot_bind",hot_ok);
        const char *count="complete resident runtime/model pin set required";
        const char *order="resident ordered runtime/model pin membership differs";
        const char *identity="resident full SHA no longer names held file";
        run_case("missing_runtime",[&]{cold_refused([](auto&,auto &f){f.erase(f.begin()+2);},count);});
        run_case("missing_projector",[&]{cold_refused([](auto&,auto &f){f.pop_back();},count);});
        run_case("extra_pin",[&]{cold_refused([](auto&,auto &f){f.push_back(f[0]);},count);});
        run_case("duplicate_runtime",[&]{cold_refused([](auto&,auto &f){f[2]=f[1];},order);});
        run_case("swapped_runtime_order",[&]{cold_refused([](auto&,auto &f){std::swap(f[0],f[1]);},order);});
        run_case("swapped_model_projector",[&]{cold_refused([](auto&,auto &f){std::swap(f[9],f[10]);},order);});
        run_case("wrong_full_sha",[&]{cold_refused([](auto&,auto &f){f[4]->input.digest[0]=f[4]->input.digest[0]=='a'?'b':'a';},order);});
        run_case("wrong_size",[&]{cold_refused([](auto&,auto &f){++f[4]->input.before.st_size;},order);});
        run_case("hot_same_sha_changed_inode",[&]{hot_refused([](auto&,auto&,auto &f){++f[3]->input.before.st_ino;},identity);});
        run_case("hot_old_held_fd_changed",[&]{hot_refused([](auto &s,auto&,auto&){s.retained[3]->input.unchanged=false;},identity);});
        run_case("hot_fresh_fd_changed",[&]{hot_refused([](auto&,auto&,auto &f){f[3]->input.unchanged=false;},identity);});
        run_case("hot_same_digest_changed_path",[&]{hot_refused([](auto&,auto&,auto &f){f[3]->path+=".changed";},order);});
        std::cout<<"{\"passed\":true,\"runtime_pins\":9,\"fresh_pins\":11,\"cases\":"<<cases.size()<<",\"assertions\":"<<assertions<<",\"case_names\":[";
        for(size_t i=0;i<cases.size();++i)std::cout<<(i?",":"")<<'"'<<cases[i]<<'"';
        std::cout<<"]}\n";return 0;
    }catch(const std::exception &e){std::cerr<<e.what()<<'\n';return 1;}
}
