"""Narrow ABI migration after the preserved 0.12 adaptation."""
from geniex012_abi import adapt as adapt_012
SDK_COMMIT = "4049bea75d67e4e4c5b376baba7da3c4f5990c53"
LLAMA_COMMIT = "56354d960f6da37d0de1d52f3cc5254b24298423"

def adapt(source):
    source = adapt_012(source)
    def once(old, new):
        nonlocal source
        if source.count(old) != 1:
            raise ValueError("0.13 ABI migration source drift: " + repr(old))
        source = source.replace(old, new)
    once('#define SDK_PIN "04825a3613e3e7277bcc7e18036bf63621df0ef1"',
         '#define SDK_PIN "' + SDK_COMMIT + '"')
    once('strcmp(version,"v0.12.1")&&strcmp(version,"0.12.1")',
         'strcmp(version,"v0.13.0")&&strcmp(version,"0.13.0")')
    once("vendored GenieX v0.12.1 C ABI", "vendored GenieX v0.13.0 C ABI")
    once('    hepta_write_model_contract(f);',
         '    hepta_write_hexagon_engine_contract(f);\n    hepta_write_model_contract(f);')
    return source
