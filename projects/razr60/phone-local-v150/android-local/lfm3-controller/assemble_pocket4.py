#!/usr/bin/env python3
"""Assemble and sign an explicit Android build variant, then verify its actual APK."""
from pathlib import Path
import hashlib, json, os, subprocess, zipfile, struct, shutil, sys
import re
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parent
sys.path.insert(0,str(ROOT/'tools'))
from build_identity import (verify_source_inputs, actual_build_identity, selected_variant,
                            build_configuration, claim_build_output, compiled_debuggable)
from model_profiles import PROFILES,DEFAULT_PROFILE,LLAMA_COMMIT
from verify_calendar_ocr_runtime import verify_calendar_ocr_runtime
from verify_runtime import verify_runtime_archive
from verify_mobimind_runtime import verify_mobimind_runtime,verify_worker_linker_policy
from verify_ui_venus_runtime import verify_ui_venus_runtime,verify_worker_dynamic
from verify_vlm_runtime import verify_vlm_runtime,verify_vlm_worker_dynamic
from android_elf_contract import verify_android_arm64_pie
from verify_mobi047_les_runtime import verify_mobi047_runtime,verify_mobi047_dynamic
VARIANT=selected_variant(os.environ)
CONFIGURATION=build_configuration(ROOT,VARIANT)
OUT,OUTPUT_MARKER=claim_build_output(ROOT,VARIANT,os.environ)
KEYS=ROOT/'keys'
sdk_directory=os.environ.get('GENIEX_ANDROID_LIB_DIR')
if not sdk_directory: raise RuntimeError('Set GENIEX_ANDROID_LIB_DIR to the pinned GenieX 0.12.0 Android arm64 lib directory')
SDK=Path(sdk_directory).expanduser().resolve(strict=True)

def tool(name, environment_name):
    value=os.environ.get(environment_name) or shutil.which(name)
    if not value: raise RuntimeError('Set '+environment_name+' or install '+name+' on PATH')
    return value

APKSIGNER=tool('apksigner','APKSIGNER')
AAPT2=tool('aapt2','AAPT2')
READELF=tool('readelf','READELF')
manifest_root=ET.parse(ROOT/'AndroidManifest.xml').getroot()
version_code=int(manifest_root.get('{http://schemas.android.com/apk/res/android}versionCode'))
version_name=manifest_root.get('{http://schemas.android.com/apk/res/android}versionName')
control=manifest_root.find('application/service') is not None
# The local controller remains offline. Only the same-signer helper binding
# permission is present from v53 onward; older packages retain an empty set.
expected_permissions=['org.trillionnium.hepta.webhelper.permission.BIND_EVIDENCE'] if control and version_code>=53 else []
permission_nodes=[node for node in manifest_root if node.tag.startswith('uses-permission')]
permission_name='{http://schemas.android.com/apk/res/android}name'
if (any(node.tag!='uses-permission' or set(node.attrib)!={permission_name} for node in permission_nodes)
        or sorted(node.get(permission_name) for node in permission_nodes)!=expected_permissions):
    raise RuntimeError('Source permissions must equal the exact version-bound offline controller set')
APK=OUT/(('hepta-local-'+version_name.split('-')[0]+'.apk') if control else 'hepta-localprobe-0.1.%d.apk'%(version_code-1))
UNSIGNED=OUT/('hepta-local-control-unsigned.apk' if control else 'hepta-localprobe-unsigned.apk')
REPORT=OUT/('control-v%d-static'%version_code) if control else OUT/('probe-v%d-static'%version_code) if version_code>1 else OUT
REPORT.mkdir(exist_ok=True)
KEYS.mkdir(exist_ok=True,mode=0o700)

def run(args):
    print('RUN', ' '.join(map(str,args)),flush=True)
    p=subprocess.run(list(map(str,args)),check=True,capture_output=True,text=True,timeout=180)
    print(p.stdout,end='',flush=True)
    if p.stderr: print(p.stderr,end='',flush=True)
    return p.stdout

def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
if sha(SDK/'libgeniex.so') != '1652df8156ed62d3a53925a95011d396f43fba73f1be1af1e037798d680e3c78':
    raise RuntimeError('Pinned GenieX Android library identity mismatch')
if sha(ROOT/'native/vendor/geniex.h') != '0e773cf1e8318e68b8de6c8af75dc6a72a529397d61514617d91c796ba4dd9af':
    raise RuntimeError('Pinned GenieX header identity mismatch')
libraries={'libhepta_local_runner.so':OUT/'libhepta_local_runner.so','libgeniex.so':SDK/'libgeniex.so'}
for f in sorted((SDK/'llama_cpp').glob('*.so')):
    if f.name.startswith('libggml-htp-v') and f.name!='libggml-htp-v79.so': continue
    libraries['libgeniex_plugin_llama_cpp.so' if f.name=='libgeniex_plugin.so' else f.name]=f
required={'libgeniex_plugin_llama_cpp.so','libggml.so','libggml-base.so','libggml-cpu.so',
    'libggml-opencl.so','libggml-hexagon.so','libggml-htp-v79.so','libllama.so','libllama-common.so','libmtmd.so','libomp.so'}
missing=required-set(libraries)
if missing: raise RuntimeError('Incomplete pinned llama_cpp runtime: '+str(sorted(missing)))
if any('qairt' in name.lower() or 'qnn' in name.lower() for name in libraries):
    raise RuntimeError('QAIRT binaries cannot substitute for this GGUF runtime')
runtime_archive=Path(os.environ.get('GENIEX_ANDROID_ARCHIVE',str(SDK.parent/'geniex-android-v0.12.0.tar.gz'))).expanduser().resolve()
runtime_relative={name:str(path.relative_to(SDK)) for name,path in libraries.items() if name!='libhepta_local_runner.so'}
runtime_expected=verify_runtime_archive(runtime_archive,SDK,runtime_relative.values())
mobi_directory=os.environ.get('MOBIMIND_ANDROID_RUNTIME_DIR')
if not mobi_directory:
    raise RuntimeError('Set MOBIMIND_ANDROID_RUNTIME_DIR to the separately pinned r4 Android worker/runtime')
mobimind_expected=verify_mobimind_runtime(ROOT,Path(mobi_directory).expanduser().resolve(strict=True))
if set(mobimind_expected)&set(libraries):
    raise RuntimeError('MNN members must not replace any original GenieX runtime member')
libraries.update({name:item['path'] for name,item in mobimind_expected.items()})
venus_directory=os.environ.get('UI_VENUS_ANDROID_RUNTIME_DIR')
if not venus_directory:
    raise RuntimeError('Set UI_VENUS_ANDROID_RUNTIME_DIR to the independently built ordinary-App UI-Venus worker')
ui_venus_expected=verify_ui_venus_runtime(ROOT,Path(venus_directory).expanduser().resolve(strict=True))
if set(ui_venus_expected)&set(libraries):
    raise RuntimeError('UI-Venus worker must not replace any original GenieX/MNN member')
libraries.update({name:item['path'] for name,item in ui_venus_expected.items()})
vlm_directory=os.environ.get('LOCAL_VLM_ANDROID_RUNTIME_DIR')
if not vlm_directory:
    raise RuntimeError('Set LOCAL_VLM_ANDROID_RUNTIME_DIR to the independently rebuilt current-frame VLM worker')
vlm_provenance=os.environ.get('LOCAL_VLM_BUILD_PROVENANCE','historical-private-replay')
if vlm_provenance=='public-source-build-v1':
    from vlm_public_provenance import verify_public_vlm_runtime
    vlm_expected=verify_public_vlm_runtime(ROOT,Path(vlm_directory).expanduser().resolve(strict=True))
elif vlm_provenance=='historical-private-replay':
    vlm_expected=verify_vlm_runtime(ROOT,Path(vlm_directory).expanduser().resolve(strict=True))
else:
    raise RuntimeError('LOCAL_VLM_BUILD_PROVENANCE must explicitly select historical-private-replay or public-source-build-v1')
if set(vlm_expected)&set(libraries):
    raise RuntimeError('Current-frame VLM worker must not replace any existing runtime member')
libraries.update({name:item['path'] for name,item in vlm_expected.items()})
mobi047_directory=os.environ.get('MOBI047_ANDROID_RUNTIME_DIR')
if not mobi047_directory:
    raise RuntimeError('Set MOBI047_ANDROID_RUNTIME_DIR to the exact LES worker package with its original failed build and completed verification')
mobi047_expected=verify_mobi047_runtime(ROOT,Path(mobi047_directory).expanduser().resolve(strict=True))
if set(mobi047_expected)&set(libraries):
    raise RuntimeError('Mobi047 private ABI must not replace any existing GenieX/MNN/VLM runtime member')
libraries.update({name:item['path'] for name,item in mobi047_expected.items()})
ocr_directory=os.environ.get('LOCAL_OCR_ANDROID_RUNTIME_DIR')
if not ocr_directory:
    raise RuntimeError('Set LOCAL_OCR_ANDROID_RUNTIME_DIR to the complete pinned synchronous OCR package')
calendar_ocr=verify_calendar_ocr_runtime(ROOT,Path(ocr_directory).expanduser().resolve(strict=True))
ocr_expected=calendar_ocr['libraries']
if set(ocr_expected)&set(libraries):
    raise RuntimeError('OCR JNI libraries must not replace any existing inference runtime member')
libraries.update({name:item['path'] for name,item in ocr_expected.items()})
build=json.loads((OUT/'mac-build-receipt.json').read_text())
verify_source_inputs(ROOT,build)
if build['build_configuration']!=CONFIGURATION or build.get('build_output_marker')!=OUTPUT_MARKER:
    raise RuntimeError('Requested assembly variant differs from the compiled output and directory marker')
if build.get('calendar_ocr_runtime')!=calendar_ocr['receipt']:
    raise RuntimeError('OCR compilation and assembly must use the same exact runtime and D8 package')
actual_build_asset=actual_build_identity(ROOT,build)
actual_build_asset_name='assets/hepta-build-identity.json'
dex_outputs=list((OUT/'dex').glob('*.dex'))
expected_dex_names=['classes.dex']+['classes%d.dex'%i for i in range(2,len(dex_outputs)+1)]
if not dex_outputs or {path.name for path in dex_outputs}!=set(expected_dex_names):
    raise RuntimeError('Actual DEX output must have a complete consecutive standard member list')
dex_outputs=[OUT/'dex'/name for name in expected_dex_names]
expected_outputs={path.name:path for path in dex_outputs}
expected_outputs.update({'base.apk':OUT/'base.apk','libhepta_local_runner.so':OUT/'libhepta_local_runner.so'})
seen=set()
expected_artifact_sha={}
for item in build['artifacts']:
    name=Path(item['path']).name
    if name not in expected_outputs or name in seen or sha(expected_outputs[name])!=item['sha256']:
        raise RuntimeError('Mac build artifact binding failed: '+name)
    seen.add(name)
    expected_artifact_sha[name]=item['sha256']
if seen!=set(expected_outputs) or build.get('runtime')!='llama_cpp':
    raise RuntimeError('Expected the complete LFM3 Mac build')
# Verify host ELF dependencies without confusing Hexagon DSP ELF dependencies
# with Android linker libraries. System/vendor libraries are never copied in.
platform_libraries={'libc.so','libm.so','libdl.so','liblog.so','libandroid.so',
    'libOpenCL.so','libcdsprpc.so','libadsprpc.so','libz.so','libjnigraphics.so'}
dependencies={}
mobimind_linker_policy=None
ui_venus_linker_policy=None
vlm_linker_policy=None
mobi047_linker_policy={}
for name,path in libraries.items():
    with path.open('rb') as binary: header=binary.read(52)
    if header[:4]!=b'\x7fELF' or len(header)<20 or header[5]!=1: raise RuntimeError('Not a little-endian ELF library: '+name)
    machine=struct.unpack_from('<H',header,18)[0]
    if name=='libggml-htp-v79.so':
        if machine!=164: raise RuntimeError('HTP v79 library is not Hexagon ELF')
        continue
    if name=='libm047-htp-v79.so':
        if header[4]!=1 or machine!=164 or struct.unpack_from('<I',header,36)[0]!=0x79:
            raise RuntimeError('Mobi047 DSP member is not exact v79 Hexagon ELF32')
        dynamic=subprocess.run([READELF,'-d',str(path)],check=True,capture_output=True,text=True,timeout=30).stdout
        mobi047_linker_policy[name]=verify_mobi047_dynamic(name,dynamic,mobi047_expected[name])
        continue
    if machine!=183 or header[4]!=2: raise RuntimeError('Android host library is not ELF64 AArch64: '+name)
    dynamic=subprocess.run([READELF,'-d',str(path)],check=True,capture_output=True,text=True,timeout=30).stdout
    needed=re.findall(r'\(NEEDED\).*?\[([^]]+)\]',dynamic)
    if name in mobimind_expected and needed!=mobimind_expected[name]['needed']:
        raise RuntimeError('Actual MNN ELF dependencies differ from the pinned Android build: '+name)
    if name=='libhepta_mobimind_runner.so':
        mobimind_linker_policy=verify_worker_linker_policy(dynamic)
    if name in ui_venus_expected:
        ui_venus_linker_policy=verify_worker_dynamic(dynamic,ui_venus_expected[name])
    if name in vlm_expected:
        vlm_linker_policy=verify_vlm_worker_dynamic(dynamic,vlm_expected[name])
    if name in mobi047_expected:
        mobi047_linker_policy[name]=verify_mobi047_dynamic(name,dynamic,mobi047_expected[name])
    if name in ocr_expected and needed!=ocr_expected[name]['needed']:
        raise RuntimeError('Actual OCR ELF dependencies differ from the pinned build: '+name)
    unresolved=set(needed)-set(libraries)-platform_libraries
    if unresolved: raise RuntimeError('Unresolved Android library dependencies for '+name+': '+str(sorted(unresolved)))
    dependencies[name]=needed
if mobimind_linker_policy is None:
    raise RuntimeError('Pinned MNN worker linker policy was not verified')
if ui_venus_linker_policy is None:
    raise RuntimeError('Independent UI-Venus App worker linker policy was not verified')
if vlm_linker_policy is None:
    raise RuntimeError('Independent current-frame VLM worker linker policy was not verified')
if set(mobi047_linker_policy)!=set(mobi047_expected):
    raise RuntimeError('Every independent Mobi047 runtime member must pass its private linker policy')

with zipfile.ZipFile(OUT/'base.apk') as base, zipfile.ZipFile(UNSIGNED,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    if actual_build_asset_name in base.namelist(): raise RuntimeError('Unexpected preexisting build identity asset')
    z.writestr(actual_build_asset_name,actual_build_asset)
    for info in base.infolist():
        if info.filename=='resources.arsc':
            resource=zipfile.ZipInfo(info.filename,(2026,11,8,0,0,0))
            resource.compress_type=zipfile.ZIP_STORED
            resource.external_attr=(0o100644<<16)
            padding=(-(z.fp.tell()+30+len(info.filename.encode('utf-8'))+4))%4
            resource.extra=struct.pack('<HH',0xffff,padding)+b'\0'*padding
            z.writestr(resource,base.read(info.filename))
        else:
            z.writestr(info.filename,base.read(info.filename))
    reserved=set(base.namelist())|{actual_build_asset_name}|{path.name for path in dex_outputs}
    reserved|={'lib/arm64-v8a/'+name for name in libraries}
    if reserved&set(calendar_ocr['resources']):
        raise RuntimeError('OCR asset or Java resource would replace an application member')
    for path in dex_outputs:
        z.write(path,path.name)
    for name,item in calendar_ocr['resources'].items():
        payload=item['source_path'].read_bytes()
        if len(payload)!=item['bytes'] or hashlib.sha256(payload).hexdigest()!=item['sha256']:
            raise RuntimeError('OCR resource changed before packaging: '+name)
        z.writestr(name,payload)
    for name,path in libraries.items():
        info=zipfile.ZipInfo('lib/arm64-v8a/'+name,(2026,11,8,0,0,0))
        info.compress_type=zipfile.ZIP_DEFLATED
        info.external_attr=(0o100755<<16)
        z.writestr(info,path.read_bytes(),compress_type=zipfile.ZIP_DEFLATED,compresslevel=6)

key=Path(os.environ.get('HEPTA_SIGNING_KEY_PATH',str(KEYS/'hepta-local-debug.jks'))).expanduser().resolve()
created_signing_key=False
if not key.exists():
    if os.environ.get('HEPTA_REQUIRE_EXISTING_KEY')=='1':
        raise RuntimeError('An existing installation must be upgraded with its original signing key; no new key created')
    if 'HEPTA_SIGNING_KEY_PATH' in os.environ:
        raise RuntimeError('Explicit signing key does not exist; refusing to create a substitute')
    keytool=os.environ.get('KEYTOOL') or shutil.which('keytool')
    if keytool is None: raise RuntimeError('keytool unavailable; generate debug key with cached Mac JDK')
    run([keytool,'-genkeypair','-keystore',key,'-storepass','android','-keypass','android','-alias','hepta-local-debug',
        '-dname','CN=Hepta Local Debug,O=Local Development,C=CN','-keyalg','RSA','-keysize','3072','-validity','3650','-noprompt'])
    key.chmod(0o600)
    created_signing_key=True
run([APKSIGNER,'sign','--ks',key,'--ks-key-alias','hepta-local-debug','--ks-pass','pass:android',
    '--key-pass','pass:android','--min-sdk-version','30','--out',APK,UNSIGNED])
verify=run([APKSIGNER,'verify','--verbose','--print-certs',APK])
badging=run([AAPT2,'dump','badging',APK])
permissions=run([AAPT2,'dump','permissions',APK])
manifest=run([AAPT2,'dump','xmltree',APK,'--file','AndroidManifest.xml'])
actual_debuggable=compiled_debuggable(manifest)
if actual_debuggable is not CONFIGURATION['debuggable']:
    raise RuntimeError('Actual APK debugging flag differs from the requested and compiled variant')
actual_permissions=[]
for line in permissions.splitlines():
    if line.strip().startswith('uses-permission'):
        entry=re.fullmatch(r"uses-permission: name='([^']+)'",line.strip())
        if entry is None:raise RuntimeError('Unexpected compiled permission record')
        actual_permissions.append(entry.group(1))
actual_permissions.sort()
if actual_permissions!=expected_permissions or 'android.permission.INTERNET' in manifest:
    raise RuntimeError('Compiled permissions must equal the exact offline controller set; INTERNET is forbidden')
if "package: name='org.trillionnium.hepta.local'" not in badging: raise RuntimeError('package mismatch')
actual_identity=re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']*)'",badging,re.MULTILINE)
if not actual_identity or actual_identity.groups()!=('org.trillionnium.hepta.local',str(version_code),version_name):
    raise RuntimeError('Actual APK identity/version differs from the current source manifest')
if "native-code: 'arm64-v8a'" not in badging: raise RuntimeError('ABI mismatch')
for expected in ['libadsprpc.so','libcdsprpc.so','libOpenCL.so']:
    if expected not in manifest: raise RuntimeError('vendor native library declaration missing: '+expected)
if control:
    service=manifest_root.find('application/service')
    if service.get('{http://schemas.android.com/apk/res/android}permission')!='android.permission.BIND_ACCESSIBILITY_SERVICE':
        raise RuntimeError('Accessibility service must have the platform binding guard')
    if manifest_root.findall('application/provider') or manifest_root.findall('application/receiver'):
        raise RuntimeError('No external providers or action receivers are allowed')
    if 'android.permission.BIND_ACCESSIBILITY_SERVICE' not in manifest or 'android.intent.category.LAUNCHER' not in manifest:
        raise RuntimeError('Accessibility/launcher metadata missing from actual APK')
    metadata=run([AAPT2,'dump','xmltree',APK,'--file','res/xml/hepta_accessibility_service.xml'])
    for capability in ['canTakeScreenshot','canRetrieveWindowContent','canPerformGestures']:
        if capability not in metadata: raise RuntimeError('Accessibility capability absent: '+capability)
    (REPORT/'accessibility-metadata.txt').write_text(metadata)
(REPORT/'apk-badging.txt').write_text(badging)
(REPORT/'apk-permissions.txt').write_text(permissions)
(REPORT/'apk-manifest.txt').write_text(manifest)
(REPORT/'apk-signature.txt').write_text(verify)
elf=run([READELF,'-h','-l','-d',OUT/'libhepta_local_runner.so'])
android_pie_proofs={}
android_pie_proofs['libhepta_local_runner.so']=verify_android_arm64_pie(OUT/'libhepta_local_runner.so')
(REPORT/'runner-elf.txt').write_text(elf)
mobi_elf=run([READELF,'-h','-l','-d',libraries['libhepta_mobimind_runner.so']])
android_pie_proofs['libhepta_mobimind_runner.so']=verify_android_arm64_pie(libraries['libhepta_mobimind_runner.so'])
(REPORT/'mobimind-runner-elf.txt').write_text(mobi_elf)
venus_elf=run([READELF,'-h','-l','-d',libraries['libhepta_ui_venus_runner.so']])
android_pie_proofs['libhepta_ui_venus_runner.so']=verify_android_arm64_pie(libraries['libhepta_ui_venus_runner.so'])
(REPORT/'ui-venus-runner-elf.txt').write_text(venus_elf)
vlm_elf=run([READELF,'-h','-l','-d',libraries['libhepta_local_vlm_runner.so']])
android_pie_proofs['libhepta_local_vlm_runner.so']=verify_android_arm64_pie(libraries['libhepta_local_vlm_runner.so'])
(REPORT/'vlm-runner-elf.txt').write_text(vlm_elf)
mobi047_elf=run([READELF,'-h','-l','-d',libraries['libhepta_mobi047_runner.so']])
android_pie_proofs['libhepta_mobi047_runner.so']=verify_android_arm64_pie(libraries['libhepta_mobi047_runner.so'])
(REPORT/'mobi047-runner-elf.txt').write_text(mobi047_elf)
with zipfile.ZipFile(APK) as z:
    if len(z.namelist())!=len(set(z.namelist())): raise RuntimeError('Duplicate APK member')
    if z.read(actual_build_asset_name)!=actual_build_asset: raise RuntimeError('Packaged build identity differs from verified compiler inputs')
    resource=z.getinfo('resources.arsc')
    with APK.open('rb') as raw_apk:
        raw_apk.seek(resource.header_offset)
        header=raw_apk.read(30)
    name_len,extra_len=struct.unpack_from('<HH',header,26)
    resource_data_offset=resource.header_offset+30+name_len+extra_len
    if resource.compress_type!=zipfile.ZIP_STORED or resource_data_offset%4:
        raise RuntimeError('resources.arsc must be uncompressed and aligned to 4 bytes')
    for name,item in calendar_ocr['resources'].items():
        payload=z.read(name)
        if len(payload)!=item['bytes'] or hashlib.sha256(payload).hexdigest()!=item['sha256']:
            raise RuntimeError('Packaged OCR asset or Java resource differs: '+name)
    for path in dex_outputs:
        if hashlib.sha256(z.read(path.name)).hexdigest()!=expected_artifact_sha[path.name]:
            raise RuntimeError('Packaged DEX differs from the actual compiler output: '+path.name)
    packaged={Path(n).name:n for n in z.namelist() if n.startswith('lib/')}
    if set(packaged)!=set(libraries): raise RuntimeError('unexpected packaged library list')
    lib_receipts=[]
    for name,path in libraries.items():
        payload=z.read(packaged[name])
        if name=='libhepta_local_runner.so':
            expected=expected_artifact_sha[name]; provenance='fresh_frozen_source_android_build'
        elif name in mobimind_expected:
            expected=mobimind_expected[name]['sha256']; provenance=mobimind_expected[name]['provenance']
            if len(payload)!=mobimind_expected[name]['bytes']: raise RuntimeError('MNN packaged member size differs: '+name)
        elif name in ui_venus_expected:
            expected=ui_venus_expected[name]['sha256'];provenance=ui_venus_expected[name]['provenance']
            if len(payload)!=ui_venus_expected[name]['bytes']: raise RuntimeError('UI-Venus packaged member size differs: '+name)
        elif name in vlm_expected:
            expected=vlm_expected[name]['sha256'];provenance=vlm_expected[name]['provenance']
            if len(payload)!=vlm_expected[name]['bytes']: raise RuntimeError('VLM packaged member size differs: '+name)
        elif name in mobi047_expected:
            expected=mobi047_expected[name]['sha256'];provenance=mobi047_expected[name]['provenance']
            if len(payload)!=mobi047_expected[name]['bytes']: raise RuntimeError('Mobi047 packaged member size differs: '+name)
        elif name in ocr_expected:
            expected=ocr_expected[name]['sha256'];provenance=ocr_expected[name]['provenance']
            if len(payload)!=ocr_expected[name]['bytes']: raise RuntimeError('OCR packaged member size differs: '+name)
        else:
            expected=runtime_expected[runtime_relative[name]]['sha256']; provenance='pinned_geniex_release_archive'
        if hashlib.sha256(payload).hexdigest()!=expected: raise RuntimeError('library hash mismatch: '+name)
        lib_receipts.append({'name':name,'bytes':len(payload),'sha256':expected,'source':str(path),'provenance':provenance})
if verify_calendar_ocr_runtime(ROOT,Path(ocr_directory).expanduser().resolve(strict=True))['receipt']!=calendar_ocr['receipt']:
    raise RuntimeError('OCR runtime changed during APK assembly')
receipt={'schema':'hepta.local-model.static-acceptance.v3','apk':str(APK),'apk_bytes':APK.stat().st_size,'apk_sha256':sha(APK),
    'new_development_signing_key_created':created_signing_key,'existing_installation_signer_match_proven':False,
    'package':'org.trillionnium.hepta.local','permissions':actual_permissions,'abi':['arm64-v8a'],
    'version_code':version_code, 'version_name':version_name,
    'actual_build_identity_asset':actual_build_asset_name,'actual_build_identity_sha256':hashlib.sha256(actual_build_asset).hexdigest(),
    'build_configuration':CONFIGURATION,'build_output_marker':OUTPUT_MARKER,
    'debuggable':actual_debuggable,'extract_native_libs':True,'compile_sdk':34,'min_sdk':30,'target_sdk':35,
    'uses_native_libraries_optional':['libadsprpc.so','libcdsprpc.so','libOpenCL.so'],
    'runtime':'llama_cpp','model':'LiquidAI/LFM3-1.7B-GGUF','default_compute':'npu','default_context':8192,
    'model_profile_default':DEFAULT_PROFILE,'model_profiles':PROFILES,'llama_source_commit':LLAMA_COMMIT,
    'all_packaged_runtime_libraries_bound_to_pinned_archive':False,
    'all_packaged_geniex_libraries_bound_to_pinned_archive':True,
    'all_packaged_runtime_libraries_bound_to_independent_pins':True,
    'calendar_ocr_runtime':calendar_ocr['receipt'],
    'actual_dex_members':expected_dex_names,
    'mobimind_runtime':{'version':'r4','libraries':[{k:v for k,v in item.items() if k!='path'} for item in mobimind_expected.values()],
        'three_unchanged_pinned_elf_members':True,'elf_dependencies_match_prior_android_build':True,
        'linker_policy':mobimind_linker_policy,
        'installed_runner_is_pie':True,'shared_model_slot':True,'private_one_use_request':True,
        'ordinary_app_runtime_qualified':False,'phone_action_dispatch_connected':False,'model_in_apk':False},
    'ui_venus_runtime':{'libraries':[{k:v for k,v in item.items() if k!='path'} for item in ui_venus_expected.values()],
        'geniex_abi_migrated_consistently':True,'original_mnn_members_unchanged':True,'linker_policy':ui_venus_linker_policy,'installed_runner_is_pie':True,
        'shared_model_slot':True,'aggregate_three_session_recovery':True,'private_one_use_request':True,
        'ordinary_app_runtime_qualified':False,'phone_action_dispatch_connected':False,'model_in_apk':False,
        'full_multimodal_input_qualified':False,'no_context_shift_proven':False},
    'android_pie_structural_proofs':android_pie_proofs,
    'current_frame_vlm_runtime':{'build_provenance_profile':vlm_provenance,'libraries':[{k:v for k,v in item.items() if k!='path'} for item in vlm_expected.values()],
        'geniex_ui_venus_abi_migrated_consistently':True,'original_mnn_members_unchanged':True,'linker_policy':vlm_linker_policy,
        'installed_runner_is_pie':True,'native_dispatch_available':False,'model_in_apk':False,
        'sdk_cpp_symbol_closure_verified':True,'vendor_opencl_namespace_verified':False,
        'ordinary_app_runtime_qualified':False,'full_multimodal_input_qualified':False},
    'mobi047_runtime':{'version':'0.4.7','source_commit':'61b9a2c37a702eec985703434e7e4a440a413b41',
        'libraries':[{k:v for k,v in item.items() if k!='path'} for item in mobi047_expected.values()],
        'linker_policy':mobi047_linker_policy,'private_abi_closure_verified':True,
        'existing_geniex_mnn_vlm_members_unchanged':True,'installed_runner_is_pie':True,
        'tls_scratch_raii_patch_compiled':True,'native_tool_dispatch_available':False,
        'java_controller_adapter_present':True,'shared_task_external_lease':True,
        'context_tokens':8192,'trained_top_k':8,'expert_bank':256,'cache_slots':8,
        'experiment_id':'mobi047-les-w8p4h2-ubatch128-cache0-checkpoint0-batch512-bank256-top8-no-spec-v1',
        'les_lookahead_prefetch_depth':4,'les_lookahead_horizon':2,'les_expert_ready':True,
        'les_refresh_enabled':True,'les_phase_reuse':True,'les_prefetch_workers':2,
        'original_native_compile_version':112,'native_compile_failed_prefix_preserved':True,
        'protocol_schema_prefix':'hepta.mobi047.ubatch128.cache0.checkpoint0','context_checkpoints':0,'prefill_batch':512,'prefill_microbatch':128,'prompt_cache_ram_mib':0,
        'packed_bank_delta_bytes_vs_current256':0,'prefix_cache_enabled':False,'speculative_decoding_enabled':False,
        'minimum_available_admission_bytes':5368709120,'minimum_available_runtime_bytes':1610612736,
        'full_prompt_5k_qualified':False,'ordinary_app_runtime_qualified':False,
        'tool_loop_qualified':False,'model_in_apk':False,'external_model_used':False},
    'fallback_allowed':False,'dsp_arch':'v79','host_library_dependencies':dependencies,
    'installed_on_phone':False,'ordinary_app_uid_accelerator_qualified':False,'phone_actions_supported':control,
    'accessibility_service_guarded_by_bind_permission':control,'task_trigger_private_nonce':control,
    'application_shared_engine_and_session':True,'process_wide_single_request':True,
    'native_runner_is_installed_pie':True,'model_in_apk':False,'libraries':lib_receipts,
    'resources_arsc_uncompressed':True,'resources_arsc_data_offset':resource_data_offset,'resources_arsc_alignment':4,
    'artifacts':{'badging':'apk-badging.txt','permissions':'apk-permissions.txt','manifest':'apk-manifest.txt','signature':'apk-signature.txt','runner_elf':'runner-elf.txt','mobimind_runner_elf':'mobimind-runner-elf.txt','ui_venus_runner_elf':'ui-venus-runner-elf.txt','vlm_runner_elf':'vlm-runner-elf.txt','mobi047_runner_elf':'mobi047-runner-elf.txt'}}
(REPORT/'STATIC-ACCEPTANCE.json').write_text(json.dumps(receipt,indent=2)+'\n')
print(json.dumps({k:v for k,v in receipt.items() if k!='libraries'},indent=2),flush=True)
