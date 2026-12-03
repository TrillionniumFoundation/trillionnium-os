"""Same-head qualification for the four new 76 Java/protocol integration gates."""
import hashlib
import importlib.util
import json
from pathlib import Path
import current115_host_provenance as _current114_readonly
import sys

from mobi047_startup_checks import need


def source097_runner_predecessor(raw):
    # Only a proof copy restores the complete original104 helper. The
    # caller continues importing/executing the actual current helper below.
    if type(raw) is bytes and (len(raw), hashlib.sha256(raw).hexdigest()) == (19016, '57c4724f5d83f5f0253fdc4c45eae0de6fb3ce7a6aeea1271329ddf2d27acc45'):
        current108_helper = raw
        helper108_splices = ((b"    import importlib.util\n    from pathlib import Path\n    paths=[Path(root)/'tests/source089-qualification'/n for n in ('predecessor.py','source-splices.json')]\n    pins=((8378, 'b301cf3d2070e9f2ec563d9bcd4b55be300235dd89e1d1b72943c0840b9b7100'),\n          (131837, '56a858da308a8860b47cf023af5ff812613eed281a99695fd590e46c53ead506'))\n    for path,pin in zip(paths,pins):\n        raw=path.read_bytes()\n", b"    import importlib.util\n    from pathlib import Path\n    paths=[Path(root)/'tests/source089-qualification'/n for n in ('predecessor.py','source-splices.json')]\n    pins=((8378, 'e510cba03beddd5d2618cd5c87dac26e842739e19ba251dc5eedfde2f3b3bdac'),\n          (131837, '56a858da308a8860b47cf023af5ff812613eed281a99695fd590e46c53ead506'))\n    for path,pin in zip(paths,pins):\n        raw=path.read_bytes()\n"), (b"        r['source087_qualification_inputs']=[ref(source087_path),ref(source087_data)]\n        source086_path=source/'tests/source086-qualification/predecessor.py'\n        source086_data=source/'tests/source086-qualification/source-splices.json'\n        need(sha(source086_path.read_bytes())=='6adffb9399da140ac479d6499d55ebf77dbdce9295d305e115dee444ff877404' and sha(source086_data.read_bytes())=='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b',\n             'exact reviewed 086 whole-source qualification inputs required')\n        source086=load(source086_path,'source086_actual_qualification')\n        r['source086_qualification_inputs']=[ref(source086_path),ref(source086_data)]\n", b"        r['source087_qualification_inputs']=[ref(source087_path),ref(source087_data)]\n        source086_path=source/'tests/source086-qualification/predecessor.py'\n        source086_data=source/'tests/source086-qualification/source-splices.json'\n        need(sha(source086_path.read_bytes())=='bbc31e226dd8dc385596744149305bed5f204686112bd8f17f5aa244696f7b6f' and sha(source086_data.read_bytes())=='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b',\n             'exact reviewed 086 whole-source qualification inputs required')\n        source086=load(source086_path,'source086_actual_qualification')\n        r['source086_qualification_inputs']=[ref(source086_path),ref(source086_data)]\n"), (b"        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_081)\n        proof_path=source/'tests/xiaomi-vl-auto/combined_calendar_proof.py'\n        proof_ref=ref(proof_path)\n        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='4cfe085e93a323b8b14b36aa5279653031919e7daa55233268e1c09f080f6ad0',\n             'exact reviewed independent merge proof required')\n        proof_module=load(proof_path,'actual_stageA_calendar_merge_proof')\n        guard_reviewed,guard_proof=proof_module.historical_stage_guard_source(source,guard_prior)\n", b"        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_081)\n        proof_path=source/'tests/xiaomi-vl-auto/combined_calendar_proof.py'\n        proof_ref=ref(proof_path)\n        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='8da4407134945bc16d379401bca494e5698c05558c3e2b31ea4bde1c580e2fac',\n             'exact reviewed independent merge proof required')\n        proof_module=load(proof_path,'actual_stageA_calendar_merge_proof')\n        guard_reviewed,guard_proof=proof_module.historical_stage_guard_source(source,guard_prior)\n"))
        for before108, after108 in reversed(helper108_splices):
            if raw.count(after108) != 1:
                raise RuntimeError('unique whole108 helper metadata inverse')
            raw = raw.replace(after108, before108, 1)
        if (len(raw), hashlib.sha256(raw).hexdigest()) != (19016, '5fd22bc48f50ee673180eb9347e383432bd3f698c2237eea08385622271a300e'):
            raise RuntimeError('complete original104 helper identity')
        forward108 = raw
        for before108, after108 in helper108_splices:
            if forward108.count(before108) != 1:
                raise RuntimeError('unique whole108 helper metadata forward')
            forward108 = forward108.replace(before108, after108, 1)
        if forward108 != current108_helper:
            raise RuntimeError('whole108 helper metadata roundtrip')
    need(type(raw)is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==(19016, '5fd22bc48f50ee673180eb9347e383432bd3f698c2237eea08385622271a300e'), "exact complete097 current author required")
    current=raw
    changes=((b"    pins=((8378, 'e49aff7e3370bfe2a4fb861dc79330040f09b80882b5b3ce1ad2c6305fe072a7'),\n", b"    pins=((8378, 'b301cf3d2070e9f2ec563d9bcd4b55be300235dd89e1d1b72943c0840b9b7100'),\n"), (b"        need(sha(source086_path.read_bytes())=='0defdb6b7644f74c2201692c3812c9a0a386cbb9f38e11d8bb0dc90ad618fa96' and sha(source086_data.read_bytes())=='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b',\n", b"        need(sha(source086_path.read_bytes())=='6adffb9399da140ac479d6499d55ebf77dbdce9295d305e115dee444ff877404' and sha(source086_data.read_bytes())=='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b',\n"), (b"        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='cac19ccb589b4879bb21159bea336b618f6ffe638a17c15693df49479cec3b80',\n", b"        need(proof_ref['bytes']==4411 and proof_ref['sha256']=='4cfe085e93a323b8b14b36aa5279653031919e7daa55233268e1c09f080f6ad0',\n"))
    for before,after in reversed(changes):
        need(raw.count(after)==1,"unique whole097 metadata inverse")
        raw=raw.replace(after,before,1)
    need((len(raw),hashlib.sha256(raw).hexdigest())==(19016, 'd989d7412077d55815c6e8f6e434d6c2438d2ca957ee23c46d9de2fee53ec121'),"complete frozen096 author restored")
    previous=raw
    for before,after in changes:
        need(previous.count(before)==1,"unique whole097 metadata forward")
        previous=previous.replace(before,after,1)
    need(previous==current,"whole097 author roundtrip")
    return raw

def source096_runner_predecessor(raw):
    need(type(raw) is bytes and len(raw)==19016 and hashlib.sha256(raw).hexdigest()=='d989d7412077d55815c6e8f6e434d6c2438d2ca957ee23c46d9de2fee53ec121',
         "exact complete096 automatic runner required")
    current=raw
    changes=((b'6a6d48d2e8c49a94a2dc4c3cf28d310a3b33dfd2c731b1927d5c57b03e45407e', b'e49aff7e3370bfe2a4fb861dc79330040f09b80882b5b3ce1ad2c6305fe072a7'), (b'c01888f0d9cf4079b6268b51135e71be69345d8af484e9b2b3a69e9b6ebd0a48', b'0defdb6b7644f74c2201692c3812c9a0a386cbb9f38e11d8bb0dc90ad618fa96'), (b'827f0e6934d2afccc9a30be2ee310d48c56bc8f03ad8d73d4ef939132435c55e', b'cac19ccb589b4879bb21159bea336b618f6ffe638a17c15693df49479cec3b80'))
    for before,after in reversed(changes):
        need(raw.count(after)==1,"one exact095 current helper dependency")
        raw=raw.replace(after,before,1)
    need(len(raw)==19016 and hashlib.sha256(raw).hexdigest()=='6d4e5b90acba0be82ef24897de13f55b9c21875fd9e61b8f8714db816360b88b',
         "complete actual095 automatic runner restored")
    forward=raw
    for before,after in changes:
        need(forward.count(before)==1,"one exact095 predecessor helper dependency")
        forward=forward.replace(before,after,1)
    need(forward==current,"complete096 automatic runner roundtrip")
    return raw

def source095_runner_predecessor(raw):
    need(type(raw) is bytes and len(raw)==19016 and hashlib.sha256(raw).hexdigest()=='6d4e5b90acba0be82ef24897de13f55b9c21875fd9e61b8f8714db816360b88b',
         "exact complete095 automatic runner required")
    current=raw
    changes=((b'517add1b38bcca371f599e3a8635c9b6bcd61f0e673699556c9090062cd46310', b'6a6d48d2e8c49a94a2dc4c3cf28d310a3b33dfd2c731b1927d5c57b03e45407e'), (b'eaacecc56d22992d99629a6d9feb40d54ef83d42ef65d30cafe34da15677ebd6', b'c01888f0d9cf4079b6268b51135e71be69345d8af484e9b2b3a69e9b6ebd0a48'), (b'6dfad9eae61cf7eda9a61bc1cad934af8b08b275f2187f716753bfd09fd2e04f', b'827f0e6934d2afccc9a30be2ee310d48c56bc8f03ad8d73d4ef939132435c55e'))
    for before,after in reversed(changes):
        need(raw.count(after)==1,"one exact095 current helper dependency")
        raw=raw.replace(after,before,1)
    need(len(raw)==19016 and hashlib.sha256(raw).hexdigest()=='10b2e319f25c635451a9273ac9be3532895b23d445a566be24d8c2a7ae48e901',
         "complete actual094 automatic runner restored")
    forward=raw
    for before,after in changes:
        need(forward.count(before)==1,"one exact094 predecessor helper dependency")
        forward=forward.replace(before,after,1)
    need(forward==current,"complete095 automatic runner roundtrip")
    return raw

def source094_runner_predecessor(raw):
    """Qualify the complete current host author; execute the actual current child."""
    need(type(raw) is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==
         (19016,"10b2e319f25c635451a9273ac9be3532895b23d445a566be24d8c2a7ae48e901"),
         "exact complete final094 automatic author required")
    changes=(
        (b"bb32e8aee5953b56f7044b5fe82bfe87c66443fcb52fcd1c30c8e0e31afb94f6",b"517add1b38bcca371f599e3a8635c9b6bcd61f0e673699556c9090062cd46310"),
        (b"146b3070663d60082a3e800d0e0a92c6e9ed06839df6f3e1d79e49555b9c015f",b"eaacecc56d22992d99629a6d9feb40d54ef83d42ef65d30cafe34da15677ebd6"),
        (b"c0100185071ecf643cbf5685030ef1064442f8a4a909d0694cf3169d3b600f97",b"6dfad9eae61cf7eda9a61bc1cad934af8b08b275f2187f716753bfd09fd2e04f"))
    prior=raw
    for previous,current in reversed(changes):
        need(prior.count(current)==1,"one exact final094 host author dependency pin")
        prior=prior.replace(current,previous,1)
    need((len(prior),hashlib.sha256(prior).hexdigest())==
         (19016,"7d613a68d37872bedc2bf1aa299d03a8d86da1ecf8f5215de5d956e2c9f6fec8"),
         "complete actual093 automatic author restored")
    restored=prior
    for previous,current in changes:
        need(restored.count(previous)==1,"one exact prior093 host author dependency pin")
        restored=restored.replace(previous,current,1)
    need(restored==raw,"complete final094 host author roundtrip")
    return prior


def source093_runner_predecessor(raw):
    """Full current host author inverse only; actual current child stays executed."""
    need(type(raw)is bytes,"whole automatic runner bytes required")
    identity=(len(raw),hashlib.sha256(raw).hexdigest())
    if identity==(19016,"fd616feef8f2c4baa590fb35b5efc4af844f040c995b6af832d95a8b58b927b6"):
        return raw
    need(identity==(19016,"7d613a68d37872bedc2bf1aa299d03a8d86da1ecf8f5215de5d956e2c9f6fec8"),
         "exact complete final093 automatic author required")
    changes=(
        (b"5dd41a40ebbe68263361d7cf4fdb9da1f9d2234ed8141b656e16f44c949b4ff0",b"bb32e8aee5953b56f7044b5fe82bfe87c66443fcb52fcd1c30c8e0e31afb94f6"),
        (b"7dec9731cba345e62ee7a2688451900f262cd8d9051fdd3e8c8ba57eb83afafc",b"146b3070663d60082a3e800d0e0a92c6e9ed06839df6f3e1d79e49555b9c015f"),
        (b"78720e1663b97e043e171673db0ea34b19e71744dc3114352f8eef3540d0c3dd",b"c0100185071ecf643cbf5685030ef1064442f8a4a909d0694cf3169d3b600f97"))
    prior=raw
    for previous,current in reversed(changes):
        need(prior.count(current)==1,"one exact current host qualification author pin")
        prior=prior.replace(current,previous,1)
    need((len(prior),hashlib.sha256(prior).hexdigest())==
         (19016,"fd616feef8f2c4baa590fb35b5efc4af844f040c995b6af832d95a8b58b927b6"),
         "complete actual092 runner restored before its historical inverse")
    restored=prior
    for previous,current in changes:
        need(restored.count(previous)==1,"one exact original host qualification pin")
        restored=restored.replace(previous,current,1)
    need(restored==raw,"complete current host author roundtrip")
    return prior

def source092_runner_predecessor(raw):
    """Only reverse the current author pin for historical runner proof; execute raw current."""
    raw=source093_runner_predecessor(source094_runner_predecessor(source095_runner_predecessor(source096_runner_predecessor(source097_runner_predecessor(raw)))))
    need(type(raw)is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==(19016,"fd616feef8f2c4baa590fb35b5efc4af844f040c995b6af832d95a8b58b927b6"),
         "exact complete final092 automatic runner required")
    new=b"7dec9731cba345e62ee7a2688451900f262cd8d9051fdd3e8c8ba57eb83afafc";old=b"a8ff293ec4bb98b25addc036e34b793bf4bca6de080ffcbd394f82ba2383be65"
    need(raw.count(new)==1,"one complete source086 author pin update")
    previous=raw.replace(new,old,1)
    need((len(previous),hashlib.sha256(previous).hexdigest())==(19016,"67f8b1434bc719238fd1944ea2135b64464760ea2f3e69d927bfc61d0133ec8b"),
         "whole previous final091-qualified runner restored")
    need(previous.count(old)==1 and previous.replace(old,new,1)==raw,"whole current runner roundtrip")
    return previous

def source082_runner_predecessor(raw):
    """Whole helper qualification only; current helper and producer are still executed."""
    need(type(raw) is bytes and len(raw) == 13337
         and hashlib.sha256(raw).hexdigest() == "0edbb24ff42ab877ed27bb66c26cefa86624b544a974a50c25c5f544630caa8f",
         "82 exact reviewed automatic runner source required")
    seams = [["        for rel,h in FIXED.items():","        source082_path=source/'tests/source082-qualification/predecessor.py'\n        source082_data=source/'tests/source082-qualification/source-splices.json'\n        need(sha(source082_path.read_bytes())=='1932fd1f2b7c04bfe3953329cc63de60be4d4066bdc7d577e522b2695f535a87' and sha(source082_data.read_bytes())=='ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917',\n             'exact reviewed 082 whole-source qualification inputs required')\n        source082=load(source082_path,'source082_actual_qualification')\n        r['source082_qualification_inputs']=[ref(source082_path),ref(source082_data)]\n        for rel,h in FIXED.items():"],["                qualified,ui_proof=bundle_import_ui_predecessor(current)","                ui_prior,ui082_proof=source082.predecessor(current,\"MainActivity\")\n                qualified,ui_proof=bundle_import_ui_predecessor(ui_prior)\n                r[\"source082_UI_qualification\"]=ui082_proof"],["        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_current)","        guard_081,controller082_proof=source082.predecessor(guard_current,\"LocalTaskController\")\n        r[\"source082_Controller_qualification\"]=controller082_proof\n        guard_prior,detail_scroll_proof=detail_scroll_controller_predecessor(guard_081)"]]
    text = raw.decode("utf-8")
    for previous, current in reversed(seams):
        need(text.count(current) == 1, "82 unique runner inverse seam required")
        text = text.replace(current, previous, 1)
    prior = text.encode("utf-8")
    need(len(prior) == 12417
         and hashlib.sha256(prior).hexdigest() == "876c8761753a29fe2d2ba6f353badba2d4990621da47d568e1d08ad31ed4dd6f",
         "82 complete original automatic runner inverse required")
    for previous, current in seams:
        need(text.count(previous) == 1, "82 unique runner forward seam required")
        text = text.replace(previous, current, 1)
    need(text.encode("utf-8") == raw, "82 complete runner round trip required")
    return prior


def source083_runner_predecessor(raw):
    """Exact new qualification wrapper inverse; execute the actual current child."""
    need(type(raw) is bytes and len(raw)==14126
         and hashlib.sha256(raw).hexdigest()=="d14c389e8b65ce1af1e337e542f6c00a87233a6599c86055a976f9fbf99ff248",
         "83 exact reviewed automatic runner source required")
    seams=[("        source082_path=source/'tests/source082-qualification/predecessor.py'\n", "        source083_path=source/'tests/source083-qualification/predecessor.py'\n        source083_data=source/'tests/source083-qualification/source-splices.json'\n        need(sha(source083_path.read_bytes())=='28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d'\n             and sha(source083_data.read_bytes())=='10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61',\n             'exact reviewed 083 whole-source qualification inputs required')\n        source083=load(source083_path,'source083_actual_qualification')\n        r['source083_qualification_inputs']=[ref(source083_path),ref(source083_data)]\n        source082_path=source/'tests/source082-qualification/predecessor.py'\n"), ('        guard_081,controller082_proof=source082.predecessor(guard_current,"LocalTaskController")\n', '        guard_082,controller083_proof=source083.predecessor(guard_current,"LocalTaskController")\n        r["source083_Controller_qualification"]=controller083_proof\n        guard_081,controller082_proof=source082.predecessor(guard_082,"LocalTaskController")\n')]
    text=raw.decode("utf-8")
    for previous,current in reversed(seams):
        need(text.count(current)==1,"83 unique complete runner inverse seam required")
        text=text.replace(current,previous,1)
    prior=text.encode("utf-8")
    need(len(prior)==13337 and hashlib.sha256(prior).hexdigest()=="0edbb24ff42ab877ed27bb66c26cefa86624b544a974a50c25c5f544630caa8f",
         "83 complete original automatic runner inverse required")
    for previous,current in seams:
        need(text.count(previous)==1,"83 unique complete runner forward seam required")
        text=text.replace(previous,current,1)
    need(text.encode("utf-8")==raw,"83 complete runner round trip required")
    return source082_runner_predecessor(prior)



def source087_runner_predecessor(raw):
    """Exact087 UI wrapper inverse only; actual current child remains executed."""
    need(type(raw) is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==
         (17776,"4ccd1e24425f811e984e80f75bc53c33bf410a5b16e9173f1ce57548153d6faf"),
         "87 exact current automatic runner required")
    changes=[["        source086_path=source/'tests/source086-qualification/predecessor.py'","        source087_path=source/'tests/source087-qualification/ui_sources.py'\n        source087_data=source/'tests/source087-qualification/ui-source-splices.json'\n        need(sha(source087_path.read_bytes())=='ae66b5ad5fb489f41e60e698836f003bb743c1e49daf2151da4ed9355373bade' and sha(source087_data.read_bytes())=='e5ead7c7344619c25bf53f33be617899e6d6df23d84d824add08ecc26593c853',\n             'exact reviewed087 complete UI qualification required')\n        source087=load(source087_path,'source087_actual_UI_qualification')\n        r['source087_qualification_inputs']=[ref(source087_path),ref(source087_data)]\n        source086_path=source/'tests/source086-qualification/predecessor.py'"],["            current=(source/rel).read_bytes();qualified=current","            current=(source/rel).read_bytes();qualified=current\n            if rel=='src/org/trillionnium/hepta/local/MainActivity.java':\n                qualified,source087_proof=source087.predecessor(current)\n                r['source087_UI_qualification']=source087_proof"],["qualified,source086_proof=source086.predecessor(current,Path(rel).stem)","qualified,source086_proof=source086.predecessor(qualified,Path(rel).stem)"]]
    text=raw.decode("utf-8")
    for before,after in reversed(changes):
        need(text.count(after)==1,"87 unique complete UI runner inverse seam")
        text=text.replace(after,before,1)
    prior=text.encode("utf-8")
    need((len(prior),hashlib.sha256(prior).hexdigest())==
         (16952,"c642f18915709c9d3a94837308fc1ce3e5a38c6fef1321a28babaa5a5265c75a"),
         "87 complete original086 UI runner inverse")
    for before,after in changes:
        need(text.count(before)==1,"87 unique UI runner roundtrip seam")
        text=text.replace(before,after,1)
    need(text.encode("utf-8")==raw,"87 complete UI runner roundtrip")
    return source086_runner_predecessor(prior)


def source086_runner_predecessor(raw):
    """Exact complete current helper proof; import and execute the current helper."""
    need(type(raw)is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==(16952, 'c642f18915709c9d3a94837308fc1ce3e5a38c6fef1321a28babaa5a5265c75a'),
         "86 exact current automatic helper required")
    changes=(("        source085_path=source/'tests/source085-qualification/predecessor.py'\n", "        source086_path=source/'tests/source086-qualification/predecessor.py'\n        source086_data=source/'tests/source086-qualification/source-splices.json'\n        need(sha(source086_path.read_bytes())=='a8ff293ec4bb98b25addc036e34b793bf4bca6de080ffcbd394f82ba2383be65' and sha(source086_data.read_bytes())=='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b',\n             'exact reviewed 086 whole-source qualification inputs required')\n        source086=load(source086_path,'source086_actual_qualification')\n        r['source086_qualification_inputs']=[ref(source086_path),ref(source086_data)]\n        source085_path=source/'tests/source085-qualification/predecessor.py'\n"), ('            current=(source/rel).read_bytes();qualified=current\n', "            current=(source/rel).read_bytes();qualified=current\n            if rel in ('src/org/trillionnium/hepta/local/MainActivity.java','src/org/trillionnium/hepta/local/BackgroundAutoTargetPreferences.java','src/org/trillionnium/hepta/local/RuntimeConfigTransaction.java'):\n                qualified,source086_proof=source086.predecessor(current,Path(rel).stem)\n                r.setdefault('source086_fixed_qualifications',{})[rel]=source086_proof\n"), ('ui84,ui085_proof=source085.predecessor(current,"MainActivity")', 'ui84,ui085_proof=source085.predecessor(qualified,"MainActivity")'), ('        guard_084,controller085_proof=source085.predecessor(guard_current,"LocalTaskController")', '        guard_085,controller086_proof=source086.predecessor(guard_current,"LocalTaskController")\n        r["source086_Controller_qualification"]=controller086_proof\n        guard_084,controller085_proof=source085.predecessor(guard_085,"LocalTaskController")'))
    text=raw.decode("utf-8")
    for previous,current in reversed(changes):
        need(text.count(current)==1,"86 unique automatic helper inverse")
        text=text.replace(current,previous,1)
    old=text.encode("utf-8")
    need((len(old),hashlib.sha256(old).hexdigest())==(15784, 'a5c66fd9dbb6c77db4f9a7cf43207a2b0670e3e3af5f9d5ebecd0ada9e6b093c'),"86 whole automatic helper predecessor")
    for previous,current in changes:
        need(text.count(previous)==1,"86 unique automatic helper forward")
        text=text.replace(previous,current,1)
    need(text.encode("utf-8")==raw,"86 whole automatic helper roundtrip")
    return source085_runner_predecessor(old)


def source085_runner_predecessor(raw):
    """Whole fixed helper inverse only; execute the actual current helper below."""
    need(type(raw) is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==
         (15784,"a5c66fd9dbb6c77db4f9a7cf43207a2b0670e3e3af5f9d5ebecd0ada9e6b093c"),
         "85 exact current automatic runner required")
    seams=((b"        source083_path=source/'tests/source083-qualification/predecessor.py'\n", b"        source085_path=source/'tests/source085-qualification/predecessor.py'\n        source085_data=source/'tests/source085-qualification/source-splices.json'\n        need(sha(source085_path.read_bytes())=='13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b'\n             and sha(source085_data.read_bytes())=='9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277',\n             'exact reviewed 085 whole-source qualification inputs required')\n        source085=load(source085_path,'source085_actual_qualification')\n        r['source085_qualification_inputs']=[ref(source085_path),ref(source085_data)]\n        source083_path=source/'tests/source083-qualification/predecessor.py'\n"), (b'            if rel==\'src/org/trillionnium/hepta/local/MainActivity.java\':\n                ui_prior,ui082_proof=source082.predecessor(current,"MainActivity")\n', b'            if rel==\'tests/native-auto-target/run_host.py\':\n                qualified,helper085_proof=source085.predecessor(current,rel)\n                r["source085_auto_helper_qualification"]=helper085_proof\n            if rel==\'src/org/trillionnium/hepta/local/MainActivity.java\':\n                ui84,ui085_proof=source085.predecessor(current,"MainActivity")\n                r["source085_UI_qualification"]=ui085_proof\n                ui_prior,ui082_proof=source082.predecessor(ui84,"MainActivity")\n'), (b'        guard_082,controller083_proof=source083.predecessor(guard_current,"LocalTaskController")\n', b'        guard_084,controller085_proof=source085.predecessor(guard_current,"LocalTaskController")\n        r["source085_Controller_qualification"]=controller085_proof\n        guard_082,controller083_proof=source083.predecessor(guard_084,"LocalTaskController")\n'), (b"        need(prior_guard.count(previous_tools)==1 and guard.count(current_tools)==1\n             and guard.replace(current_tools,previous_tools,1)==prior_guard,\n             'actual StageA guard may contain only the reviewed detail-scroll tool addition')\n", b"        guard_084_method=query.java_block(guard_084,'static void requireLfm3VlToolsSelection(')\n        need(prior_guard.count(previous_tools)==1 and guard_084_method.count(current_tools)==1\n             and guard_084_method.replace(current_tools,previous_tools,1)==prior_guard,\n             'the complete qualified 084 StageA guard must preserve the original detail-scroll inverse')\n        r['source085_current_guard']=dict(current_method_bytes=len(guard.encode()),\n            current_method_sha256=sha(guard.encode()),qualified084_method_bytes=len(guard_084_method.encode()),\n            qualified084_method_sha256=sha(guard_084_method.encode()),whole_current_source_and_inverse_verified=True,\n            actual_current_guard_compiled=True,historical_guard_compiled=False)\n"))
    prior=raw
    for before,after in reversed(seams):
        need(prior.count(after)==1,"85 unique complete runner inverse seam required")
        prior=prior.replace(after,before,1)
    need((len(prior),hashlib.sha256(prior).hexdigest())==
         (14126,"d14c389e8b65ce1af1e337e542f6c00a87233a6599c86055a976f9fbf99ff248"),
         "85 complete runner inverse must equal the actual original84 helper")
    restored=prior
    for before,after in seams:
        need(restored.count(before)==1,"85 unique runner forward seam required")
        restored=restored.replace(before,after,1)
    need(restored==raw,"85 complete runner round trip differs")
    return source083_runner_predecessor(prior)


UI114_PIN={'bytes': 20842, 'sha256': '2b9995500fa67a49666b5e73767228a0c190911790ea3ab255d4b06e62afc1df'}

def source118_repair_runner_predecessor(raw):
    """Keep every original runner validator after a complete two-seam inverse."""
    if type(raw)is not bytes or (len(raw),hashlib.sha256(raw).hexdigest())!=(20400, '58334ec393e4f2ea3fe87630079e39a05cdf12f5e6c4a54613b50ece6ce1f410'):return raw
    original=raw;seams=[('            current=(source/rel).read_bytes();qualified=current\n', "            current=(source/rel).read_bytes();qualified=current\n            qualified,repair116=provenance114['candidate118_predecessor'](current,rel,optional=True)\n            if repair116 is not None:r.setdefault('actual118_repair_fixed_qualification',{})[rel]=repair116\n"), ('                qualified,current_proof=current089.predecessor(current,rel)\n', '                qualified,current_proof=current089.predecessor(qualified,rel)\n')]
    for before,after in reversed(seams):
        before,after=before.encode(),after.encode()
        need(raw.count(after)==1,'unique integrated118 UI-runner inverse seam');raw=raw.replace(after,before,1)
    need((len(raw),hashlib.sha256(raw).hexdigest())==(20189,'9915665a3c15544132c2473651befc36b6e493ecce79b0505df1698ea8789dc6'),
         'complete original116 UI runner restored')
    restored=raw
    for before,after in seams:
        before,after=before.encode(),after.encode()
        need(restored.count(before)==1,'unique integrated118 UI-runner forward seam');restored=restored.replace(before,after,1)
    need(restored==original,'whole integrated118 UI runner roundtrip')
    return raw

def source114_runner_predecessor(raw):
    """Only an exact proof copy is inverted; the current runner remains the executed input."""
    raw=source118_repair_runner_predecessor(raw)
    need(type(raw)is bytes and (len(raw),hashlib.sha256(raw).hexdigest())==
         (20189,'9915665a3c15544132c2473651befc36b6e493ecce79b0505df1698ea8789dc6'),
         'complete current114 automatic runner')
    original=raw
    seams=[("    out.mkdir(parents=True)\n    r=dict(schema='hepta.xiaomi-vl-automatic.host.v1',all_pass=False,phone_operations=0,android_runtime=False,model_inference=False,business_verified=False,commands=[])\n    files=[]\n    def run(name,argv):\n        started=time.monotonic();env=dict(os.environ,PATH=str(jdk/'bin')+':/usr/local/bin:/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')\n        for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','PYTHONPATH'):env.pop(key,None)\n        value=subprocess.run(list(map(str,argv)),cwd=out,env=env,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)\n", "    out.mkdir(parents=True)\n    r=dict(schema='hepta.xiaomi-vl-automatic.host.v1',all_pass=False,phone_operations=0,android_runtime=False,model_inference=False,business_verified=False,commands=[])\n    files=[]\n    provenance114=__import__('runpy').run_path(str(source/'tools/current114_provenance.py'))\n    _sdk114=__import__('runpy').run_path(str(source/'tools/current114_sdk.py'))['load'](source)\n    r['actual_sdk_114']=_sdk114.receipt()\n    def run(name,argv):\n        argv=_sdk114.command(argv)\n        started=time.monotonic();env=dict(os.environ,PATH=str(jdk/'bin')+':/usr/local/bin:/usr/bin:/bin',PYTHONDONTWRITEBYTECODE='1',PYTHONNOUSERSITE='1')\n        for key in ('CLASSPATH','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','PYTHONPATH'):env.pop(key,None)\n        value=subprocess.run(list(map(str,argv)),cwd=out,env=env,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=180)\n"), ('                qualified,source086_proof=source086.predecessor(qualified,Path(rel).stem)\n                r.setdefault(\'source086_fixed_qualifications\',{})[rel]=source086_proof\n            if rel==\'tests/native-auto-target/run_host.py\':\n                qualified,helper085_proof=source085.predecessor(current,rel)\n                r["source085_auto_helper_qualification"]=helper085_proof\n            if rel==\'src/org/trillionnium/hepta/local/MainActivity.java\':\n                ui84,ui085_proof=source085.predecessor(qualified,"MainActivity")\n', '                qualified,source086_proof=source086.predecessor(qualified,Path(rel).stem)\n                r.setdefault(\'source086_fixed_qualifications\',{})[rel]=source086_proof\n            if rel==\'tests/native-auto-target/run_host.py\':\n                helper111,helper114_proof=provenance114[\'host\'](current,rel)\n                r[\'actual114_helper_qualification\']=helper114_proof\n                qualified,helper085_proof=source085.predecessor(helper111,rel)\n                r["source085_auto_helper_qualification"]=helper085_proof\n            if rel==\'src/org/trillionnium/hepta/local/MainActivity.java\':\n                ui84,ui085_proof=source085.predecessor(qualified,"MainActivity")\n'), ('        query=load(source/\'tests/web-flight/run_query_host_tests.py\',\'query_stageA\')\n        guard_source=(a.stage_controller or source/\'src/org/trillionnium/hepta/local/LocalTaskController.java\').resolve()\n        guard_current=guard_source.read_bytes()\n        guard_085,controller086_proof=source086.predecessor(guard_current,"LocalTaskController")\n        r["source086_Controller_qualification"]=controller086_proof\n        guard_084,controller085_proof=source085.predecessor(guard_085,"LocalTaskController")\n        r["source085_Controller_qualification"]=controller085_proof\n', '        query=load(source/\'tests/web-flight/run_query_host_tests.py\',\'query_stageA\')\n        guard_source=(a.stage_controller or source/\'src/org/trillionnium/hepta/local/LocalTaskController.java\').resolve()\n        guard_current=guard_source.read_bytes()\n        prefix_path=source/\'tools/current111_controller_qualification.py\'\n        prefix_ref=ref(prefix_path)\n        need((prefix_ref[\'bytes\'],prefix_ref[\'sha256\'])==(19340,\'f3e98565355e7159bb35e6d2d682b3525ba356c0d2491a73d1c8b703608975e1\'),\n             \'exact complete actual111 controller prefix author\')\n        prefix=load(prefix_path,\'xiaomi_actual111_controller_prefix\')\n        guard111,controller114_proof=provenance114[\'production\'](guard_current,\'src/org/trillionnium/hepta/local/LocalTaskController.java\')\n        r[\'actual114_controller_qualification\']=controller114_proof\n        guard_qualified,controller111_proof=prefix.predecessor(guard111)\n        r[\'actual111_controller_qualification\']=dict(author=prefix_ref,proof=controller111_proof)\n        guard_085,controller086_proof=source086.predecessor(guard_qualified,"LocalTaskController")\n        r["source086_Controller_qualification"]=controller086_proof\n        guard_084,controller085_proof=source085.predecessor(guard_085,"LocalTaskController")\n        r["source085_Controller_qualification"]=controller085_proof\n')]
    for before,after in reversed(seams):
        before,after=before.encode(),after.encode()
        need(raw.count(after)==1,'unique current114 runner inverse');raw=raw.replace(after,before,1)
    need((len(raw),hashlib.sha256(raw).hexdigest())==
         (19016,'57c4724f5d83f5f0253fdc4c45eae0de6fb3ce7a6aeea1271329ddf2d27acc45'),
         'complete current108 automatic runner restored')
    restored=raw
    for before,after in seams:
        before,after=before.encode(),after.encode()
        need(restored.count(before)==1,'unique current114 runner forward');restored=restored.replace(before,after,1)
    need(restored==original,'complete current114 runner roundtrip')
    return raw

def source114_provenance(root,read):
    path=Path(root)/'tools/current114_provenance.py'
    raw=read(dict(path=str(path),bytes=135778,sha256='0104edc20ec12f5d44abe89bf63f207f8cbbf371e2f22678993a23a18bf86065'))
    spec=importlib.util.spec_from_file_location('phone076_current114_provenance',path)
    module=importlib.util.module_from_spec(spec);exec(compile(raw,str(path),'exec'),module.__dict__)
    for path in module.sources():
        raw=path.read_bytes();read(dict(path=str(path),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest()))
    return module

def run_checks(root, out, run, report, java_home, json_jar):
    root, out, java_home, json_jar = map(Path, (root, out, java_home, json_jar))
    outer = {r["path"]: r["sha256"] for r in report["source_inputs"]}
    external = {json_jar.resolve(), (java_home/"bin/java").resolve(),
                (java_home/"bin/javac").resolve(), (java_home/"lib/ct.sym").resolve(),
                (java_home/"lib/modules").resolve(), Path(sys.executable).resolve()}

    sdk_external={}
    ui_module_cache=[]

    def read(row, directory=None):
        p = Path(row["path"])
        need(p.is_absolute() and not p.is_symlink() and p.resolve(strict=True) == p,
             "76 artifact path is not a regular original path")
        raw = p.read_bytes()
        need(type(row["bytes"]) is int and len(raw) == row["bytes"]
             and hashlib.sha256(raw).hexdigest() == row["sha256"], "76 exact artifact bytes differ")
        if directory is not None:
            need(directory in p.parents, "76 artifact leaves the declared output directory")
        if root in p.parents:
            need(outer.get(str(p.relative_to(root))) == row["sha256"],
                 "76 child input is absent from the outer full source map")
        else:
            need(out in p.parents or p in external or (p in sdk_external and
                 {k:row[k] for k in ("path","bytes","sha256")}==sdk_external[p]),
                 "76 artifact has an unrecognized external origin")
        return raw

    def ui_module():
        if not ui_module_cache:
            path=root/'tests/source089-qualification/ui_current090.py'
            raw=read(dict(path=str(path),**UI114_PIN))
            spec=importlib.util.spec_from_file_location('phone076_current114_ui',path)
            module=importlib.util.module_from_spec(spec);exec(compile(raw,str(path),'exec'),module.__dict__)
            ui_module_cache.append(module)
        return ui_module_cache[0]

    def refs(value):
        if isinstance(value, dict):
            if any(k in value for k in ('actual_sdk_114','actual_sdk_111')):
                sdk_proof=ui_module().verify_actual114_sdk(value,root)
                for row in sdk_proof['inputs'].values():
                    path=Path(row['path'])
                    need(path not in sdk_external or sdk_external[path]==row,'one exact SDK114 external identity')
                    sdk_external[path]=dict(row)
                report.setdefault('current114_sdk_dependency_replays',[]).append(sdk_proof)
            if {"path", "bytes", "sha256"} <= set(value):
                read(value)
            for item in value.values():
                refs(item)
        elif isinstance(value, list):
            for item in value:
                refs(item)

    def commands(rows, names, directory, rc="exit_code"):
        need(type(rows) is list and [r.get("name") for r in rows] == names,
             "76 actual compiler/executable sequence differs")
        for row in rows:
            need(type(row.get(rc)) is int and row[rc] == 0, "76 actual child command failed")
            for stream in ("stdout", "stderr"):
                read(row[stream], directory)

    def source_rows(rows, count, root_count=None):
        need(type(rows) is list and len(rows) == count and len({r["path"] for r in rows}) == count,
             "76 complete child input membership differs")
        for row in rows:
            read(row)
        if root_count is not None:
            need(sum(root in Path(r["path"]).parents for r in rows) == root_count,
                 "76 production/fixture input count differs")

    results = {}
    specs = [
        ("mobi047-control-pipe", "tests/mobi047-control-pipe/run_host.py", True),
        ("notes-physical-concurrency", "tests/notes-physical-concurrency/run_host.py", True),
        ("xiaomi-vl-automatic", "tests/xiaomi-vl-auto/run_host.py", True),
        ("native-calendar-compact", "tests/native-calendar-compact/run_host.py", False),
    ]
    for name, script, uses_json in specs:
        directory = out / name
        argv = [sys.executable, "-B", root/script, "--source", root, "--output", directory,
                "--java-home", java_home]
        if uses_json:
            argv += ["--json-jar", json_jar]
        run(name, argv)
        raw = (directory/"RESULT.json").read_bytes()
        p = json.loads(raw)
        need(p.get("all_pass") is True and p.get("phone_operations") == 0,
             "76 focused gate did not report actual host PASS")
        refs(p)
        if name == "mobi047-control-pipe":
            need(p.get("schema") == "hepta.mobi047.control-pipe-host.v1"
                 and p.get("real_host_pipe_and_process") is True and p.get("android_runtime") is False
                 and p.get("model_executed") is False and p.get("actual75_inference_qualified") is False
                 and p.get("strict_release8") is True and p.get("source_inputs_unchanged") is True
                 and p.get("synthetic_ready_profile_from_actual_contract") == {"bank":256, "batch":512, "ubatch":128, "context_checkpoints":0, "prompt_cache_ram_mib":0},
                 "76 actual PFD pipe scope/profile differs")
            cases = p["cases"]
            need(p.get("case_count") == 19 and p.get("assertions") == 124
                 and cases.get("all_pass") is True and len(cases.get("cases", [])) == 19
                 and cases.get("assertions") == 124 and all(r.get("passed") is True for r in cases["cases"]),
                 "76 complete real pipe regression set differs")
            commands(p["commands"], ["jni-compile","java-compile","real-pipe-cases","original-startup-and-adapter"],
                     directory, "returncode")
            source_rows(p["source_inputs"], 28, 22)
            prior = json.loads(read(p["original_startup_and_adapter"], directory))
            need(prior.get("all_pass") is True and prior.get("source_files_unchanged") is True
                 and prior.get("startup_cases", {}).get("cases") == 16
                 and prior["startup_cases"].get("actual_native_bytes_replayed") is False
                 and prior.get("historical256_startup_cases",{}).get("actual_native_bytes_replayed") is True
                 and prior["historical256_startup_cases"].get("cases") == 16
                 and prior["historical256_startup_cases"].get("assertions") == 86
                 and prior["startup_cases"].get("assertions") == 86
                 and prior.get("original_adapter_cases", {}).get("assertions") == 44
                 and len(prior["original_adapter_cases"].get("cases", [])) == 12,
                 "76 original startup/adapter assertions differ")
            source_rows(_current114_readonly.historical_source_view(
                root,prior["source_inputs"],outer,"control-pipe-nested-startup"), 70, 44); refs(prior)
            checkpoint_inputs={
                "tools/mobi047_checkpoint0_source.py":(2057,"75ad2a8561bb1d892a47ba340fb2fdd0c374eaa04e844325b10b54c17d97a3cc"),
                "tools/mobi047_checkpoint0_source.json":(8258,"21411496f558fb66184f9c21d6fc20708ff00065947cc47ff5cbb9b3f00b3319")}
            for relative,(size,digest) in checkpoint_inputs.items():
                rows=[r for r in prior["source_inputs"] if r["path"]==str(root/relative)]
                need(len(rows)==1 and (rows[0]["bytes"],rows[0]["sha256"])==(size,digest),
                     "87 original startup requires the exact two checkpoint0 whole-source proof inputs")
            provenance=prior.get("historical_startup_provenance",{})
            need(type(provenance.get("current_context_checkpoints")) is int
                 and provenance["current_context_checkpoints"]==0,
                 "87 current startup fixture must retain checkpoint0 separately from original256 bytes")
            count, assertions = 19, 124
        elif name == "notes-physical-concurrency":
            need(p.get("schema") == "hepta.notes-physical-retirement-concurrency-host-gate.v1"
                 and p.get("inputs_unchanged") is True and p.get("android_io_synthetic") is True
                 and p.get("original_assertions_changed") is False and p.get("original_deadlines_changed") is False
                 and p.get("phone_parallel_use_qualified") is False
                 and p.get("inputs_before") == p.get("inputs_after"), "76 physical retirement scope differs")
            source_rows(p["inputs_before"], 14, 10)
            baseline, candidate = p["baseline"], p["candidate"]
            need(baseline.get("all_pass") is True and candidate.get("all_pass") is True
                 and baseline.get("cases") == candidate.get("cases") == 20
                 and baseline.get("assertions") == 42 and candidate.get("assertions") == 45
                 and baseline.get("case_names") == candidate.get("case_names")
                 and len(candidate.get("case_names", [])) == 20
                 and baseline.get("variant") == "baseline" and candidate.get("variant") == "candidate",
                 "76 original/new physical identity regression differs")
            commands(p["stages"], ["original-retirement-gate","compile-focused","compile-original-adapter",
                                  "baseline-cases","candidate-cases"], directory)
            for index, expected in ((3, baseline), (4, candidate)):
                lines = read(p["stages"][index]["stdout"], directory).decode("utf-8").splitlines()
                need(len(lines) == 21 and lines[:20] == ["PASS " + n for n in expected["case_names"]]
                     and json.loads(lines[20]) == expected,
                     "76 exact twenty case lines and final physical result differ")
            original = json.loads(read(p["original_gate"], directory)); refs(original)
            need(original.get("schema") == "hepta.notes-token-retirement-host-gate.v1"
                 and original.get("all_pass") is True and original.get("inputs_unchanged") is True
                 and original.get("inputs_before") == original.get("inputs_after"),
                 "76 original retirement gate failed")
            commands(original["stages"], ["compile","token-cases","pending-read-cases",
                     "taskinfo-semantics","original-custody","original-physical-parser"], directory)
            count, assertions = 20, 45
        elif name == "xiaomi-vl-automatic":
            need(p.get("schema") == "hepta.xiaomi-vl-automatic.host.v1"
                 and p.get("android_runtime") is False and p.get("model_inference") is False
                 and p.get("business_verified") is False
                 and p.get("compile_inputs_before") == p.get("compile_inputs_after"),
                 "76 actual automatic picker/transaction scope differs")
            commands(p["commands"], ["compile","original-transitions","xiaomi-visual"], directory)
            source_rows(p["fixed_sources"], 5, 5)
            # Keep every original176 and the five old additions; actual116 adds
            # both complete retained-origin sources, with its real SDK proof.
            current114="actual_sdk_114" in p
            ui090_path=root/"tests/source089-qualification/ui_current090.py"
            ui090_raw=read(dict(path=str(ui090_path),**UI114_PIN))
            ui090_spec=importlib.util.spec_from_file_location("outer_actual090_ui_membership",ui090_path)
            ui090=importlib.util.module_from_spec(ui090_spec)
            exec(compile(ui090_raw,str(ui090_path),"exec"),ui090.__dict__)
            for member in ui090.source_inputs(root,actual114=current114):
                raw=member.read_bytes()
                read(dict(path=str(member),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest()))
            report["ui_current090_compiler_membership"]=ui090.compile_membership(p,root,directory)
            source_rows(p["compile_inputs_before"], 183 if current114 else 181)
            source_rows([row for row in p["compile_inputs_before"]
                         if row["path"]!=str(root/ui090.ENTRY)
                         and row["path"] not in {str(root/rel) for rel in ui090.CURRENT108_RETAINED}
                         and (not current114 or row["path"] not in {str(root/rel) for rel in ui090.CURRENT114_RETAINED})],176)
            bootstrap_compile_inputs=[
                root/"src/org/trillionnium/hepta/background/BootstrapRecoveryOrigin.java",
                root/"src/org/trillionnium/hepta/background/BootstrapProfileAbsenceRecovery.java",
                directory/"generated/org/trillionnium/hepta/local/BootstrapProfileRecoveryClient.java",
                directory/"generated/org/trillionnium/hepta/local/WebFlightSession.java",
                root/"src/org/trillionnium/hepta/local/UiActivityObservers.java",
                root/"src/org/trillionnium/hepta/background/ProfileTargetForeground.java",
                directory/"generated/android/widget/TextView.java",
            ]
            for source_path in bootstrap_compile_inputs:
                need(sum(row["path"]==str(source_path)for row in p["compile_inputs_before"])==1
                     and p["commands"][0]["argv"].count(str(source_path))==1,
                     "current automatic closure requires every bootstrap source, observer, foreground helper and declared Android port exactly once")
            for dependency in ("NativeCtripCityProbe.java","NativeOwnerDateClock.java","NativeCalendarOcrCancellation.java"):
                need(sum(row["path"]==str(root/"src/org/trillionnium/hepta/local"/dependency)
                         for row in p["compile_inputs_before"])==1,
                     "85 original automatic fixture requires exactly one actual added pure dependency")
            need(sum(row["path"]==str(root/"src/org/trillionnium/hepta/local/NativeXiaomiPreviewNavigation.java")
                     for row in p["compile_inputs_before"])==1,
                 "83 original automatic fixture requires the actual preview helper dependency")
            need(sum(row["path"] == str(root/"src/org/trillionnium/hepta/local/TaskDisplayText.java")
                     for row in p["compile_inputs_before"]) == 1,
                 "79 original transaction closure requires its one actual presentation dependency")
            original, current = p["original-transitions"], p["xiaomi-visual"]
            need(original.get("all_pass") is True and current.get("all_pass") is True
                 and len(original.get("cases", [])) == 18 and original.get("assertions") == 179
                 and len(current.get("cases", [])) == 14 and current.get("assertions") == 197
                 and all(x.get("passed") is True for x in original["cases"] + current["cases"]),
                 "76 complete original/new automatic transaction assertions differ")
            need(json.loads(read(p["original-transitions_result"], directory)) == original
                 and json.loads(read(p["xiaomi-visual_result"], directory)) == current,
                 "76 transaction receipt differs from actual retained result")
            guard = p["stage_A_guard"]
            # Qualification copy only: the child compiled the complete current method.
            # Replay its pinned whole-Controller inverse before retaining the old method pin.
            def current_module(relative, module_name, expected_source=None, qualification=None):
                rows = [row for row in report["source_inputs"] if row["path"] == relative]
                need(len(rows) == 1, "80 exact guard proof source membership differs")
                source_path = root/relative
                source_raw = read(dict(path=str(source_path), bytes=source_path.stat().st_size,
                                       sha256=rows[0]["sha256"]))
                if expected_source is not None:
                    qualified = source_raw if qualification is None else qualification(source_raw)
                    need((len(qualified), hashlib.sha256(qualified).hexdigest()) == expected_source,
                         "80 exact reviewed guard source inverse helper differs")
                spec = importlib.util.spec_from_file_location(module_name, source_path)
                module = importlib.util.module_from_spec(spec)
                exec(compile(source_raw, str(source_path), "exec"), module.__dict__)
                return module, source_raw
            source089,source089_raw=current_module("tests/source089-qualification/predecessor.py",
                "outer_actual_source089_ui",(8378,'e510cba03beddd5d2618cd5c87dac26e842739e19ba251dc5eedfde2f3b3bdac'))
            source089_inputs=[]
            for member in source089.source_inputs(root):
                raw=member.read_bytes()
                row=dict(path=str(member),bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
                read(row);source089_inputs.append(row)
            need(p.get("source089_inputs")==source089_inputs,"exact complete source089/final090 proof inputs")
            fixed089={};qualified089={};repaired_fixed={}
            if current114:repair_module=source114_provenance(root,read)
            for relative in ("src/org/trillionnium/hepta/local/MainActivity.java",
                             "src/org/trillionnium/hepta/local/BackgroundAutoTargetPreferences.java",
                             "src/org/trillionnium/hepta/local/RuntimeConfigTransaction.java",
                             "tests/native-auto-target/host_ports.py"):
                rows=[row for row in p["fixed_sources"]if row["path"]==str(root/relative)]
                need(len(rows)==1,"one complete current089/final090 fixed source")
                fixed_raw=read(rows[0])
                if current114:
                    fixed_raw,repair116=repair_module.candidate118_predecessor(fixed_raw,relative,optional=True)
                    if repair116 is not None:repaired_fixed[relative]=repair116
                qualified089[relative],fixed089[relative]=source089.predecessor(fixed_raw,relative)
            need(p.get("source089_qualification")==fixed089,"all four complete current089/final090 predecessors")
            need(p.get("actual118_repair_fixed_qualification",{})==repaired_fixed,
                 "all exact complete repaired UI sources qualified before original089 chain")
            need(p.get("source_head")is None
                 and p.get("source_identity_kind")=="complete_filesystem_snapshot_no_git_commit_claimed"
                 and p.get("source_status_before")==p.get("source_status_after")==source089.snapshot(root),
                 "actual complete current source snapshot, with no fabricated Git identity")
            source087,source087_raw=current_module("tests/source087-qualification/ui_sources.py","outer_actual_source087_ui",
                (1710,"ae66b5ad5fb489f41e60e698836f003bb743c1e49daf2151da4ed9355373bade"))
            data087_ref=dict(path=str(root/"tests/source087-qualification/ui-source-splices.json"),
                bytes=1073,sha256="e5ead7c7344619c25bf53f33be617899e6d6df23d84d824add08ecc26593c853")
            read(data087_ref)
            need(p.get("source087_qualification_inputs")==[
                dict(path=str(root/"tests/source087-qualification/ui_sources.py"),
                    bytes=len(source087_raw),sha256=hashlib.sha256(source087_raw).hexdigest()),data087_ref],
                "87 exact whole UI qualification inputs differ")
            source086,source086_raw=current_module("tests/source086-qualification/predecessor.py","outer_actual_source086",
                (2450, 'bbc31e226dd8dc385596744149305bed5f204686112bd8f17f5aa244696f7b6f'))
            data086_ref=dict(path=str(root/"tests/source086-qualification/source-splices.json"),
                bytes=54537,sha256='4d8d0929ca40df17b76eb21cacf6c7d6727c98cd4ce1ec513b793ed756a1600b')
            read(data086_ref)
            need(p.get("source086_qualification_inputs")==[
                dict(path=str(root/"tests/source086-qualification/predecessor.py"),
                    bytes=len(source086_raw),sha256=hashlib.sha256(source086_raw).hexdigest()),data086_ref],
                "86 exact qualification inputs differ")
            fixed086={}
            for rel in ("src/org/trillionnium/hepta/local/MainActivity.java","src/org/trillionnium/hepta/local/BackgroundAutoTargetPreferences.java","src/org/trillionnium/hepta/local/RuntimeConfigTransaction.java"):
                selected=[row for row in p["fixed_sources"]if row["path"]==str(root/rel)]
                need(len(selected)==1,"86 exact fixed source membership")
                current_fixed=qualified089[rel]
                if rel=="src/org/trillionnium/hepta/local/MainActivity.java":
                    current_fixed,ui087_proof=source087.predecessor(current_fixed)
                    need(ui087_proof==p.get("source087_UI_qualification"),
                         "87 complete current UI predecessor proof differs")
                unused,proof086=source086.predecessor(current_fixed,Path(rel).stem)
                fixed086[rel]=proof086
            need(p.get("source086_fixed_qualifications")==fixed086,"86 full fixed source proof differs")
            runner, runner_raw = current_module("tests/xiaomi-vl-auto/run_host.py", "outer_actual_stage_a",
                (12417, "876c8761753a29fe2d2ba6f353badba2d4990621da47d568e1d08ad31ed4dd6f"),
                lambda raw: source087_runner_predecessor(ui090.runner_predecessor(source092_runner_predecessor(source114_runner_predecessor(raw) if current114 else raw))))
            source082, source082_raw = current_module("tests/source082-qualification/predecessor.py",
                "outer_actual_source082_qualification",
                (1736, "1932fd1f2b7c04bfe3953329cc63de60be4d4066bdc7d577e522b2695f535a87"))
            data_path = root/"tests/source082-qualification/source-splices.json"
            data_ref = dict(path=str(data_path), bytes=25294,
                sha256="ed2c80ec9582a3a3821315dc878e40399f37710a8232b598a9849452c0cc7917")
            read(data_ref)
            need(p.get("source082_qualification_inputs") == [
                dict(path=str(root/"tests/source082-qualification/predecessor.py"),
                     bytes=len(source082_raw), sha256=hashlib.sha256(source082_raw).hexdigest()),
                data_ref], "82 exact current qualification input closure differs")
            source083, source083_raw = current_module("tests/source083-qualification/predecessor.py",
                "outer_actual_source083_qualification",
                (2115,"28c87da387e68fa308c896e92a5d6c3be4ff45e0f9f151f1e430f8c62b36513d"))
            data083_ref=dict(path=str(root/"tests/source083-qualification/source-splices.json"),
                bytes=671064,sha256="10261bae7d5cae389ee136a8053cc74b065f48d487399bcbcbd82d232cbe1f61")
            read(data083_ref)
            need(p.get("source083_qualification_inputs")==[
                dict(path=str(root/"tests/source083-qualification/predecessor.py"),
                     bytes=len(source083_raw),sha256=hashlib.sha256(source083_raw).hexdigest()),data083_ref],
                 "83 exact current qualification input closure differs")
            source085, source085_raw = current_module("tests/source085-qualification/predecessor.py",
                "outer_actual_source085_qualification",
                (2232,"13bde6f0254fc5c24dea2d667da57b72be47cc731d4da5ca7cc2384fd1ed050b"))
            data085_ref=dict(path=str(root/"tests/source085-qualification/source-splices.json"),
                bytes=237454,sha256="9220fa455be56f98c77b5cbcb8e35b6c90d9e63c74d8d466c2b7608775d2b277")
            read(data085_ref)
            need(p.get("source085_qualification_inputs")==[
                dict(path=str(root/"tests/source085-qualification/predecessor.py"),
                     bytes=len(source085_raw),sha256=hashlib.sha256(source085_raw).hexdigest()),data085_ref],
                 "85 exact whole-source qualification closure differs")
            auto_rows=[r for r in p["fixed_sources"] if r["path"]==str(root/"tests/native-auto-target/run_host.py")]
            need(len(auto_rows)==1,"85 current automatic helper source required")
            helper_current=read(auto_rows[0])
            if current114:
                provenance114=source114_provenance(root,read)
                helper_current,helper114_proof=provenance114.host(helper_current,"tests/native-auto-target/run_host.py")
                need(helper114_proof==p.get("actual114_helper_qualification"),"complete current114 automatic-helper inverse receipt")
            auto_previous,auto085_proof=source085.predecessor(helper_current,"tests/native-auto-target/run_host.py")
            need(auto085_proof==p.get("source085_auto_helper_qualification")
                 and (len(auto_previous),hashlib.sha256(auto_previous).hexdigest())==
                     (9404,"0614cf09b3c53b1eda797c869b1991d4c76e58f361b4d0203900ad8c6adf246d"),
                 "85 actual automatic helper complete inverse differs")
            actual_source = read(guard["source"])
            controller_input=actual_source
            if current114:
                controller111,controller114_proof=provenance114.production(actual_source,"src/org/trillionnium/hepta/local/LocalTaskController.java")
                need(controller114_proof==p.get("actual114_controller_qualification"),"complete current114 Controller inverse receipt")
                prefix,prefix_raw=current_module("tools/current111_controller_qualification.py",
                    "outer_actual111_controller_prefix",(19340,"f3e98565355e7159bb35e6d2d682b3525ba356c0d2491a73d1c8b703608975e1"))
                controller_input,controller111_proof=prefix.predecessor(controller111)
                need(p.get("actual111_controller_qualification")==dict(
                    author=dict(path=str(root/"tools/current111_controller_qualification.py"),
                                bytes=len(prefix_raw),sha256=hashlib.sha256(prefix_raw).hexdigest()),
                    proof=controller111_proof),"complete actual111 Controller prefix receipt")
            source085_input,controller086_proof=source086.predecessor(controller_input,"LocalTaskController")
            need(controller086_proof==p.get("source086_Controller_qualification"),"86 exact whole Controller inverse receipt differs")
            source084_input,controller085_proof=source085.predecessor(source085_input,"LocalTaskController")
            need(controller085_proof==p.get("source085_Controller_qualification"),
                 "85 actual whole Controller inverse receipt differs")
            source082_input, controller083_proof = source083.predecessor(source084_input,"LocalTaskController")
            need(controller083_proof==p.get("source083_Controller_qualification"),
                 "83 actual whole Controller inverse receipt differs")
            source081, controller082_proof = source082.predecessor(source082_input, "LocalTaskController")
            need(controller082_proof == p.get("source082_Controller_qualification"),
                 "82 actual whole Controller inverse receipt differs")
            ui_source = read(p["bundle_import_UI_source_proof"]["actual_source"])
            if current114:
                ui_source,ui118_repair=repair_module.candidate118_predecessor(ui_source,"src/org/trillionnium/hepta/local/MainActivity.java",optional=True)
                need(ui118_repair==repaired_fixed.get("src/org/trillionnium/hepta/local/MainActivity.java"),
                     "bundle-import complete118 UI prefix matches fixed-source qualification")
            ui089,ui089_proof=source089.predecessor(ui_source,"src/org/trillionnium/hepta/local/MainActivity.java")
            need(ui089_proof==fixed089["src/org/trillionnium/hepta/local/MainActivity.java"],
                 "complete current source089/final090 bundle-import predecessor")
            ui086,ui087_proof=source087.predecessor(ui089)
            need(ui087_proof==p.get("source087_UI_qualification"),
                 "87 exact UI proof is required for the complete bundle-import predecessor")
            ui085,unused_ui086_proof=source086.predecessor(ui086,"MainActivity")
            ui084,ui085_proof=source085.predecessor(ui085,"MainActivity")
            need(ui085_proof==p.get("source085_UI_qualification"),"85 actual whole UI inverse receipt differs")
            ui081, ui082_proof = source082.predecessor(ui084, "MainActivity")
            unused_ui_prior, ui_proof = runner.bundle_import_ui_predecessor(ui081)
            need(ui082_proof == p.get("source082_UI_qualification")
                 and dict(ui_proof, actual_source=p["bundle_import_UI_source_proof"]["actual_source"])
                     == p["bundle_import_UI_source_proof"],
                 "82 actual whole UI inverse receipt differs")
            previous_source, source_proof = runner.detail_scroll_controller_predecessor(source081)
            need(source_proof == p.get("stage_A_detail_scroll_source_proof"),
                 "80 actual whole guard source inverse receipt differs")
            query, unused_query_raw = current_module("tests/web-flight/run_query_host_tests.py",
                                                     "outer_actual_stage_a_extractor")
            actual_method = query.java_block(actual_source, "static void requireLfm3VlToolsSelection(").encode("utf-8")
            previous_method = query.java_block(previous_source, "static void requireLfm3VlToolsSelection(").encode("utf-8")
            qualified084_method=query.java_block(source084_input,"static void requireLfm3VlToolsSelection(").encode("utf-8")
            need(p.get("source085_current_guard")==dict(
                current_method_bytes=len(actual_method),current_method_sha256=hashlib.sha256(actual_method).hexdigest(),
                qualified084_method_bytes=len(qualified084_method),qualified084_method_sha256=hashlib.sha256(qualified084_method).hexdigest(),
                whole_current_source_and_inverse_verified=True,actual_current_guard_compiled=True,historical_guard_compiled=False),
                "85 actual current guard and strictly qualified84 method roles differ")
            need(guard.get("method_bytes") == len(actual_method)
                 and guard.get("method_sha256") == hashlib.sha256(actual_method).hexdigest(),
                 "80 executed current guard differs from the actual source method")
            guard = dict(guard, method_bytes=len(previous_method),
                         method_sha256=hashlib.sha256(previous_method).hexdigest())
            need(guard.get("method_bytes") == 4248
                 and guard.get("method_sha256") == "bb908f625e1ca56a85ab42c971f3a48111ce10a0534280cc4ce9fccb457bd28b"
                 and guard.get("method_body_verbatim") is True
                 and guard.get("same_selection_created_by_actual_UI") is True,
                 "76 exact Stage A guard/real UI selection binding differs")
            count, assertions = 32, 376
        else:
            need(p.get("schema") == "hepta.calendar076.compact-grammar-host.v1"
                 and p.get("strict_release8") is True and p.get("source_files_unchanged") is True
                 and p.get("model_inference") is False and p.get("actual_tokenizer_reexecuted") is False
                 and p.get("actual_tokenizer_receipt_replayed") is True
                 and p.get("actual_native_success_or_coordinates_authorized") is False
                 and p.get("original_protocol_gate_required_by_canonical") is True
                 and p.get("original_protocol_gate_invoked_here") is False
                 and p.get("case_count") == 37
                 and p.get("case_names_sha256") == "3655e4f03afb803a457c16c301c0655ace06973f4668af67acf0bcac851ce7d6"
                 and len(p.get("cases", [])) == 37 and all(x.get("passed") is True for x in p["cases"]),
                 "76 exact calendar grammar/budget regression differs")
            compact114="actual114_protocol_qualification" in p
            compact114_sources=set()
            if compact114:
                provenance114=source114_provenance(root,read)
                protocol=root/"src/org/trillionnium/hepta/local/NativeCalendarDateProtocol.java"
                protocol_raw=protocol.read_bytes()
                read(dict(path=str(protocol),bytes=len(protocol_raw),sha256=hashlib.sha256(protocol_raw).hexdigest()))
                unused_protocol,protocol114_proof=provenance114.production(protocol_raw,str(protocol.relative_to(root)))
                need(protocol114_proof==p["actual114_protocol_qualification"],"complete current114 compact protocol inverse receipt")
                compact114_sources={str(path.relative_to(root)) for path in provenance114.sources()}
                need(compact114_sources=={"tools/current114_provenance.py","tests/current114-provenance/SOURCE114-TO111.json", "tests/current114-provenance/HOST114-TO111.json"},
                     "closed current114 compact protocol proof sources")
            source_rows(p["source_inputs"], 33 if compact114 else 30,33 if compact114 else 30)
            # The original30 remain; typed114 additionally binds exactly its three full-source proof inputs.
            compact_source_names = {
                "src/org/trillionnium/hepta/local/NativeAppGoal.java",
                "src/org/trillionnium/hepta/local/NativeCalendarDateIntent.java",
                "src/org/trillionnium/hepta/local/NativeCalendarDateProtocol.java",
                "tests/action-grammar/gbnf_recognizer.py",
                "tests/native-calendar-compact/DERIVATION.json",
                "tests/native-calendar-compact/actual75/decision.gbnf",
                "tests/native-calendar-compact/actual75/native-result.json",
                "tests/native-calendar-compact/actual75/prompt.txt",
                "tests/native-calendar-compact/actual75/raw.txt",
                "tests/native-calendar-compact/actual75/request.json",
                "tests/native-calendar-compact/actual75/system.txt",
                "tests/native-calendar-compact/run_host.py",
                "tests/native-calendar-compact/tokenizer/MANIFEST.json",
                "tests/native-calendar-compact/tokenizer/MODEL-TRANSFER.json",
                "tests/native-calendar-compact/tokenizer/OFFICIAL-MODEL-API.json",
                "tests/native-calendar-compact/tokenizer/PROBE-OUTPUT.ndjson",
                "tests/native-calendar-compact/tokenizer/PROBE.json",
                "tests/native-calendar-compact/tokenizer/RESULT.json",
                "tests/native-calendar-compact/tokenizer/TOKENIZER-OUTPUT.ndjson",
                "tests/native-calendar-compact/tokenizer/VECTORS.json",
                "tests/native-calendar-compact/tokenizer/compile.stderr",
                "tests/native-calendar-compact/tokenizer/compile.stdout",
                "tests/native-calendar-compact/tokenizer/tokenize.stderr",
                "tests/native-calendar-compact/tokenizer/tokenize_batch.cpp",
                "tests/native-calendar-compact/tokenizer/tokenizer_budget_host.py",
                "tests/native-calendar-date-protocol/NativeCalendarDateProtocolHostTest.java",
                "tests/native-calendar-projection/CALENDAR-PRODUCTION-DELTA.json",
                "tests/native-calendar-projection/production_predecessor.py",
                "tests/source083-qualification/predecessor.py",
                "tests/source083-qualification/source-splices.json",
            }
            need({str(Path(row["path"]).relative_to(root)) for row in p["source_inputs"]}
                 == compact_source_names|compact114_sources and p["source_inputs"] == p.get("source_inputs_after"),
                 "83 exact original compact inputs plus current qualification closure differ")
            commands(p["commands"], ["old-compile","old-format","new-compile","new-format"], directory)
            count, assertions = 37, 37
        results[name] = {"path": str((directory/"RESULT.json").relative_to(out)),
                         "bytes":len(raw),"sha256":hashlib.sha256(raw).hexdigest(),
                         "cases":count,"assertions":assertions,"phone_operations":0,
                         "phone_qualified":False}
    report["phone076_integration_gates"] = results
