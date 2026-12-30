from pathlib import Path
from struct import unpack_from as get, pack_into as put, pack
from zipfile import ZipFile,ZipInfo,ZIP_STORED
from collections import Counter
import hashlib,sys
here=Path(__file__).resolve().parent
old='com.tencent.mm'
new='local.moonchat'
title='微信·本地版'
assert len(new)==len(old)
def records(d,pos):
    while pos<len(d):
        ty,h,n=get('<HHI',d,pos)
        assert n>=h>=8 and pos+n<=len(d)
        yield pos,ty,h,n
        pos+=n
    assert pos==len(d)
class Manifest:
    def __init__(self,d):
        self.d=bytearray(d)
        typ,head,size=get('<HHI',d,0)
        assert (typ,head,size)==(3,8,len(d))
        ty,h,total,count,sty,flags,start,styles=get('<HHI5I',d,8)
        assert (ty,h,sty,flags,styles)==(1,28,0,0,0)
        self.poolstart=8+start
        self.poolend=8+total
        self.offsets=list(get('<%dI'%count,d,36))
        self.strings=[]
        for off in self.offsets:
            p=off+self.poolstart
            n=get('<H',d,p)[0]
            assert n<32768
            self.strings.append(d[p+2:p+2+2*n].decode('utf-16le'))
        self.extra=bytearray()
        self.nodes=[]
        chain=[]
        for p,ty,h,size in records(d,self.poolend):
            if ty==0x103:
                assert chain.pop()==self.strings[get('<I',d,p+h+4)[0]]
                continue
            if ty!=0x102:continue
            _,tag,offset,stride,num=get('<IIHHH',d,p+h)
            tag=self.strings[tag];chain.append(tag)
            assert stride==20
            attrs={}
            positions={}
            for i in range(num):
                k=p+h+offset+i*stride
                ns,name,raw,sz,zero,kind,value=get('<IIIHBBI',d,k)
                key=self.strings[name]
                attrs[key]=self.strings[value] if kind==3 else (kind,value)
                positions[key]=k
            self.nodes.append((tuple(chain),attrs,positions))
        assert not chain
        self.perms={a['name'] for path,a,_ in self.nodes if path[-1]=='permission'}
        self.providers={a['authorities'] for path,a,_ in self.nodes if path[-2:]==('application','provider')}
    def set(self,k,text):
        idx=len(self.offsets)
        self.offsets.append(self.poolend-self.poolstart+len(self.extra))
        enc=text.encode("utf-16le")
        self.extra.extend(pack('<H',len(enc)//2)+enc+b'\x00\x00')
        put('<IHBBI',self.d,k+8,idx,8,0,3,idx)
    def build(self):
        track=Counter()
        assert len(self.perms)==18 and len(self.providers)==30
        assert all(s.startswith(old+'.') for s in self.perms|self.providers)
        for path,a,pos in self.nodes:
            tag=path[-1]
            if 'queries' in path:continue
            def edit(key,val):
                self.set(pos[key],val)
                track[(tag,key)]+=1
            if tag=='manifest':
                assert a['package']==old
                edit('package',new)
            if tag=='application' or (tag=='activity' and a.get('name')==old+'.ui.LauncherUI'):
                edit('label',title)
            if 'authorities' in a and a['authorities'].startswith(old+'.'):
                edit('authorities',new+a['authorities'][len(old):])
            if tag in ('permission','uses-permission','uses-permission-sdk-23') and a['name'] in self.perms:
                edit('name',new+a['name'][len(old):])
            for field in ('permission','readPermission','writePermission'):
                if a.get(field) in self.perms:edit(field,new+a[field][len(old):])
            if 'taskAffinity' in a:
                af=a['taskAffinity']
                if af.startswith(old+'.'):edit('taskAffinity',new+af[len(old):])
                elif af.startswith('.'):edit('taskAffinity',new+af)
            if tag=='category' and a.get('name')==old:edit('name',new)
            if tag=='action' and a.get('name') in {old+'.login.ACTION_LOGIN',old+'.gwallet.ACTION_QUERY_REQUEST',old+'.gwallet.ACTION_PAY_REQUEST'}:
                edit('name',new+a['name'][len(old):])
            if tag=='data' and 'scheme' in a:
                scheme=a['scheme']
                replacement={'weixin':'moonchat','wechat':'moonchat-recovery','http':'moonchat-qr','tencent1103188687':'moonchat-qq',(1,0x7f101883):'moonchat-auth'}
                edit('scheme',replacement[scheme])
        print(track)
        extra=self.extra
        extra.extend(b'\0'*(-len(extra)%4))
        start=28+4*len(self.offsets)
        data=self.d[self.poolstart:self.poolend]+extra
        result=self.d[:8]+pack('<HHI5I',1,28,start+len(data),len(self.offsets),0,0,start,0)+pack('<%dI'%len(self.offsets),*self.offsets)+data+self.d[self.poolend:]
        put('<I',result,4,len(result))
        return result
def rename_res(raw):
    d=bytearray(raw)
    seen=0
    for p,ty,h,n in records(d,get('<H',d,2)[0]):
        if ty==512:
            assert get('<I',d,p+8)[0]==127
            assert d[p+12:p+268].decode('utf-16le').rstrip('\0')==old
            d[p+12:p+268]=new.encode('utf-16le').ljust(256,b'\0')
            seen+=1
    assert seen==1
    return d
def check(a,b):
    assert len(a.nodes)==len(b.nodes)
    assert not (a.perms&b.perms or a.providers&b.providers)
    assert len(b.perms)==18 and len(b.providers)==30
    assert b.nodes[0][1]['package']==new
    for (path,x,_),(path2,y,_) in zip(a.nodes,b.nodes):
        assert path==path2 and x.keys()==y.keys()
        if path[-1] in ('activity','activity-alias','service','application','provider','receiver'):
            assert x.get('name')==y.get('name')
        for k in ('exported','protectionLevel','enabled','grantUriPermissions','targetSdkVersion','minSdkVersion'):
            assert x.get(k)==y.get(k)
        if 'queries' in path:assert x==y
    print('validated',len(a.nodes),'XML elements and all component class names')
