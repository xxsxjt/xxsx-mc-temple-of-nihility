#version 330

#moj_import <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(std140) uniform DistortionConfig {
    float LensStrength;
    float ShearPixels;
    float Desaturate;
    float CollapseFactor;
};

in vec2 texCoord;

out vec4 fragColor;

float bandHash(float bandId, float phase) {
    return fract(sin(bandId * 127.1 + phase * 311.7) * 43758.5453123);
}

void main() {
    vec2 safeScreen = max(ScreenSize, vec2(1.0));
    vec2 oneTexel = 1.0 / safeScreen;

    float lens = clamp(LensStrength, 0.0, 1.5);
    float collapse = clamp(CollapseFactor, 0.0, 1.0);

    vec2 centered = texCoord - vec2(0.5);
    float dist = length(centered);
    float edgeMask = smoothstep(0.18, 0.72, dist);
    vec2 radialDir = centered / max(dist, 0.0001);

    // Peripheral radial lensing scaled by distance from screen center.
    float radialShift = edgeMask * edgeMask * lens * (0.032 + 0.024 * collapse);
    vec2 uv = texCoord - radialDir * radialShift;

    // Achromatic 2-4px horizontal spatial-shear bands (no RGB split / no neon tint).
    float bandHeight = mix(18.0, 10.0, collapse);
    float bandId = floor((texCoord.y * safeScreen.y) / bandHeight);
    float phase = floor(GameTime * 48.0);
    float h = bandHash(bandId, phase);
    float threshold = mix(0.76, 0.42, collapse);
    float bandActive = step(threshold, h);
    float shearDir = (fract(h * 19.37) > 0.5) ? 1.0 : -1.0;
    float shearPx = bandActive * shearDir * ShearPixels * mix(0.25, 1.0, edgeMask);
    uv.x += shearPx * oneTexel.x;

    uv = clamp(uv, vec2(0.001), vec2(0.999));

    vec3 color = texture(InSampler, uv).rgb;

    // Strictly achromatic desaturation toward Rec.709 luminance.
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    float desatAmount = clamp(Desaturate * mix(0.55, 1.0, edgeMask) + collapse * 0.20 * edgeMask, 0.0, 0.96);
    color = mix(color, vec3(luma), desatAmount);

    // Subtle bleached-ash seam highlight on active peripheral shear bands (strictly grayscale).
    float seamMix = bandActive * edgeMask * 0.16 * clamp(lens, 0.0, 1.0);
    color = mix(color, vec3(min(1.0, luma * 1.08 + 0.03)), seamMix);

    // Peripheral vignette darkening toward edges.
    float vignette = clamp(1.0 - edgeMask * (0.20 * clamp(lens, 0.0, 1.0) + 0.34 * collapse), 0.25, 1.0);
    color = clamp(color * vignette, 0.0, 1.0);

    fragColor = vec4(color, 1.0);
}
