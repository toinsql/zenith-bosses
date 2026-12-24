#version 150

in vec2 uv;
out vec4 fragColor;
uniform sampler2D Sampler0; uniform sampler2D Sampler1; uniform sampler2D Sampler2; uniform float Strength;
void main(){ vec3 b=texture(Sampler0,uv).rgb*.55+texture(Sampler1,uv).rgb*.60+texture(Sampler2,uv).rgb*.75; b*=.85; b=b/(1.+max(max(b.r,b.g),b.b)*.75); fragColor=vec4(b*Strength,0.); }
