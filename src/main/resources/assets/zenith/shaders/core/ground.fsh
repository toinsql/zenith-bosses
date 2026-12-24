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
uniform float Time; uniform vec4 P; // P: mode, progress, seed, extra
float hand(vec2 p,float a,float L,float w){ vec2 d=vec2(sin(a),cos(a)); float t=dot(p,d); float q=abs(dot(p,vec2(d.y,-d.x))); return step(0.,t)*step(t,L)*ss(w,w*.35,q)+ln(length(p-d*L),w*1.8)*.8; }
void main(){ vec2 p=uv; float r=length(p); if(r>1.)discard; float a=atan(p.y,p.x); vec3 c=col.rgb; int m=int(P.x+.5); vec3 e=vec3(0.); float o=0.; float ed=ss(1.,.90,r);
 if(m==0){ float t=Time*.55; float sw=a*2.+7./(r+.28)-t*3.; float n=fbm2(vec2(cos(a),sin(a))*r*4.+vec2(cos(sw),sin(sw))*.7+P.z); float n1=fbm2(p*7.+n*2.-vec2(t,0.)); float st=pow(.5+.5*sin(sw*1.5+n*7.),3.); e=mix(vec3(.004,.05,.09),vec3(.03,.36,.46),ss(.15,1.,r+n*.35-.1)); e+=vec3(.75,.97,1.)*ss(.52,.86,st*.6+n1*.55)*(.22+.5*r); float rim=ln(r-.94+.05*(n1-.5),.035); e+=vec3(.86,1.,1.)*rim*.75; e*=mix(.25,1.,ss(.0,.42,r)); o=.94*ed; e*=ed; }
 else if(m==1){ vec3 v=voro(p*4.6+vec2(Time*.05,P.z)+fbm2(p*3.+Time*.12)); float cr=ss(.03,.26,v.y-v.x); float bo=ss(1.,.78,r+.22*(fbm2(p*5.+P.z)-.5)); e=mix(vec3(1.,.72,.22),vec3(.92,.20,.02),ss(0.,.6,cr)); e=mix(e,vec3(.10,.015,.01),cr*.85*ss(.2,.7,n2(p*3.+Time*.2))); e=(e+vec3(1.,.9,.55)*pow(1.-cr,5.)*.6)*bo; e+=vec3(1.,.5,.12)*ln(r-.86,.06)*.35; o=bo*.95; }
 else if(m==2){ float k=a/TAU*12.; float dk=abs(k-floor(k+.5))*r; float s=ln(r-.965,.013)*1.2+ln(r-.915,.007)+ln(r-.62,.006)+ln(r-.30,.008); float big=step(abs(mod(floor(k+.5),3.)),.1); s+=ss(.05+.03*big,.02,dk)*ss(.68-.03*big,.70,r)*ss(.885,.865,r)*1.1; float mk=a/TAU*60.; s+=ss(.10,.05,abs(mk-floor(mk+.5))*r)*ss(.925,.935,r)*ss(.96,.95,r); float g=a/TAU*24.-Time*.25; s+=(step(abs(fract(g)-.5),.24)*ss(.64,.65,r)*ss(.685,.675,r))*.6; s+=hand(p,P.y,.60,.028)*1.3+hand(p,P.w,.86,.016)*1.3; s+=ln(r,.04)*2.; float f=.06+.10*ss(1.,.2,r); e=c*(s+f)+vec3(1.)*s*s*.30; o=s*.35+.16; }
 else if(m==3){ float t=Time*.25; float pe=0.; for(int i=0;i<3;i++){ float fi=float(i); float q=abs(sin(a*(3.+fi)+t*(fi-1.)+fi)); float R=(.95-.24*fi)*(.62+.38*pow(q,.6)); pe+=ln(r-R,.014)*1.1+ss(R,R-.25,r)*.10; } pe+=ln(r-.16,.02)+ln(r-.97,.01); float ds=pow(n2(vec2(a*9.,r*16.-Time*1.5)),6.); e=c*(pe+ds*.4)+vec3(1.,.95,.7)*pe*pe*.25; o=pe*.25; }
 else if(m==4){ vec3 v=voro(p*4.5+P.z); float k=ln(v.y-v.x,.03); float sh=.5+.5*sin(v.z*40.+Time*1.2); e=mix(vec3(.02,.03,.06),vec3(.30,.40,.56),sh*sh)*.8+c*k*1.4+vec3(1.)*k*k*.5; float g=ss(P.y,P.y-.06,r); e*=g; e+=vec3(.9,.97,1.)*ln(r-P.y,.02); o=g*.78+ln(r-P.y,.02)*.5; }
 else if(m==5){ float n=fbm2(p*3.+vec2(0.,Time*.2)); float l=pow(max(1.-r,0.),.8); e=c*(l*.40+.10)*(.75+.5*n)+c*ln(r-.95,.025)*1.1+vec3(1.)*ln(r-.95,.010)*.6; float q=a/TAU*8.+Time*.06; e+=c*step(abs(fract(q)-.5),.07)*ss(.80,.82,r)*ss(.93,.91,r)*.9; o=.10; }
 else if(m==6){ float sw=a*3.+5./(r+.2)-Time*2.6; float n=fbm3(vec3(cos(a)*2.,sin(a)*2.,r*4.-Time*.7)); float sp=pow(.5+.5*sin(sw+n*5.),2.); e=mix(vec3(.004,.002,.02),c*.8,sp*ss(.1,.9,r))+vec3(1.)*ln(r-.93+.04*(n-.5),.03)*.9+c*ln(r-.90,.10)*.8; vec2 g=p*26.; e+=step(.975,h21(floor(g+Time*.3)))*.8*(1.-r); o=.97*ss(.99,.92,r); }
 else if(m==7){ float s=ln(r-.96,.012)+ln(r-.80,.008); vec2 q=abs(p); float x=ln((q.x-q.y)*.7071,.035)*step(max(q.x,q.y),.42); s+=x*1.6; for(int i=0;i<8;i++){ float b=float(i)*TAU/8.+Time*.1; float w=(mod(float(i),2.)<.5?.13:.07); vec2 d=vec2(cos(b),sin(b)); float t=dot(p,d), h=abs(dot(p,vec2(-d.y,d.x))); s+=step(.44,t)*step(t,.78)*ss(.012,.0,abs(h-w*(.78-t)/.34)-.004)*.9; } float n=n2(vec2(a*6.,r*9.-Time)); e=c*s*(.7+.6*n)+vec3(1.)*s*s*.2+c*.05; o=s*.25+.05; }
 else { float n=fbm2(p*4.+P.z); float fr=ln(fract(r*3.-P.y*.0-Time*.35)-.5,.08)*(1.-r); vec3 v=voro(p*6.+P.z); e=vec3(.75,.93,1.)*(ln(v.y-v.x,.04)*.8+.18*n)+c*fr*.5; o=.42*ed; e*=ed; }
 fragColor=vec4(e*col.a,clamp(o,0.,1.)*col.a); }
