"""One genuine automatic General App task through normal Hepta UI.

The ordinary controller owns only Hepta setup/capture and its virtual display.
The separate General monitor owns the single Start and Stop. No native
AutomaticStart resolver, saved target preference or host business input is used.
"""
import argparse
from pathlib import Path
import sys
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parent))
import business250_binding as b


def invoke(module,argv):
    old=sys.argv;sys.argv=argv
    try:return module.main()
    finally:sys.argv=old


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('command',choices=('host-check','create','capture','tap','scroll-settings','scroll-main',
        'arm','start','stop','poll','export','release','cancel-before-start'))
    p.add_argument('--plan',type=Path,required=True);p.add_argument('--plan-sha256',required=True)
    for name in ('inspection','frame-sha256','text','node-id','viewport-bounds','anchor-text','anchor-bounds',
                 'direction','dialog-title','list-bounds'):p.add_argument('--'+name)
    for name in ('x','y','end-x','end-y'):p.add_argument('--'+name,type=int)
    a=p.parse_args();plan,m,parent=b.load_context(a.plan,a.plan_sha256,a.command!='host-check')
    b.need(plan['route']=='general' and plan['selection_mode']=='automatic','only genuine General local-model selection')
    if a.command=='host-check':
        print(b.encode(dict(passed=True,phone_operations=0,model_executions=0,case_id=plan['case_id'],
            actual250_bundle_install_recovery_originals_verified=True,fresh_phone_readiness_claimed=False,
            business_pass_claimed=False)).decode(),end='');return 0
    import general_monitor250 as general
    monitor=Path(plan['controller_session'])/'general-monitor'/'AGENT-STATE.json'
    if a.command in ('arm','start','stop','poll','export','cancel-before-start') or a.command in ('capture','release') and monitor.exists():
        argv=[str(Path(general.__file__)),a.command,'--plan',str(a.plan),'--plan-sha256',a.plan_sha256]
        for name in ('inspection','frame_sha256','node_id','x','y'):
            value=getattr(a,name)
            if value is not None:argv+=['--'+name.replace('_','-'),str(value)]
        return invoke(general,argv)
    b.need(a.command in ('create','capture','tap','scroll-settings','scroll-main','release'),
           'the automatic task must be armed through its original monitor')
    o=m.load_driver(parent)
    if a.command=='tap':
        forbidden=('开始任务','停止','确认本次操作','允许本次操作','确认执行','确认执行一次','允许','同意')
        b.need(a.text not in forbidden and a.text not in o.RECOVERY_LABELS,
               'use the dedicated task or separately reviewed confirmation domain')
        b.need(not monitor.exists(),'finish ordinary model/mode setup before arming')
        original_button=o.selected_button
        def setup_button(observation,state,label,x,y,node_id=None):
            node=original_button(observation,state,label,x,y,node_id)
            b.need(node.get('text') not in forbidden and node.get('text') not in o.RECOVERY_LABELS,
                   'actual selected node belongs to another task or confirmation domain')
            return node
        o.selected_button=setup_button
    argv=[parent['controller_driver']['path'],a.command,'--session',parent['controller_session']]
    if a.command=='create':
        argv+=['--dex',parent['helper_dex']['path'],'--instruction',parent['instruction'],
            '--target-package',parent['target_package'],'--target-user','10','--selection-mode','automatic',
            '--expected-profile',parent['expected_profile'],'--expected-compute','npu',
            '--apk-sha256',parent['installed']['apk_sha256'],'--version-code','250',
            '--version-name',parent['installed']['version_name']]
    for name in ('inspection','frame_sha256','text','node_id','viewport_bounds','anchor_text','anchor_bounds',
                 'direction','dialog_title','list_bounds','x','y','end_x','end_y'):
        value=getattr(a,name)
        if value is not None:argv+=['--'+name.replace('_','-'),str(value)]
    return invoke(o,argv)


if __name__=='__main__':raise SystemExit(main())
