"""Pure reviewed-source qualification only. Never dispatch or historical execution."""
import pathlib,hashlib,json
HERE=pathlib.Path(__file__).resolve().parent
SPEC_SHA256="a24f8c54d4ed3781ae8abfb02eaec8618055dc59360b830556052c9e7d7e26c5"
def predecessor(source, *, filename, expected_source_sha256=None, expected_predecessor_sha256=None):
    raw=(HERE/"source-splices.json").read_bytes()
    if hashlib.sha256(raw).hexdigest()!=SPEC_SHA256:raise ValueError("exact reviewed preview inverse spec required")
    spec=json.loads(raw);row=spec["files"].get(filename)
    if row is None:raise ValueError("unsupported preview predecessor member")
    is_text=isinstance(source,str)
    if not is_text and not isinstance(source,bytes):raise ValueError("complete source bytes or text required")
    current=source.encode("utf-8") if is_text else source
    if len(current)!=row["after_bytes"] or hashlib.sha256(current).hexdigest()!=row["after_sha256"]:raise ValueError("exact current preview source required")
    if expected_source_sha256 is not None and expected_source_sha256!=row["after_sha256"]:raise ValueError("current source identity differs")
    if expected_predecessor_sha256 is not None and expected_predecessor_sha256!=row["before_sha256"]:raise ValueError("predecessor identity differs")
    text=current.decode("utf-8")
    for part in reversed(row["splices"]):
        if text.count(part["after"])!=1:raise ValueError("unique complete reviewed preview splice required")
        text=text.replace(part["after"],part["before"])
    result=text.encode("utf-8")
    if len(result)!=row["before_bytes"] or hashlib.sha256(result).hexdigest()!=row["before_sha256"]:raise ValueError("complete preview predecessor differs")
    forward=text
    for part in row["splices"]:
        if forward.count(part["before"])!=1:raise ValueError("unique predecessor splice required")
        forward=forward.replace(part["before"],part["after"])
    if forward.encode("utf-8")!=current:raise ValueError("preview source round trip differs")
    return text if is_text else result
