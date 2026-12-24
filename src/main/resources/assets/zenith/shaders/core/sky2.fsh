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
uniform float Time; uniform vec4 P; uniform vec3 Dir; // P: mode, fade, -, -
float cloud(vec2 s,float t){ float a=fbm2(s+t); return fbm2(s*2.1+a*2.2-t*1.3)*.6+a*.5; }
void main(){ vec3 d=normalize(pos); int m=int(P.x+.5); vec3 e=vec3(0.); float hz=pow(1.-clamp(abs(d.y),0.,1.),4.); float t=Time*.02; vec2 s=d.xz/(abs(d.y)+.34); vec3 rgt=normalize(cross(vec3(0.,1.,0.),Dir)); vec3 up=cross(Dir,rgt); bool fr=dot(d,Dir)>0.; vec2 q=vec2(dot(d,rgt),dot(d,up))/max(dot(d,Dir),.0001); float r=length(q), a=atan(q.y,q.x);
 float za=atan(d.z,d.x), zr=acos(clamp(d.y,-1.,1.))/1.5708, zt=za/TAU;
 float stars=0.; for(int i=0;i<2;i++){ vec3 g=d*(70.+45.*float(i)); vec3 id=floor(g); float h=h31(id); vec3 f=fract(g)-.5; stars+=step(.975,h)*ln(length(f),.17)*(.5+.5*sin(Time*(1.+h*4.)+h*90.)); }
 if(m==0){ // storm over the abyss
  float k=cloud(s*1.2,t*2.); e=mix(vec3(.010,.055,.085),vec3(.10,.30,.36),ss(.3,.8,k)); vec3 v=voro(s*1.8+k*1.4+t*3.); e+=vec3(.25,.85,.85)*pow(ln(v.y-v.x,.13),1.6)*.28*ss(0.,.5,d.y); e+=vec3(.16,.62,.62)*hz*.55; float rn=pow(n2w(vec2(zt*377.,d.y*3.+Time*5.),377.),9.)*.35; e+=vec3(.6,.9,.95)*rn*ss(.7,.1,d.y); e+=step(.990,h11(floor(Time*6.)))*k*vec3(.5,.8,.85)*.5; }
 else if(m==1){ // inside the forge
  float k=cloud(s*1.1+vec2(0.,t*2.),t*1.6); e=mix(vec3(.05,.012,.010),vec3(.42,.10,.03),ss(.35,.85,k)); e+=vec3(1.,.34,.06)*pow(ss(.52,.86,k),2.)*.55; e+=vec3(1.,.36,.08)*hz*.75; vec3 g=vec3(d.x*30.,d.y*26.-Time*1.6,d.z*30.); vec3 id=floor(g); float h=h31(id); e+=step(.972,h)*ln(length(fract(g)-.5),.17)*vec3(1.,.62,.2)*1.4; }
 else if(m==2){ // the eye of the storm
  float sw=za*1.+log(zr+.06)*2.6+t*9.; float n=fbm2(vec2(cos(sw),sin(sw))*2.+zr*4.); float n1=fbm2(vec2(cos(sw*2.),sin(sw*2.))*2.6+zr*9.-t*4.); float k=n*.6+n1*.5; e=mix(vec3(.09,.14,.22),vec3(.66,.78,.88),ss(.3,.82,k)*ss(.05,.55,zr)); float ey=ss(.24,.10,zr+(n1-.5)*.10); e=mix(e,vec3(.52,.80,.98),ey); e+=vec3(1.,.97,.86)*ey*ss(.15,.0,zr)*.6; e+=vec3(.75,.92,1.)*ln(zr-.22-(n1-.5)*.12,.03)*.55; e+=vec3(.55,.72,.85)*hz*.30; float li=step(.985,h11(floor(Time*8.))); e+=li*vec3(.7,.85,1.)*ss(.45,.8,k)*.8; }
 else if(m==3){ // last light over the garden
  float k=cloud(s*1.1,t*1.4); e=mix(vec3(.98,.58,.46),vec3(.34,.16,.42),ss(-.05,.75,d.y)); e=mix(e,vec3(1.,.80,.62),ss(.46,.84,k)*.55); e+=vec3(1.,.72,.38)*hz*.35; e=mix(e,vec3(.16,.10,.30),ss(.45,1.,d.y)*.6); if(fr){ float pe=0.; for(int i=0;i<4;i++){ float fi=float(i); float R=(.62-.13*fi)*(.62+.38*pow(abs(cos(a*2.5+fi*.62+t*3.)),.7)); pe+=ln(r-R,.012)*(1.-.15*fi)+ss(R,R-.16,r)*.10; } e+=vec3(1.,.72,.72)*pe*.75+vec3(1.,.95,.75)*ln(r,.07)*1.1; } e+=stars*ss(.4,.9,d.y)*.7; e*=.86; }
 else if(m==4){ // hall of mirrors
  vec3 v=vorow(vec2(zt*16.,d.y*4.8+t),16.); vec3 v2=vorow(vec2(zt*34.,d.y*10.2+7.),34.); float sh=.5+.5*sin(v.z*50.+Time*.35+dot(d.xz,vec2(4.,2.))); e=mix(vec3(.012,.016,.034),vec3(.13,.17,.28),sh*sh)+vec3(.35,.08,.20)*pow(.5+.5*sin(v2.z*70.+Time*.2),6.)*.35; e+=vec3(.70,.85,1.)*ln(v.y-v.x,.022)*.85+vec3(.5,.65,.9)*ln(v2.y-v2.x,.018)*.22; e+=stars*.6*sh; if(fr){ e=mix(e,vec3(.86,.90,1.)*(.55+.25*n2(q*9.)),ss(.20,.19,r)*step(.05,abs(q.x+q.y*.4))); e+=vec3(.7,.82,1.)*pow(max(1.-r,0.),5.)*.5; } e+=vec3(.10,.12,.24)*hz; }
 else if(m==5){ // the great clock
  float k=cloud(s*1.2,t); e=mix(vec3(.022,.020,.060),vec3(.12,.10,.24),ss(.3,.8,k))+stars*vec3(1.,.9,.7)*.9; e+=vec3(.75,.46,.16)*hz*.45; float R=zr; float rg=0.; vec3 go=vec3(1.,.76,.36);
  if(d.y>0.){ rg+=ln(R-.60,.006)*1.2+ln(R-.56,.003)+ln(R-.30,.004); float kk=za/TAU*12.; float dk=abs(kk-floor(kk+.5))*R; float big=step(abs(mod(floor(kk+.5),3.)),.1); rg+=ss(.030+.018*big,.014,dk)*ss(.41-.03*big,.42,R)*ss(.545,.535,R)*1.2; float gg=za/TAU*36.+t*4.; rg+=step(abs(fract(gg)-.5),.26)*ss(.60,.603,R)*ss(.645,.64,R)*.7; float g2=za/TAU*20.-t*7.; rg+=(step(abs(fract(g2)-.5),.26)*ss(.225,.23,R)*ss(.265,.26,R)+ln(R-.22,.004))*.7; float am=Time*.35, ah=Time*.05; vec2 h=vec2(cos(za),sin(za))*R; for(int i=0;i<2;i++){ float an=i==0?am:ah, L=i==0?.50:.34, w=i==0?.010:.016; vec2 u=vec2(cos(an),sin(an)); float tt=dot(h,u), ww=abs(dot(h,vec2(-u.y,u.x))); rg+=step(-.06,tt)*step(tt,L)*ss(w,w*.4,ww)*1.4; } }
  e+=go*rg*.85+vec3(1.)*rg*rg*.10; }
 else if(m==6){ // drowned moon
  float k=cloud(s*1.1+vec2(t*4.,0.),t*2.); e=mix(vec3(.012,.036,.046),vec3(.10,.26,.24),ss(.32,.82,k)); e+=vec3(.12,.50,.40)*hz*.55; if(fr){ float mo=ss(.262,.255,r); vec3 v=voro(q*13.); vec3 mc=vec3(.62,.98,.82)*(.55+.35*fbm2(q*9.)+.1*ss(.1,.4,v.x)); float sk=ss(.075,.05,length((q-vec2(-.085,.02))*vec2(1.,.9)))+ss(.075,.05,length((q-vec2(.085,.02))*vec2(1.,.9)))+ss(.04,.02,abs(q.x)+abs(q.y+.075)*.7); mc*=1.-.30*clamp(sk,0.,1.); e=mix(e,mc,mo*(.55+.45*ss(.8,.45,k))); e+=vec3(.25,.95,.70)*pow(max(1.-(r-.25)/1.1,0.),6.)*step(.25,r)*.6; } e+=stars*.35*(1.-ss(.4,.7,k)); }
 else if(m==7){ // first tide: gold over a mirror of water
  float k=cloud(s*vec2(1.,1.)*.9,t); vec3 z=mix(vec3(1.,.80,.55),vec3(.20,.42,.74),ss(.0,.75,d.y)); e=mix(z,vec3(1.,.93,.84),ss(.5,.85,k)*.6); e+=vec3(1.,.70,.40)*hz*.35; if(d.y<0.)e=mix(vec3(.10,.26,.44),e,.35); if(fr){ float ry=ang(a,5.,1.,r*2.-Time*.12); float fa=max(1.-r/1.9,0.); e+=vec3(1.,.90,.66)*pow(fa,4.)*(.35+1.1*ry); e+=vec3(1.,.96,.82)*(ln(r-.46,.007)+ln(r-.52,.004)+step(abs(fract(a/TAU*40.+t)-.5),.12)*ss(.54,.545,r)*ss(.62,.615,r)*.8)*.9; e+=vec3(1.,.99,.93)*ss(.17,.14,r); } e*=.80; }
 else if(m==8){ // the sea stands up
  float w=d.y*3.2; float n=ang(za,3.,0.,w-Time*.35); float n1=ang(za,8.,n*2.,w*3.-Time*.8); vec3 v=vorow(vec2(zt*31.,w*2.-Time*.5)+n*1.4,31.); e=mix(vec3(.010,.05,.12),vec3(.06,.30,.52),ss(.2,.85,n*.6+n1*.5)); e+=vec3(.45,.85,1.)*pow(ln(v.y-v.x,.11),1.5)*.35; float cr=ss(.50,.95,d.y+(n1-.5)*.30); vec3 op=mix(vec3(.55,.72,.92),vec3(1.,.97,.88),ss(.8,1.,d.y)); e=mix(e,op,cr); e+=vec3(.92,.99,1.)*ln(d.y-.62-(n1-.5)*.34,.05)*.8; e+=vec3(.3,.6,.8)*hz*.25; }
 else if(m==9){ // the veil: an end that is not the end
  float n=fbm3(d*2.3+vec3(t,0.,t)); float n1=fbm3(d*5.+n*2.4-vec3(0.,t*2.,0.)); e=mix(vec3(.020,.008,.045),vec3(.20,.07,.34),ss(.35,.8,n*.6+n1*.5)); float ve=0.; for(int i=0;i<3;i++){ float fi=float(i); float y=d.y-.10-.20*fi+.13*sin(za*3.+fi*2.+t*6.)+(ang(za,3.,fi*5.,t*4.)-.5)*.3; ve+=ln(y,.03)*.45+ss(.0,.02,y)*ss(.42,.0,y)*.35*pow(n2w(vec2(zt*289.+fi*9.,t*9.),289.),1.4); } e+=mix(vec3(.72,.30,1.),vec3(1.,.62,.86),n1)*ve*.62; e+=stars*vec3(1.,.85,1.)*1.1; if(fr){ vec2 c2=q-vec2(.0,.05); float R=length(c2); float hole=ss(.135,.13,R); vec3 v=voro(c2*9.); e=mix(e,vec3(.004,.0,.012),hole); e+=vec3(1.,.82,1.)*ln(R-.14,.008)*1.6+vec3(.85,.45,1.)*pow(max(1.-(R-.13)/.7,0.),6.)*step(.13,R)*(.4+.9*ang(a,3.,1.,R*4.-Time*.12)); for(int i=0;i<9;i++){ float an=float(i)*.72+.3, rr=.30+.10*h11(float(i)*3.1); vec2 k=c2-vec2(cos(an+t*2.),sin(an+t*2.)*.8)*rr; float h=h11(float(i)*7.7); mat2 mm=mat2(cos(h*6.),-sin(h*6.),sin(h*6.),cos(h*6.)); k=mm*k; float sz=.016+.026*h; float b=max(abs(k.x)*1.1+k.y*.35,abs(k.y)); e=mix(e,vec3(.62,.52,.78)*(.55+.45*step(0.,k.x)),ss(sz,sz*.86,b)); } } }
 else { // cosmos
  float n=fbm3(d*1.9+vec3(3.1,t*.4,0.)); float n1=fbm3(d*4.6+n*2.8); float n3_=fbm3(d*9.+n1*2.); e=vec3(.004,.005,.016); e+=mix(vec3(.10,.20,.66),vec3(.74,.18,.70),ss(.3,.62,n))*pow(ss(.26,.74,n1*.7+n*.5),1.5)*1.05; e+=vec3(1.,.56,.30)*pow(ss(.42,.78,n1),2.)*.75*ss(.34,.62,n); e+=vec3(.25,.75,.95)*pow(ss(.40,.80,n3_*.6+n*.5),2.4)*.5; float bd=dot(d,normalize(vec3(.35,.80,-.42))); float mw=exp(-bd*bd*13.); e+=vec3(.62,.62,.92)*mw*(.10+.55*pow(n3_,2.))*.8*ss(.75,.40,n1+.1*mw); for(int i=0;i<3;i++){ vec3 g=d*(55.+60.*float(i)); vec3 id=floor(g); float h=h31(id); vec3 f=fract(g)-.5; float b=step(.965-.02*mw,h)*(ln(length(f),.15)+ln(f.x,.03)*ln(f.y,.22)*.5*step(.992,h)); e+=b*mix(vec3(.7,.82,1.),vec3(1.,.82,.66),h31(id+3.))*1.15*(.65+.35*sin(Time*(1.+h*5.)+h*70.)); }
  // a ringed world, low on one side, and a far spiral on the other
  vec3 pd=normalize(vec3(.70,.34,.62)); vec3 x=normalize(cross(vec3(0.,1.,0.),pd)), y=cross(pd,x); if(dot(d,pd)>0.){ vec2 k=vec2(dot(d,x),dot(d,y))/dot(d,pd); float R=.24; float l=length(k); vec2 rk=vec2(k.x*.94+k.y*.34,(-k.x*.34+k.y*.94)*4.6); float rr=length(rk); float ring=ss(.32,.34,rr)*ss(.55,.52,rr)*(.35+.65*n2(vec2(rr*60.,1.)))*(1.-.8*ln(rr-.55,.012)); bool front=rk.y<0.; vec3 rc=vec3(.92,.78,.60)*ring*.75; if(!front)e=mix(e,rc,ring*.85*step(R,l)+0.); if(l<R){ vec3 nn=vec3(k/R,sqrt(max(1.-l*l/(R*R),0.))); float bn=fbm2(vec2((-k.x*.34+k.y*.94)*16.,k.x*2.)+fbm2(k*14.)*.8); vec3 pc=mix(vec3(.80,.42,.26),vec3(.98,.86,.66),bn); float li=ss(-.15,.85,dot(nn,normalize(vec3(-.7,.45,.5)))); e=pc*li*.95+vec3(.35,.5,1.)*pow(1.-nn.z,3.)*.35; } if(front)e=mix(e,rc,ring*.85); e+=vec3(.4,.5,1.)*pow(max(1.-(l-R)/.3,0.),7.)*step(R,l)*.25; }
  vec3 gd=normalize(vec3(-.80,.52,-.18)); x=normalize(cross(vec3(0.,1.,0.),gd)); y=cross(gd,x); if(dot(d,gd)>0.){ vec2 k=vec2(dot(d,x),dot(d,y))/dot(d,gd); k=vec2(k.x*.9+k.y*.44,(-k.x*.44+k.y*.9)*2.1); float l=length(k), an=atan(k.y,k.x); float arm=pow(.5+.5*cos(2.*(an-log(l+.02)*2.4)+Time*.03),2.); float f=exp(-l*5.5); e+=(mix(vec3(.45,.62,1.),vec3(1.,.70,.86),arm)*arm*f*1.5+vec3(1.,.93,.80)*exp(-l*17.)*1.5)*(.55+.7*n2(k*50.)); } }
 fragColor=vec4(e*P.y,P.y); }
