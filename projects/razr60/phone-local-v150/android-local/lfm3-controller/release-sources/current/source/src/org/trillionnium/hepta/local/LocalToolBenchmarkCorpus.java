package org.trillionnium.hepta.local;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** The APK owns this immutable dataset. Private Phone inputs are not Java source or public Git fixtures. */
final class LocalToolBenchmarkCorpus {
    static final String ASSET="local-tool-benchmark/corpus.json";
    final String sha256,kind;private final byte[] original;private final List<Case> cases;
    static final class Case {
        final String id,prompt,promptSha;
        private Case(String id,String prompt){this.id=id;this.prompt=prompt;promptSha=MobiMindContract.sha(prompt.getBytes(StandardCharsets.UTF_8));}
    }
    private LocalToolBenchmarkCorpus(byte[] bytes,String kind,List<Case> cases){
        original=bytes.clone();sha256=MobiMindContract.sha(original);this.kind=kind;this.cases=Collections.unmodifiableList(cases);
    }
    static LocalToolBenchmarkCorpus load(Context context)throws Exception{
        try(InputStream in=context.getAssets().open(ASSET);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[4096];int n;
            while((n=in.read(buffer))!=-1){if(n<0||out.size()>32768-n)throw new IllegalArgumentException("bounded installed diagnostic corpus required");out.write(buffer,0,n);}
            return parse(out.toByteArray());
        }
    }
    static LocalToolBenchmarkCorpus parse(byte[] bytes)throws Exception{
        if(bytes==null||bytes.length==0||bytes.length>32768)throw new IllegalArgumentException("diagnostic corpus size");
        Map<String,Object> value=VlmResultContract.jsonObject(bytes);
        if(!value.keySet().equals(new HashSet<String>(Arrays.asList("schema","kind","cases")))
                ||!"hepta.local-tool-benchmark.input-corpus.v1".equals(value.get("schema"))
                ||!("private_archived".equals(value.get("kind"))||"public_synthetic".equals(value.get("kind")))
                ||!(value.get("cases") instanceof List))throw new IllegalArgumentException("diagnostic corpus schema");
        List<?> rows=(List<?>)value.get("cases");
        if(rows.size()!=LocalToolBenchmarkContract.CASE_IDS.length)throw new IllegalArgumentException("four exact diagnostic cases required");
        List<Case> parsed=new ArrayList<>();
        for(int i=0;i<rows.size();i++){
            if(!(rows.get(i) instanceof Map))throw new IllegalArgumentException("case object");
            Map<?,?> row=(Map<?,?>)rows.get(i);
            if(!row.keySet().equals(new HashSet<String>(Arrays.asList("id","prompt")))
                    ||!LocalToolBenchmarkContract.CASE_IDS[i].equals(row.get("id"))||!(row.get("prompt") instanceof String))
                throw new IllegalArgumentException("case id/order/schema");
            String prompt=(String)row.get("prompt");
            if(prompt.isEmpty()||prompt.getBytes(StandardCharsets.UTF_8).length>16384||prompt.indexOf('\0')>=0)
                throw new IllegalArgumentException("bounded nonempty diagnostic prompt");
            parsed.add(new Case((String)row.get("id"),prompt));
        }
        return new LocalToolBenchmarkCorpus(bytes,(String)value.get("kind"),parsed);
    }
    byte[] bytes(){return original.clone();}
    Case caseAt(int index){if(index<0||index>=cases.size())throw new IllegalArgumentException("case index");return cases.get(index);}
}
