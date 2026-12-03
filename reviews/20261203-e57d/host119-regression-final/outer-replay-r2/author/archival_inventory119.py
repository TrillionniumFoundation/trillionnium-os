"""Typed inventory of exactly42 links and4 hardlink negative-test artifacts.

These nodes are never admitted as source/executable/ordinary file references.
No link is traversed. Only its independently canonical same-archive target is
read; a directory target is inventoried without following any contained links.
"""
from pathlib import Path
import hashlib,json,os,stat

ARCHIVE=Path('/home/qq/hepta-current119-host185-e57dd0181fd1-20261203-r3/full185-run-r1')
def need(v,m):
    if not v:raise RuntimeError(m)
def pin(raw):return dict(bytes=len(raw),sha256=hashlib.sha256(raw).hexdigest())
def signature(s):return(s.st_dev,s.st_ino,s.st_size,s.st_mtime_ns,s.st_ctime_ns,s.st_mode,s.st_nlink,s.st_uid,s.st_gid)
def inventory(root,observations):
    root=Path(root)
    need(root==ARCHIVE and observations['archive']==str(root) and observations['schema']=='hepta.current119.actual-archive-link-observations.v1','one exact original119 archive only')
    links={r['path']:r for r in observations['links']};targets={r['path']:r for r in observations['targets']};hard={r['path']:r for r in observations['hardlinks']}
    need(len(links)==len(observations['links'])==42 and set(targets)==set(links) and len(hard)==len(observations['hardlinks'])==4,'exact42 symlinks/four hardlink member identities')
    for path,row in links.items():
        need(row['kind']=='symlink' and row['nlink']==1 and row['uid']==row['gid']==1000 and row['mode']==0o777 and targets[path]['target']==row['target'],'exact original symbolic-link metadata')
    hard_seen={};link_seen=set();cache={}
    def file_bytes(p):
        p=Path(p);a=p.lstat()
        need(root in p.parents and p.resolve(strict=True)==p and stat.S_ISREG(a.st_mode),'canonical same-archive regular target only')
        if a.st_nlink!=1:
            need(str(p)in hard and a.st_nlink==hard[str(p)]['nlink']==2,'only the four exact archival hardlink negative fixtures')
        raw=p.read_bytes();z=p.lstat();need(signature(a)==signature(z)and len(raw)==a.st_size,'archive regular target changed during full read')
        value=dict(path=str(p),**pin(raw))
        if str(p)in hard:
            need(value=={k:hard[str(p)][k]for k in ('path','bytes','sha256')},'whole original hardlink fixture bytes')
            hard_seen[str(p)]=(a.st_dev,a.st_ino,a.st_nlink)
        return value
    def link_base(p):
        p=Path(p);a=p.lstat();name=str(p)
        need(name in links and stat.S_ISLNK(a.st_mode),'new or substituted archive link refused')
        actual=dict(path=name,kind='symlink',target=os.readlink(p),mode=stat.S_IMODE(a.st_mode),uid=a.st_uid,gid=a.st_gid,size=a.st_size,nlink=a.st_nlink)
        need(actual==links[name] and signature(a)==signature(p.lstat()),'exact original link type/text/metadata')
        link_seen.add(name)
        return dict(path=name,kind='symlink',target=actual['target'],link_text=pin(os.fsencode(actual['target'])),mode=actual['mode'],uid=actual['uid'],gid=actual['gid'],nlink=actual['nlink'])
    def target_descriptor(link):
        expected=targets[link['path']];target=Path(link['target']);need(target.is_absolute()and root in target.parents and target.resolve(strict=True)==target,'link target independently canonical and within same archive')
        before=target.lstat();need(not stat.S_ISLNK(before.st_mode)and before.st_nlink==expected['target_nlink'],'exact observed target type/link count')
        if expected['target_kind']=='regular':
            value=file_bytes(target);need(value['bytes']==expected['target_bytes']and value['sha256']==expected['target_sha256'],'full observed regular target bytes')
            return dict(value,kind='regular',mode=stat.S_IMODE(before.st_mode),nlink=before.st_nlink,uid=before.st_uid,gid=before.st_gid)
        need(expected['target_kind']=='directory' and stat.S_ISDIR(before.st_mode),'only observed directory or regular targets')
        entries=[]
        for p in sorted(target.rglob('*')):
            st=p.lstat();relative=p.relative_to(target).as_posix()
            if stat.S_ISLNK(st.st_mode):value=dict(link_base(p),path=relative)
            elif stat.S_ISDIR(st.st_mode):value=dict(path=relative,kind='directory',mode=stat.S_IMODE(st.st_mode),uid=st.st_uid,gid=st.st_gid)
            elif stat.S_ISREG(st.st_mode):value=dict(file_bytes(p),path=relative,kind='regular'if st.st_nlink==1 else'hardlink',nlink=st.st_nlink)
            else:raise RuntimeError('nonregular directory-target member refused')
            entries.append(value)
        need(signature(before)==signature(target.lstat()),'target directory changed during full member inventory')
        canonical=json.dumps(entries,sort_keys=True,separators=(',',':')).encode()
        return dict(path=str(target),kind='directory',mode=stat.S_IMODE(before.st_mode),uid=before.st_uid,gid=before.st_gid,nlink=before.st_nlink,entries=entries,entry_count=len(entries),entries_sha256=hashlib.sha256(canonical).hexdigest())
    rows=[]
    for p in sorted(root.rglob('*')):
        st=p.lstat();relative=p.relative_to(root).as_posix()
        if stat.S_ISLNK(st.st_mode):
            base=link_base(p);value=dict(base,path=relative,target_descriptor=target_descriptor(base));rows.append(value)
        elif stat.S_ISREG(st.st_mode):
            value=dict(file_bytes(p),path=relative)
            if st.st_nlink!=1:value.update(kind='hardlink',nlink=st.st_nlink)
            rows.append(value)
        elif not stat.S_ISDIR(st.st_mode):raise RuntimeError('unexpected special archive node')
    need(link_seen==set(links)and set(hard_seen)==set(hard),'the exact original42/four closure must be exhausted')
    groups={}
    for path,key in hard_seen.items():groups.setdefault(key,[]).append(path)
    need(len(groups)==2 and all(k[2]==len(v)==2 for k,v in groups.items()),'both original hardlink pairs wholly inside same archive')
    return rows
