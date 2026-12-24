#include "llama.h"
#include "common/chat.h"
#include "common/json.h"
#include <array>
#include <chrono>
#include <fstream>
#include <iostream>
#include <sstream>
#include <stdexcept>
#include <string>
#include <utility>
static void need(bool x,const char *why){if(!x)throw std::runtime_error(why);}
static std::string read(const char *p){std::ifstream f(p,std::ios::binary);need(bool(f),"input");std::ostringstream s;s<<f.rdbuf();return s.str();}
int main(int argc,char **argv){
 try {
  need(argc==4,"model vectors output");
  llama_backend_init();
  auto mp=llama_model_default_params();mp.vocab_only=true;mp.n_gpu_layers=0;
  llama_model *model=llama_model_load_from_file(argv[1],mp);need(model,"actual GGUF vocabulary metadata");
  std::array<char,64> architecture{},tokenizer{},pre{};
  need(llama_model_meta_val_str(model,"general.architecture",architecture.data(),architecture.size())>0&&std::string(architecture.data())=="gemma4","actual Gemma4 architecture");
  need(llama_model_meta_val_str(model,"tokenizer.ggml.model",tokenizer.data(),tokenizer.size())>0&&std::string(tokenizer.data())=="gemma4","actual Gemma4 tokenizer");
  need(llama_model_meta_val_str(model,"tokenizer.ggml.pre",pre.data(),pre.size())<0,"exact pre-key absence");
  const auto *vocab=llama_model_get_vocab(model);need(vocab,"vocab");
  const char *native_template=llama_model_chat_template(model,nullptr);need(native_template,"actual template");
  auto templates=common_chat_templates_init(model,"");need(bool(templates),"actual template init");
  auto vectors=common_json::parse(read(argv[2]));
  common_json out=common_json::array();
  for(const auto &v:vectors){
   common_chat_templates_inputs chat;
   chat.enable_thinking=false;chat.force_pure_content=true;chat.use_jinja=true;
   chat.add_generation_prompt=true;
   chat.now=std::chrono::system_clock::time_point(std::chrono::milliseconds(1795900000000LL));
   common_chat_msg system;system.role="system";system.content=v.at("system").get<std::string>();
   common_chat_msg user;user.role="user";const auto user_text=v.at("prompt").get<std::string>();
   const std::string marker="<__media__>";
   need(system.content.find(marker)==std::string::npos&&user_text.find(marker)==std::string::npos,"reserved media marker");
   user.content_parts={{"media_marker",marker,""},{"text",user_text,""}};
   chat.messages={std::move(system),std::move(user)};
   const auto rendered=common_chat_templates_apply(templates.get(),chat);
   common_json row={{"name",v.at("name").get<std::string>()},{"system",v.at("system").get<std::string>()},
     {"prompt",user_text},{"rendered",rendered.prompt.str()},{"template_add_bos",llama_vocab_get_add_bos(vocab)}};
   out.push_back(std::move(row));
  }
  common_json report={{"schema","hepta.gemma4visual086.actual-common-template.v1"},{"all_pass",true},
    {"actual_model_vocabulary_loaded",true},{"model_weights_loaded",false},{"actual_pinned_common_chat_executed",true},
    {"template_source",std::string(native_template)},{"vectors",std::move(out)},{"native_inference",false},{"phone_operations",0}};
  std::ofstream f(argv[3],std::ios::binary);need(bool(f),"output");f<<report.dump(2)<<"\n";f.close();
  templates.reset();llama_model_free(model);llama_backend_free();
  std::cout<<"PASS actual GGUF vocabulary + pinned common chat, no inference\n";return 0;
 }catch(const std::exception &e){std::cerr<<e.what()<<"\n";return 1;}
}
