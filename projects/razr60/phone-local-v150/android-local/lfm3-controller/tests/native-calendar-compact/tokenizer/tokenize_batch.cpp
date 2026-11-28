#include "llama.h"
#include <fstream>
#include <iostream>
#include <string>
#include <vector>
#include <stdexcept>
#include <climits>
static std::string unhex(const std::string &s) {
 if(s.size()%2) throw std::runtime_error("odd hex");std::string r;
 for(size_t i=0;i<s.size();i+=2){unsigned v=0;for(size_t j=0;j<2;++j){char c=s[i+j];v=v*16+(c>='0'&&c<='9'?c-'0':c>='a'&&c<='f'?c-'a'+10:throw std::runtime_error("hex"));}r.push_back(char(v));}return r;
}
int main(int argc,char **argv) {
 if(argc!=3) return 64;
 auto p=llama_model_default_params();p.n_gpu_layers=0;p.vocab_only=true;
 llama_model *m=llama_model_load_from_file(argv[1],p);if(!m)return 70;
 const llama_vocab *v=llama_model_get_vocab(m);
 bool bytes[256]={false};std::vector<int> eog;
 for(int t=0;t<llama_vocab_n_tokens(v);++t){if(llama_vocab_is_eog(v,t))eog.push_back(t);
 char b[64];int n=llama_token_to_piece(v,t,b,64,0,false);if(n==1)bytes[static_cast<unsigned char>(b[0])]=true;}
 int covered=0;for(bool b:bytes)if(b)++covered;
 std::cout<<"{\"type\":\"vocab\",\"vocab_tokens\":"<<llama_vocab_n_tokens(v)<<",\"single_byte_coverage\":"<<covered<<",\"eog_ids\":[";
 for(size_t i=0;i<eog.size();++i){if(i)std::cout<<",";std::cout<<eog[i];}
 std::cout<<"],\"vocab_only\":true,\"model_inference\":false}\n";
 std::ifstream f(argv[2]);std::string line;
 while(std::getline(f,line)){size_t tab=line.find('\t');if(tab==std::string::npos)throw std::runtime_error("tab");auto label=line.substr(0,tab),s=unhex(line.substr(tab+1));
 std::vector<llama_token> ids(s.size()+32);int n=llama_tokenize(v,s.data(),int(s.size()),ids.data(),int(ids.size()),false,false);
 if(n<0||n==INT_MIN)throw std::runtime_error("tokenize");ids.resize(n);
 std::string restored;for(auto id:ids){std::vector<char>b(64);int k=llama_token_to_piece(v,id,b.data(),int(b.size()),0,true);if(k<0){b.resize(-k);k=llama_token_to_piece(v,id,b.data(),int(b.size()),0,true);}if(k<0)throw std::runtime_error("piece");restored.append(b.data(),k);}
 std::cout<<"{\"name\":\""<<label<<"\",\"bytes\":"<<s.size()<<",\"tokens\":"<<n<<",\"tokens_plus_eog\":"<<n+1<<",\"round_trip\":"<<(restored==s?"true":"false")<<",\"ids\":[";
 for(size_t i=0;i<ids.size();++i){if(i)std::cout<<",";std::cout<<ids[i];}std::cout<<"]}\n";
 }
 llama_model_free(m);return 0;
}
