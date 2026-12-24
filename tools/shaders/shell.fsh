uniform float Time; uniform vec4 P; uniform vec3 Center; // P: mode, progress, seed, radius
void main(){ vec3 n=normalize(pos-Center), v=normalize(pos); float f=abs(dot(n,v)); float rim=pow(1.-f,2.4); vec3 c=col.rgb; int m=int(P.x+.5); vec3 e; float o;
 if(m==0){ vec3 q=n*7.; float hx=0.; { vec3 vo=vorow(vec2(atan(n.z,n.x)/TAU*56.,n.y*13.),56.); hx=ln(vo.y-vo.x,.06); } float w=pow(.5+.5*sin(n.y*24.-Time*2.4),10.); float g=ss(.9,.0,abs(n.y)); e=c*(rim*.75+hx*.40*(.25+rim)+w*.16)+vec3(1.)*pow(rim,5.)*.5; o=rim*.12; e*=.45+.55*g; }
 else if(m==1){ float k=fbm3(n*4.2+vec3(0.,-Time*1.1,P.z)); float k2=fbm3(n*11.-vec3(Time*.8)); float fi=ss(.32,.72,k*.7+k2*.45); e=mix(c*.6,vec3(1.,.95,.86),pow(fi,3.))*(.06+.74*fi*fi)+vec3(1.,.97,.9)*pow(rim,3.)*.9+c*rim*.7; o=.08+.34*fi; float d=1.-P.y; d*=mix(.88,.30,step(0.,dot(n,v))*step(length(Center),P.w)); e*=d; o*=d; }
 else { float k=fbm3(n*3.4+vec3(Time*.25,P.z,-Time*.4)); vec3 vo=vorow(vec2(atan(n.z,n.x)/TAU*19.,n.y*5.+k*2.),19.); float cr=ln(vo.y-vo.x,.05); e=vec3(.015,.004,.04)+c*(cr*1.2+pow(rim,2.)*1.1)+vec3(1.)*pow(rim,6.)*.7; o=.96; }
 fragColor=vec4(e*col.a,clamp(o,0.,1.)*col.a); }
