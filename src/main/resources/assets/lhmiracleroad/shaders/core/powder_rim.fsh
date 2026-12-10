#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform ivec4 Crop;
uniform int SearchRadius;
uniform float Reach;
uniform vec4 Tint;
out vec4 fragColor;

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy) - Crop.xy;
    if (texelFetch(Sampler0, pixel, 0).a > 0.5) discard;

    int best = SearchRadius * SearchRadius + 1;
    ivec2 seed = pixel;
    // The horizontal pass gives the nearest solid pixel on each row. Walk outwards until
    // the vertical distance alone is already farther than the best candidate.
    for (int row = 0; row <= SearchRadius && row * row < best; ++row) {
        for (int direction = 0; direction < 2; ++direction) {
            if (row == 0 && direction == 1) continue;
            int y = pixel.y + (direction == 0 ? row : -row);
            if (y < 0 || y >= Crop.w) continue;
            vec4 value = texelFetch(Sampler1, ivec2(pixel.x, y), 0);
            if (value.a < 0.5) continue;
            int dx = int(round(value.r * 255.0)) - 128;
            int distanceSquared = dx * dx + row * row;
            if (distanceSquared < best) {
                best = distanceSquared;
                seed = ivec2(pixel.x + dx, y);
            }
        }
    }
    if (best > SearchRadius * SearchRadius) discard;

    float normalized = (sqrt(float(best)) - 0.5) / Reach;
    if (normalized >= 1.0) discard;

    ivec2 size = textureSize(Sampler3, 0);
    vec2 cell = floor(vec2(seed) / max(1.0, Reach * 0.13));
    int column = int(mod(dot(cell, vec2(1.39, 1.03)), float(size.x)));
    int row = size.y - 1 - int(normalized * float(size.y));
    vec4 stroke = texelFetch(Sampler3, ivec2(column, row), 0);
    float fade = smoothstep(0.0, 0.22, normalized) * (1.0 - smoothstep(0.42, 1.0, normalized));
    float alpha = fade * mix(0.18, 0.88, stroke.r) * stroke.a * Tint.a;
    if (alpha < 0.025) discard;

    gl_FragDepth = max(0.0, texelFetch(Sampler2, seed, 0).r - 0.000002);
    fragColor = vec4(Tint.rgb * mix(0.52, 1.24, stroke.r), alpha);
}
