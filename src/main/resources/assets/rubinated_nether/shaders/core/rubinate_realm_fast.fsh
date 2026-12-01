#version 150

#define FAST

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
uniform float BaseTan;
uniform float GameTime;
uniform vec2 ScreenSize;
uniform mat4 ProjMat;
uniform mat4 InvProjMat;
uniform mat4 InvViewMat;
uniform vec4 Params;

in vec2 uv;
flat in vec2 Rot[3];
flat in vec4 ScaleA[3];
flat in vec4 ScaleB[3];

out vec4 fragColor;

#moj_import <rubinated_core.glsl>

const mat3[] GROUP_ROT = mat3[](
    mat3(0.9238795, 0.0, -0.3826834, 0.0, 1.0, 0.0, 0.3826834, 0.0, 0.9238795),
    mat3(0.7071068, 0.0, -0.7071068, 0.0, 1.0, 0.0, 0.7071068, 0.0, 0.7071068),
    mat3(0.3826834, 0.0, -0.9238795, 0.0, 1.0, 0.0, 0.9238795, 0.0, 0.3826834)
);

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
    } else {
        vec4 shell = ProjMat * vec4(ray * Params.w, 1.0);
        outDepth = shell.z / shell.w * 0.5 + 0.5;
    }

    OCC = Params.x;
    FILL = Params.y;
    NO_DOTS = Broken >= 6.0;
    PIX = 2.0 * BaseTan / ScreenSize.y;
    vec3 d = normalize(mat3(InvViewMat) * ray);

    vec3 color = rubinatedBackground(d) + rubinatedLayers(d, Culled, Broken);

    for (int grp = 1; grp < 4; grp++) {
        vec3 rotated = GROUP_ROT[grp - 1] * d;
        uint salt = 2654435769u * uint(grp);
        for (int j = 0; j < 8; j += 4) {
            int i = grp * 8 + j;
            float s = EXTRA_START + float(i - 8) * EXTRA_STEP;
            float reach = clamp((Progress - s) / (1.0 - s), 0.0, 1.0);
            if (reach > 0.0 && float((i * 13) % 32) >= Culled) {
                float o = (exp2(EXTRA_SPAN * reach) - 1.0) / 99.0;
                color += COLORS[j] * runeValueFast(rotated, j, o, salt);
            }
        }
    }

    if (Pass > 0.5) {
        outDepth = before;
    }
    fragColor = vec4(color, 1.0);
    gl_FragDepth = outDepth;
}
