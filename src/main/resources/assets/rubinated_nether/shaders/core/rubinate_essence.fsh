#version 150

uniform float GameTime;
uniform vec2 ScreenSize;
uniform mat4 ProjMat;

in vec3 viewDir;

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
const float[] LROT = float[](1.0, -0.8, 0.9, -1.1, 0.7, -0.9, 1.0, -0.7);
const float[] POFF = float[](0.00, 0.37, 0.74, 0.11, 0.48, 0.85, 0.22, 0.59);

const int NV = 10;
const vec3[] VC = vec3[](
    vec3(0.1580, 0.9000, 0.4063),
    vec3(-0.6404, 0.7000, -0.3160),
    vec3(0.8315, 0.5000, -0.2421),
    vec3(-0.4953, 0.3000, 0.8153),
    vec3(-0.1935, 0.1000, -0.9760),
    vec3(0.8020, -0.1000, 0.5889),
    vec3(-0.9484, -0.3000, 0.1030),
    vec3(0.5717, -0.5000, -0.6505),
    vec3(0.0148, -0.7000, 0.7140),
    vec3(-0.3010, -0.9000, -0.3153)
);
const float[] VS = float[](0.975, -1.138, 1.065, -0.735, 0.780, -1.124, 0.603, -1.093, 1.078, -0.881);
const float[] VW2 = float[](0.0484, 0.0449, 0.0417, 0.0712, 0.0821, 0.0916, 0.2012, 0.1456, 0.1058, 0.1992);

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

const float SPIN = 2.20;
const float WARPP = 800.0;
const float PI = 3.14159265359;
const float TAU = 6.28318530718;
const float OCC = 0.45; // raised a little: cells are 34 texels wide now

float PIX;

uint pcg(uint v) {
    uint s = v * 747796405u + 2891336453u;
    uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u;
    return (w >> 22u) ^ w;
}

uint hash4(ivec3 c, uint l) {
    return pcg(uint(c.x) + pcg(uint(c.y) + pcg(uint(c.z) + pcg(l))));
}

float rnd(uint h) {
    return float(h & 16777215u) / 16777216.0;
}

bool glyphBit(int g, int x, int y) {
    if (x < 0 || x > 7 || y < 0 || y > 7) {
        return false;
    }
    int idx = y * 8 + x;
    uint word = idx < 32 ? GLYPHS[g].x : GLYPHS[g].y;
    return ((word >> uint(idx & 31)) & 1u) == 1u;
}

float runeCell(int gi, int gx, int gy, float br, uint hc) {
    if (glyphBit(gi, gx, gy)) {
        return br;
    }
    for (int dy = -1; dy <= 1; dy++) {
        for (int dx = -1; dx <= 1; dx++) {
            if ((dx != 0 || dy != 0) && glyphBit(gi, gx + dx, gy + dy)) {
                return 0.08 + 0.18 * rnd(pcg(hash4(ivec3(gx + 8, gy + 8, 0), 0u) + hc));
            }
        }
    }
    return 0.0;
}

// Per-layer frames: z axis = that layer's "north pole" (tilted differently per layer).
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
const float CELL = 34.0; // rune cell size in texels

// Rune cells are laid out on the sphere in latitude rings, each ring holding as many
// ~square cells as fit. No seams anywhere; only a small cap around each layer's own
// poles is left empty (a different place for every layer, so it is not noticeable).
// One glyph slot per cell, same lifecycle, drift, fade and filtering as before.
// Glyphs stay upright (world-up) no matter where they are.
float runeValue(vec3 d, int layer) {
    float k = SCALE[layer];
    float TA = k * PIX;

    vec3 dl = d * FRAME[layer];
    float sinT = length(dl.xy);
    float theta = atan(sinT, dl.z);
    float nr = max(8.0, floor(PI / (CELL * TA) + 0.5));
    float dth = PI / nr;
    float row = floor(theta / dth);
    if (row < 3.0 || row > nr - 4.0) {
        return 0.0;
    }
    float thMid = (row + 0.5) * dth;
    float nCells = max(1.0, floor(TAU * sin(thMid) / dth + 0.5));
    float colf = (atan(dl.y, dl.x) * (1.0 / TAU) + 0.5) * nCells;
    float col = min(floor(colf), nCells - 1.0);
    float fu = colf - col;
    float fv = theta / dth - row;

    uint h0 = hash4(ivec3(int(col), int(row), 0), uint(layer));
    float len = LENS[int(h0 % 6u)];
    float a = GameTime * 24000.0 + rnd(pcg(h0 + 7u)) * len;
    float cidx = floor(a / len);
    float age = a - cidx * len;
    float nCyc = 24000.0 / len;
    float cm = cidx - nCyc * floor(cidx / nCyc);
    uint hc = pcg(h0 ^ (uint(cm) * 2654435761u));
    if (rnd(hc) >= OCC || age >= 0.75 * len) {
        return 0.0;
    }

    // Cell size in texels (width taken at this pixel's latitude so texels stay square).
    float W = (TAU / nCells) * sinT / TA;
    float H = dth / TA;
    float sinLo = min(sin(row * dth), sin((row + 1.0) * dth));
    float wMin = (TAU / nCells) * sinLo / TA;
    float lim = max(0.0, 0.5 * min(wMin, H) - 6.6);

    vec2 s = (2.0 * vec2(rnd(pcg(hc + 3u)), rnd(pcg(hc + 4u))) - 1.0) * lim;
    vec2 e = (2.0 * vec2(rnd(pcg(hc + 6u)), rnd(pcg(hc + 7u))) - 1.0) * lim;
    vec2 c = mix(s, e, age / (0.75 * len));
    // Cheap reject in the cell's own frame (glyph box circumradius is 6.5*sqrt(2) texels).
    vec2 q = vec2((0.5 - fu) * W - c.x, (fv - 0.5) * H - c.y);
    if (abs(q.x) >= 9.3 || abs(q.y) >= 9.3) {
        return 0.0;
    }

    // The cell only decides WHERE the glyph sits. The glyph itself is drawn on the tangent
    // plane at that spot with world-up as "up" (like the original), so it is never rotated.
    float thA = thMid + c.y * TA;
    float phA = ((col + 0.5) / nCells - 0.5) * TAU - c.x * TA / sin(thMid);
    float sA = sin(thA);
    vec3 an = FRAME[layer] * vec3(sA * cos(phA), sA * sin(phA), cos(thA));
    vec3 e1 = cross(an, vec3(0.0, 1.0, 0.0));
    float l1 = length(e1);
    e1 = l1 > 1e-6 ? e1 / l1 : vec3(1.0, 0.0, 0.0);
    vec3 e2 = cross(e1, an);
    float dn = dot(d, an);
    if (dn <= 0.5) {
        return 0.0;
    }
    vec2 g = vec2(dot(d, e1), -dot(d, e2)) / dn / TA + 4.0;
    if (abs(g.x - 4.0) >= 6.5 || abs(g.y - 4.0) >= 6.5) {
        return 0.0;
    }

    int gi = int(pcg(hc + 1u) % 36u);
    float br = 0.55 + 0.45 * rnd(pcg(hc + 2u));
    float fade = clamp(1.0 - (age - 0.5 * len) / (0.25 * len), 0.0, 1.0);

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

// Same vortices, but skips any vortex whose pull is already invisible (< ~0.1 px).
vec3 warp(vec3 d, float amt) {
    for (int i = 0; i < NV; i++) {
        vec3 c = VC[i];
        float dp = dot(d, c);
        float x = (1.0 - dp) / VW2[i];
        if (x > 10.0) {
            continue;
        }
        float th = -VS[i] * amt * exp(-x);
        float cs = cos(th);
        float sn = sin(th);
        d = d * cs + cross(c, d) * sn + c * (dp * (1.0 - cs));
    }
    return normalize(d);
}

float dotVal(vec3 p, int layer) {
    float k = SCALE[layer];
    float G = 1.0 / (2.0 * k * PIX);
    vec3 q = p * G;
    vec3 c = floor(q);
    uint ht = hash4(ivec3(c), uint(layer) + 100u);

    float v = 0.0;
    if (rnd(ht) < 0.30) {
        v = min(0.004 - log(1.0 - rnd(pcg(ht + 1u))) * 0.045, 0.12);
    }
    if (rnd(pcg(ht + 3u)) < 0.026) {
        v = max(v, 0.25 + 0.65 * rnd(pcg(ht + 4u)));
    }
    if (v <= 0.0) {
        return 0.0;
    }
    vec3 f = q - c;
    vec3 j = 0.25 + 0.5 * vec3(rnd(pcg(ht + 5u)), rnd(pcg(ht + 6u)), rnd(pcg(ht + 7u)));
    float al = clamp((0.25 - length(f - j)) / (0.5 / k) + 0.5, 0.0, 1.0);
    return v * al;
}

void main() {
    vec3 d = normalize(viewDir);
    PIX = 2.0 / (ProjMat[1][1] * ScreenSize.y);
    float tick = GameTime * 24000.0;

    float gb = 1.0 / (12.0 * PIX);
    vec3 color = BASE * (0.3 + 0.35 * rnd(hash4(ivec3(floor(d * gb)), 999u)));

    // The 8 layers are processed as 4 pairs (layer g and g+4); each pair shares one
    // swirl warp (two cross-faded phases) instead of every layer warping on its own.
    for (int g = 0; g < 4; g++) {
        float ph0 = fract(tick / WARPP + POFF[g]);
        float ph1 = fract(ph0 + 0.5);
        float amt = SPIN * LROT[g];
        vec3 w0 = warp(d, amt * ph0);
        vec3 w1 = warp(d, amt * ph1);
        float k0 = 1.0 - abs(2.0 * ph0 - 1.0);
        float k1 = 1.0 - abs(2.0 * ph1 - 1.0);

        for (int j = 0; j < 2; j++) {
            int i = g + 4 * j;
            float haze = k0 * dotVal(w0, i) + k1 * dotVal(w1, i);
            color += COLORS[i] * max(runeValue(d, i), haze);
        }
    }

    fragColor = vec4(color, 1.0);
}
