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
