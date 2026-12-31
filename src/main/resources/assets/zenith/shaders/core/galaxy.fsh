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
uniform float Time; uniform vec4 P; // P: brightness, material, -, -   0 galaxy 1 water 2 lava 3 ghost 4 mirror 5 storm 6 petal 7 sand of time 8 tide 9 cosmos
void main(){ vec3 d=normalize(pos); vec3 c=col.rgb; vec2 s=vec2(abs(atan(d.z,d.x))*3.0,d.y*4.2+d.z*1.4); int m=int(P.y+.5); vec3 e; float al=1.;
 float ed=ss(0.,.12,uv.x)*ss(1.,.88,uv.x); float bo=pow(1.-min(uv.y,1.),4.);
 if(m==0||m==9){ float t=Time*.05; float w=fbm2(s*1.1+t); float n=fbm2(s*1.7+w*2.2+vec2(-t*1.4,t)); float k=fbm2(s*3.6-w*1.6+5.);
  if(m==0){ e=mix(vec3(.016,.007,.05),vec3(.20,.05,.42),ss(.25,.75,n)); e=mix(e,vec3(.10,.28,.75),ss(.45,.85,k)*.65); e+=vec3(.80,.30,.85)*pow(ss(.40,1.25,n*k*2.6),2.)*.55; }
  else { e=mix(vec3(.010,.012,.045),vec3(.07,.12,.40),ss(.25,.75,n)); e=mix(e,vec3(.45,.16,.55),ss(.50,.9,k)*.55); e+=vec3(1.,.72,.45)*pow(ss(.50,1.25,n*k*2.6),2.)*.6; }
  for(int i=0;i<3;i++){ float q0=14.+float(i)*13.; vec2 q=s*q0+float(i)*17.; vec2 id=floor(q), f=fract(q)-.5; float h=h21(id+float(i)*31.); if(h>.86){ vec2 o=(h22(id)-.5)*.6; float tw=.55+.45*sin(Time*(2.+h*5.)+h*60.); float dd=length(f-o); e+=mix(vec3(.75,.8,1.),vec3(1.,.85,.95),h22(id).x)*(ln(dd,.09)+.25*ln(dd,.25))*tw*1.5; } }
  e+=c*(1.-ed)*.7+c*ss(.75,1.,uv.y)*.55*(.6+.4*sin(Time*3.+uv.x*9.)); }
 else if(m==1||m==8){ float water=1.-step(2.,float(m)); vec2 q=s*mix(1.5,2.2,water); float w=fbm2(q*1.2+vec2(0.,Time*.5)); vec3 v=voro(q*1.7+w*1.3+vec2(Time*.12,Time*.45)); float ca=pow(ln(v.y-v.x,.16),1.5); vec3 a=mix(vec3(.012,.05,.17),vec3(.01,.10,.16),water), b=mix(vec3(.10,.34,.72),vec3(.05,.46,.55),water); e=mix(a,b,ss(.2,.8,w)); e+=mix(c,vec3(1.),.5)*ca*mix(.5,.42,water); float fo=ss(.62,.8,fbm2(q*3.2+vec2(w*2.,Time*.9))); e=mix(e,vec3(.86,.96,1.),fo*mix(.55,.35,water)); e+=c*(1.-ed)*.5+vec3(.9,.98,1.)*ss(.86,1.,uv.y)*.55*(1.-water)+c*bo*.2; }
 else if(m==2){ vec2 q=s*2.4; float w=fbm2(q+vec2(0.,-Time*.35)); vec3 v=voro(q*1.4+w*1.6); float cr=ss(.05,.32,v.y-v.x); e=mix(vec3(1.,.78,.28),vec3(.95,.24,.03),ss(.0,.5,cr)); e=mix(e,vec3(.16,.02,.01),cr*ss(.3,.75,w+.15)); e+=vec3(1.,.9,.6)*pow(1.-cr,4.)*.7; e*=.9+.2*sin(Time*2.+w*9.); }
 else if(m==3){ float w=fbm2(s*1.6+vec2(0.,-Time*.4)); float k=fbm2(s*3.3+w*2.+vec2(Time*.1,-Time*.8)); al=clamp(ss(.95,.0,1.-uv.y)*.4+ss(.25,.7,k)*.95,.0,1.); al*=.86; e=mix(vec3(.01,.09,.08),c*.75,ss(.35,.85,k)); e+=vec3(.8,1.,.93)*pow(ss(.55,.95,k),3.)*.5+c*(1.-ed)*.35; }
 else if(m==4){ vec2 q=s*1.3; float w=n2(q*.8+Time*.12); float b=fract(q.x*.7+q.y*1.1+w*.6-Time*.05); e=mix(vec3(.04,.055,.09),vec3(.42,.52,.66),ss(.25,.55,b)*ss(.95,.6,b)); e+=vec3(.9,.97,1.)*ln(b-.5,.035)*.9+vec3(.5,.7,1.)*ln(b-.62,.02)*.5; e+=c*.10+vec3(.8,.92,1.)*(1.-ed)*.5+.5*vec3(.8,.92,1.)*(ss(.08,0.,uv.y)+ss(.92,1.,uv.y)); }
 else if(m==5){ float w=fbm2(s*1.5+vec2(Time*.9,-Time*.2)); float k=fbm2(vec2(s.x*2.+Time*2.2,s.y*3.6)+w*2.); e=mix(vec3(.05,.10,.17),vec3(.62,.78,.90),ss(.25,.85,k)); float li=pow(ln(k-.5,.02),1.)*step(.72,n2(vec2(Time*9.,floor(s.x*2.)))); e+=vec3(.7,.9,1.)*li*1.4+c*(1.-ed)*.15; al=.55+.45*ss(.3,.7,k); }
 else if(m==6){ float w=fbm2(s*2.); e=mix(c*.35,c,ss(.2,.8,w+uv.y*.3)); }
 else { float w=fbm2(vec2(s.x*4.,s.y*2.+Time*1.6)); float g=h21(floor(s*46.+vec2(0.,Time*14.))); e=mix(vec3(.35,.18,.04),vec3(1.,.78,.36),ss(.2,.8,w))+step(.965,g)*vec3(1.,.95,.7)*.8; }
 fragColor=vec4(e*P.x*col.a*al,col.a*al); }
