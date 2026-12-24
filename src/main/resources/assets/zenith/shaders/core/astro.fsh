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
uniform float Time; uniform vec4 P; // P: mode, progress/phase, seed, disc radius in uv
void main(){ vec2 p=uv; float r=length(p), R=P.w, a=atan(p.y,p.x); vec3 c=col.rgb; int m=int(P.x+.5); vec3 e=vec3(0.); float o=0.; float x=r/R;
 float ry=ang(a,4.,P.z,r*2.6-Time*.55), ry2=angn(a,17.,r*3.-Time*1.3); float fall=max(1.-(r-R)/(1.-R),0.);
 if(m==0){ if(x<1.){ vec3 n=vec3(p/R,sqrt(max(1.-x*x,0.))); float t=Time*.16; mat2 k=mat2(cos(t),-sin(t),sin(t),cos(t)); n.xz=k*n.xz; float g=fbm3(n*3.2+vec3(0.,Time*.12,P.z)); float g2=fbm3(n*8.5+g*2.4-vec3(Time*.35)); float s=ss(.22,.78,g*.55+g2*.62); vec3 hot=vec3(1.,.96,.80); e=mix(c*vec3(.75,.32,.16),c*1.15,ss(.1,.55,s)); e=mix(e,hot,ss(.55,.95,s)); e+=hot*pow(x,6.)*.45; e*=.92; o=1.; }
   float cor=pow(fall,3.)*(.45+1.1*ry*ry+.25*ry2)*step(1.,x); e+=(c*cor*1.6+vec3(1.,.95,.8)*pow(fall,9.)*1.2*step(1.,x)); e+=vec3(1.,.9,.7)*ln(x-1.,.035)*.9; }
 else if(m==1){ if(x<1.){ vec3 n=vec3(p/R,sqrt(max(1.-x*x,0.))); float t=Time*.05; mat2 k=mat2(cos(t),-sin(t),sin(t),cos(t)); vec3 q=n; q.xz=k*q.xz; float g=fbm3(q*2.4+P.z), g2=fbm3(q*9.); vec3 v=voro(q.xy*4.+q.z*2.3+P.z); float cr=ss(.12,.30,v.x)-.35*ln(v.x-.30,.05); float al=.40+.42*g+.22*g2; al*=mix(.62,1.,cr); float li=max(dot(n,normalize(vec3(-.45,.55,.62))),0.); e=vec3(.80,.78,.92)*al*(.12+.85*li); vec3 v2=voro(q.xy*2.3+q.z*1.1+4.); float crk=ln(v2.y-v2.x,.028+.05*P.y)*P.y; e+=(c*1.8+.35)*crk; e+=c*pow(x,5.)*.6; o=1.; }
   e+=(c*pow(fall,3.)*(.35+.5*ry)+vec3(.9,.85,1.)*pow(fall,12.)*.8)*step(1.,x); }
 else { float d=x-1.; if(d<0.){ o=1.; e=vec3(.004,.0,.012);} float ry3=pow(ry,1.7); float cor=pow(fall,2.6)*(.22+1.9*ry3+.30*ry2); float st=pow(fall,1.3)*pow(max(sin(a*3.+ry*2.+Time*.1),0.),14.)*.7; e+=step(0.,d)*(mix(c,vec3(1.),pow(fall,5.)*.85)*(cor*1.35+st)); e+=vec3(1.,.97,1.)*ln(d-.012,.022)*1.8; float be=ln(a-.9-.05*sin(Time*.4),.16)*ln(d-.01,.07); e+=vec3(1.)*be*2.6; }
 float ed=ss(1.,.86,r); fragColor=vec4(e*col.a*ed,o*col.a); }
