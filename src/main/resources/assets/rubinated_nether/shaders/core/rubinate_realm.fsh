#version 150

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
flat in vec4 Fade[4];
flat in vec4 Spin[8];

out vec4 fragColor;

const vec3 BASE = vec3(0.1400, 0.0200, 0.0400);

const vec3[] COLORS = vec3[](
    vec3(0.9500, 0.1000, 0.1400),
    vec3(1.0000, 0.1800, 0.1200),
    vec3(0.8500, 0.0800, 0.1800),
    vec3(0.6500, 0.0500, 0.1000),
    vec3(1.0000, 0.2500, 0.1500),
    vec3(0.9000, 0.1200, 0.2200),
    vec3(0.7500, 0.0700, 0.2000),
    vec3(1.0000, 0.1400, 0.1800)
);

const float[] SCALE = float[](2.0, 2.0, 2.0, 2.0, 3.0, 3.0, 3.0, 4.0);
const float[] LENS = float[](200.0, 250.0, 300.0, 400.0, 500.0, 600.0);
const uvec2[] GLYPHS = uvec2[](
    uvec2(32256u, 8257536u),
    uvec2(2017476608u, 8273984u),
    uvec2(2118271488u, 8274498u),
    uvec2(503448064u, 8258050u),
    uvec2(2017492480u, 8273984u),
    uvec2(2118286848u, 8274498u),
    uvec2(503479808u, 8258050u),
    uvec2(2017492480u, 4210752u),
    uvec2(2118286848u, 4342338u),
    uvec2(503479808u, 131586u),
    uvec2(1111653888u, 1582116u),
    uvec2(1077952512u, 8273984u),
    uvec2(1111638528u, 8274498u),
    uvec2(33686016u, 8258050u),
    uvec2(1112305664u, 7359554u),
    uvec2(1077968384u, 8273984u),
    uvec2(1111653888u, 8274498u),
    uvec2(33717760u, 8258050u),
    uvec2(1111638528u, 1582116u),
    uvec2(1077968384u, 4210752u),
    uvec2(1111653888u, 4342338u),
    uvec2(33717760u, 131586u),
    uvec2(1077967872u, 1077952576u),
    uvec2(1111653888u, 33702466u),
    uvec2(606345216u, 8274498u),
    uvec2(33701376u, 33686018u),
    uvec2(404782592u, 943750660u),
    uvec2(1111653888u, 943750722u),
    uvec2(204488704u, 943750658u),
    uvec2(1077952576u, 8142912u),
    uvec2(1110576640u, 930370u),
    uvec2(1111622146u, 8274498u),
    uvec2(33686018u, 4063746u),
    uvec2(34369536u, 7343106u),
    uvec2(606345216u, 4342338u),
    uvec2(1076891136u, 929856u)
);

const float PI = 3.14159265359;
const float TAU = 6.28318530718;
float OCC;
float FILL;
bool NO_DOTS;

float PIX;

uint pcg(uint v) {
    uint s = v * 747796405u + 2891336453u;
    uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u;
    return (w >> 22u) ^ w;
}

uint hash4(ivec3 c, uint l) {
    return pcg(uint(c.x) + pcg(uint(c.y) + pcg(uint(c.z) + pcg(l))));
}

const uint[] PRZ = uint[](817759070u, 3911864714u, 2047839475u, 3540083553u, 3637793521u, 2614696773u, 1220186068u, 2158420637u);
const uint[] PD = uint[](925481064u, 1545893443u, 2958027837u, 2121767226u, 2516632699u, 4065510590u, 3555477399u, 643054526u);
const uint BG = 4137349425u;
const uint K0 = 817759070u;

float fatan2(float y, float x) {
    float ax = abs(x);
    float ay = abs(y);
    float a = min(ax, ay) / max(max(ax, ay), 1e-30);
    float s = a * a;
    float r = a * (0.9998660 + s * (-0.3302995 + s * (0.1801410 + s * (-0.0851330 + s * 0.0208351))));
    r = ay > ax ? 1.5707963 - r : r;
    r = x < 0.0 ? PI - r : r;
    return y < 0.0 ? -r : r;
}

float rnd(uint h) {
    return float(h & 16777215u) / 16777216.0;
}

const uvec4[] HALO = uvec4[](
    uvec4(2682779648u, 3758096511u, 33456031u, 0u),
    uvec4(470220800u, 3890346110u, 33456031u, 0u),
    uvec4(2632398848u, 3891920511u, 33456031u, 0u),
    uvec4(2162178048u, 3791158815u, 33456031u, 0u),
    uvec4(2682779648u, 3890346111u, 33456031u, 0u),
    uvec4(2682779648u, 3891920511u, 33456031u, 0u),
    uvec4(2682779648u, 3791158911u, 33456031u, 0u),
    uvec4(2682779648u, 132249727u, 29388828u, 0u),
    uvec4(2682779648u, 3891920511u, 30307228u, 0u),
    uvec4(2682779648u, 3791158911u, 918400u, 0u),
    uvec4(2682779648u, 3355049599u, 7880463u, 0u),
    uvec4(470220800u, 3875651696u, 33456031u, 0u),
    uvec4(2632398848u, 3879325299u, 33456031u, 0u),
    uvec4(2162178048u, 3761769987u, 33456031u, 0u),
    uvec4(2680668160u, 3891920511u, 32538399u, 0u),
    uvec4(2682779648u, 3875651711u, 33456031u, 0u),
    uvec4(2682779648u, 3879325311u, 33456031u, 0u),
    uvec4(2682779648u, 3761770111u, 33456031u, 0u),
    uvec4(2632398848u, 3355049587u, 7880463u, 0u),
    uvec4(2682779648u, 117555327u, 29388828u, 0u),
    uvec4(2682779648u, 3879325311u, 30307228u, 0u),
    uvec4(2682779648u, 3761770111u, 918400u, 0u),
    uvec4(533196800u, 117555327u, 29388828u, 7u),
    uvec4(2682779648u, 3879325311u, 940471196u, 0u),
    uvec4(264364032u, 3891920447u, 33456031u, 0u),
    uvec4(2414082048u, 3761770047u, 940442496u, 0u),
    uvec4(2682779648u, 3891854463u, 3791159199u, 3u),
    uvec4(2682779648u, 3891908223u, 3791159199u, 3u),
    uvec4(520552448u, 3891854975u, 3791159199u, 3u),
    uvec4(470221248u, 3338780784u, 33324831u, 0u),
    uvec4(2413885440u, 3891920511u, 4079519u, 0u),
    uvec4(2631940110u, 3879325299u, 33456031u, 0u),
    uvec4(2162178062u, 3761769987u, 16662415u, 0u),
    uvec4(2680668160u, 3774365311u, 32538399u, 0u),
    uvec4(264364032u, 3891920447u, 30307228u, 0u),
    uvec4(2413885440u, 3888246911u, 4079519u, 0u)
);

bool maskBit(uvec2 m, int x, int y) {
    if (x < 0 || x > 7 || y < 0 || y > 7) {
        return false;
    }
    int idx = y * 8 + x;
    return (((idx < 32 ? m.x : m.y) >> uint(idx & 31)) & 1u) == 1u;
}

// HALO[g] marks every cell of the 10x10 grid (-1..8) that has a lit 8-neighbour, bit (y+1)*10+(x+1).
bool haloBit(uvec4 m, int x, int y) {
    if (x < -1 || x > 8 || y < -1 || y > 8) {
        return false;
    }
    int idx = (y + 1) * 10 + (x + 1);
    uint w = idx < 32 ? m.x : (idx < 64 ? m.y : (idx < 96 ? m.z : m.w));
    return ((w >> uint(idx & 31)) & 1u) == 1u;
}

float runeCell(int gi, int gx, int gy, float br, uint hc) {
    if (maskBit(GLYPHS[gi], gx, gy)) {
        return br;
    }
    if (haloBit(HALO[gi], gx, gy)) {
        return 0.08 + 0.18 * rnd(pcg(pcg(uint(gx + 8) + pcg(uint(gy + 8) + K0)) + hc));
    }
    return 0.0;
}

const mat3[] FRAME = mat3[](
    mat3(0.0000, 0.0000, -1.0000, -0.7880, 0.6157, 0.0000, 0.6157, 0.7880, 0.0000),
    mat3(0.8192, 0.0000, -0.5736, -0.3984, 0.7193, -0.5690, 0.4126, 0.6947, 0.5892),
    mat3(1.0000, 0.0000, -0.0000, -0.0000, 0.6157, -0.7880, 0.0000, 0.7880, 0.6157),
    mat3(0.5736, -0.0000, 0.8192, 0.5690, 0.7193, -0.3984, -0.5892, 0.6947, 0.4126),
    mat3(0.0000, -0.0000, 1.0000, 0.7880, 0.6157, -0.0000, -0.6157, 0.7880, 0.0000),
    mat3(-0.8192, 0.0000, 0.5736, 0.3984, 0.7193, 0.5690, -0.4126, 0.6947, -0.5892),
    mat3(-1.0000, 0.0000, 0.0000, 0.0000, 0.6157, 0.7880, -0.0000, 0.7880, -0.6157),
    mat3(-0.5736, 0.0000, -0.8192, -0.5690, 0.7193, 0.3984, 0.5892, 0.6947, -0.4126)
);
const float CELL = 34.0;
const float EXTRA_START = 0.30;
const float EXTRA_STEP = 0.025;
const float EXTRA_SPAN = 6.643856;

float runeValue(vec3 d, int layer, float occ) {
    if (occ <= 0.0) {
        return 0.0;
    }
    uint salt = 0u;
    if (layer >= 8) {
        int grp = layer >> 3;
        float ang = 0.3927 * float(grp);
        float ca = cos(ang);
        float sa = sin(ang);
        d = mat3(ca, 0.0, -sa, 0.0, 1.0, 0.0, sa, 0.0, ca) * d;
        salt = 2654435769u * uint(grp);
        layer &= 7;
    }
    float k = SCALE[layer];
    float TA = k * PIX;

    vec3 dl = d * FRAME[layer];
    float sinT = length(dl.xy);
    float theta = fatan2(sinT, dl.z);
    float nr = max(8.0, floor(PI / (CELL * TA) + 0.5));
    float dth = PI / nr;
    float row = floor(theta * (nr * (1.0 / PI)));
    if (row < 3.0 || row > nr - 4.0) {
        return 0.0;
    }
    float thMid = (row + 0.5) * dth;
    float sM = sin(thMid);
    float nCells = max(1.0, floor(TAU * sM / dth + 0.5));
    float colf = (fatan2(dl.y, dl.x) * (1.0 / TAU) + 0.5) * nCells;
    float col = min(floor(colf), nCells - 1.0);

    uint h0 = pcg(uint(int(col)) + pcg(uint(int(row)) + (PRZ[layer] ^ salt)));
    float len = LENS[int(h0 % 6u)];
    float a = GameTime * 24000.0 + rnd(pcg(h0 + 7u)) * len;
    float cidx = floor(a / len);
    float age = a - cidx * len;
    float nCyc = 24000.0 / len;
    float cm = cidx - nCyc * floor(cidx / nCyc);
    uint hc = pcg(h0 ^ (uint(cm) * 2654435761u));
    if (rnd(hc) >= occ || age >= mix(0.75, 1.0, FILL) * len) {
        return 0.0;
    }

    float fu = colf - col;
    float fv = theta * (nr * (1.0 / PI)) - row;
    float cM = cos(thMid);
    float hD = 0.5 * dth;
    float h2 = hD * hD;
    float sinH = hD * (1.0 - h2 * (1.0 / 6.0) * (1.0 - h2 * 0.05));
    float cosH = 1.0 - h2 * 0.5 * (1.0 - h2 * (1.0 / 12.0) * (1.0 - h2 * (1.0 / 30.0)));
    float sinLo = max(sM * cosH - abs(cM) * sinH, 0.0);

    float W = (TAU / nCells) * sinT / TA;
    float H = dth / TA;
    float wMin = (TAU / nCells) * sinLo / TA;
    float lim = max(0.0, 0.5 * min(wMin, H) - 6.6);

    vec2 s = (2.0 * vec2(rnd(pcg(hc + 3u)), rnd(pcg(hc + 4u))) - 1.0) * lim;
    vec2 e = (2.0 * vec2(rnd(pcg(hc + 6u)), rnd(pcg(hc + 7u))) - 1.0) * lim;
    vec2 c = mix(s, e, min(age / (0.75 * len), 1.0));

    vec2 q = vec2((0.5 - fu) * W - c.x, (fv - 0.5) * H - c.y);
    if (abs(q.x) >= 9.3 || abs(q.y) >= 9.3) {
        return 0.0;
    }

    float dd = c.y * TA;
    float d2 = dd * dd;
    float sd = dd * (1.0 - d2 * (1.0 / 6.0) * (1.0 - d2 * 0.05));
    float cd = 1.0 - d2 * 0.5 * (1.0 - d2 * (1.0 / 12.0) * (1.0 - d2 * (1.0 / 30.0)));
    float sA = sM * cd + cM * sd;
    float cA = cM * cd - sM * sd;

    float phC = ((col + 0.5) / nCells - 0.5) * TAU;
    float ee = c.x * TA / sM;
    float e2 = ee * ee;
    float se = ee * (1.0 - e2 * (1.0 / 6.0) * (1.0 - e2 * 0.05));
    float ce = 1.0 - e2 * 0.5 * (1.0 - e2 * (1.0 / 12.0) * (1.0 - e2 * (1.0 / 30.0)));
    float sP = sin(phC);
    float cP = cos(phC);
    float sPh = sP * ce - cP * se;
    float cPh = cP * ce + sP * se;

    vec3 an = FRAME[layer] * vec3(sA * cPh, sA * sPh, cA);
    float l1s = an.x * an.x + an.z * an.z;
    float dn = dot(d, an);
    if (dn <= 0.5) {
        return 0.0;
    }
    float ex;
    float ey;
    if (l1s > 1e-12) {
        float il1 = inversesqrt(l1s);
        ex = (d.z * an.x - d.x * an.z) * il1;
        ey = (l1s * d.y - an.y * (an.x * d.x + an.z * d.z)) * il1;
    } else {
        ex = d.x;
        ey = d.z * an.y - d.y * an.z;
    }
    vec2 g = vec2(ex, -ey) / dn / TA + 4.0;
    if (abs(g.x - 4.0) >= 6.5 || abs(g.y - 4.0) >= 6.5) {
        return 0.0;
    }

    int gi = int(pcg(hc + 1u) % 36u);
    float br = 0.55 + 0.45 * rnd(pcg(hc + 2u));
    float fade = mix(clamp(1.0 - (age - 0.5 * len) / (0.25 * len), 0.0, 1.0), 1.0, FILL);

    vec2 hh = vec2(0.5 / k);
    ivec2 lo = ivec2(floor(g - hh));
    ivec2 hi = ivec2(floor(g + hh));
    vec2 wb = vec2(lo.x == hi.x ? 0.0 : (g.x + hh.x - float(hi.x)) / (2.0 * hh.x),
                   lo.y == hi.y ? 0.0 : (g.y + hh.y - float(hi.y)) / (2.0 * hh.y));
    vec2 wa = 1.0 - wb;

    float v = runeCell(gi, lo.x, lo.y, br, hc) * wa.x * wa.y
            + runeCell(gi, hi.x, lo.y, br, hc) * wb.x * wa.y
            + runeCell(gi, lo.x, hi.y, br, hc) * wa.x * wb.y
            + runeCell(gi, hi.x, hi.y, br, hc) * wb.x * wb.y;
    return v * fade;
}

// Haze layers drift by spinning the whole layer around its own fixed axis, so every
// layer moves in a different direction. The per-layer cos/sin of the spin angle and
// the cross-fade weights come from the vertex shader (Fade / Spin); the drift speed
// is DRIFT in rubinate_realm.vsh.
const vec3[] AXIS = vec3[](
    vec3(-0.7165, -0.6250, 0.3099),
    vec3(0.1978, -0.8750, -0.4419),
    vec3(0.7738, 0.3750, -0.5106),
    vec3(-0.4719, -0.1250, -0.8727),
    vec3(0.3009, 0.8750, 0.3792),
    vec3(-0.2415, 0.1250, 0.9623),
    vec3(-0.7709, 0.6250, -0.1231),
    vec3(0.8760, -0.3750, 0.3034)
);

vec3 drift(vec3 d, int i, float c, float s) {
    vec3 a = AXIS[i];
    return d * c + cross(a, d) * s + a * (dot(a, d) * (1.0 - c));
}

float dotVal(vec3 p, int layer) {
    float k = SCALE[layer];
    float G = 1.0 / (2.0 * k * PIX);
    vec3 q = p * G;
    vec3 c = floor(q);
        uint ht = pcg(uint(int(c.x)) + pcg(uint(int(c.y)) + pcg(uint(int(c.z)) + PD[layer])));

    float v = 0.0;
    if (rnd(ht) < 0.30) {
        v = min(0.004 - log(1.0 - rnd(pcg(ht + 1u))) * 0.045, 0.12);
    }
    if (!NO_DOTS && rnd(pcg(ht + 3u)) < 0.026) {
        v = max(v, 0.25 + 0.65 * rnd(pcg(ht + 4u)));
    }
    if (v <= 0.0) {
        return 0.0;
    }
    vec3 f = q - c;
    vec3 j = 0.25 + 0.5 * vec3(rnd(pcg(ht + 5u)), rnd(pcg(ht + 6u)), rnd(pcg(ht + 7u)));
    vec3 fj = f - j;
    float rr = 0.25 + 0.25 / k;
    float dist2 = dot(fj, fj);
    if (dist2 >= rr * rr) {
        return 0.0;
    }
    float al = clamp((0.25 - sqrt(dist2)) / (0.5 / k) + 0.5, 0.0, 1.0);
    return v * al;
}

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
        vec3 rel = (InvViewMat * vec4(viewPos, 1.0)).xyz;
        if (inAltar(rel, Altar0) || inAltar(rel, Altar1) || inAltar(rel, Altar2) || inAltar(rel, Altar3)
            || inRunestones(rel, Runes0) || inRunestones(rel, Runes1) || inRunestones(rel, Runes2) || inRunestones(rel, Runes3)) {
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

    float gb = 1.0 / (12.0 * PIX);
    ivec3 bc = ivec3(floor(d * gb));
    vec3 color = BASE * (0.3 + 0.35 * rnd(pcg(uint(bc.x) + pcg(uint(bc.y) + pcg(uint(bc.z) + BG)))));

    for (int g = 0; g < 4; g++) {
        float k0 = Broken >= 7.0 ? 0.0 : Fade[g].x;
        float k1 = Broken >= 7.0 ? 0.0 : Fade[g].y;

        for (int j = 0; j < 2; j++) {
            int i = g + 4 * j;
            vec4 sp = Spin[i];
            float haze = (k0 > 0.0 ? k0 * dotVal(drift(d, i, sp.x, sp.y), i) : 0.0)
                       + (k1 > 0.0 ? k1 * dotVal(drift(d, i, sp.z, sp.w), i) : 0.0);
            float rv = float((i * 13) % 32) < Culled ? 0.0 : runeValue(d, i, OCC);
            color += COLORS[i] * max(rv, haze);
        }
    }

    for (int i = 8; i < 32; i++) {
        float s = EXTRA_START + float(i - 8) * EXTRA_STEP;
        float reach = clamp((Progress - s) / (1.0 - s), 0.0, 1.0);
        if (reach > 0.0 && float((i * 13) % 32) >= Culled) {
            float o = (exp2(EXTRA_SPAN * reach) - 1.0) / 99.0;
            color += COLORS[i & 7] * runeValue(d, i, o);
        }
    }

    fragColor = vec4(color, 1.0);
    gl_FragDepth = outDepth;
}
