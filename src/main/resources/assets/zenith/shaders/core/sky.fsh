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
uniform float Time; uniform vec4 P; uniform vec3 Dir; // P: mode, fade, flash, -
void main(){ vec3 d=normalize(pos); int m=int(P.x+.5); vec3 e=vec3(0.); float hz=pow(1.-clamp(abs(d.y),0.,1.),4.); float t=Time*.02; vec2 s=d.xz/(abs(d.y)+.34); vec3 rgt=normalize(cross(vec3(0.,1.,0.),Dir)); vec3 up=cross(Dir,rgt); vec2 q=vec2(dot(d,rgt),dot(d,up))/max(dot(d,Dir),.0001); bool fr=dot(d,Dir)>0.; float r=length(q), a=atan(q.y,q.x);
 float stars=0.; for(int i=0;i<2;i++){ vec3 g=d*(70.+45.*float(i)); vec3 id=floor(g); float h=h31(id); vec3 f=fract(g)-.5; stars+=step(.975,h)*ln(length(f),.17)*(.5+.5*sin(Time*(1.+h*4.)+h*90.)); }
 if(m==0){ float n=fbm3(d*2.6+vec3(t,0.,-t)); float n1=fbm3(d*5.2+n*2.2-vec3(0.,t,0.)); float b=ss(.36,.78,n*.65+n1*.5); e=mix(vec3(.010,.006,.030),vec3(.15,.035,.31),b); e+=vec3(.10,.22,.62)*pow(ss(.45,.85,n1),2.)*.55+vec3(.85,.25,.65)*pow(ss(.55,.9,n),2.)*.35; e+=stars*vec3(.9,.88,1.)*1.2; e+=vec3(.42,.16,.66)*hz*.55;
   if(fr){ float R=.25; float x=r/R; float ry=ang(a,3.,2.,r*3.-Time*.1); float ry2=angn(a,14.,r*5.-Time*.2); float fa=max(1.-(r-R)/1.25,0.); float co=pow(fa,5.)*(.35+1.7*ry*ry+.25*ry2); e+=step(1.,x)*(mix(vec3(.62,.40,1.),vec3(1.),pow(fa,9.))*co*1.35); if(x<1.)e=vec3(.002,0.,.008); e+=vec3(1.,.97,1.)*ln(x-1.008,.02)*1.9; e+=vec3(1.)*ln(a-.8,.14)*ln(x-1.,.06)*3.2; } }
 else if(m==1){ float n=fbm3(d*3.1+vec3(-t*2.,t,0.)); float n1=fbm3(vec3(s*2.1,t*3.)+n*1.6); e=mix(vec3(.24,.055,.035),vec3(.98,.46,.12),ss(.25,.8,n1*.8+hz*.5)); e=mix(e,vec3(.09,.02,.05),ss(.0,.9,d.y)*.62); e+=vec3(1.,.62,.24)*hz*.32; e*=.82; 
   if(fr){ float ry=ang(a,5.,0.,r*2.-Time*.3); float fa=max(1.-r/2.,0.); e+=vec3(1.,.80,.42)*pow(fa,5.)*(.5+1.5*ry); float k=step(abs(fract(a/TAU*24.+Time*.01)-.5),.16)*step(.46,r)*step(r,.62); e+=vec3(1.,.80,.40)*(ln(r-.42,.012)+ln(r-.66,.010)+k*.35)*1.3; float gap=ss(.0,.2,abs(a-2.3)-.25); e+=vec3(1.,.96,.82)*ss(.24,.20,r)*1.4*gap+vec3(1.,.9,.6)*pow(fa,16.)*1.2; } }
 else if(m==2){ float cl=fbm2(s*1.5+vec2(t*3.,t)); float cl2=fbm2(s*3.4-vec2(t*4.,0.)+cl*1.8); float k=ss(.34,.78,cl*.6+cl2*.5); e=mix(vec3(.045,.10,.13),vec3(.36,.47,.48),k); e*=.75+.25*d.y; e+=vec3(.35,.62,.60)*hz*.5; float y=max(d.y,0.); float au=0.; for(int i=0;i<3;i++){ float fi=float(i); float w=fbm2(vec2(s.x*1.1+fi*4.+t*5.,s.y*.6+fi)); au+=ln(s.y*.7+fi*.75-1.+w*1.7,.12)*pow(n2(vec2(s.x*11.+w*9.,fi+Time*.12)),.7); } e+=mix(vec3(.10,.95,.72),vec3(.30,.45,1.),y)*au*.85*ss(.06,.4,d.y); e+=stars*.6*(1.-k);
   float li=step(.993,h11(floor(Time*7.)))*k; e+=vec3(.6,.95,.95)*li*.7; }
 else { e=vec3(.004,.002,.004)+stars*.35+vec3(.9,.35,.08)*hz*.18; }
 e+=P.z*vec3(1.); fragColor=vec4(e*P.y,P.y); }
