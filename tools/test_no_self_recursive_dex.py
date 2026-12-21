#!/usr/bin/env python3
"""Fail on any unconditional recursion cycle in dex.

Tiny (<=12 code units) branch-free methods invoking each other
in a cycle (self or mutual, any return type, all classes*.dex)
recurse until StackOverflowError. v10.185.0 guard only checked
StringBuilder self-calls and missed ix.v <-> ix.h mutual.
"""
import zipfile,struct,sys,collections
def uleb(b,o):
 r=0;s=0
 while True:
  x=b[o];o+=1;r|=(x&0x7f)<<s
  if not x&0x80: return r,o
  s+=7
def parse(data):
 assert data[:4]==b'dex\n'
 def u32(o): return struct.unpack_from('<I',data,o)[0]
 def u16(o): return struct.unpack_from('<H',data,o)[0]
 ss,so=u32(56),u32(60); ts,to=u32(64),u32(68); ps,po=u32(72),u32(76); ms,mo=u32(88),u32(92); cs,co=u32(96),u32(100)
 strings=[]
 for i in range(ss):
  off=u32(so+i*4); ln,p=uleb(data,off); end=data.index(b'\0',p); strings.append(data[p:end].decode('utf-8','replace'))
 types=[strings[u32(to+i*4)] for i in range(ts)]
 protos=[]
 for i in range(ps):
  shorty,ret,params=u32(po+i*12),u32(po+i*12+4),u32(po+i*12+8); protos.append((types[ret],params))
 methods=[]
 for i in range(ms):
  cls,proto,name=u16(mo+i*8),u16(mo+i*8+2),u32(mo+i*8+4); methods.append((types[cls],strings[name],protos[proto][0]))
 defined={}  # method idx -> (insns list, code_off)
 for i in range(cs):
  base=co+i*32; class_idx=u32(base); class_data_off=u32(base+24)
  if not class_data_off: continue
  p=class_data_off
  sf,p=uleb(data,p); inf,p=uleb(data,p); dm,p=uleb(data,p); vm,p=uleb(data,p)
  idx=0
  for _ in range(sf): d,p=uleb(data,p); idx+=d; _,p=uleb(data,p)
  idx=0
  for _ in range(inf): d,p=uleb(data,p); idx+=d; _,p=uleb(data,p)
  for count in (dm,vm):
   idx=0
   for _ in range(count):
    d,p=uleb(data,p); idx+=d; access,p=uleb(data,p); code_off,p=uleb(data,p)
    if code_off:
     insns_size=u32(code_off+12); insns=[u16(code_off+16+j*2) for j in range(insns_size)]
     defined[idx]=insns
 return methods,defined

# instruction lengths by opcode (format sizes in code units), default 1
LEN={}
for op in range(256): LEN[op]=1
for op in [0x02,0x05,0x08,0x0d,0x13,0x15,0x16,0x19,0x1a,0x1c,0x1f,0x20,0x22,0x23,0x28,0x29,0x2a,0x2b,0x2c,0x2d,0x2e,0x2f,0x30,0x31]+list(range(0x32,0x3e))+list(range(0x44,0x52))+list(range(0x52,0x60))+list(range(0x7b,0x90))+list(range(0x90,0xb0))+list(range(0xb0,0xd0))+list(range(0xd0,0xe3)): LEN[op]=2
for op in [0x03,0x06,0x09,0x14,0x17,0x1b,0x24,0x25,0x26,0x2a,0x2b,0x2c]+list(range(0x6e,0x73))+list(range(0x74,0x79))+[0xfc,0xfd,0xfe,0xff]: LEN[op]=3
LEN[0x18]=5; LEN[0x1a]=2; LEN[0x1b]=3
def invokes(insns):
 out=[]; i=0; cond=False
 while i<len(insns):
  op=insns[i]&0xff
  if 0x32<=op<=0x3d or op in (0x2b,0x2c): cond=True
  if op in (0x70,0x71,0x76,0x77):  # invoke-direct/static only; virtual/interface dispatch may override and terminate
   if i+1<len(insns): out.append(insns[i+1])
  i+=max(1,LEN.get(op,1))
 return out,cond

for apk in sys.argv[1:]:
 print('==',apk)
 z=zipfile.ZipFile(apk)
 graph={}
 allmethods={}
 for name in z.namelist():
  if name.startswith('classes') and name.endswith('.dex'):
   methods,defined=parse(z.read(name))
   for idx,insns in defined.items():
    inv,cond=invokes(insns)
    # tiny unconditional wrapper: <=12 code units, no conditional branch
    if len(insns)<=12 and not cond:
     key=(name,idx); allmethods[key]=methods[idx]
     graph[key]=[(name,j) for j in inv if j in defined]
 # find cycles via DFS on tiny graph
 sys.setrecursionlimit(100000)
 color={}; cycles=[]
 def dfs(u,stack):
  color[u]=1; stack.append(u)
  for v in graph.get(u,[]):
   if v not in graph: continue
   if color.get(v)==1:
    cyc=stack[stack.index(v):]+[v]
    if len(cyc)<=6: cycles.append(cyc)
   elif color.get(v,0)==0: dfs(v,stack)
  stack.pop(); color[u]=2
 for u in list(graph):
  if color.get(u,0)==0: dfs(u,[])
 seen=set()
 for c in cycles:
  t=tuple(sorted(set(c)))
  if t in seen: continue
  seen.add(t)
  print('CYCLE',' -> '.join(f"{allmethods[k][0]}.{allmethods[k][1]}(){allmethods[k][2]}" for k in c))
 print('tiny methods',len(graph),'cycles',len(seen))
 assert not seen, f'unconditional recursion cycles: {len(seen)}'
