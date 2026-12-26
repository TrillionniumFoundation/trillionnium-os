"""HOST-only full-module consumer checks against actual complete-JAR producer output."""
import ast,copy,hashlib,importlib.util,json,sys
from pathlib import Path
sys.dont_write_bytecode=True
HERE=Path(__file__).resolve().parent
OLD={'bytes':286414,'sha256':'478689f62eaa6ef59fa66e4e5b3aac608fe36d7ec8a0deb7184f0dc46356748d'}
NEW={'bytes':288236,'sha256':'d40d3e248870bd6924b74e923895f84603e69310f3e4d0e72a3521018974349a'}
OVERLAP={'bytes':288171,'sha256':'46b5cdab480714a815963de388808430e4edf4f8a241d27c895340b648a71a49'}
NATIVE={'bytes':286479,'sha256':'8b1ecb04985f82a46df2553dac70b4546d24abb5b31357664d4530c48e6e3e62'}
def pin(path):
    b=Path(path).read_bytes();return {'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def need(value,why):
    if not value:raise AssertionError(why)
def module(path,name):
    spec=importlib.util.spec_from_file_location(name,path);m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
def replace_definitions(target,donor,names):
    source=target.splitlines(keepends=True);other=donor.splitlines(keepends=True)
    td={n.name:n for n in ast.parse(target).body if isinstance(n,(ast.FunctionDef,ast.AsyncFunctionDef))}
    dd={n.name:n for n in ast.parse(donor).body if isinstance(n,(ast.FunctionDef,ast.AsyncFunctionDef))}
    for name in sorted(names,key=lambda name:td[name].lineno,reverse=True):
        a,b=td[name],dd[name];source[a.lineno-1:a.end_lineno]=other[b.lineno-1:b.end_lineno]
    return ''.join(source)
def verify_sources():
    old_path=HERE/'original/ordinary_flight_calendar.py';new_path=HERE/'candidate/ordinary_flight_calendar.py'
    overlap_path=HERE/'parents/overlap633.py';native_path=HERE/'parents/native634.py'
    need(pin(old_path)==OLD and pin(new_path)==NEW and pin(overlap_path)==OVERLAP and pin(native_path)==NATIVE,'four exact three-way consumer inputs')
    old_text=old_path.read_text();new_text=new_path.read_text();overlap=overlap_path.read_text();native=native_path.read_text()
    before=ast.parse(old_text);after=ast.parse(new_text);changed=[]
    need(len(before.body)==len(after.body),'no added or removed module top-level objects')
    for a,b in zip(before.body,after.body):
        if ast.dump(a,include_attributes=False)!=ast.dump(b,include_attributes=False):changed.append(getattr(a,'name',type(a).__name__))
    need(changed==['verify_date_only_geometry_v2','validate','native_flight'],'only three exact disjoint approved functions changed')
    need(replace_definitions(new_text,overlap,['validate','native_flight'])==overlap,'whole inverse to original overlap consumer')
    need(replace_definitions(new_text,native,['verify_date_only_geometry_v2'])==native,'whole inverse to original native-search consumer')
    need(replace_definitions(overlap,old_text,['verify_date_only_geometry_v2'])==old_text and replace_definitions(native,old_text,['validate','native_flight'])==old_text,'both original changes close to common complete source')
    return changed
def run(producer_path,final_jar):
    old_path=HERE/'original/ordinary_flight_calendar.py';new_path=HERE/'candidate/ordinary_flight_calendar.py'
    changed=verify_sources()
    old=module(old_path,'calendar632_original_pair');new=module(new_path,'calendar633_candidate_pair')
    produced=json.loads(Path(producer_path).read_bytes());need(produced['schema']=='hepta.calendar633.real-producer-bridge.v1'
        and produced['passed'] is True and produced['phone_operations']==0 and produced['production_overlay'] is False
        and produced['production_stubs'] is False,'actual full-JAR producer bridge')
    need(len(produced['production_code_sources'])==9 and set(produced['production_code_sources'].values())=={str(Path(final_jar).resolve())},'all nine production classes from final JAR')
    source=json.loads((HERE/'evidence/after-capture-general-15.json').read_bytes());rows=produced['producer_readings']
    need([x['name'] for x in rows]==['actual_c03','separated','no_aux','common_band_boundary','old_v1','old_price'],'exact producer case inventory')
    cases=[];checks=0
    def case(name,origin,body):
        nonlocal checks
        n=body();need(type(n) is int and n>0,'actual checks');checks+=n
        cases.append({'name':name,'origin':origin,'checks':n,'passed':True})
    def rejected(fn,code):
        try:fn()
        except ValueError as error:
            need(str(error)=='FLIGHT_CALENDAR_PROOF_'+code,'expected '+code+' actual '+str(error));return 1
        raise AssertionError('unexpected consumer acceptance: '+code)
    def accepted(m,raw):
        wire=raw['reading_wire'];need(hashlib.sha256(wire.encode()).hexdigest()==raw['reading_sha256'],'original Java Reading byte digest')
        record=m.strict_json(wire);need(m.verify_geometry(source,raw['ocr'],record,'2027-01-20')==(610,1210),'consumer independently agrees original centre')
        # Exercise the unchanged exact raw-record and nested-wire hash utilities.
        complete='{"reading":'+wire+'}';path='host-only-produced-reading.json'
        data={'files':{path:{'bytes':len(complete.encode()),'sha256':m.sha(complete),'original_utf8':complete,'value':m.strict_json(complete)}}}
        m.require_record(data,path);need(m.sha(m.nested_wire(data,path,'reading'))==raw['reading_sha256'],'unchanged downstream nested Reading digest')
        return 4
    for row in rows:
        case('paired_'+row['name'],row['origin'],lambda row=row:accepted(new,row))
        if row['name'] in ('actual_c03','common_band_boundary'):
            case('old_consumer_refuses_'+row['name'],'same actual new producer output',lambda row=row:rejected(
                lambda:old.verify_geometry(source,row['ocr'],old.strict_json(row['reading_wire']),'2027-01-20'),'DATE_ONLY_READING_KEYS'))
        else:case('old_consumer_preserved_'+row['name'],row['origin'],lambda row=row:accepted(old,row))
    actual=rows[0];reading=new.strict_json(actual['reading_wire']);original_ocr=actual['ocr']
    def geometry(name,error,edit):
        def check():
            ocr=copy.deepcopy(original_ocr);edit(ocr['raw_boxes']);ocr['raw_engine_rows']=len(ocr['raw_boxes'])
            ocr['boxes']=[copy.deepcopy(x) for x in ocr['raw_boxes'] if x['text']!=''];ocr['nonsemantic_empty_rows']=len(ocr['raw_boxes'])-len(ocr['boxes'])
            return rejected(lambda:new.verify_geometry(source,ocr,reading,'2027-01-20'),error)
        case(name,'authored OCR mutation; actual producer Reading retained',check)
    def bounds(rows,index,value):rows[index]['bounds_ltrb']=value
    geometry('auxiliary_enters_common_band','DATE_AUXILIARY_OVERLAP_OUTSIDE_LOWER_BAND',lambda b:bounds(b,56,[572,1233,653,1272]))
    geometry('auxiliary_covers_original_centre','DATE_AUXILIARY_OVERLAP_OUTSIDE_LOWER_BAND',lambda b:bounds(b,56,[572,1210,653,1250]))
    geometry('auxiliary_does_not_extend_below_date','DATE_AUXILIARY_OVERLAP_OUTSIDE_LOWER_BAND',lambda b:bounds(b,56,[572,1235,653,1236]))
    geometry('auxiliary_crosses_cell','ONLY_ONE_SEPARATE_TARGET_AUXILIARY',lambda b:bounds(b,56,[572,1235,700,1272]))
    geometry('second_auxiliary','ONLY_ONE_SEPARATE_TARGET_AUXILIARY',lambda b:b.append(copy.deepcopy(b[56])))
    geometry('other_box_covers_centre','ONLY_ONE_SEPARATE_TARGET_AUXILIARY',lambda b:b.append({'text':'遮挡','score':1.0,'bounds_ltrb':[600,1200,620,1220]}))
    geometry('noncurrency_auxiliary','ONLY_ONE_SEPARATE_TARGET_AUXILIARY',lambda b:b[56].update(text='请点击'))
    geometry('missing_week_digit','SEVEN_DIRECT_TARGET_ROW_DIGITS',lambda b:b.pop(46))
    geometry('low_target_confidence','TARGET_DATE_CONFIDENCE',lambda b:b[49].update(score=0.989))
    geometry('low_neighbour_confidence','ROW_CONFIDENCE_SCALE',lambda b:b[46].update(score=0.94))
    def swap(b):b[46]['bounds_ltrb'],b[47]['bounds_ltrb']=b[47]['bounds_ltrb'],b[46]['bounds_ltrb']
    geometry('conflicting_literal_spacing','LITERAL_DAY_SPACING',swap)
    geometry('target_crosses_cell','UNIQUE_LITERAL_DAY',lambda b:bounds(b,49,[576,1185,700,1236]))
    geometry('duplicate_target_day','UNIQUE_LITERAL_DAY',lambda b:b.append(copy.deepcopy(b[49])))
    geometry('oversize_auxiliary','ONLY_ONE_SEPARATE_TARGET_AUXILIARY',lambda b:bounds(b,56,[572,1220,653,1272]))
    def record(name,error,edit,row=actual):
        def check():
            value=new.strict_json(row['reading_wire']);edit(value)
            return rejected(lambda:new.verify_geometry(source,row['ocr'],value,'2027-01-20'),error)
        case(name,'authored consumer-record mutation; original full OCR retained',check)
    record('false_overlap_claim','GEOMETRY_EQUALS_ORIGINAL_READING',lambda r:r.update(date_auxiliary_overlap_accepted=False))
    record('integer_is_not_boolean_flag','GEOMETRY_EQUALS_ORIGINAL_READING',lambda r:r.update(date_auxiliary_overlap_accepted=1))
    record('missing_overlap_proof','EXACT_ORIGINAL_LOWER_AUXILIARY_PROOF',lambda r:r.pop('date_auxiliary_overlap_proof'))
    record('extra_top_level_field','DATE_ONLY_READING_KEYS',lambda r:r.update(unrecognized=True))
    record('extra_proof_field','EXACT_ORIGINAL_LOWER_AUXILIARY_PROOF',lambda r:r['date_auxiliary_overlap_proof'].update(unrecognized=True))
    def proof_fields():
        count=0
        for key in ('common_date_text_band_bottom','original_seven_date_reading_indices','original_date_reading',
                    'original_auxiliary_reading_index','original_auxiliary_reading','target_cell_ltrb',
                    'vertical_overlap_pixels','original_center_x','price_verified','grants_input_authority'):
            r=copy.deepcopy(reading);r['date_auxiliary_overlap_proof'][key]=None
            count+=rejected(lambda:new.verify_geometry(source,original_ocr,r,'2027-01-20'),'EXACT_ORIGINAL_LOWER_AUXILIARY_PROOF')
        return count
    case('independent_original_proof_field_bindings','ten authored proof field mutations, each rejected',proof_fields)
    record('separated_cannot_claim_new_proof','NO_OVERLAP_HAS_NO_NEW_PROOF',lambda r:r.update(date_auxiliary_overlap_proof=reading['date_auxiliary_overlap_proof']),rows[1])
    record('no_aux_cannot_claim_overlap','GEOMETRY_EQUALS_ORIGINAL_READING',lambda r:r.update(date_auxiliary_overlap_accepted=True),rows[2])
    def projection():
        ocr=copy.deepcopy(original_ocr);ocr['boxes'][56]['bounds_ltrb'][1]=1236
        return rejected(lambda:new.verify_geometry(source,ocr,reading,'2027-01-20'),'EXACT_EMPTY_ONLY_OCR_PROJECTION')
    case('semantic_projection_cannot_change_raw','authored boxes-only mutation',projection)
    def legacy():
        r=old.strict_json(rows[4]['reading_wire'])
        return rejected(lambda:new.verify_geometry(source,original_ocr,r,'2027-01-20'),'DATE_AUXILIARY_NO_OVERLAP')
    case('old_v1_still_refuses_actual_overlap','actual original OCR with unchanged legacy-v1 consumer domain',legacy)
    return {'schema':'hepta.calendar633.paired-consumer-host.v1','passed':True,'case_count':len(cases),'checks':checks,
        'cases':cases,'producer_checks':produced['checks'],'producer_readings':len(rows),
        'production_code_sources':produced['production_code_sources'],'changed_consumer_functions':changed,
        'original_consumer':OLD,'candidate_consumer':NEW,'producer_result':pin(producer_path),
        'production_overlay':False,'production_stubs':False,'phone_operations':0,'model_executions':0,
        'network_calls':0,'android_runtime_io_executed':False,'date_input_executed':False,'business_goal_claimed':False}
