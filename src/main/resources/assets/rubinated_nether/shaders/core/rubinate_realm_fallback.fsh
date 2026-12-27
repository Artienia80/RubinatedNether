#version 150

#define FAST
#define FALLBACK

uniform sampler2D DepthSampler;
uniform sampler2D DepthBefore;
uniform sampler2D ColorSampler;
uniform sampler2D DepthTerrain;
uniform sampler2D DepthLate;
uniform float Post;
uniform float Pass;
uniform float Progress;
uniform float Culled;
uniform float Broken;
uniform vec4 Reveal;
uniform float NullDepth;
uniform float NullFieldOn;
uniform sampler2D NullField;
uniform sampler2D LeyField;
uniform vec3 NullCamera;
uniform vec3 LeyCamera;
uniform float BaseTan;
uniform vec4 Guide;
uniform float GuidePhase;
uniform float GameTime;
uniform vec2 ScreenSize;
uniform mat4 ProjMat;
uniform mat4 InvProjMat;
uniform mat4 InvViewMat;
uniform vec4 Params;

in vec2 uv;
in vec2 leyLevel;
in float nullRay;
flat in vec2 Rot[3];
flat in vec4 ScaleA[3];
flat in vec4 ScaleB[3];

out vec4 fragColor;

#define GUIDED
#moj_import <rubinated_nether:rubinated_core.glsl>
#moj_import <rubinated_nether:realm_expanse.glsl>
#moj_import <rubinated_nether:realm_null.glsl>
#moj_import <rubinated_nether:realm_leyline.glsl>

void extraRune(inout vec3 color, vec3 rotated, uint salt, int grp, int j) {
    int i = grp * 8 + j;
    float s = EXTRA_START + float(i - 8) * EXTRA_STEP;
    float reach = clamp((Progress - s) / (1.0 - s), 0.0, 1.0);
    if (reach > 0.0 && float((i * 13) % 32) >= Culled) {
        float o = (exp2(EXTRA_SPAN * reach) - 1.0) / 99.0;
        color += COLORS[j] * runeValueFast(rotated, j, o, salt);
    }
}

void main() {
    float depth = texture(DepthSampler, uv).r;
    if (Post > 0.5) {
        float terrain = texture(DepthTerrain, uv).r;
        float early = texture(DepthBefore, uv).r;
        float late = texture(DepthLate, uv).r;
        if (early < terrain - 0.000001 || depth < late - 0.000001) {
            discard;
        }
    }
    float before = 1.0;
    if (Pass > 0.5) {
        before = texture(DepthBefore, uv).r;
        if (depth >= before) {
            discard;
        }
        if (Pass > 1.5) {
            fragColor = vec4(texelFetch(ColorSampler, ivec2(gl_FragCoord.xy), 0).rgb, 1.0);
            gl_FragDepth = before;
            return;
        }
    }
    vec2 ndc = uv * 2.0 - 1.0;
    vec4 rc = InvProjMat * vec4(ndc, 1.0, 1.0);
    vec3 ray = normalize(rc.xyz / rc.w);

    float dist = 1.0e9;
    if (depth < 1.0) {
        vec4 vp = InvProjMat * vec4(ndc, depth * 2.0 - 1.0, 1.0);
        dist = length(vp.xyz / vp.w);
    }
    float outDepth = depth;
    if (dist <= Params.w) {
        if (dist > Params.z) {
            discard;
        }
        outDepth = 1.0;
    } else {
        vec4 shell = ProjMat * vec4(ray * Params.w, 1.0);
        outDepth = shell.z / shell.w * 0.5 + 0.5;
    }

    OCC = Params.x;
    FILL = Params.y;
    NO_DOTS = Broken >= 6.0;
    PIX = 2.0 * BaseTan / ScreenSize.y;
    vec3 d = normalize(mat3(InvViewMat) * ray);
    SCREEN_UP = normalize((InvViewMat * vec4(0.0, 1.0, 0.0, 0.0)).xyz);
    setNullDepth(max(nullRay, max(nullSelf(NullDepth), nullWells(d))));
    LEY_FRONT = leyLevel.x;
    LEY_BEHIND = leyLevel.y;
    setReveal(Reveal);

    vec3 color = rubinatedBackground(d);
    GT = Guide.xyz;
    color += rubinatedLayers(d, Culled, Broken);
    color += guideGlow(d) * Reveal.w;

    for (int grp = 1; grp < 2; grp++) {
        vec3 rotated = GROUP_ROT[grp] * d;
        GT = GROUP_ROT[grp] * Guide.xyz;
        uint salt = 2654435769u * uint(grp);
        extraRune(color, rotated, salt, grp, 0);
#ifndef FALLBACK
        extraRune(color, rotated, salt, grp, 4);
#endif
    }

    if (Pass > 0.5) {
        outDepth = before;
    }
    color = leylineThings(color);
    color *= nullVoidK();
    color = leylineGlow(color);
    color += nullThings(d, Broken);
    if (Broken >= 8.0) {
        color = vec3(0.0);
    }
    fragColor = vec4(color + leyStreaks(d), 1.0);
    if (Post > 0.5) {
        outDepth = 1.0;
    }
    gl_FragDepth = outDepth;
}
