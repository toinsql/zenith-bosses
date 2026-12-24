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
uniform float Time; uniform vec4 P; // P: brightness, swirl, -, -
void main(){ vec3 d=normalize(pos); vec3 c=col.rgb; vec2 s=vec2(atan(d.z,d.x)*3.2,d.y*4.2); float t=Time*.05; float w=fbm2(s*1.1+t); float n=fbm2(s*1.7+w*2.2+vec2(-t*1.4,t)); float m=fbm2(s*3.6-w*1.6+5.);
 vec3 e=mix(vec3(.016,.007,.05),vec3(.20,.05,.42),ss(.25,.75,n)); e=mix(e,vec3(.10,.28,.75),ss(.45,.85,m)*.65); e+=vec3(.80,.30,.85)*pow(ss(.40,1.25,n*m*2.6),2.)*.55;
 for(int i=0;i<3;i++){ float k=14.+float(i)*13.; vec2 q=s*k+float(i)*17.; vec2 id=floor(q), f=fract(q)-.5; float h=h21(id+float(i)*31.); if(h>.86){ vec2 o=(h22(id)-.5)*.6; float tw=.55+.45*sin(Time*(2.+h*5.)+h*60.); float dd=length(f-o); e+=mix(vec3(.75,.8,1.),vec3(1.,.85,.95),h22(id).x)*(ln(dd,.09)+.25*ln(dd,.25))*tw*1.5; } }
 float ed=ss(0.,.12,uv.x)*ss(1.,.88,uv.x); float bo=pow(1.-min(uv.y,1.),4.); e+=c*(1.-ed)*.7+c*ss(.75,1.,uv.y)*.55*(.6+.4*sin(Time*3.+uv.x*9.)); fragColor=vec4(e*P.x*col.a,col.a); }
