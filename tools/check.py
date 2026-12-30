"""Check the packaged dex, not the patch generator. Run with assertions enabled."""
from assemble import Manifest,roles,new,launcher,mip
from pathlib import Path
from zipfile import ZipFile
import subprocess,sys,re,itertools,os,hashlib,zlib

apk,cp=sys.argv[1:3]
def dump(file,dex,cls,name):
    data=subprocess.check_output(['java','-Dfile.encoding=UTF-8','-cp',cp,'Look',file,str(dex),'^L'+cls+';','dump',name]).decode('utf8','replace')
    h,*ops=data.splitlines()
    return h,{int(s.split(' ')[0]):s.split(' ',1)[1].strip() for s in ops if re.match(r'^\d+ ',s)}
def branches(file,legacy=False):
    _,call=dump(file,10,'o61/u','B7')
    assert call[731].endswith('.announcement_id') and call[737]=='move-object 7 2'
    assert call[755].startswith('const-string 8 MicroMsg.') and '[1..+8]Lo61/u;->d(' in call[763]
    head,ops=dump(file,10,'o61/u','d')
    first=int(head.split('registers ')[1].split()[0])-8
    reg=int(re.search(r'\[(\d+)\.\.',ops[486])[1])
    assert reg-first+1==(8 if legacy else 7)
    normal=614 if legacy else 617
    def simulate(sent,announcement,kind,enabled):
        pc=480
        regs={5:kind,first+6:announcement,first+7:call[755].split()[-1]}
        for _ in range(80):
            if pc==normal:return False
            op=ops[pc]
            if op.startswith("invoke-virtual [7]Ltm/d8;->C0()I"):r=sent;pc+=3
            elif "TextUtils;->isEmpty" in op:r=not regs[reg];pc+=3
            elif op=="move-result 6":regs[6]=r;pc+=1
            elif op.startswith('if-'):
                cond={'if-nez':bool(regs[6]),'if-eqz':not regs[6],'if-eq':regs[5]==regs[6]}[op.split()[0]]
                pc=int(op.split('->')[1]) if cond else pc+2
            elif op.startswith('const'):
                regs[6]=int(op.split('#')[1]);pc+=2 if '/16' in op else 3
            elif op.startswith('goto/16'):pc=int(op.split('->')[1])
            elif pc==606 and '->c()Landroid/content/Context;' in op:pc+=3
            elif op=='move-result-object 6':pc+=1
            elif 'ChatTheme;->keep' in op and op.endswith(';)Z'):r=enabled;pc+=3
            elif op=='return-void':return True
            else:raise AssertionError(op)
        raise AssertionError('loop')
    types={1,3,34,43,47,49,62,42,48,66,11,21,31,36,13,23,33,39,1107296305,822083633,1090519089,16777265,268435505,285212721,1048625,805306417}
    tests=0
    for sent,ann,t,on in itertools.product(range(3),(None,'','notice'),types|{0,10000,10002,419430449,436207665,469762097,922746929,285222674,-1},(False,True)):
        assert simulate(sent,ann,t,on)==(not legacy and sent==0 and not ann and t in types and on)
        tests+=1
    print('legacy' if legacy else 'current',tests,'branch simulations OK')
if len(sys.argv)>3:branches(sys.argv[3],True)
branches(apk)
_,keep=dump(apk,19,'local/moon/ChatTheme','keep')
assert keep[10].endswith('keep_received') and keep[12].endswith('#1') and 'getBoolean' in keep[13]
assert keep[17]=='if-nez 1 ->20' and keep[19]=='return 0' and keep[32].endswith('last_kept')
for dex,cls,m,idx,hook in [(10,'com/tencent/mm/ui/LauncherUI','onCreate',0,'install'),
                          (10,'com/tencent/mm/ui/chatting/adapter/k','E0',197,'bind'),
                          (1,'com/tencent/mm/plugin/setting/ui/setting_new/base/BaseSettingPrefUI','onCreate',3,'install')]:
    assert 'ChatTheme;->'+hook+'(' in dump(apk,dex,cls,m)[1][idx]
with ZipFile(apk) as z:
    doc=Manifest(z.read('AndroidManifest.xml'))
    assert doc.nodes[0][1]['versionCode']==(16,3241) and doc.nodes[0][1]['package']==new
    aliases=[(i,a) for i,(p,a,_) in enumerate(doc.nodes) if p[-1]=='activity-alias']
    assert len(aliases)==3
    for j,(i,a) in enumerate(aliases):
        assert a['name']==new+'.'+roles[j] and a['targetActivity']==launcher and a['icon']==(1,mip[j])
        assert bool(a['enabled'][1])==(j==0)
        assert doc.nodes[i+2][1]['name']=='android.intent.action.MAIN'
        assert doc.nodes[i+3][1]['name']=='android.intent.category.LAUNCHER'
    for line in Path(__file__).with_name('assets.sha256').read_text().splitlines():
        digest,f=line.split()
        assert hashlib.sha256(z.read('assets/moon/'+f)).hexdigest().upper()==digest
    assert z.read('r/a/k.png')==z.read('assets/moon/character_0thumb.png')
    for name in ('classes.dex','classes10.dex','classes19.dex'):
        d=z.read(name)
        assert hashlib.sha1(d[32:]).digest()==d[12:32] and zlib.adler32(d[12:])==int.from_bytes(d[8:12],'little')
        assert int.from_bytes(d[88:92],'little')<65536
    if len(sys.argv)>4:
        with ZipFile(sys.argv[4]) as stock:
            for i in range(2,19):
                name=f'classes{i}.dex'
                if i!=10:assert stock.read(name)==z.read(name)
print('hooks, switch, launcher aliases, artwork and dex OK')
