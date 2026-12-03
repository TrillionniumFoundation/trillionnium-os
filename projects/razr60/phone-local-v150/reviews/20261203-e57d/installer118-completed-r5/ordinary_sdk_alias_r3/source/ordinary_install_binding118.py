"""Closed per-entry actual installation proof; never a recovered input grant."""
from pathlib import Path
import epoch_install118 as e
SCHEMA = 'hepta.root1876.diagnostic118.ordinary-ui-binding.v1'
class Entry:
    def __init__(self):self.closed=False
    def close(self):self.closed=True
def new_entry_parse_context():return Entry()
def validate(binding_raw,expected,read_ref,parse_context=None):
    if parse_context is not None:
        e.need(type(parse_context) is Entry and not parse_context.closed,'open current parse context required')
    root=Path(__file__).resolve().parent
    e.need(not (root/'INCOMPLETE.json').exists() and not (root/'INCOMPLETE.json').is_symlink(),'unfinished ordinary generation')
    value=e.decode(binding_raw)
    e.need(type(value) is dict and set(value)=={'schema','identity','baseline','root',
           'current_idle_verified','grants_start_or_input_authority'}
           and value['schema']==SCHEMA and value['root']==str(root),'closed actual diagnostic binding required')
    e.need(value['current_idle_verified'] is False and value['grants_start_or_input_authority'] is False,
           'historical facts cannot grant current input authority')
    raw=read_ref(value['baseline'])
    e.need(value['baseline']==e.BASELINE_REF and raw==e.read_ref(e.BASELINE_REF),'exact consumer baseline required')
    checked=e.validate_baseline(e.decode(raw))
    e.need(e.is_hash(expected.get('source_manifest_sha256')) and
           expected==checked['identity']==value['identity'],'actual manifest/APK identity differs')
    return value
