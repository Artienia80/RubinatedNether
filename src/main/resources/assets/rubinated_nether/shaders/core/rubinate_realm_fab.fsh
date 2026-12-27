#version 150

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
uniform float ExtraLite;
uniform sampler2D CellData;
uniform float CellOn;
uniform float CellRows;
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
flat in float Fade[4];
flat in vec4 Spin[4];
flat in vec4 ScaleA[3];
flat in vec4 ScaleB[3];
flat in vec4 ExtraO[6];

out vec4 fragColor;

#define CELL_CACHE
#define GUIDED
#moj_import <rubinated_nether:rubinated_core.glsl>
#moj_import <rubinated_nether:realm_expanse.glsl>
#moj_import <rubinated_nether:realm_null.glsl>
#moj_import <rubinated_nether:realm_leyline.glsl>

void extraRune(inout vec3 color, vec3 rotated, uint salt, int grp, int j) {
    int i = grp * 8 + j;
    CELL_GRP = grp;
    int n = i - 8;
    float o = ExtraO[n / 4][n % 4];
    if (o > 0.0 && float((i * 13) % 32) >= Culled) {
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
    bool sky = depth >= 1.0;
    vec4 clip = vec4(uv * 2.0 - 1.0, sky ? 1.0 : depth * 2.0 - 1.0, 1.0);
    vec4 vp = InvProjMat * clip;
    vec3 viewPos = vp.xyz / vp.w;
    float dist = sky ? 1.0e9 : length(viewPos);
    float outDepth = depth;
    if (dist <= Params.w) {
        if (dist > Params.z) {
            discard;
        }
        outDepth = 1.0;
    } else {
        vec4 shell = ProjMat * vec4(normalize(viewPos) * Params.w, 1.0);
        outDepth = shell.z / shell.w * 0.5 + 0.5;
    }
    OCC = Params.x;
    FILL = Params.y;
    NO_DOTS = Broken >= 6.0;
    vec4 rayClip = InvProjMat * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
    vec3 d = normalize((InvViewMat * vec4(normalize(rayClip.xyz / rayClip.w), 0.0)).xyz);
    SCREEN_UP = normalize((InvViewMat * vec4(0.0, 1.0, 0.0, 0.0)).xyz);
    setNullDepth(max(nullRay, max(nullSelf(NullDepth), nullWells(d))));
    LEY_FRONT = leyLevel.x;
    LEY_BEHIND = leyLevel.y;
    setReveal(Reveal);
    PIX = 2.0 * BaseTan / ScreenSize.y;

    vec3 color = rubinatedBackground(d);
    GT = Guide.xyz;
    color += rubinatedLayers(d, Culled, Broken);
    color += guideGlow(d) * Reveal.w;

    {
        vec3 rotated = GROUP_ROT[1] * d;
        GT = GROUP_ROT[1] * Guide.xyz;
        uint salt = 2654435769u;
        extraRune(color, rotated, salt, 1, 0);
        extraRune(color, rotated, salt, 1, 1);
        extraRune(color, rotated, salt, 1, 2);
        extraRune(color, rotated, salt, 1, 3);
        extraRune(color, rotated, salt, 1, 4);
        extraRune(color, rotated, salt, 1, 5);
        extraRune(color, rotated, salt, 1, 6);
        extraRune(color, rotated, salt, 1, 7);
    }
    {
        vec3 rotated = GROUP_ROT[2] * d;
        GT = GROUP_ROT[2] * Guide.xyz;
        uint salt = 1013904242u;
        extraRune(color, rotated, salt, 2, 0);
        extraRune(color, rotated, salt, 2, 1);
        extraRune(color, rotated, salt, 2, 2);
        extraRune(color, rotated, salt, 2, 3);
        extraRune(color, rotated, salt, 2, 4);
        extraRune(color, rotated, salt, 2, 5);
        extraRune(color, rotated, salt, 2, 6);
        extraRune(color, rotated, salt, 2, 7);
    }
    {
        vec3 rotated = GROUP_ROT[3] * d;
        GT = GROUP_ROT[3] * Guide.xyz;
        uint salt = 3668340011u;
        extraRune(color, rotated, salt, 3, 0);
        extraRune(color, rotated, salt, 3, 1);
        extraRune(color, rotated, salt, 3, 2);
        extraRune(color, rotated, salt, 3, 3);
        extraRune(color, rotated, salt, 3, 4);
        extraRune(color, rotated, salt, 3, 5);
        extraRune(color, rotated, salt, 3, 6);
        extraRune(color, rotated, salt, 3, 7);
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
