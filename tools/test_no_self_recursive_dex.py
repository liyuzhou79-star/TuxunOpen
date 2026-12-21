import struct,sys
import zipfile
paths=[]
for a in sys.argv[1:]:
 if a.endswith('.apk'):
  z=zipfile.ZipFile(a); open('/tmp/_guard_classes.dex','wb').write(z.read('classes.dex')); paths.append('/tmp/_guard_classes.dex')
 else: paths.append(a)
bad=[]
for path in paths:
 d=open(path,'rb').read()
 def u32(o): return struct.unpack_from('<I',d,o)[0]
 def u16(o): return struct.unpack_from('<H',d,o)[0]
 soff,toff,poff,moff,coff=u32(0x3c),u32(0x44),u32(0x4c),u32(0x5c),u32(0x64); cdefs=u32(0x60)
 def uleb(o):
  r=s=0
  while True:
   b=d[o];o+=1;r|=(b&127)<<s
   if not b&128:return r,o
   s+=7
 def string(i):
  o=u32(soff+i*4); n,o=uleb(o); return d[o:o+n].decode('utf-8','replace')
 def typ(i): return string(u32(toff+i*4))
 def proto(i):
  o=poff+i*12; ret=typ(u32(o+4)); po=u32(o+8); ps=[]
  if po:
   n=u32(po); ps=[typ(u16(po+4+2*k)) for k in range(n)]
  return '('+''.join(ps)+')'+ret
 def method(i):
  o=moff+i*8; return typ(u16(o))+'.'+string(u32(o+4))+proto(u16(o+2))
 fmt={}
 for op in range(256): fmt[op]=1
 fmt.update({0x02:2,0x03:3,0x05:2,0x06:3,0x08:2,0x09:3,0x13:2,0x14:3,0x15:2,0x16:2,0x17:3,0x18:5,0x19:2,0x1a:2,0x1b:3,0x1c:2,0x1f:2,0x20:2,0x22:2,0x23:2,0x24:3,0x25:3,0x26:3,0x29:2,0x2a:3,0x2b:3,0x2c:3,0xfa:4,0xfb:4,0xfc:3,0xfd:3,0xfe:2,0xff:2})
 for op in range(0x2d,0x3e): fmt[op]=2
 for op in range(0x44,0x6e): fmt[op]=2
 for op in range(0x6e,0x79): fmt[op]=3
 for op in range(0x90,0xb0): fmt[op]=2
 for op in range(0xd0,0xe3): fmt[op]=2
 print(path)
 for ci in range(cdefs):
  o=coff+ci*32; p=u32(o+24)
  if not p: continue
  vals=[]
  for _ in range(4):
   v,p=uleb(p); vals.append(v)
  for _ in range(vals[0]+vals[1]):
   _,p=uleb(p); _,p=uleb(p)
  for kind in range(2):
   midx=0
   for _ in range(vals[2+kind]):
    diff,p=uleb(p); midx+=diff; acc,p=uleb(p); code,p=uleb(p)
    if not code: continue
    regs,ins,outs,tries,dbg,insns=struct.unpack_from('<HHHHII',d,code)
    if insns>12: continue
    units=[u16(code+16+2*k) for k in range(insns)]; k=0; invokes=[]
    while k<len(units):
     op=units[k]&0xff
     if 0x6e<=op<=0x72 or 0x74<=op<=0x78: invokes.append(units[k+1])
     k+=fmt.get(op,1)
    if invokes and all(i==midx for i in invokes) and 'StringBuilder' in method(midx): bad.append(method(midx)); print(' SELFONLY',method(midx),insns)

assert not bad, f'self-recursive StringBuilder helper in dex: {bad}'
print('no self-recursive StringBuilder helper: OK')
