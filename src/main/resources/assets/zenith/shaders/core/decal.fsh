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
uniform float Time; uniform vec4 P; // P: mode, progress, seed, aspect
float seg(float a,float n,float w){ float q=fract(a/TAU*n); return step(q,w); }
float poly(vec2 p,float n,float rot){ float a=atan(p.y,p.x)+rot; float s=TAU/n; return cos(floor(.5+a/s)*s-a)*length(p); }
void main(){ vec2 p=uv; float r=length(p), a=atan(p.y,p.x); vec3 c=col.rgb; float pr=P.y; float o=0.; vec3 e=vec3(0.); float occ=0.; int m=int(P.x+.5);
 if(m==0){ if(r>1.)discard; float ed=ln(r-.965,.022)*1.5+ln(r-.90,.012)*seg(a+Time*.7,36.,.55); float fill=ss(pr,pr-.05,r)*(.20+.22*ss(.4,1.,r/max(pr,.01))); float fe=ln(r-pr,.018)*1.4;
   float sw=pow(.5+.5*sin(r*26.-Time*7.),6.)*.10; float ray=seg(a-Time*.35,8.,.045)*ss(.1,.9,r)*.45; o=ed+fill+fe+sw+ray; e=c*o+vec3(1.)*(ed*.25+fe*.5); occ=o*.22; }
 else if(m==1){ if(r>1.)discard; float s=0.; float t=Time*.45; s+=ln(r-.97,.012)+ln(r-.88,.008)+ln(r-.60,.010)+ln(r-.33,.009);
   vec2 g=vec2(fract(a/TAU*48.+t*1.2),(r-.885)/.08); float id=floor(a/TAU*48.+t*1.2); if(g.y>0.&&g.y<1.){ float h=h11(mod(id,48.)+P.z); float gl=step(abs(g.x-.5),.09)*step(.15,g.y)*step(g.y,.85); gl=max(gl,step(abs(g.y-(.25+.5*h)),.09)*step(.2,g.x)*step(g.x,.8)); if(h>.5)gl=max(gl,step(abs(g.y-.8),.08)*step(.25,g.x)*step(g.x,.75)); s+=gl*.95; }
   s+=ln(poly(p,3.,t)-.44,.008)*step(r,.885)+ln(poly(p,3.,t+TAU/6.)-.44,.008)*step(r,.885)+ln(poly(p,7.,-t*1.6)-.30,.007); s+=ln(poly(p,4.,-t)-.235,.007);
   for(int i=0;i<6;i++){ float q=t+float(i)*TAU/6.; vec2 d=p-vec2(cos(q),sin(q))*.735; s+=ln(length(d)-.10,.009)+ln(length(d),.03); }
   s+=.10*ss(1.,.2,r)*(.6+.4*sin(r*30.-Time*5.)); float rv=ss(pr*1.15,pr*1.15-.12,r)+ln(r-pr*1.15,.03)*2.*step(pr,.99); s*=rv; e=c*s*1.25+vec3(1.)*s*s*.28; occ=s*.18; }
 else if(m==2){ if(r>1.)discard; float n=ang(a,3.5,P.z,r*5.-Time*2.)-.5; float w=.05+.13*pr; float d=r-.93+n*.12; float f=ln(d,w*.35)*1.3+ss(-.42,0.,d)*ss(.02,-.02,d)*.55*(.4+n+.5); f*=1.-pr*.6; e=c*f+vec3(1.)*ln(d,w*.16)*1.1; occ=f*.35; }
 else if(m==3){ if(r>1.)discard; vec3 v=voro(p*5.5+P.z); float k=ln(v.y-v.x,.055)+ln(v.y-v.x,.16)*.35; float bo=1.-ss(.55,1.,r+.35*(fbm2(p*4.+P.z)-.5)); float heat=(1.-pr); e=(c*k*1.6*heat+vec3(1.,.95,.85)*pow(k,3.)*heat*.7)*bo+c*.55*heat*pow(max(1.-r,0.),2.); occ=bo*(.62*(1.-pr*pr)); }
 else if(m==4){ if(r>1.||p.x<0.)discard; float h=abs(a)/P.w; if(h>1.)discard; float ed=ln(h-.97,.02/max(r,.15))+ln(r-.975,.014); float fi=ss(pr,pr-.04,r)*.25; o=ed+fi+ln(r-pr,.015)*1.4+pow(.5+.5*sin(r*30.-Time*9.),8.)*.14; e=c*o+vec3(1.)*ln(r-pr,.012)*.6; occ=o*.2; }
 else { vec2 q=abs(p); float ed=ln(q.y-.93,.05)*1.2+ln(q.x-.985,.01); float fi=ss(pr,pr-.02,p.x*.5+.5)*.24; float ch=step(.72,fract((p.x*.5+.5)*P.w*.35-abs(p.y)*.35-Time*1.6))*.22; o=(ed+fi+ch)*step(q.y,1.); o+=ln(p.y,.05)*.7; e=c*o+vec3(1.)*ln(p.y,.025)*.5; occ=o*.2; }
 fragColor=vec4(e*col.a,clamp(occ,0.,1.)*col.a); }
