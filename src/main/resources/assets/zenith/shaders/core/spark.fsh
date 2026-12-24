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
uniform float Time;
void main(){ float k=floor(uv.x/2.); vec2 p=vec2(uv.x-k*2.,uv.y)*2.-1.; float r=length(p); vec3 c=col.rgb; float a=col.a;
 if(k<.5){ float g=pow(max(1.-r,0.),2.2); float core=pow(max(1.-r*2.4,0.),2.); fragColor=vec4((c*g*1.3+core)*a,0.); }            // glow
 else if(k<1.5){ float m=max(abs(p.x),abs(p.y)); if(m>.92)discard; float e=step(.62,m); vec3 q=mix(c*.35,min(c*1.15+.22,vec3(1.)),e); fragColor=vec4(q*a,a*mix(.3,.8,e)); } // pixel shard
 else if(k<2.5){ float s=max(1.-abs(p.x),0.),t=max(1.-abs(p.y)*1.6,0.); float f=pow(s,3.)*pow(t,.5)+pow(t,14.)*pow(s,.6); fragColor=vec4((c*f*1.6+pow(f,3.))*a,0.); } // streak
 else if(k<3.5){ float n=fbm2(p*1.7+vec2(col.r*9.+a*2.,-Time*.35)); float f=ss(1.,.15,r+n*.75-.2); f*=a; fragColor=vec4(c*f*(.55+.6*n),f*.85); }       // smoke
 else if(k<4.5){ float x=ln(p.x,.05)*pow(max(1.-abs(p.y),0.),2.)+ln(p.y,.05)*pow(max(1.-abs(p.x),0.),2.); float f=x+pow(max(1.-r,0.),5.); fragColor=vec4((c*f*1.5+f*f*.7)*a,0.); } // star
 else if(k>5.5){ float m=max(abs(p.x),abs(p.y)); if(m>.9)discard; vec2 g=floor((p+1.)*4.); float n=h11(dot(g,vec2(7.3,31.7))+floor(col.g*37.)); vec3 q=c*(.62+.55*n)*(1.-.35*step(.65,m)); fragColor=vec4(q*a,a); } // stone
 else { float n=n2(p*3.+Time*vec2(.2,-2.4)); float f=ss(.95,.1,length(p*vec2(1.25,1.))+n*.7-.15); vec3 q=mix(c,vec3(1.,.95,.8),ss(.45,1.,f)); fragColor=vec4(q*f*a*1.3,f*a*.25);} } // flame
