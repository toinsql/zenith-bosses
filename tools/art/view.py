"""Offline preview of a rig with the game's texture filtering, a rough entity light and bloom."""
import sys, json, math
import numpy as np, moderngl
from PIL import Image, ImageDraw
from rig import *
RES = '../../src/main/resources/assets/zenith'
MAT = dict(galaxy=((.05,.02,.12),(.35,.12,.6)), water=((.01,.10,.18),(.15,.75,.85)), lava=((.25,.02,0),(1.,.55,.1)), storm=((.08,.13,.22),(.42,.62,.80)), petal=((.3,.02,.12),(1.,.45,.6)), mirror=((.05,.06,.08),(.75,.82,.9)), time=((.12,.07,.02),(1.,.8,.4)), ghost=((.02,.1,.08),(.3,.95,.7)), tide=((.02,.06,.16),(.24,.55,.85)), cosmos=((.02,.02,.08),(.20,.22,.55)))
_ctx = None
def ctx():
    global _ctx
    if _ctx is None: _ctx = moderngl.create_standalone_context()
    return _ctx

def persp(f, a, n, fr):
    t = 1/math.tan(math.radians(f)/2); return np.array([[t/a, 0, 0, 0], [0, t, 0, 0], [0, 0, (fr+n)/(n-fr), 2*fr*n/(n-fr)], [0, 0, -1, 0]])
def look(e, c):
    e, c = np.array(e, float), np.array(c, float); f = c-e; f /= np.linalg.norm(f); r = np.cross(f, [0, 1, 0]); r /= np.linalg.norm(r); u = np.cross(r, f)
    m = np.eye(4); m[0, :3], m[1, :3], m[2, :3] = r, u, -f; m[:3, 3] = -m[:3, :3]@e; return m

VS = '''#version 330
in vec3 p; in vec3 n; in vec2 uv; in float g; uniform mat4 M; out vec3 N; out vec2 T; out float G; out vec3 P;
void main(){gl_Position=M*vec4(p,1); N=n; T=uv; G=g; P=p;}'''
FS = '''#version 330
in vec3 N; in vec2 T; in float G; in vec3 P; uniform sampler2D tex; uniform sampler2D glow; uniform float amb; uniform int mask; uniform vec3 m0; uniform vec3 m1; out vec4 c;
float h(vec2 p){return fract(sin(dot(p,vec2(12.9,78.2)))*43758.5);}
void main(){ vec3 n=normalize(N); float l=min(1.,.42+.6*max(dot(n,normalize(vec3(.2,1.,.7))),0.)+.6*max(dot(n,normalize(vec3(-.2,1.,-.7))),0.));
 vec3 e=texture(glow,T).rgb; vec3 b=texture(tex,T).rgb*l*amb; vec3 r=b+e;
 if(G>.5){ vec2 s=gl_FragCoord.xy/90.; vec3 a=mix(m0,m1,.5+.5*sin(s.x*2.+sin(s.y*3.))); float st=step(.985,h(floor(gl_FragCoord.xy/2.))); r=a+st; e=a*.16+st*.5;}
 c=vec4(mask==1?e:r,1);} '''

def mesh(data, M):
    out = []
    for q in data['boxes']:
        f = q.get('f', 0)
        if f & HIDDEN: continue
        m = M[q['b']]; R = rot(q['r']) if 'r' in q else np.eye(3); c, h = np.array(q['c']), np.array(q['h'])
        for fi, (n, u, v) in enumerate(FACES):
            if not q['uv'][fi]: continue
            n, u, v = map(np.array, (n, u, v)); u0, v0, u1, v1 = q['uv'][fi]; pts = []
            for su, sv, tu, tv in ((-1, 1, u0, v1), (1, 1, u1, v1), (1, -1, u1, v0), (-1, -1, u0, v0)):
                p = m[:3, :3]@(R@((n+u*su+v*sv)*h)+c)+m[:3, 3]; pts.append((*p, tu, tv))
            N = m[:3, :3]@(R@n); N = N/np.linalg.norm(N); g = 1. if f & GALAXY else 0.
            for i in (0, 1, 2, 0, 2, 3): out.append((*pts[i][:3], *N, *pts[i][3:], g))
    return np.array(out, 'f4')

def render(data, M, eye, at, size=(640, 640), fov=50, amb=.9, bg=(.10, .10, .16), extra=None):
    c = ctx(); pr = c.program(vertex_shader=VS, fragment_shader=FS); W, H = size
    vb = c.buffer(mesh(data, M).tobytes()); va = c.vertex_array(pr, [(vb, '3f 3f 2f 1f', 'p', 'n', 'uv', 'g')])
    def tx(p):
        im = Image.open(p).convert('RGB'); t = c.texture(im.size, 3, im.tobytes()); t.filter = (moderngl.NEAREST, moderngl.NEAREST); return t
    t0, t1 = tx(f'{RES}/textures/entity/{data["name"]}.png'), tx(f'{RES}/textures/entity/{data["name"]}_glow.png'); t0.use(0); t1.use(1)
    a, b = MAT[data.get('mat', 'galaxy')]; pr['m0'] = a; pr['m1'] = b
    pr['tex'] = 0; pr['glow'] = 1; pr['amb'] = amb
    pr['M'].write((persp(fov, W/H, .1, 400)@look(eye, at)).T.astype('f4').tobytes())
    ims = []
    for mk in (0, 1):
        fb = c.framebuffer([c.texture((W, H), 4)], c.depth_renderbuffer((W, H))); fb.use(); c.enable(moderngl.DEPTH_TEST)
        fb.clear(*(bg if mk == 0 else (0, 0, 0)), 1); pr['mask'] = mk; va.render(); ims.append(np.frombuffer(fb.read(components=3), 'u1').reshape(H, W, 3)[::-1]/255.)
    from scipy.ndimage import gaussian_filter as g
    b = sum(np.stack([g(ims[1][..., k], s) for k in range(3)], -1)*a for s, a in ((3, .8), (10, .8), (28, .7)))
    return Image.fromarray((np.clip(ims[0]+b, 0, 1)*255).astype('u1'))

def sheet(name, shots, cols=4, size=(480, 480), out=None, **kw):
    data = json.load(open(f'{RES}/rig/{name}.json')); ims = []
    for an, t, eye, at in shots:
        im = render(data, pose(data, an, t), eye, at, size, **kw); ImageDraw.Draw(im).text((6, 4), f'{an} {t}', fill=(255, 255, 255)); ims.append(im)
    rows = -(-len(ims)//cols); S = Image.new('RGB', (cols*size[0], rows*size[1]))
    for i, im in enumerate(ims): S.paste(im, (i % cols*size[0], i//cols*size[1]))
    S.save(out or f'/home/user/out/{name}.png')

def run(name, build, eye, at, back=None, dense=1024, size=(560, 560)):
    """python3 boss.py [clip:tick[:b] ...]"""
    m = build(); m.bake(RES+'/rig', RES+'/textures/entity', dense)
    a = sys.argv[1:] or ['idle:0', 'idle:20:b']
    b = back or ((-eye[0], eye[1]*1.1, -eye[2]), at)
    sheet(name, [(q[0], float(q[1]), *(b if len(q) > 2 else (eye, at))) for q in (s.split(':') for s in a)], min(4, len(a)) if len(a) != 4 else 2, size)
