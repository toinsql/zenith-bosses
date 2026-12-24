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
uniform float Time; uniform vec4 P; uniform vec3 Center; // P: mode, progress, seed, radius
void main(){ vec3 n=normalize(pos-Center), v=normalize(pos); float f=abs(dot(n,v)); float rim=pow(1.-f,2.4); vec3 c=col.rgb; int m=int(P.x+.5); vec3 e; float o;
 if(m==0){ vec3 q=n*7.; float hx=0.; { vec3 vo=vorow(vec2(atan(n.z,n.x)/TAU*56.,n.y*13.),56.); hx=ln(vo.y-vo.x,.06); } float w=pow(.5+.5*sin(n.y*24.-Time*2.4),10.); float g=ss(.9,.0,abs(n.y)); e=c*(rim*.75+hx*.40*(.25+rim)+w*.16)+vec3(1.)*pow(rim,5.)*.5; o=rim*.12; e*=.45+.55*g; }
 else if(m==1){ float k=fbm3(n*4.2+vec3(0.,-Time*1.1,P.z)); float k2=fbm3(n*11.-vec3(Time*.8)); float fi=ss(.32,.72,k*.7+k2*.45); e=mix(c*.6,vec3(1.,.95,.86),pow(fi,3.))*(.06+.74*fi*fi)+vec3(1.,.97,.9)*pow(rim,3.)*.9+c*rim*.7; o=.08+.34*fi; float d=1.-P.y; d*=mix(.88,.30,step(0.,dot(n,v))*step(length(Center),P.w)); e*=d; o*=d; }
 else { float k=fbm3(n*3.4+vec3(Time*.25,P.z,-Time*.4)); vec3 vo=vorow(vec2(atan(n.z,n.x)/TAU*19.,n.y*5.+k*2.),19.); float cr=ln(vo.y-vo.x,.05); e=vec3(.015,.004,.04)+c*(cr*1.2+pow(rim,2.)*1.1)+vec3(1.)*pow(rim,6.)*.7; o=.96; }
 fragColor=vec4(e*col.a,clamp(o,0.,1.)*col.a); }
