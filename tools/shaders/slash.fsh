uniform float Time; uniform vec4 P; // P: progress 0..1, void amount, seed, thickness
void main(){ float t=uv.x, y=uv.y; vec3 c=col.rgb; float age=P.x;
 float n=fbm2(vec2(t*5.+P.z,y*2.4-Time*1.4)); float n1=n2(vec2(t*26.+P.z*7.,y*7.));
 float head=ss(0.,.55,t); float er=ss(age*1.25-.12,age*1.25+.22,n*.6+t*.45+.12*y);
 float edge=ln(y-.93,.055); float edge2=ln(y-.80,.10); float body=ss(.12,.92,y)*ss(1.,.955,y);
 float lines=pow(n2(vec2(t*3.+P.z,y*34.)),3.)*body;
 float m=head*er; vec3 r=c*body*(.30+.7*n)+c*edge2*.9+vec3(1.)*edge*1.5+mix(c,vec3(1.),.5)*lines*1.1;
 float occ=edge*.9+body*.18;
 if(P.y>.01){ float v=ss(.2,.5,y+(n1-.5)*.12)*ss(.93,.82,y); r=mix(r,c*.10*n+step(.985,h21(floor(vec2(t*150.,y*34.))))*vec3(.9,.8,1.),v*P.y); occ=max(occ,v*P.y*.96); r+=c*ln(y-.24-(n1-.5)*.12,.05)*1.2; }
 float a=col.a*m; fragColor=vec4(r*a,clamp(occ,0.,1.)*a); }
