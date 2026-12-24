uniform float Time; uniform vec4 P; // P: length, power, void core, seed
void main(){ float y=uv.y, L=P.x, x=uv.x*L; float ay=abs(y); vec3 c=col.rgb; float pw=P.y;
 float cap=ss(0.,1.2,x)*ss(0.,2.5,L-x)*.999+.001;
 float n=fbm2(vec2(x*.45-Time*9.,y*2.2+P.w)); float n1=n2(vec2(x*1.3-Time*22.,y*5.+P.w*3.));
 float w=.46+.16*n; float body=ss(w+.18,w-.12,ay+(n1-.5)*.16);
 float core=ss(.30,.12,ay+(n1-.5)*.07);
 float halo=pow(max(1.-ay,0.),2.4);
 float st=0.; for(int i=0;i<3;i++){ float q=sin(x*(.55+.2*float(i))-Time*(11.+3.*float(i))+float(i)*2.1)*.62; st+=ln(y-q,.045)*(.6+.4*cos(x*.55-Time*11.+float(i))); }
 float pulse=.82+.18*sin(x*.9-Time*26.);
 vec3 r=c*halo*.75+c*body*1.15*pulse+mix(c,vec3(1.),.55)*st*.9; r=mix(r,vec3(1.,.99,.97)*1.35,core);
 float occ=max(core,body*.75);
 if(P.z>.5){ float k=ss(.34,.2,ay+(n1-.5)*.1); r=mix(r,vec3(.012,.0,.03),k); r+=mix(c,vec3(1.),.6)*ln(ay-.3-(n1-.5)*.1,.045)*1.4; occ=max(occ,k);} 
 float a=col.a*cap*pw; fragColor=vec4(r*a,occ*a); }
