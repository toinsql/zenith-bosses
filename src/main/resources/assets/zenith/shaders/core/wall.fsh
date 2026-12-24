#version 150

in vec2 uv;
in vec4 col;
in vec3 pos;
out vec4 fragColor;
#define TAU 6.2831853
float h11(float p){p=fract(p*.1031);p*=p+33.33;p*=p+p;return fract(p);}
float h21(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
float h31(vec3 p){p=fract(p*.1031);p+=dot(p,p.zyx+31.32);return fract((p.x+p.y)*p.z);}
vec2 h22(vec2 p){vec3 q=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));q+=dot(q,q.yzx+33.33);return fract((q.xx+q.yz)*q.zy);}
float n2(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h21(i),h21(i+vec2(1,0)),f.x),mix(h21(i+vec2(0,1)),h21(i+vec2(1,1)),f.x),f.y);}
float n3(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
 return mix(mix(mix(h31(i),h31(i+vec3(1,0,0)),f.x),mix(h31(i+vec3(0,1,0)),h31(i+vec3(1,1,0)),f.x),f.y),
            mix(mix(h31(i+vec3(0,0,1)),h31(i+vec3(1,0,1)),f.x),mix(h31(i+vec3(0,1,1)),h31(i+vec3(1,1,1)),f.x),f.y),f.z);}
float fbm2(vec2 p){float s=0.,a=.5;for(int i=0;i<4;i++){s+=a*n2(p);p=mat2(1.6,1.2,-1.2,1.6)*p+7.3;a*=.5;}return s;}
float fbm3(vec3 p){float s=0.,a=.5;for(int i=0;i<4;i++){s+=a*n3(p);p=p*2.03+vec3(3.1,7.7,1.3);a*=.5;}return s;}
vec3 voro(vec2 p){vec2 n=floor(p),f=fract(p);float d1=8.,d2=8.,id=0.;for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++){vec2 g=vec2(i,j),o=h22(n+g);vec2 r=g+o-f;float d=dot(r,r);if(d<d1){d2=d1;d1=d;id=h21(n+g);}else if(d<d2)d2=d;}return vec3(sqrt(d1),sqrt(d2),id);}
float ln(float d,float w){return exp(-d*d/(w*w));}
float ss(float a,float b,float x){x=clamp((x-a)/(b-a),0.,1.);return x*x*(3.-2.*x);}
float ang(float a,float k,float s,float y){return fbm3(vec3(cos(a)*k+s,sin(a)*k-s,y));}
float angn(float a,float k,float y){return n3(vec3(cos(a)*k,sin(a)*k,y));}
vec3 vorow(vec2 p,float N){vec2 n=floor(p),f=fract(p);float d1=8.,d2=8.,id=0.;for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++){vec2 g=vec2(i,j),w=vec2(mod(n.x+g.x,N),n.y+g.y),o=h22(w);vec2 r=g+o-f;float d=dot(r,r);if(d<d1){d2=d1;d1=d;id=h21(w);}else if(d<d2)d2=d;}return vec3(sqrt(d1),sqrt(d2),id);}
float n2w(vec2 p,float N){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);float a=mod(i.x,N),b=mod(i.x+1.,N);return mix(mix(h21(vec2(a,i.y)),h21(vec2(b,i.y)),f.x),mix(h21(vec2(a,i.y+1.)),h21(vec2(b,i.y+1.)),f.x),f.y);}
uniform float Time; uniform vec4 P; // P: mode, progress, seed, width in blocks per height   uv.x along, uv.y from foot to crest
void main(){ float x=uv.x*P.w, y=uv.y; vec3 c=col.rgb; int m=int(P.x+.5); vec3 e=vec3(0.); float o=0.;
 if(m==0){ float n=fbm2(vec2(x*2.2+P.z,y*2.-Time*1.4)); float n1=fbm2(vec2(x*5.,y*7.-Time*3.2)+n*1.6); float top=.86+.13*n2(vec2(x*2.6+P.z,Time*1.2))-.05; if(y>top)discard; float k=y/top; vec3 v=voro(vec2(x*3.,y*3.-Time*1.5)+n); e=mix(vec3(.008,.07,.13),vec3(.06,.42,.58),k*k*(.7+.6*n)); e+=mix(c,vec3(1.),.4)*pow(ln(v.y-v.x,.10),1.6)*.10; float st=fbm2(vec2(x*5.5+n*1.2,y*1.1+Time*1.1)); e+=vec3(.55,.92,1.)*ss(.50,.86,st)*.34*(.35+k); float fo=ss(.74,1.,k+(n1-.5)*.42); e=mix(e,vec3(.93,.99,1.),fo*.92); e+=vec3(1.)*ss(.05,.0,y)*.35; e+=vec3(.8,1.,1.)*pow(max(sin(x*7.+n*8.),0.),9.)*.16*k; o=.80+.18*fo; }
 else if(m==1){ float n=fbm2(vec2(uv.x*7.+Time*2.6,y*5.-Time*.9+P.z)); float n1=fbm2(vec2(uv.x*13.+Time*4.6+n*2.,y*11.+uv.x*4.)); float b=ss(.38,.85,n1*.7+n*.45); float f=ss(0.,.10,y)*ss(1.,.70,y); e=mix(c*.45,vec3(.92,.97,1.),b)*b*f*.85; o=b*f*.55; float li=ln(n1-.5,.012)*step(.8,n2(vec2(floor(Time*11.),P.z))); e+=vec3(.75,.93,1.)*li*f*1.5; }
 else if(m==2){ float n=fbm2(vec2(x*2.+P.z,y*2.2-Time*2.6)); float n1=fbm2(vec2(x*4.4,y*3.6-Time*4.4)+n); float f=ss(y*.95-.10,y*.95+.30,n*.55+n1*.55+.05); float k=clamp(f*(1.25-y),0.,1.); e=mix(c*.8,vec3(1.,.90,.55),ss(.35,.95,k))*k*1.25; e+=vec3(1.,.96,.8)*pow(k,5.)*.5; o=k*.30; }
 else if(m==3){ float g=h21(floor(vec2(x*18.,y*34.+Time*26.))); float n=fbm2(vec2(x*2.4+P.z,y*3.+Time*2.4)); float f=ss(.25,.7,n)*ss(0.,.06,y)*ss(1.,.86,y); e=(mix(c*.55,vec3(1.,.88,.55),n)*.55+step(.93,g)*vec3(1.,.93,.65)*.8)*f; o=f*.5; }
 else { float n=fbm2(vec2(uv.x*9.+Time*1.2,y*4.-Time*.6+P.z)); vec3 v=voro(vec2(uv.x*16.+Time*.5,y*5.-Time*.8)+n); float w=ln(v.y-v.x,.10); float f=ss(1.,.35,y)*ss(0.,.03,y); e=c*(.16+.9*w*w+.4*pow(n,2.))*f+vec3(1.)*ln(y-.015,.02)*.9; o=.14*f; }
 fragColor=vec4(e*col.a,clamp(o,0.,1.)*col.a); }
