"""Exact historical execution/inventory rules with one explicit118 read root.

Only regular() and refs_in() are derived, with complete function inverses.
Original execution receipt, output, directory, descriptor and census rules
remain byte-for-byte the historical implementation. Writes remain in R.
"""
from pathlib import Path
import ast,types
R=Path('/home/qq/hepta-razr-root1876-20261129')
T=Path('/home/qq/hepta-integrated118-fixes-e57dd0181fd1-20261203-r1')
HISTORY_LOADER=dict(path=str(R/'notes112-recovery114-ack-successor-author-369b-r1/historical_stage.py'),bytes=31318,
 sha256='40b9ae7ce090a5028ad5cf6799b9903f0b8dff9df77b04e51a14e3c079928dd0')

def load(cb):
    raw=cb.read_ref(HISTORY_LOADER).decode();tree=ast.parse(raw)
    module=types.ModuleType('explicit118_historical_execution_rules');module.__file__=HISTORY_LOADER['path']
    exec(compile(raw,module.__file__,'exec'),module.__dict__);module.T=T
    changes={
      'regular':('R in p.parents','(R in p.parents or T in p.parents)'),
      'refs_in':("value['path'].startswith(str(R)+'/')",
                 "(value['path'].startswith(str(R)+'/') or value['path'].startswith(str(T)+'/'))")}
    proof=[]
    for name,(old,new) in changes.items():
        nodes=[n for n in tree.body if isinstance(n,ast.FunctionDef) and n.name==name]
        cb.need(len(nodes)==1,'one historical function '+name)
        original=ast.get_source_segment(raw,nodes[0]);cb.same(original.count(old),1,'one exact118 root splice '+name)
        derived=original.replace(old,new,1)
        cb.same(derived.replace(new,old,1),original,'whole historical function inverse '+name)
        exec(compile(derived,'<explicit118 read root '+name+'>','exec'),module.__dict__)
        proof.append(dict(function=name,before_sha256=cb.sha(original.encode()),after_sha256=cb.sha(derived.encode()),
                          whole_inverse_equal=True))
    module._explicit118_read_root_derivation=proof
    return module
