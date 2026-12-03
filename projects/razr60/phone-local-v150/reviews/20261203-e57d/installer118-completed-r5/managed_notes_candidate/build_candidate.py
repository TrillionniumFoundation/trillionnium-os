"""Create one complete source candidate with two precise Notes-scope seams.

No original files, imported module globals, device preferences or actor state
are changed. The inverse removes the appended pure helper and restores only
the two recorded clauses, then compares every byte to the original source.
"""
from pathlib import Path
import ast,hashlib,json
R=Path(__file__).resolve().parent
ORIGINAL=Path('/workspace/scratch/e57dd0181fd1/inference-smoke-review/three-app-goals118-r1/ordinary115/automatic_choice.py')
ORIGINAL_SHA='e906c67025d8d0130274579754ca839100198591bb284ffca499a65f697bd9ac'
CHANGES=(
 ('selected',"    if not lfm3vl_choice(entry, state):\n        require_original_selected_models(entry)",
  "    if not lfm3vl_choice(entry, state) and not managed_notes118_choice(entry, state):\n        require_original_selected_models(entry)"),
 ('pre_start_saved_runtime_transition',"             and entry['user_serial'] == 10 and entry.get('package') in (CTRIP, XIAOMI)",
  "             and entry['user_serial'] == 10\n             and (entry.get('package') in (CTRIP, XIAOMI) or managed_notes118_choice(entry, state))"))
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def functions(raw):
    text=raw.decode();return {n.name:ast.get_source_segment(text,n).encode() for n in ast.parse(text).body if isinstance(n,ast.FunctionDef)}
def invert(candidate,original,addition):
    suffix=b'\n\n'+addition
    if not candidate.endswith(suffix) or candidate.count(suffix)!=1:raise ValueError('exact one complete Notes helper suffix')
    inverse=candidate[:-len(suffix)].decode()
    for _,before,after in reversed(CHANGES):
        if inverse.count(after)!=1:raise ValueError('one complete reviewed Notes seam')
        inverse=inverse.replace(after,before,1)
    if inverse.encode()!=original:raise ValueError('whole-source inverse differs outside the two exact Notes clauses')
    old,new=functions(original),functions(candidate)
    if set(new)!=set(old)|{'managed_notes118_choice'}:raise ValueError('complete original function membership changed')
    changed={name for name in old if old[name]!=new[name]}
    if changed!={x[0]for x in CHANGES}:raise ValueError('only two original Notes scope functions may differ')
    return dict(whole_original_restored=True,unchanged_functions=sorted(set(old)-changed),changed_functions=sorted(changed),
                original=pin(original),candidate=pin(candidate),addition=pin(addition))
def main():
    raw=ORIGINAL.read_bytes();assert pin(raw)==dict(bytes=38334,sha256=ORIGINAL_SHA)
    addition=(R/'notes118_scope.txt').read_bytes();ast.parse(addition.decode());text=raw.decode()
    for function,before,after in CHANGES:
        assert text.count(before)==1 and before.encode() in functions(raw)[function]
        text=text.replace(before,after,1)
    candidate=text.encode()+b'\n\n'+addition;ast.parse(candidate.decode())
    proof=invert(candidate,raw,addition)
    out=R/'candidate-r1';out.mkdir(exist_ok=False)
    (out/'automatic_choice118_notes.py').write_bytes(candidate)
    (out/'automatic_choice_original.py').write_bytes(raw)
    report=dict(schema='hepta.ordinary118.managed-notes-source-candidate.v1',candidate_only=True,phone_operations=0,
      original_module_globals_modified=False,old32_sources_modified=False,frozen19_recovery_sources_modified=False,
      reviewed_owner_sha256='e0531e59f52a499933c22da3250a60fdc0f7ac6713b74f70bc92ce67abf01b1b',
      synthetic_fixture_is_not_phone_identity=True,installed_identity_verified=False,
      source_members={name:pin((R/name).read_bytes())for name in ('build_candidate.py','notes118_scope.txt')},
      changes=[dict(function=n,before=a,after=b)for n,a,b in CHANGES],**proof)
    (out/'DERIVATION.json').write_text(json.dumps(report,ensure_ascii=False,sort_keys=True,indent=2)+'\n')
    print(json.dumps(report,ensure_ascii=False))
if __name__=='__main__':main()
