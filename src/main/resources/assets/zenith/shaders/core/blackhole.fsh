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
uniform sampler2D Sampler0; uniform float Time; uniform vec4 P; uniform vec2 Screen; // P: power, tilt, seed, -
void main(){ vec2 p=uv; float r=length(p); if(r>1.)discard; float pw=P.x; float rs=.20*pw; vec3 c=col.rgb; vec2 s=gl_FragCoord.xy/Screen;
 float ed=ss(1.,.55,r); float bend=ed*rs*rs*1.7/max(r*r,.004); vec2 dir=p/max(r,1e-3); vec2 dx=vec2(dFdx(uv.x),dFdy(uv.y)); vec2 px=1./max(abs(dx),vec2(1e-5));
 vec2 off=-dir*min(bend,1.2)*vec2(px.x,px.y)/Screen*min(r+.25,1.)*.8; vec3 bg; bg.r=texture(Sampler0,clamp(s+off*1.05,0.,1.)).r; bg.g=texture(Sampler0,clamp(s+off,0.,1.)).g; bg.b=texture(Sampler0,clamp(s+off*.94,0.,1.)).b;
 float al=ss(1.,.82,r); vec3 e=bg*mix(1.,.55,ss(.9,.2,r)*pw);
 // inflowing matter
 float a=atan(p.y,p.x); float sw=ang(a+4.2*log(r+.02)/2.5+Time*.76,2.5,P.z,log(r+.02)*3.+Time*1.2); float inf=pow(max(1.-r,0.),1.6)*ss(.45,.85,sw)*ss(rs,rs*2.,r); e+=c*inf*1.1*pw;
 // tilted disc, plus the image of its far side lensed over the top
 float ti=P.y; vec2 q=vec2(p.x,p.y/ti); float dr=length(q); float da=atan(q.y,q.x); float tex=ang(da+dr*3.-Time*1.13,3.,P.z,dr*16.); float disc=ss(rs*1.35,rs*1.7,dr)*ss(rs*3.9,rs*1.9,dr)*(.35+1.2*tex); float dop=1.+.75*(-p.x/max(dr,.01));
 float hole=ss(rs*1.06,rs*.98,r); float arc=ln(r-rs*1.42,rs*.24)*(.45+.9*ang(a-Time*.65,4.,P.z,r*12.))*1.0; float ph=ln(r-rs*1.10,rs*.045)*1.9;
 vec3 hot=mix(c,vec3(1.,.93,.86),.62); e+=hot*arc*.95*(1.+.5*(-p.x/max(r,.01)))*pw; e=mix(e,vec3(0.),hole); e+=vec3(1.,.95,1.)*ph*pw; float front=step(p.y,0.); float vis=mix(1.-hole,1.,front); e+=hot*disc*dop*1.5*vis*pw+vec3(1.)*pow(disc*vis,3.)*.35*pw;
 fragColor=vec4(e*al,al); }
