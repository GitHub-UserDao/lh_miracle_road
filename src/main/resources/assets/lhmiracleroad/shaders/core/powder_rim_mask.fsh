#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform ivec4 Crop;
uniform int UseSceneDepth;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    if (any(greaterThanEqual(pixel, Crop.zw))) discard;
    if (texture(Sampler0, texCoord).a < 0.1) discard;
    if (UseSceneDepth != 0 && gl_FragCoord.z > texelFetch(Sampler1, pixel + Crop.xy, 0).r + 0.000002) discard;
    fragColor = vec4(1.0);
}
