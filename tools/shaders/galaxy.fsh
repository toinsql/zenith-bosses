uniform float Time; uniform vec4 P; // P: brightness, swirl, -, -
void main(){ vec3 d=normalize(pos); vec3 c=col.rgb; vec2 s=vec2(atan(d.z,d.x)*3.2,d.y*4.2); float t=Time*.05; float w=fbm2(s*1.1+t); float n=fbm2(s*1.7+w*2.2+vec2(-t*1.4,t)); float m=fbm2(s*3.6-w*1.6+5.);
 vec3 e=mix(vec3(.016,.007,.05),vec3(.20,.05,.42),ss(.25,.75,n)); e=mix(e,vec3(.10,.28,.75),ss(.45,.85,m)*.65); e+=vec3(.80,.30,.85)*pow(ss(.40,1.25,n*m*2.6),2.)*.55;
 for(int i=0;i<3;i++){ float k=14.+float(i)*13.; vec2 q=s*k+float(i)*17.; vec2 id=floor(q), f=fract(q)-.5; float h=h21(id+float(i)*31.); if(h>.86){ vec2 o=(h22(id)-.5)*.6; float tw=.55+.45*sin(Time*(2.+h*5.)+h*60.); float dd=length(f-o); e+=mix(vec3(.75,.8,1.),vec3(1.,.85,.95),h22(id).x)*(ln(dd,.09)+.25*ln(dd,.25))*tw*1.5; } }
 float ed=ss(0.,.12,uv.x)*ss(1.,.88,uv.x); float bo=pow(1.-min(uv.y,1.),4.); e+=c*(1.-ed)*.7+c*ss(.75,1.,uv.y)*.55*(.6+.4*sin(Time*3.+uv.x*9.)); fragColor=vec4(e*P.x*col.a,col.a); }
