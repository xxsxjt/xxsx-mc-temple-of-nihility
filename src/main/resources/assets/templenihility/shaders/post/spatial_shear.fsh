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

void main() {
    vec2 safeScreen = max(ScreenSize, vec2(1.0));
    vec2 oneTexel = 1.0 / safeScreen;

    float lens = clamp(LensStrength, 0.0, 0.65);
    float shear = clamp(ShearPixels, 0.0, 2.2);
    float collapse = clamp(CollapseFactor, 0.0, 1.0);

    // Normalized radial distance from screen center (0.0 at center, 1.0 at edge midpoint).
    // Center protection zone smoothstep(0.32, 0.92, dist) guarantees zero displacement,
    // zero desaturation, and zero vignette darkening around the crosshair.
    vec2 centered = texCoord - vec2(0.5);
    float dist = length(centered * 2.0);
    float edgeMask = smoothstep(0.32, 0.92, dist);
    float edgeMaskSq = edgeMask * edgeMask;

    vec2 radialDir = centered / max(length(centered), 0.0001);
    vec2 tangentDir = vec2(-radialDir.y, radialDir.x);

    // Smooth, continuous low-frequency domain warp (continuous GameTime * 1.2..2.2, never quantized).
    float angle = atan(centered.y, centered.x);
    float tPrimary = GameTime * 1.55;
    float tSecondary = GameTime * 2.05;
    float radialWave = 0.55 * sin(angle * 2.0 + dist * 4.2 - tPrimary)
                     + 0.45 * cos(centered.x * 4.8 - centered.y * 4.1 + GameTime * 1.25);
    float tangentWave = 0.60 * sin(angle * 3.0 - dist * 5.0 + tSecondary)
                      + 0.40 * cos(dist * 5.6 - tPrimary * 1.15);

    // Primarily radial optical pull layered with ultra-low-amplitude continuous tangential ripple.
    // Anchors: mild ~0.5 px, intense ~1.1 px, collapse ~1.8 px max edge displacement.
    float radialPx = edgeMaskSq * (shear * 0.84 + lens * 0.44) * (0.88 + 0.12 * radialWave);
    float tangentPx = edgeMask * shear * 0.16 * tangentWave;
    vec2 uvOffset = (-radialDir * radialPx + tangentDir * tangentPx) * oneTexel;

    vec2 uv = clamp(texCoord + uvOffset, vec2(0.001), vec2(0.999));
    vec3 color = texture(InSampler, uv).rgb;

    // Strictly achromatic Rec.709 edge-only desaturation (caps: 0.18 / 0.38 / 0.62).
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    float desatAmount = clamp(Desaturate, 0.0, 0.62) * edgeMask;
    color = mix(color, vec3(luma), desatAmount);

    // Subtle continuous grayscale rim micro-highlight (strictly <= 0.04, no hard seams).
    float rimHighlight = clamp(edgeMaskSq * (0.5 + 0.5 * radialWave) * lens * 0.09, 0.0, 0.04);
    color = mix(color, vec3(min(1.0, luma + 0.08)), rimHighlight);

    // Restrained peripheral vignette darkening (caps: 0.08 / 0.16 / 0.26; never crushes edges to black).
    float vignetteDarken = clamp(lens * 0.60 + collapse * 0.008, 0.0, 0.26) * edgeMaskSq;
    float vignette = 1.0 - vignetteDarken;
    color = clamp(color * vignette, 0.0, 1.0);

    fragColor = vec4(color, 1.0);
}
