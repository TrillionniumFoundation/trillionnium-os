"""Current coherent 0.13 component gate; prior implementation retained in provenance."""
from verify_native_upgrade_pack import verify_component
def verify_vlm_runtime(source_root,runtime_dir):
    return verify_component(source_root,"vlm",runtime_dir)
