#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 ColorModulator;
uniform float OutlinePhase;
uniform float OutlineStrength;
uniform float SurfaceTint;

out vec4 vertexColor;
out vec2 texCoord0;
out vec2 itemPosition;

void main() {
    itemPosition = vec2(UV1) / 4096.0;
    vec3 position = Position;
    if (SurfaceTint < 0.0 && OutlineStrength > 0.0) {
        float angle = (OutlinePhase - dot(itemPosition, vec2(0.27, 0.33))) * 6.2831853;
        float wave = 0.72 * sin(angle) + 0.28 * sin(angle * 2.0 + itemPosition.x * 4.0);
        float change = max(-0.85, (0.45 + 1.60 * wave) * clamp(OutlineStrength, 0.0, 1.0));
        position.xy += (vec2(UV2) / 4096.0) * change;
    }
    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);
    vertexColor = Color * ColorModulator;
    texCoord0 = UV0;
}
