uniform float Time;
void main(){ float k=floor(uv.x/2.); vec2 p=vec2(uv.x-k*2.,uv.y)*2.-1.; float r=length(p); vec3 c=col.rgb; float a=col.a;
 if(k<.5){ float g=pow(max(1.-r,0.),2.2); float core=pow(max(1.-r*2.4,0.),2.); fragColor=vec4((c*g*1.3+core)*a,0.); }            // glow
 else if(k<1.5){ float m=max(abs(p.x),abs(p.y)); if(m>.92)discard; float e=step(.62,m); vec3 q=mix(c*.35,min(c*1.15+.22,vec3(1.)),e); fragColor=vec4(q*a,a*mix(.3,.8,e)); } // pixel shard
 else if(k<2.5){ float s=max(1.-abs(p.x),0.),t=max(1.-abs(p.y)*1.6,0.); float f=pow(s,3.)*pow(t,.5)+pow(t,14.)*pow(s,.6); fragColor=vec4((c*f*1.6+pow(f,3.))*a,0.); } // streak
 else if(k<3.5){ float n=fbm2(p*1.7+vec2(col.r*9.+a*2.,-Time*.35)); float f=ss(1.,.15,r+n*.75-.2); f*=a; fragColor=vec4(c*f*(.55+.6*n),f*.85); }       // smoke
 else if(k<4.5){ float x=ln(p.x,.05)*pow(max(1.-abs(p.y),0.),2.)+ln(p.y,.05)*pow(max(1.-abs(p.x),0.),2.); float f=x+pow(max(1.-r,0.),5.); fragColor=vec4((c*f*1.5+f*f*.7)*a,0.); } // star
 else if(k>5.5){ float m=max(abs(p.x),abs(p.y)); if(m>.9)discard; vec2 g=floor((p+1.)*4.); float n=h11(dot(g,vec2(7.3,31.7))+floor(col.g*37.)); vec3 q=c*(.62+.55*n)*(1.-.35*step(.65,m)); fragColor=vec4(q*a,a); } // stone
 else { float n=n2(p*3.+Time*vec2(.2,-2.4)); float f=ss(.95,.1,length(p*vec2(1.25,1.))+n*.7-.15); vec3 q=mix(c,vec3(1.,.95,.8),ss(.45,1.,f)); fragColor=vec4(q*f*a*1.3,f*a*.25);} } // flame
