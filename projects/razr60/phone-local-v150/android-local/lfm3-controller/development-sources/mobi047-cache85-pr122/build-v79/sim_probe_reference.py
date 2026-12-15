"""Float32 reference and result admission for the isolated v79 kernel probe."""
import hashlib,json,math,re,struct

KERNELS={'ssm-conv.c':['hvx_ssm_conv_decode_4'],
         'unary-ops.c':['hvx_fwht_stage_pair','hvx_fwht32_pair','hvx_fwht_store32','hvx_fwht_store64']}
def need(ok,message):
    if not ok:raise RuntimeError(message)
def identity(data):
    return {'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
def encode(value):
    return (json.dumps(value,sort_keys=True,indent=2,allow_nan=False)+'\n').encode()
def f32(x):return struct.unpack('<f',struct.pack('<f',x))[0]
def bits(x):return struct.unpack('<I',struct.pack('<f',x))[0]
def value(x):return struct.unpack('<f',struct.pack('<I',x))[0]

def fwht(words,scale):
    out=[f32(value(w)*value(scale)) for w in words];n=len(out)
    need(n in (32,64),'FWHT32/64 only')
    step=1
    while step<n:
        for start in range(0,n,2*step):
            for k in range(step):
                a,b=out[start+k],out[start+k+step]
                out[start+k]=f32(a+b);out[start+k+step]=f32(a-b)
        step*=2
    return out

def ssm(x,w):
    need(len(x)==len(w) and len(x) in (128,256),'SSM dimensions')
    return [f32(math.fsum(f32(value(x[4*c+t])*value(w[4*c+t])) for t in range(4))) for c in range(len(x)//4)]

def cases():
    rows=[]
    for n in (32,64):
        for name in ('zero','sparse','dyadic','underflow','cancellation','large_dyadic'):
            x,w=[],[]
            for c in range(n):
                for t in range(4):
                    if name=='zero':a,b=0.0,float(t+1)
                    elif name=='sparse':a,b=(float(c%7-3) if t==c%4 else 0.0),0.5
                    elif name=='dyadic':
                        a,b=math.ldexp(float((c+t)%7-3),c%5-2),math.ldexp(float(t-1),c%3-2)
                    elif name=='underflow':
                        a,b=math.ldexp(1.0 if (c+t)%2 else -1.0,-70),math.ldexp(1.0,-70)
                        if t==3:a=0.0
                    elif name=='cancellation':a,b=math.ldexp(1.0 if t%2 else -1.0,40),math.ldexp(1.0,40)
                    else:a,b=math.ldexp(float(t+1),35),math.ldexp(1.0 if (c+t)%3 else -1.0,35)
                    x.append(bits(a));w.append(bits(b))
            rows.append(dict(kernel='ssm_decode4',case=name,n=n,x=x,w=w,scale=bits(1.0),expected=[bits(v) for v in ssm(x,w)]))
        for name in ('zero','impulse','alternating','dyadic','underflow','large_dyadic'):
            x=[]
            for k in range(n):
                if name=='zero':a=0.0
                elif name=='impulse':a=1.0 if k==3 else 0.0
                elif name=='alternating':a=-1.0 if k%2 else 1.0
                elif name=='dyadic':a=math.ldexp(float(k%9-4),k%5-3)
                elif name=='underflow':a=math.ldexp(1.0 if k%3 else -1.0,-137)
                else:a=math.ldexp(float(k%5-2),65)
                x.append(bits(a))
            scale=bits(0.125)
            rows.append(dict(kernel='fwht',case=name,n=n,x=x,w=[],scale=scale,expected=[bits(v) for v in fwht(x,scale)]))
    need(len(rows)==len({(r['kernel'],r['case'],r['n']) for r in rows})==24,'24 unique cases')
    need(all(math.isfinite(value(w)) for r in rows for k in ('x','w','expected') for w in r[k]),'Finite vectors/reference')
    return rows

def extract(source,name):
    hits=list(re.finditer(r'^static inline [^\n]*\b'+re.escape(name)+r'\s*\(',source,re.M))
    need(len(hits)==1,'Unique exact helper: '+name)
    start=hits[0].start();pos=source.index('{',hits[0].end());depth=0
    while pos<len(source):
        if source.startswith('//',pos):
            pos=source.find('\n',pos);need(pos>=0,'Unterminated comment');continue
        if source.startswith('/*',pos):
            end=source.find('*/',pos+2);need(end>=0,'Unterminated comment');pos=end+2;continue
        ch=source[pos]
        if ch in ('"',"'"):
            quote=ch;pos+=1
            while pos<len(source) and source[pos]!=quote:pos+=2 if source[pos]=='\\' else 1
            need(pos<len(source),'Unterminated literal')
        elif ch=='{':depth+=1
        elif ch=='}':
            depth-=1
            if depth==0:
                end=pos+1
                return source[start:end]+'\n',dict(start_utf8_byte=len(source[:start].encode()),end_utf8_byte=len(source[:end].encode()))
        pos+=1
    raise RuntimeError('Unterminated function')

def rename(fragment,names,prefix):
    result=fragment
    for name in names:result=re.sub(r'\b'+re.escape(name)+r'\b',prefix+name,result)
    back=result
    for name in names:back=re.sub(r'\b'+re.escape(prefix+name)+r'\b',name,back)
    need(back==fragment,'Only helper names may change')
    return result

def compare(text,rows):
    expected={(r['kernel'],r['case'],r['n']):r for r in rows};seen=set();results=[]
    for line in text.splitlines():
        if not line.startswith('HEPTA_V79_KERNEL '):continue
        fields=line.split();need(len(fields)>=5 and fields[1] in ('candidate','control'),'Malformed record')
        variant,kernel,name,n=fields[1],fields[2],fields[3],int(fields[4]);key=(kernel,name,n);full=(variant,)+key
        need(key in expected and full not in seen and len(fields)==5+n,'Missing/repeated/unexpected case')
        need(all(re.fullmatch(r'[0-9a-f]{8}',w) for w in fields[5:]),'Exact f32 bits')
        seen.add(full);failures=[];errors=[]
        for lane,(word,wantword) in enumerate(zip(fields[5:],expected[key]['expected'])):
            actual,want=value(int(word,16)),value(wantword)
            tolerance=0.0 if want==0.0 and name!='underflow' else max(1e-37,abs(want)*4e-6)
            error=abs(actual-want)
            if not math.isfinite(actual) or error>tolerance:
                failures.append(dict(lane=lane,actual_bits=word,expected_bits='%08x'%wantword))
            if math.isfinite(error):errors.append(error)
        results.append(dict(variant=variant,kernel=kernel,case=name,n=n,passed=not failures,failed_lanes=len(failures),
                            first_failures=failures[:8],maximum_finite_absolute_error=max(errors,default=0.0)))
    need(len(seen)==2*len(rows),'Incomplete control/candidate matrix')
    candidate=[r for r in results if r['variant']=='candidate'];control=[r for r in results if r['variant']=='control']
    return dict(candidate_passed=all(r['passed'] for r in candidate),candidate_cases=len(candidate),
                candidate_failed_lanes=sum(r['failed_lanes'] for r in candidate),control_cases=len(control),
                control_failed_cases=sum(not r['passed'] for r in control),
                control_corruption_observed=any(not r['passed'] for r in control),
                tolerance=dict(relative=4e-6,absolute=1e-37,expected_zero_except_underflow='Exact numeric zero',
                               underflow='Flush-to-zero permitted; no bit-exact IEEE subnormal claim'),cases=results)
