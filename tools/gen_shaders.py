
import json,os,re
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..'); D=R+'/tools/shaders/'; O=R+'/src/main/resources/assets/zenith/shaders/core/'
os.makedirs(O,exist_ok=True); com=open(D+'common.glsl').read()
for v,at in (('fx',['Position','UV0','Color']),('post',['Position'])):
    open(O+v+'.vsh','w').write('#version 150\n\n'+open(D+v+'.vsh').read())
sizes={'float':1,'vec2':2,'vec3':3,'vec4':4}
for f in sorted(os.listdir(D)):
    if not f.endswith('.fsh'): continue
    n=f[:-4]; s=open(D+f).read(); post=n in('blur','bloom','screen')
    head='#version 150\n\nin vec2 uv;\n'+('' if post else 'in vec4 col;\nin vec3 pos;\n')+'out vec4 fragColor;\n'
    open(O+n+'.fsh','w').write(head+('' if n in('blur','bloom') else com)+(com[com.index('float ln('):com.index('float ss(')] if 0 else '')+s)
    un=[] if post else [dict(name=k,type='matrix4x4',count=16,values=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]) for k in('ModelViewMat','ProjMat')]
    sm=[]
    for t,k in re.findall(r'uniform (\w+) (\w+);',s):
        if t=='sampler2D': sm.append(dict(name=k))
        else: un.append(dict(name=k,type='float',count=sizes[t],values=[0.0]*sizes[t]))
    json.dump(dict(vertex='zenith:'+('post' if post else 'fx'),fragment='zenith:'+n,samplers=sm,uniforms=un),open(O+n+'.json','w'),indent=1)
