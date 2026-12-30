from manifest import *
import argparse
from zipfile import ZIP_DEFLATED

roles=('Kaguya','Iroha','Yachiyo')
icons=('character_0thumb.png','character_1thumb-ac.png','character_2thumb-ac.png')
mip=(0x7f0d0001,0x7f0d0003,0x7f0d0004)
launcher=old+'.ui.LauncherUI'
def aliases(binary):
    a=Manifest(binary)
    pos=a.nodes[0][2]['versionCode']
    assert get('<I',a.d,pos+16)[0]==3240
    put('<I',a.d,pos+16,3241)
    chunks=list(records(a.d,a.poolend))
    headers=[p for path,attrs,p in a.nodes if path[-1]=='activity' and attrs['name']==launcher]
    assert len(headers)==1
    nameaddr=headers[0]['name']
    start=next(i for i,(p,ty,h,n) in enumerate(chunks) if p<=nameaddr<p+n)
    def end(i):
        level=1
        for p,ty,h,n in chunks[i+1:]:
            level+=(ty==0x102)-(ty==0x103)
            if level==0:return p+n
        raise ValueError
    finish=end(start)
    cl=next(i for i,(p,ty,h,n) in enumerate(chunks) if ty==0x102 and nameaddr<p<finish and a.strings[get('<I',a.d,p+h+4)[0]]=='intent-filter')
    lo=chunks[cl][0];hi=end(cl)
    filt=a.d[lo:hi]
    assert any(lo<attrs['name']<hi and v['name']=='android.intent.category.LAUNCHER' for path,v,attrs in a.nodes if path[-1]=='category')
    def string(s):
        if s in a.strings:return a.strings.index(s)
        i=len(a.strings);a.strings.append(s)
        enc=s.encode('utf-16le')
        a.offsets.append(a.poolend-a.poolstart+len(a.extra))
        a.extra.extend(pack('<H',len(enc)//2)+enc+b'\0\0')
        return i
    target=string('targetActivity')
    alias=string('activity-alias')
    ns=string('http://schemas.android.com/apk/res/android')
    null=0xffffffff
    def attribute(key,kind,val):
        return pack('<IIIHBBI',ns,string(key),val if kind==3 else null,8,0,kind,val)
    buf=bytearray()
    for i,role in enumerate(roles):
        attrs=b''.join([attribute('label',3,string(title)),attribute('icon',1,mip[i]),
            attribute('name',3,string(new+'.'+role)),attribute('enabled',18,null if not i else 0),
            attribute('exported',18,null),attribute('targetActivity',3,string(launcher))])
        buf+=pack('<HHIIIIIHHHHHH',0x102,16,36+len(attrs),560,null,null,alias,20,20,6,0,0,0)+attrs+filt
        buf+=pack('<HHIIIII',0x103,16,24,560,null,null,alias)
    ty,h,n=get('<HHI',a.d,a.poolend)
    assert ty==384 and h==8
    ids=bytearray(a.d[a.poolend:a.poolend+n])
    ids.extend(bytes(8+target*4-len(ids))+pack('<I',16843266));put('<I',ids,4,len(ids))
    a.extra.extend(bytes(-len(a.extra)%4))
    data=a.d[a.poolstart:a.poolend]+a.extra
    start=28+4*len(a.offsets)
    chunk=pack('<HHI5I',1,28,start+len(data),len(a.offsets),0,0,start,0)+pack('<%dI'%len(a.offsets),*a.offsets)+data
    doc=a.d[:8]+chunk+ids+a.d[a.poolend+n:lo]+a.d[hi:finish]+buf+a.d[finish:]
    put('<I',doc,4,len(doc))
    parsed=Manifest(doc)
    aa=[d for p,d,_ in parsed.nodes if p[-1]=='activity-alias']
    assert [d['name'] for d in aa]==[new+'.'+role for role in roles]
    assert all(d['targetActivity']==launcher for d in aa)
    assert sum(bool(d['enabled'][1]) for d in aa)==1
    return doc

def package(source,build,art):
    assert hashlib.file_digest(source.open('rb'),'sha256').hexdigest()=='9c95d2d2ce0c2d448dd199e061c5f17601a7325d9746e60cfcdc581057dbd1ef'
    with ZipFile(source) as z:
        base=Manifest(z.read('AndroidManifest.xml'))
        doc=base.build()
        check(base,Manifest(doc))
        arsc=rename_res(z.read('resources.arsc'))
        def change(path,other):
            assert len(path)==len(other) and arsc.count(path.encode())==1 and other not in z.namelist()
            arsc[:]=arsc.replace(path.encode(),other.encode())
        edits={'AndroidManifest.xml':aliases(doc),'classes.dex':(build/'classes.dex').read_bytes(),
            'classes10.dex':(build/'classes10.dex').read_bytes(),'classes19.dex':(build/'module/classes.dex').read_bytes()}
        change('r/a/a.xml','r/a/k.png')
        edits['r/a/k.png']=(art/icons[0]).read_bytes()
        for den in ('ah','ap','an'):
            edits[f'r/{den}/a.png']=edits['r/a/k.png']
            for i,letter in enumerate(('b','c'),1):
                name=f'r/{den}/{letter}m.png'
                change(f'r/{den}/{letter}.webp',name)
                edits[name]=(art/icons[i]).read_bytes()
        edits['resources.arsc']=arsc
        for line in (here/'assets.sha256').read_text().splitlines():
            digest,filename=line.split()
            file=art/filename
            assert hashlib.sha256(file.read_bytes()).hexdigest().upper()==digest
            edits['assets/moon/'+file.name]=file.read_bytes()
        with ZipFile(build/'raw.apk','w',allowZip64=False) as out:
            for inf in z.infolist():
                name=inf.filename
                cp=ZipInfo(name,inf.date_time)
                cp.compress_type=inf.compress_type
                cp.external_attr=inf.external_attr
                cp.create_system=inf.create_system
                data=edits.pop(name) if name in edits else z.read(inf)
                out.writestr(cp,data,compresslevel=3)
            for name,data in edits.items():
                out.writestr(ZipInfo(name,(2026,1,1,0,0,0)),data,compress_type=ZIP_DEFLATED,compresslevel=4)

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('apk',type=Path)
    parser.add_argument('build',type=Path)
    parser.add_argument('art',type=Path)
    x=parser.parse_args()
    package(x.apk,x.build,x.art)
