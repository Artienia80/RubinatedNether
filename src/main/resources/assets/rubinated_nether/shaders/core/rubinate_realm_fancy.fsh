#version 150

#define FANCY

uniform sampler2D DepthSampler;
uniform sampler2D DepthBefore;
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
uniform vec4 Altar0;
uniform vec4 Altar1;
uniform vec4 Altar2;
uniform vec4 Altar3;
uniform mat4 Runes0;
uniform mat4 Runes1;
uniform mat4 Runes2;
uniform mat4 Runes3;

in vec2 uv;
flat in float Fade[4];
flat in vec4 Spin[4];

out vec4 fragColor;

#moj_import <rubinated_core.glsl>

bool inAltar(vec3 r, vec4 a) {
    if (a.w <= 0.5) {
        return false;
    }
    float ly = r.y - a.y;
    float half_ = ly < 0.27 ? 0.395 : 0.515;
    return abs(r.x - a.x) <= half_
        && abs(r.z - a.z) <= half_
        && ly >= 0.02
        && ly <= 0.94;
}

bool inRunestone(vec3 r, vec4 a) {
    if (a.w <= 0.5) {
        return false;
    }
    float ly = r.y - a.y;
    float half_ = (ly > 0.70 && ly < 1.48) ? 0.455 : 0.515;
    return abs(r.x - a.x) <= half_
        && abs(r.z - a.z) <= half_
        && ly >= 0.02
        && ly <= 2.06;
}

bool inRunestones(vec3 r, mat4 m) {
    return inRunestone(r, m[0]) || inRunestone(r, m[1]) || inRunestone(r, m[2]) || inRunestone(r, m[3]);
}

void main() {
    float depth = texture(DepthSampler, uv).r;
    if (Pass > 0.5 && depth >= texture(DepthBefore, uv).r) {
        discard;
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
    } else {
        vec4 shell = ProjMat * vec4(normalize(viewPos) * Params.w, 1.0);
        outDepth = shell.z / shell.w * 0.5 + 0.5;
    }
    OCC = Params.x;
    FILL = Params.y;
    NO_DOTS = Broken >= 6.0;
    vec4 rayClip = InvProjMat * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
    vec3 d = normalize((InvViewMat * vec4(normalize(rayClip.xyz / rayClip.w), 0.0)).xyz);
    PIX = 2.0 * BaseTan / ScreenSize.y;

    vec3 color = rubinatedBackground(d);
    color += rubinatedLayers(d, Culled, Broken);

#ifdef FANCY
    const int RUNE_J_STEP = 2;
#else
    const int RUNE_J_STEP = 1;
#endif
    for (int grp = 1; grp < 4; grp++) {
        vec3 rotated = runeGroupRotation(grp) * d;
        uint salt = 2654435769u * uint(grp);
        for (int j = 0; j < 8; j += RUNE_J_STEP) {
            int i = grp * 8 + j;
            float s = EXTRA_START + float(i - 8) * EXTRA_STEP;
            float reach = clamp((Progress - s) / (1.0 - s), 0.0, 1.0);
            if (reach > 0.0 && float((i * 13) % 32) >= Culled) {
                float o = (exp2(EXTRA_SPAN * reach) - 1.0) / 99.0;
                color += COLORS[j] * runeValueBase(rotated, j, o, salt);
            }
        }
    }

    if (Pass > 0.5) {
        outDepth = texture(DepthBefore, uv).r;
    }
    fragColor = vec4(color, 1.0);
    gl_FragDepth = outDepth;
}
