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
const float[] INV_LENS = float[](1.0 / 200.0, 1.0 / 250.0, 1.0 / 300.0, 1.0 / 400.0, 1.0 / 500.0, 1.0 / 600.0);
const float[] CYCLES = float[](120.0, 96.0, 80.0, 60.0, 48.0, 40.0);
const float[] INV_CYCLES = float[](1.0 / 120.0, 1.0 / 96.0, 1.0 / 80.0, 1.0 / 60.0, 1.0 / 48.0, 1.0 / 40.0);
const int[] SCALE_IDX = int[](0, 0, 0, 0, 1, 1, 1, 2);
const uvec2[] GLYPHS = uvec2[](
    uvec2(135537217u, 4268564u),
    uvec2(337379328u, 28u),
    uvec2(2130706432u, 0u),
    uvec2(134744072u, 526344u),
    uvec2(127u, 8323072u),
    uvec2(2131232776u, 526344u),
    uvec2(1094795585u, 4276545u),
    uvec2(134744191u, 8325128u),
    uvec2(1660944511u, 8323072u),
    uvec2(1229539657u, 4802889u),
    uvec2(2130706531u, 6488064u),
    uvec2(2135509321u, 4802889u),
    uvec2(1094797641u, 4802881u),
    uvec2(1229539711u, 8341833u),
    uvec2(2134985033u, 4802881u),
    uvec2(134760777u, 4802824u),
    uvec2(1094797695u, 8341825u),
    uvec2(2131249481u, 4802824u),
    uvec2(18761u, 4802816u),
    uvec2(134760831u, 8341768u),
    uvec2(2130725193u, 4802816u),
    uvec2(2131249535u, 8341768u),
    uvec2(18815u, 8341760u),
    uvec2(1795705215u, 8341768u),
    uvec2(2130725247u, 8341760u),
    uvec2(2131249515u, 7031048u),
    uvec2(1660963199u, 8341760u),
    uvec2(1795705195u, 7031048u),
    uvec2(2130725227u, 7031040u),
    uvec2(2132035947u, 7031060u),
    uvec2(1660963179u, 7031040u),
    uvec2(1662273899u, 7031060u),
    uvec2(1111638528u, 1582116u),
    uvec2(1077952512u, 8273984u),
    uvec2(1111638528u, 8274498u),
    uvec2(33686016u, 8258050u),
    uvec2(1109661696u, 1582146u),
    uvec2(1077968384u, 8273984u),
    uvec2(1111653888u, 8274498u),
    uvec2(33717760u, 8258050u),
    uvec2(34369536u, 7343106u),
    uvec2(1077968384u, 4210752u),
    uvec2(1111653888u, 4342338u),
    uvec2(33717760u, 131586u),
    uvec2(1077952512u, 469925440u),
    uvec2(1111638528u, 943750722u),
    uvec2(606345216u, 4342338u),
    uvec2(33686016u, 943750658u),
    uvec2(1111653888u, 1582116u),
    uvec2(404782592u, 943750660u),
    uvec2(1111653888u, 943750722u),
    uvec2(204488704u, 943750658u),
    uvec2(1076891136u, 929856u),
    uvec2(1381130752u, 943736394u),
    uvec2(67272192u, 6295560u),
    uvec2(1112305664u, 7359554u),
    uvec2(606345216u, 8274498u),
    uvec2(1110576640u, 930370u),
    uvec2(541097472u, 395280u)
);

const float PI = 3.14159265359;
const float TAU = 6.28318530718;
float OCC;
float FILL;
bool NO_DOTS;
float NULLD = 0.0;
const float NULL_CELL = 16.0;
const float NULL_REACH = 320.0;
const float NULL_FOG = 40.0;
const int NULL_STEPS = 20;
const int NULL_NY = 32;
const int NULL_COLS = 8;
const float NULL_NX = 48.0;
const float NULL_NZ = 48.0;
const float NULL_PAD = 50.0;
const vec2 NULL_ATLAS = vec2(400.0, 200.0);

float nullSlice(sampler2D field, int slot, vec2 xz) {
    vec2 origin = vec2(float(slot % NULL_COLS) * NULL_PAD, float(slot / NULL_COLS) * NULL_PAD);
    return textureLod(field, (origin + 1.0 + xz) / NULL_ATLAS, 0.0).r;
}

float nullCell(sampler2D field, vec3 p) {
    vec2 xz = vec2(mod(p.x, NULL_NX), mod(p.z, NULL_NZ));
    float uy = p.y - 0.5;
    float base = floor(uy);
    int k0 = int(mod(base, float(NULL_NY)));
    int k1 = (k0 + 1) % NULL_NY;
    return mix(nullSlice(field, k0, xz), nullSlice(field, k1, xz), uy - base);
}

float nullJitter() {
    return fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
}

const float VOID_REACH = 192.0;

float voidPlane(float h, float up) {
    if (h <= 0.0) {
        return 1.0;
    }
    float t = (up - h / VOID_REACH) / (1.0 - h / VOID_REACH);
    float appear = 1.0 - smoothstep(0.8 * VOID_REACH, VOID_REACH, h);
    return smoothstep(0.0, 0.3, t) * appear;
}

float voidDepthAlong(vec3 planes, vec3 d) {
    if (planes.z <= 0.0) {
        return 0.0;
    }
    float above = d.y > 0.0 ? voidPlane(planes.x, d.y) : 0.0;
    float below = d.y < 0.0 ? voidPlane(planes.y, -d.y) : 0.0;
    return max(above, below) * planes.z;
}

float nullDepthAlong(sampler2D field, vec3 camera, vec3 d) {
    float stride = NULL_REACH / float(NULL_STEPS);
    float deepest = 0.0;
    float jitter = nullJitter();
    for (int i = 0; i < NULL_STEPS; i++) {
        float s = (float(i) + jitter) * stride;
        // weight is exactly 0 once abs(d.y) * s reaches 224, and s only grows, so every later step contributes nothing.
        if (abs(d.y) * s >= 224.0) {
            break;
        }
        float weight = (1.0 - smoothstep(176.0, 224.0, abs(d.y) * s)) * (1.0 - smoothstep(256.0, NULL_REACH, s));
        deepest = max(deepest, nullCell(field, camera + d * (s / NULL_CELL)) * weight);
    }
    return deepest;
}

const float LEY_NEAR = 320.0;
const float LEY_REACH = 1100.0;
const float LEY_DIM_FROM = 300.0;
const float LEY_FAR_CELL = 48.0;
const int LEY_NEAR_STEPS = 40;
const int LEY_FAR_STEPS = 32;
float LEY_FRONT = 0.0;
float LEY_BEHIND = 0.0;

float leySlice(sampler2D field, int slot, vec2 xz) {
    vec2 origin = vec2(float(slot % NULL_COLS) * NULL_PAD, float(slot / NULL_COLS) * NULL_PAD);
    return textureLod(field, (origin + 1.0 + xz) / NULL_ATLAS, 0.0).g;
}

float leyCell(sampler2D field, vec3 p) {
    vec2 xz = vec2(mod(p.x, NULL_NX), mod(p.z, NULL_NZ));
    float uy = p.y - 0.5;
    float base = floor(uy);
    int k0 = int(mod(base, float(NULL_NY)));
    int k1 = (k0 + 1) % NULL_NY;
    return mix(leySlice(field, k0, xz), leySlice(field, k1, xz), uy - base);
}

float leyFarCell(sampler2D field, vec3 p) {
    return nullCell(field, p);
}

float leyFade(float s) {
    return 1.0 - clamp((s - LEY_DIM_FROM) / (LEY_REACH - LEY_DIM_FROM), 0.0, 1.0);
}

void traceLeylines(sampler2D field, vec3 camera, sampler2D farField, vec3 farCamera, vec3 d, float on) {
    LEY_FRONT = 0.0;
    LEY_BEHIND = 0.0;
    if (on <= 0.0) {
        return;
    }
    float cover = 0.0;
    float stride = LEY_NEAR / float(LEY_NEAR_STEPS);
    for (int i = 0; i < LEY_NEAR_STEPS; i++) {
        float s = (float(i) + 0.5) * stride;
        if (abs(d.y) * s >= 224.0) {
            break;
        }
        vec3 p = camera + d * (s / NULL_CELL);
        cover = max(cover, smoothstep(0.1, 0.6, nullCell(field, p)));
        float h = leyCell(field, p) * leyFade(s);
        LEY_FRONT = max(LEY_FRONT, h * (1.0 - cover));
        LEY_BEHIND = max(LEY_BEHIND, h * cover);
    }
    stride = (LEY_REACH - LEY_NEAR) / float(LEY_FAR_STEPS);
    for (int i = 0; i < LEY_FAR_STEPS; i++) {
        float s = LEY_NEAR + (float(i) + 0.5) * stride;
        if (abs(d.y) * s >= 640.0) {
            break;
        }
        float h = leyFarCell(farField, farCamera + d * (s / LEY_FAR_CELL)) * leyFade(s);
        LEY_FRONT = max(LEY_FRONT, h * (1.0 - cover));
        LEY_BEHIND = max(LEY_BEHIND, h * cover);
    }
    LEY_FRONT *= on;
    LEY_BEHIND *= on;
}

// Own-position depth only forces a global fade once the player is nearly in the core;
// before that the per-direction ray depth decides, so the world side keeps its dots.
float nullSelf(float own) {
    return own * smoothstep(0.55, 0.95, own);
}

float NK_RUNE = 1.0;
float NK_DOT = 1.0;
float NK_HAZE = 1.0;
float NK_VOID = 1.0;

void setNullDepth(float v) {
    NULLD = v;
    NK_RUNE = 1.0 - smoothstep(0.10, 0.50, v);
    NK_DOT = 1.0 - smoothstep(0.35, 0.88, v);
    NK_HAZE = 1.0 - smoothstep(0.50, 0.97, v);
    NK_VOID = 1.0 - smoothstep(0.60, 0.995, v);
}

float RV_BG = 1.0;
float RV_HAZE = 1.0;
float RV_DOT = 1.0;

void setReveal(vec4 r) {
    RV_BG = r.x;
    RV_HAZE = r.y;
    RV_DOT = r.z;
    NK_HAZE *= r.y;
    NK_DOT *= r.z;
    NK_RUNE *= r.w;
}

float nullRuneK() {
    return NK_RUNE;
}

float nullDotK() {
    return NK_DOT;
}

float nullHazeK() {
    return NK_HAZE;
}

float nullVoidK() {
    return NK_VOID;
}

vec3 leylineThings(vec3 color) {
    vec3 bg = BASE * 0.475 * RV_BG;
    return bg + (color - bg) * (1.0 + 2.5 * max(LEY_FRONT, LEY_BEHIND));
}

uniform vec4 LeyFlow;
const vec3 RUBY = vec3(1.0, 0.16, 0.25);
float SQUARE = 0.0;
float SQUARE_WEIGHT = 1.0;

vec3 leylineGlow(vec3 color) {
    return mix(color + BASE * LEY_FRONT * (0.5 + 0.6 * (1.0 - nullVoidK())) * (1.0 - 0.85 * LeyFlow.w), RUBY, SQUARE * nullVoidK() * (1.0 - LeyFlow.w));
}

float PIX;

uint pcg(uint v) {
    uint s = v * 747796405u + 2891336453u;
    uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u;
    return (w >> 22u) ^ w;
}

uint hash3(uint x, uint y, uint z, uint salt) {
    return pcg(x * 73856093u + y * 19349663u + z * 83492791u + salt);
}

const uint[] PRZ = uint[](817759070u, 3911864714u, 2047839475u, 3540083553u, 3637793521u, 2614696773u, 1220186068u, 2158420637u);
const uint[] PD = uint[](925481064u, 1545893443u, 2958027837u, 2121767226u, 2516632699u, 4065510590u, 3555477399u, 643054526u);
const uint BG = 4137349425u;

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
    uvec4(2683813319u, 4093148223u, 29850591u, 0u),
    uvec4(130023424u, 3253763103u, 7u, 0u),
    uvec4(3221225472u, 134086527u, 0u, 0u),
    uvec4(58777656u, 2162178062u, 3673603u, 0u),
    uvec4(536346111u, 4026531840u, 33521631u, 0u),
    uvec4(3280003128u, 2281570175u, 3673603u, 0u),
    uvec4(3698793927u, 1998440305u, 29848028u, 0u),
    uvec4(536346111u, 4041226254u, 33521631u, 0u),
    uvec4(3757571583u, 4156419963u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3740777967u, 4160618367u, 32472030u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160604031u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160501887u, 33521631u, 0u),
    uvec4(3757571583u, 4160604031u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160487551u, 33521631u, 0u),
    uvec4(3757571583u, 4160501887u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160487551u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160614271u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(3757571583u, 4160614271u, 33521631u, 0u),
    uvec4(3757571583u, 4160618367u, 33521631u, 0u),
    uvec4(2632398848u, 3355049587u, 7880463u, 0u),
    uvec4(470220800u, 3875651696u, 33456031u, 0u),
    uvec4(2632398848u, 3879325299u, 33456031u, 0u),
    uvec4(2162178048u, 3761769987u, 33456031u, 0u),
    uvec4(2411847680u, 3891920511u, 7880479u, 0u),
    uvec4(2682779648u, 3875651711u, 33456031u, 0u),
    uvec4(2682779648u, 3879325311u, 33456031u, 0u),
    uvec4(2682779648u, 3761770111u, 33456031u, 0u),
    uvec4(2680668160u, 3774365311u, 32538399u, 0u),
    uvec4(2682779648u, 117555327u, 29388828u, 0u),
    uvec4(2682779648u, 3879325311u, 30307228u, 0u),
    uvec4(2682779648u, 3761770111u, 918400u, 0u),
    uvec4(470220800u, 3891904624u, 4034822047u, 1u),
    uvec4(2632398848u, 3891908211u, 3791159199u, 3u),
    uvec4(264364032u, 3891920447u, 30307228u, 0u),
    uvec4(2162178048u, 3891793411u, 3791159199u, 3u),
    uvec4(2682779648u, 3355049599u, 7880463u, 0u),
    uvec4(2682779648u, 3891854463u, 3791159199u, 3u),
    uvec4(2682779648u, 3891908223u, 3791159199u, 3u),
    uvec4(520552448u, 3891854975u, 3791159199u, 3u),
    uvec4(2413885440u, 3888246911u, 4079519u, 0u),
    uvec4(2682763264u, 3891920511u, 3791159199u, 3u),
    uvec4(2682779648u, 2180005503u, 31489055u, 0u),
    uvec4(2680668160u, 3891920511u, 32538399u, 0u),
    uvec4(264364032u, 3891920447u, 33456031u, 0u),
    uvec4(2413885440u, 3891920511u, 4079519u, 0u),
    uvec4(2682779648u, 3823235199u, 1970055u, 0u)
);

bool maskBit(uvec2 m, int x, int y) {
    if (x < 0 || x > 7 || y < 0 || y > 7) {
        return false;
    }
    int idx = y * 8 + x;
    return (((idx < 32 ? m.x : m.y) >> uint(idx & 31)) & 1u) == 1u;
}

bool haloBit(uvec4 m, int x, int y) {
    if (x < -1 || x > 8 || y < -1 || y > 8) {
        return false;
    }
    int idx = (y + 1) * 10 + (x + 1);
    uint w = idx < 32 ? m.x : (idx < 64 ? m.y : (idx < 96 ? m.z : m.w));
    return ((w >> uint(idx & 31)) & 1u) == 1u;
}

float runeCell(uvec2 gm, uvec4 hm, int gx, int gy, float br, uint hc) {
    if (maskBit(gm, gx, gy)) {
        return br;
    }
    if (haloBit(hm, gx, gy)) {
        return 0.08 + 0.18 * rnd(pcg(hc + uint((gx + 1) * 10 + gy + 1) * 2654435761u));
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
#moj_import <rubinated_extra_consts.glsl>

const mat3[] GROUP_ROT = mat3[](
    mat3(1.0000000, 0.0, 0.0000000, 0.0, 1.0, 0.0, 0.0000000, 0.0, 1.0000000),
    mat3(0.9238792, 0.0, -0.3826843, 0.0, 1.0, 0.0, 0.3826843, 0.0, 0.9238792),
    mat3(0.7071055, 0.0, -0.7071081, 0.0, 1.0, 0.0, 0.7071081, 0.0, 0.7071055),
    mat3(0.3826809, 0.0, -0.9238806, 0.0, 1.0, 0.0, 0.9238806, 0.0, 0.3826809)
);

mat3 runeGroupRotation(int grp) {
    return GROUP_ROT[grp];
}

#ifdef CELL_CACHE
int CELL_GRP = 0;
#endif

float runeValueBaseRaw(vec3 d, int layer, float occ, uint salt) {
    float k = SCALE[layer];
    int si = SCALE_IDX[layer];
    vec4 sa = ScaleA[si];
    vec4 sb = ScaleB[si];
    float TA = sa.x;
    float invTA = sa.y;
    float nr = sa.z;
    float dth = sa.w;

    vec3 dl = d * FRAME[layer];
    float sinT = length(dl.xy);
    float theta = acos(clamp(dl.z, -1.0, 1.0));
    float rowf = theta * sb.x;
    float row = floor(rowf);
    if (row < 3.0 || row > nr - 4.0) {
        return 0.0;
    }
    float thMid = (row + 0.5) * dth;
    float sM = sin(thMid);
    float nCells = max(1.0, floor(TAU * sM / dth + 0.5));
    float invN = 1.0 / nCells;
    float colf = (fatan2(dl.y, dl.x) * (1.0 / TAU) + 0.5) * nCells;
    float col = min(floor(colf), nCells - 1.0);

    uint hc;
    float fade;
    vec2 c;
    bool cached = false;
#ifdef CELL_CACHE
    if (CellOn > 0.5) {
        vec4 tx = texelFetch(CellData, ivec2(int(col), int(CellRows) * (CELL_GRP * 8 + layer) + int(row)), 0);
        if (tx.a <= 0.0) {
            return 0.0;
        }
        float hb = floor(tx.a * (1.0 / 65536.0));
        hc = (uint(tx.z) << 8) | uint(hb);
        fade = (tx.a - hb * 65536.0) * (1.0 / 65535.0);
        c = tx.xy;
        cached = true;
    }
#endif

    float fu = colf - col;
    float fv = rowf - row;
    float cellW = (TAU * invN) * invTA;
    float W = cellW * sinT;
    float H = dth * invTA;

    if (!cached) {
        float cM = cos(thMid);
        uint h0 = hash3(uint(int(col)), uint(int(row)), 0u, PRZ[layer] ^ salt);
        int li = int(h0 % 6u);
        float len = LENS[li];
        float a = GameTime * 24000.0 + rnd(pcg(h0 + 7u)) * len;
        float cidx = floor(a * INV_LENS[li]);
        float age = a - cidx * len;
        float cm = cidx - CYCLES[li] * floor(cidx * INV_CYCLES[li]);
        hc = pcg(h0 ^ (uint(cm) * 2654435761u));
        if (rnd(hc) >= occ || age >= mix(0.75, 1.0, FILL) * len) {
            return 0.0;
        }
        float sinLo = max(sM * sb.z - abs(cM) * sb.y, 0.0);
        float wMin = cellW * sinLo;
        float lim = max(0.0, 0.5 * min(wMin, H) - 6.6);
        uint hs = pcg(hc + 3u);
        uint he = pcg(hc + 6u);
        vec2 s = (vec2(float(hs & 65535u), float(hs >> 16)) * (2.0 / 65536.0) - 1.0) * lim;
        vec2 e = (vec2(float(he & 65535u), float(he >> 16)) * (2.0 / 65536.0) - 1.0) * lim;
        c = mix(s, e, min(age / (0.75 * len), 1.0));
        fade = mix(clamp(1.0 - (age - 0.5 * len) * (4.0 * INV_LENS[li]), 0.0, 1.0), 1.0, FILL);
    }

    vec2 q = vec2((0.5 - fu) * W - c.x, (fv - 0.5) * H - c.y);
    if (abs(q.x) >= 9.3 || abs(q.y) >= 9.3) {
        return 0.0;
    }

    float cM = cos(thMid);
    float dd = c.y * TA;
    float d2 = dd * dd;
    float sd = dd * (1.0 - d2 * (1.0 / 6.0) * (1.0 - d2 * 0.05));
    float cd = 1.0 - d2 * 0.5 * (1.0 - d2 * (1.0 / 12.0) * (1.0 - d2 * (1.0 / 30.0)));
    float sA = sM * cd + cM * sd;
    float cA = cM * cd - sM * sd;

    float phC = ((col + 0.5) * invN - 0.5) * TAU;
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
    vec2 g = vec2(ex, -ey) * (invTA / dn) + 4.0;
    if (abs(g.x - 4.0) >= 6.5 || abs(g.y - 4.0) >= 6.5) {
        return 0.0;
    }

    vec2 hh = vec2(0.5 / k);
    ivec2 lo = ivec2(floor(g - hh));
    ivec2 hi = ivec2(floor(g + hh));
    if (hi.x < -1 || lo.x > 8 || hi.y < -1 || lo.y > 8) {
        return 0.0;
    }

    uint hg = pcg(hc + 1u);
    uint pick = hg >> 16;
    int gi = pick < 6554u ? int((pick * 32u) / 6554u) : 32 + int(((pick - 6554u) * 27u) / 58982u);
    uvec2 gm = GLYPHS[gi];
    uvec4 hm = HALO[gi];
    float br = 0.55 + 0.45 * float(hg & 65535u) * (1.0 / 65536.0);

    vec2 wb = vec2(lo.x == hi.x ? 0.0 : (g.x + hh.x - float(hi.x)) * k,
                   lo.y == hi.y ? 0.0 : (g.y + hh.y - float(hi.y)) * k);
    vec2 wa = 1.0 - wb;

    bool splitX = lo.x != hi.x;
    bool splitY = lo.y != hi.y;
    float v = runeCell(gm, hm, lo.x, lo.y, br, hc) * wa.x * wa.y;
    if (splitX) {
        v += runeCell(gm, hm, hi.x, lo.y, br, hc) * wb.x * wa.y;
    }
    if (splitY) {
        v += runeCell(gm, hm, lo.x, hi.y, br, hc) * wa.x * wb.y;
        if (splitX) {
            v += runeCell(gm, hm, hi.x, hi.y, br, hc) * wb.x * wb.y;
        }
    }
    return v * fade;
}

#ifdef GUIDED
const float GUIDE_AMP = 0.2;
const float GUIDE_GAIN = 0.45;
const float GUIDE_FREQ = 0.5;
const float GUIDE_BAND = 0.12;
vec3 GT = vec3(0.0, 0.0, 1.0);

float guideCap(float theta) {
    return smoothstep(0.03, 0.2, theta) * smoothstep(0.03, 0.2, 3.14159265 - theta);
}

vec3 GK_D = vec3(0.0);
vec3 GK_T = vec3(0.0);
bool GK_R = false;
bool GK_W = false;
float GK_C = 0.0;
float GK_U = 0.0;
float GK_RING = 0.0;
vec3 GK_WARP = vec3(0.0);

void guideBase(vec3 d) {
    if (GK_R && d == GK_D && GT == GK_T) {
        return;
    }
    GK_R = true;
    GK_W = false;
    GK_D = d;
    GK_T = GT;
    GK_C = clamp(dot(d, GT), -0.999999, 0.999999);
    GK_U = 0.5 * log((1.0 - GK_C) / (1.0 + GK_C));
    float ph = fract(GUIDE_FREQ * GK_U + GuidePhase);
    float h = smoothstep(0.0, 0.08, ph) * exp(-4.0 * ph);
    GK_RING = Guide.w * guideCap(acos(GK_C)) * h;
}

float guideRing(vec3 d) {
    if (Guide.w <= 0.0) {
        return 0.0;
    }
    guideBase(d);
    return GK_RING;
}

float guideGain(vec3 d) {
    return 1.0 + GUIDE_GAIN * guideRing(d);
}

vec3 guideGlow(vec3 d) {
    return vec3(0.025, 0.002, 0.004) * guideRing(d);
}

vec3 guideWarp(vec3 d) {
    guideBase(d);
    if (!GK_W) {
        GK_W = true;
        float c = GK_C;
        float bt = GK_U / GUIDE_BAND;
        float bf = floor(bt);
        float uq = (bf + smoothstep(0.2, 0.8, bt - bf)) * GUIDE_BAND;
        float ph = fract(GUIDE_FREQ * uq + GuidePhase);
        float h = smoothstep(0.0, 0.25, ph) * (1.0 - ph) * (1.0 - ph);
        float f = exp(GUIDE_AMP * Guide.w * guideCap(2.0 * atan(exp(uq))) * h);
        float f2 = f * f;
        float inv = 1.0 / ((1.0 + c) + f2 * (1.0 - c));
        GK_WARP = normalize((GT * ((1.0 + c) - f2 * (1.0 - c)) + (d - c * GT) * (2.0 * f)) * inv);
    }
    return GK_WARP;
}
#endif

#ifdef GUIDED
uniform float LeyTravel;

vec2 leyShell(float x, float angle, float s, float radius, float around, float speed, float shift) {
    float size = radius * 6.28318530 / around;
    float turn = angle * around;
    float along = (x * radius + LeyTravel - GameTime * speed) / size;
    vec2 cell = vec2(floor(along), mod(floor(turn), around));
    float seed = fract(sin(dot(cell, vec2(12.9898, 78.233)) + shift) * 43758.5453);
    vec2 spot = 0.15 + 0.7 * vec2(fract(seed * 61.0), fract(seed * 127.0));
    vec2 off = vec2(fract(along), fract(turn)) - spot;
    vec2 gap = off * 6.28318530 / around * s;
    float reach = max((0.002 + 0.006 * fract(seed * 13.0)), 0.7 * PIX);
    float kind = fract(seed * 7.0);
    float dot_ = step(kind, 0.4) * (1.0 - smoothstep(0.5 * reach, reach + 0.7 * PIX, length(gap)));
    float side = max(0.003 + 0.007 * fract(seed * 13.0), 0.8 * PIX);
    float square = step(0.93, kind) * (1.0 - smoothstep(side - 0.5 * PIX, side + 0.5 * PIX, max(abs(gap.x), abs(gap.y))));
    return vec2(dot_, square) * (0.35 + 0.65 * fract(seed * 29.0));
}

uniform mat4 LeyFrom0;
uniform mat4 LeyFrom1;
uniform mat4 LeyFrom2;
uniform mat4 LeyFrom3;
uniform mat4 LeyFrom4;
uniform mat4 LeyFrom5;
uniform mat4 LeyTo0;
uniform mat4 LeyTo1;
uniform mat4 LeyTo2;
uniform mat4 LeyTo3;
uniform mat4 LeyTo4;
uniform mat4 LeyTo5;

float leyDrift(vec2 at, float t, float size, float speed, float shift) {
    float way = mod(floor(at.y / size), 2.0) * 2.0 - 1.0;
    at.x -= way * GameTime * speed;
    vec2 cell = floor(at / size);
    float seed = fract(sin(dot(cell, vec2(12.9898, 78.233)) + shift) * 43758.5453);
    float radius = 0.3 + 0.9 * fract(seed * 13.0);
    vec2 spot = 0.2 + 0.6 * vec2(fract(seed * 61.0), fract(seed * 127.0));
    float gap = length(at - (cell + spot) * size) / t;
    float reach = max(radius / t, 0.7 * PIX);
    return (1.0 - smoothstep(0.5 * reach, reach + 0.7 * PIX, gap)) * (0.35 + 0.65 * fract(seed * 29.0));
}

vec2 leyStrand(vec3 d, vec4 from, vec4 to) {
    if (to.w <= 0.0) {
        return vec2(0.0);
    }
    vec3 axis = to.xyz - from.xyz;
    float len = length(axis);
    axis /= len;
    float b = dot(d, axis);
    float k = 1.0 - b * b;
    if (k < 1.0e-4) {
        return vec2(0.0);
    }
    float t = (dot(d, from.xyz) - b * dot(axis, from.xyz)) / k;
    float u = t * b - dot(axis, from.xyz);
    float past = max(max(-u, u - len), 0.0);
    if (t <= 8.0 || past >= to.w) {
        return vec2(0.0);
    }
    float v = dot(from.xyz, normalize(cross(d, axis)));
    float across = (v * v + past * past) / (to.w * to.w);
    if (across >= 1.0) {
        return vec2(0.0);
    }
    float body = (1.0 - across) * (1.0 - across) * smoothstep(8.0, 48.0, t) * leyFade(t) * (1.0 - smoothstep(500.0, 700.0, t));
    vec2 at = vec2(from.w + u, v);
    float dots = 0.0;
    if (u >= 0.0 && u < len) {
        dots = max(leyDrift(at, t, 7.0, 6000.0, 0.0), 0.7 * leyDrift(at + vec2(3.0, 2.0), t, 11.0, 4200.0, 17.0));
    }
    float swell = 0.65 + 0.35 * sin((at.x - GameTime * 3000.0) * 0.045) * sin((at.x + GameTime * 2400.0) * 0.027);
    return vec2(dots, swell) * body;
}

vec2 leyStrands(vec3 d) {
    vec2 level = vec2(0.0);
    for (int i = 0; i < 4; i++) {
        level = max(level, leyStrand(d, LeyFrom0[i], LeyTo0[i]));
        level = max(level, leyStrand(d, LeyFrom1[i], LeyTo1[i]));
        level = max(level, leyStrand(d, LeyFrom2[i], LeyTo2[i]));
        level = max(level, leyStrand(d, LeyFrom3[i], LeyTo3[i]));
        level = max(level, leyStrand(d, LeyFrom4[i], LeyTo4[i]));
        level = max(level, leyStrand(d, LeyFrom5[i], LeyTo5[i]));
    }
    return level;
}

vec2 leyFlight(float u, float angle, float s, float radius, float around, float speed, float shift) {
    float depth = max(-log2(max(s, 0.03125)) - 0.3, 0.0);
    float level = floor(depth);
    float blend = smoothstep(0.3, 0.7, fract(depth));
    vec2 result = vec2(0.0);
    for (int i = 0; i < 2; i++) {
        float weight = i == 0 ? 1.0 - blend : blend;
        if (weight > 0.0) {
            float scale = exp2(level + float(i));
            float count = 2.0 * floor(around / scale * 0.5 + 0.5);
            result = max(result, weight * leyShell(u, angle, s, radius, count, speed, shift + 7.0 * (level + float(i))));
        }
    }
    return result;
}

float leyPixel(uvec2 gm, vec2 at) {
    if (any(lessThan(at, vec2(0.0))) || any(greaterThan(at, vec2(7.0)))) {
        return 0.0;
    }
    return maskBit(gm, int(at.x), int(at.y)) ? 1.0 : 0.0;
}

float leyGlyphs(vec3 d, vec3 ahead, vec3 round, float u, float angle, float s) {
    float depth = max(-log2(max(s, 0.03125)) - 0.3, 0.0);
    float level = floor(depth);
    float blend = smoothstep(0.3, 0.7, fract(depth));
    vec3 right = normalize(cross(d, abs(d.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
    vec3 up = cross(right, d);
    float result = 0.0;
    for (int i = 0; i < 2; i++) {
        float weight = i == 0 ? 1.0 - blend : blend;
        float count = 2.0 * floor(18.0 / exp2(level + float(i)) * 0.5 + 0.5);
        if (weight <= 0.0 || count < 2.0) {
            continue;
        }
        float size = 14.0 * 6.28318530 / count;
        float along = (u * 14.0 + LeyTravel - GameTime * 1500.0) / size;
        float turn = angle * count;
        vec2 cell = vec2(floor(along), mod(floor(turn), count));
        float seed = fract(sin(dot(cell, vec2(12.9898, 78.233)) + 93.0 + level + float(i)) * 43758.5453);
        if (seed > 0.5) {
            continue;
        }
        vec2 spot = 0.25 + 0.5 * vec2(fract(seed * 61.0), fract(seed * 127.0));
        vec2 gap = (vec2(fract(along), fract(turn)) - spot) * 6.28318530 / count * s;
        vec3 offset = gap.x * ahead + gap.y * round;
        float texel = 0.004 + 0.004 * fract(seed * 13.0);
        vec2 q = vec2(dot(offset, right), dot(offset, up)) / texel + 3.5;
        if (any(lessThan(q, vec2(-1.0))) || any(greaterThan(q, vec2(8.0)))) {
            continue;
        }
        vec2 low = floor(q);
        vec2 f = clamp((q - low - 0.5) * max(texel / PIX, 1.0) + 0.5, 0.0, 1.0);
        uvec2 gm = GLYPHS[int(fract(seed * 251.0) * 59.0)];
        float shape = mix(mix(leyPixel(gm, low), leyPixel(gm, low + vec2(1.0, 0.0)), f.x),
                mix(leyPixel(gm, low + vec2(0.0, 1.0)), leyPixel(gm, low + vec2(1.0, 1.0)), f.x), f.y);
        result = max(result, weight * shape * (0.6 + 0.4 * fract(seed * 29.0)));
    }
    return result;
}

vec3 leyInside(vec3 d) {
    if (LeyFlow.w <= 0.0) {
        return vec3(0.0);
    }
    vec3 t = LeyFlow.xyz;
    vec3 a = normalize(cross(t, abs(t.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
    vec3 b = cross(t, a);
    float c = dot(d, t);
    float s = sqrt(max(1.0 - c * c, 1.0e-6));
    float angle = atan(dot(d, b), dot(d, a)) / 6.28318530 + 0.5;
    float x = 0.5 * log((1.0 + clamp(c, -0.9999, 0.9999)) / (1.0 - clamp(c, -0.9999, 0.9999)));
    vec2 near = leyFlight(x, angle, s, 10.0, 74.0, 1200.0, 0.0);
    vec2 mid = leyFlight(x, angle, s, 20.0, 106.0, -1800.0, 17.0);
    vec2 back = leyFlight(x, angle, s, 34.0, 146.0, 2400.0, 41.0);
    float dots = max(near.x, max(0.75 * mid.x, 0.55 * back.x));
    float squares = min(max(near.y, max(0.85 * mid.y, 0.7 * back.y)) * 1.3, 1.0);
    squares = max(squares, leyGlyphs(d, (t - d * c) / s, cross(t, d) / s, x, angle, s));
    float far = x * 20.0 + LeyTravel;
    float swell = 0.65 + 0.35 * sin((far - GameTime * 1200.0) * 0.09 + angle * 12.56637061) * sin((far + GameTime * 1000.0) * 0.057 - angle * 18.84955592);
    return (BASE * (2.2 * dots + 0.22 * swell) * (1.0 - squares) + RUBY * squares) * smoothstep(0.03, 0.1, s) * LeyFlow.w;
}

vec3 leyStreaks(vec3 d) {
    if (Broken >= 8.0) {
        return vec3(0.0);
    }
    vec2 outside = leyStrands(d) * (1.0 - LeyFlow.w);
    return max(leyInside(d) * nullVoidK(), BASE * (2.2 * outside.x + 0.22 * outside.y) * nullDotK());
}
#endif

float runeValueBase(vec3 d, int layer, float occ, uint salt) {
    float nk = nullRuneK();
    if (nk <= 0.0) {
        return 0.0;
    }
#ifdef GUIDED
    if (Guide.w > 0.0) {
        return runeValueBaseRaw(guideWarp(d), layer, occ, salt) * guideGain(d) * nk * (1.0 - LeyFlow.w);
    }
#endif
    return runeValueBaseRaw(d, layer, occ, salt) * nk * (1.0 - LeyFlow.w);
}

float runeValue(vec3 d, int layer, float occ) {
    if (occ <= 0.0) {
        return 0.0;
    }
    return runeValueBase(d, layer, occ, 0u);
}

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

vec3 SCREEN_UP = vec3(0.0, 1.0, 0.0);
vec3 DOT_UP = vec3(0.0, 1.0, 0.0);

float dotSquare(vec3 p, vec3 fj, float rr, float soft) {
    vec3 n = normalize(p);
    vec3 up = DOT_UP - n * dot(DOT_UP, n);
    up = dot(up, up) > 1.0e-6 ? normalize(up) : vec3(1.0, 0.0, 0.0);
    vec3 side = cross(n, up);
    float depth = dot(fj, n);
    float size = sqrt(max(rr * rr - depth * depth, 0.0)) * 0.85;
    return clamp((size - max(abs(dot(fj, side)), abs(dot(fj, up)))) * soft, 0.0, 1.0);
}

float dotVal(vec3 p, int layer, float k, float G) {
    vec3 q = p * G;
    vec3 c = floor(q);
    uint ht = hash3(uint(int(c.x)), uint(int(c.y)), uint(int(c.z)), PD[layer]);

    float v = 0.0;
    bool solid = false;
    if (rnd(ht) < 0.30) {
        v = min(0.004 - log(1.0 - rnd(pcg(ht + 1u))) * 0.045, 0.12) * nullHazeK() * (1.0 - LeyFlow.w);
    }
    if (!NO_DOTS) {
        uint hb = pcg(ht + 3u);
        if (float(hb & 65535u) < 0.026 * 65536.0) {
            float lit = (0.25 + 0.65 * float(hb >> 16) * (1.0 / 65536.0)) * nullDotK();
            solid = lit > v;
            v = max(v, lit);
        }
    }
    if (v <= 0.0) {
        return 0.0;
    }
    vec3 f = q - c;
    uint hp = pcg(ht + 5u);
    vec3 j = 0.25 + 0.5 * (vec3(uvec3(hp, hp >> 10u, hp >> 20u) & 1023u) + 0.5) * (1.0 / 1024.0);
    vec3 fj = f - j;
    float rr = 0.25 + 0.25 / k;
    if (solid) {
#ifdef GUIDED
        SQUARE = max(SQUARE, dotSquare(p, fj, rr, 2.0 * k) * clamp(SQUARE_WEIGHT * (0.35 + 0.75 * v), 0.0, 1.0));
        return 0.0;
#else
        return v * dotSquare(p, fj, rr, 2.0 * k);
#endif
    }
    float dist2 = dot(fj, fj);
    if (dist2 >= rr * rr) {
        return 0.0;
    }
#if defined(FANCY)
    float al = clamp((rr * rr - dist2) * (1.25 * k / rr), 0.0, 1.0);
#else
    float al = clamp((rr - sqrt(dist2)) * (2.0 * k), 0.0, 1.0);
#endif
    return v * al;
}

const vec3 NULL_PURPLE = vec3(0.6200, 0.1600, 1.0000);
const vec3 NULL_BASE = vec3(0.0550, 0.0100, 0.1100);
const vec3 NULL_DEEP = vec3(0.0900, 0.0150, 0.1900);

uniform mat4 NullCoresA;
uniform mat4 NullCoresB;
uniform mat4 NullWellsA;
uniform mat4 NullWellsB;

float wellMiss(vec3 d, vec3 centre) {
    vec3 c = centre * vec3(1.0, 2.5, 1.0);
    vec3 r = normalize(d * vec3(1.0, 2.5, 1.0));
    return length(c - r * max(dot(c, r), 0.0));
}

float nullWell(vec3 d, vec4 well) {
    if (well.w <= 0.0) {
        return 0.0;
    }
    float radius = floor(well.w) * 0.1;
    return 1.0 - clamp((wellMiss(d, well.xyz) - radius) / 48.0, 0.0, 1.0);
}

float nullSeed(vec3 d, vec4 well) {
    if (well.w <= 0.0) {
        return 0.0;
    }
    float radius = floor(well.w) * 0.1;
    return (1.0 - smoothstep(radius * 0.22, radius * 0.35, wellMiss(d, well.xyz))) * fract(well.w) / 0.99;
}

float nullWells(vec3 d) {
    float deepest = 0.0;
    for (int i = 0; i < 4; i++) {
        deepest = max(deepest, max(nullWell(d, NullWellsA[i]), nullWell(d, NullWellsB[i])));
    }
    return deepest;
}

float nullCore(vec3 d, vec4 core) {
    if (core.w <= 0.0) {
        return 0.0;
    }
    float miss = length(core.xyz - d * max(dot(core.xyz, d), 0.0));
    return (1.0 - smoothstep(2.8, 8.0, miss)) * core.w;
}

float nullNoise(vec3 p) {
    vec3 c = floor(p);
    vec3 f = p - c;
    f = f * f * (3.0 - 2.0 * f);
    float v[8];
    for (int i = 0; i < 8; i++) {
        ivec3 o = ivec3(c) + ivec3(i & 1, (i >> 1) & 1, i >> 2);
        v[i] = rnd(hash3(uint(o.x), uint(o.y), uint(o.z), BG));
    }
    return mix(mix(mix(v[0], v[1], f.x), mix(v[2], v[3], f.x), f.y), mix(mix(v[4], v[5], f.x), mix(v[6], v[7], f.x), f.y), f.z);
}

float nullShards(vec3 d, vec3 side, vec3 up, int layer) {
    float grid = ScaleB[layer].w * (0.30 + 0.10 * float(layer));
    float fall = 420.0 + 240.0 * float(layer);
    vec3 q = d * grid + vec3(0.0, GameTime * fall, 0.0);
    vec3 home = floor(q);
    // A shard is longer than its cell, so also look in the neighbouring cells along its long axis
    vec3 a = abs(up);
    vec3 along = a.y >= a.x && a.y >= a.z ? vec3(0.0, 1.0, 0.0) : (a.x >= a.z ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 0.0, 1.0));
    float v = 0.0;
    for (int k = -1; k <= 1; k++) {
        vec3 c = home + along * float(k);
        uint h = hash3(uint(int(c.x)), uint(int(mod(c.y, fall))), uint(int(c.z)), PD[layer + 1]);
        if (rnd(h) >= 0.09) {
            continue;
        }
        uint hp = pcg(h + 5u);
        vec3 o = q - c - (0.38 + 0.24 * (vec3(uvec3(hp, hp >> 10u, hp >> 20u) & 1023u) * (1.0 / 1023.0)));
        float shape = (abs(dot(o, side)) + abs(dot(o, up))) / 0.17;
        float near = clamp(1.0 - abs(dot(o, d)) / 0.4, 0.0, 1.0);
        float pulse = sin(GameTime * PI * 300.0 + rnd(pcg(h + 9u)) * PI);
        v = max(v, clamp((1.0 - shape) * 3.0, 0.0, 1.0) * near * (0.15 + 0.85 * pulse * pulse));
    }
    return v;
}

float nullMotes(vec3 d) {
    float v = 0.0;
    for (int layer = 0; layer < 1; layer++) {
        float fall = 240.0 + 180.0 * float(layer);
        vec3 q = d * (55.0 + 40.0 * float(layer)) + vec3(0.0, GameTime * fall, 0.0);
        vec3 c = floor(q);
        uint h = hash3(uint(int(c.x)), uint(int(mod(c.y, fall))), uint(int(c.z)), 1779033703u + uint(layer));
        if (rnd(h) >= 0.18) {
            continue;
        }
        uint hp = pcg(h + 5u);
        vec3 j = 0.3 + 0.4 * (vec3(uvec3(hp, hp >> 10u, hp >> 20u) & 1023u) * (1.0 / 1023.0));
        float al = clamp(1.0 - length(q - c - j) / 0.34, 0.0, 1.0);
        v += al * (0.2 + 0.5 * rnd(pcg(h + 9u)));
    }
    return v;
}

float nullGlow(vec3 d, vec4 core) {
    if (core.w <= 0.0) {
        return 0.0;
    }
    float miss = length(core.xyz - d * max(dot(core.xyz, d), 0.0)) / 2.5;
    float fall = max(1.0 - miss * miss, 0.0);
    return fall * fall * sqrt(fall) * core.w;
}

vec3 nullField(vec3 d, float zoom) {
    float angle = GameTime * TAU * 3.0;
    vec3 turned = vec3(d.x * cos(angle) - d.z * sin(angle), d.y, d.x * sin(angle) + d.z * cos(angle));
    float cloud = nullNoise(turned * (3.5 * zoom)) * 0.65 + nullNoise(turned * (8.0 * zoom)) * 0.35;
    float smoke = smoothstep(0.42, 0.78, cloud) * RV_HAZE;
    vec3 side = cross(d, vec3(0.0, 1.0, 0.0));
    side = dot(side, side) > 1.0e-6 ? normalize(side) : vec3(1.0, 0.0, 0.0);
    vec3 up = cross(side, d);
    float shards = NO_DOTS ? 0.0 : (nullShards(d, side, up, 0) + 0.6 * nullShards(d, side, up, 1)) * RV_DOT;
    return (NULL_BASE * RV_BG + NULL_DEEP * smoke + NULL_PURPLE * (shards * 1.4 + (NO_DOTS ? 0.0 : nullMotes(d) * (0.25 + 0.75 * smoke) * RV_DOT)));
}

vec3 nullThings(vec3 d, float broken) {
    float n = 0.0;
    float glow = 0.0;
    for (int i = 0; i < 4; i++) {
        glow += nullGlow(d, NullCoresA[i]) + nullGlow(d, NullCoresB[i]);
        n = max(n, max(nullCore(d, NullCoresA[i]), nullCore(d, NullCoresB[i])));
    }
    for (int i = 0; i < 4; i++) {
        n = max(n, max(nullSeed(d, NullWellsA[i]), nullSeed(d, NullWellsB[i])));
    }
    if (n <= 0.0 || broken >= 7.0) {
        return vec3(0.0);
    }
    return nullField(d, 1.0) * n + vec3(0.50, 0.18, 0.85) * (0.35 * glow);
}

vec3 rubinatedBackground(vec3 d) {
    return BASE * 0.475 * RV_BG;
}

float runeValueFastRaw(vec3 d, int layer, float occ, uint salt) {
    if (occ <= 0.0) {
        return 0.0;
    }
    int si = SCALE_IDX[layer];
    vec4 sa = ScaleA[si];
    float TA = sa.x;
    float invTA = sa.y;
    float nr = sa.z;
    float dth = sa.w;

    vec3 dl = d * FRAME[layer];
    float sinT = length(dl.xy);
    float theta = acos(clamp(dl.z, -1.0, 1.0));
    float rowf = theta * ScaleB[si].x;
    float row = floor(rowf);
    if (row < 3.0 || row > nr - 4.0) {
        return 0.0;
    }
    float thMid = (row + 0.5) * dth;
    float sM = sin(thMid);
    float nCells = max(1.0, floor(TAU * sM / dth + 0.5));
    float colf = (fatan2(dl.y, dl.x) * (1.0 / TAU) + 0.5) * nCells;
    float col = min(floor(colf), nCells - 1.0);

    float invN = 1.0 / nCells;
    float W = (TAU * invN) * sinT * invTA;
    float H = dth * invTA;
    vec2 q = vec2((0.5 - (colf - col)) * W, (rowf - row - 0.5) * H);
    if (abs(q.x) >= 9.3 || abs(q.y) >= 9.3) {
        return 0.0;
    }

    uint hc = 0u;
    float fade = 0.0;
    bool cached = false;
#ifdef CELL_CACHE
    if (CellOn > 0.5) {
        vec4 tx = texelFetch(CellData, ivec2(int(col), int(CellRows) * (CELL_GRP * 8 + layer) + int(row)), 0);
        if (tx.a <= 0.0) {
            return 0.0;
        }
        float hb = floor(tx.a * (1.0 / 65536.0));
        hc = (uint(tx.z) << 8) | uint(hb);
        fade = (tx.a - hb * 65536.0) * (1.0 / 65535.0);
        cached = true;
    }
#endif
    if (!cached) {
        uint h0 = hash3(uint(int(col)), uint(int(row)), 0u, PRZ[layer] ^ salt);
        int li = int(h0 % 6u);
        float len = LENS[li];
        float a = GameTime * 24000.0 + rnd(pcg(h0 + 7u)) * len;
        float cidx = floor(a * INV_LENS[li]);
        float age = a - cidx * len;
        float cm = cidx - CYCLES[li] * floor(cidx * INV_CYCLES[li]);
        hc = pcg(h0 ^ (uint(cm) * 2654435761u));
        if (rnd(hc) >= occ || age >= mix(0.75, 1.0, FILL) * len) {
            return 0.0;
        }
        fade = mix(clamp(1.0 - (age - 0.5 * len) * (4.0 * INV_LENS[li]), 0.0, 1.0), 1.0, FILL);
    }

    float phC = ((col + 0.5) * invN - 0.5) * TAU;
    vec3 an = FRAME[layer] * vec3(sM * cos(phC), sM * sin(phC), cos(thMid));
    float dn = dot(d, an);
    if (dn <= 0.5) {
        return 0.0;
    }
    float l1s = an.x * an.x + an.z * an.z;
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
    ivec2 gc = ivec2(floor(vec2(ex, -ey) * (invTA / dn) + 4.0));
    if (gc.x < -1 || gc.x > 8 || gc.y < -1 || gc.y > 8) {
        return 0.0;
    }

    uint hg = pcg(hc + 1u);
    uint pick = hg >> 16;
    int gi = pick < 6554u ? int((pick * 32u) / 6554u) : 32 + int(((pick - 6554u) * 27u) / 58982u);
    uvec2 gm = GLYPHS[gi];
    uvec4 hm = HALO[gi];
    float br = 0.55 + 0.45 * float(hg & 65535u) * (1.0 / 65536.0);
    return runeCell(gm, hm, gc.x, gc.y, br, hc) * fade;
}

float runeValueFast(vec3 d, int layer, float occ, uint salt) {
    float nk = nullRuneK();
    if (nk <= 0.0) {
        return 0.0;
    }
#ifdef GUIDED
    if (Guide.w > 0.0) {
        return runeValueFastRaw(guideWarp(d), layer, occ, salt) * guideGain(d) * nk * (1.0 - LeyFlow.w);
    }
#endif
    return runeValueFastRaw(d, layer, occ, salt) * nk * (1.0 - LeyFlow.w);
}

float hazeSample(vec3 d, int hi, vec4 sp, float k0, float k1) {
    if (NK_HAZE <= 0.0 && NK_DOT <= 0.0) {
        return 0.0;
    }
    float haze = 0.0;
    if (k0 > 0.0 || k1 > 0.0) {
        vec3 a = AXIS[hi];
        vec3 axisCrossD = cross(a, d);
        vec3 axisProjection = a * dot(a, d);
        float k = SCALE[hi];
        float G = ScaleB[SCALE_IDX[hi]].w;
        vec3 upCross = cross(a, SCREEN_UP);
        vec3 upProjection = a * dot(a, SCREEN_UP);
        if (k0 > 0.0) {
            DOT_UP = SCREEN_UP * sp.x + upCross * sp.y + upProjection * (1.0 - sp.x);
            SQUARE_WEIGHT = k0;
            haze += k0 * dotVal(d * sp.x + axisCrossD * sp.y + axisProjection * (1.0 - sp.x), hi, k, G);
        }
        if (k1 > 0.0) {
            DOT_UP = SCREEN_UP * sp.z + upCross * sp.w + upProjection * (1.0 - sp.z);
            SQUARE_WEIGHT = k1;
            haze += k1 * dotVal(d * sp.z + axisCrossD * sp.w + axisProjection * (1.0 - sp.z), hi, k, G);
        }
    }
    return haze;
}

float hazeGuided(vec3 d, int hi, vec4 sp, float k0, float k1) {
#ifdef GUIDED
    if (Guide.w > 0.0) {
        return hazeSample(guideWarp(d), hi, sp, k0, k1) * guideGain(d);
    }
#endif
    return hazeSample(d, hi, sp, k0, k1);
}

#if defined(FAST)
const int[] FAST_HAZE = int[](0, 5, 7);
const int[] FAST_RUNE = int[](0, 4);

float dotValFast(vec3 p, int layer, float k, float G) {
    vec3 q = p * G;
    vec3 c = floor(q);
    uint ht = hash3(uint(int(c.x)), uint(int(c.y)), uint(int(c.z)), PD[layer]);

    float v = 0.0;
    if (NO_DOTS) {
        if ((ht & 1023u) < 307u) {
            float u = float((ht >> 10u) & 1023u) * (1.0 / 1024.0);
            v = (0.004 + 0.116 * u * u) * nullHazeK();
        }
    } else if (((ht >> 20u) & 255u) < 7u) {
        v = (0.25 + 0.65 * (float(ht >> 28u) + 0.5) * (1.0 / 16.0)) * nullDotK();
    }
    if (v <= 0.0) {
        return 0.0;
    }
    uint hp = pcg(ht);
    vec3 j = 0.25 + 0.5 * (vec3(uvec3(hp, hp >> 10u, hp >> 20u) & 1023u) + 0.5) * (1.0 / 1024.0);
    vec3 fj = q - c - j;
    float rr = 0.25 + 0.25 / k;
    if (!NO_DOTS) {
#ifdef GUIDED
        SQUARE = max(SQUARE, dotSquare(p, fj, rr, 2.0 * k) * clamp(0.35 + 0.75 * v, 0.0, 1.0));
        return 0.0;
#else
        return v * dotSquare(p, fj, rr, 2.0 * k);
#endif
    }
    float rr2 = rr * rr;
    float dist2 = dot(fj, fj);
    if (dist2 >= rr2) {
        return 0.0;
    }
    return v * clamp((rr2 - dist2) * (k / rr), 0.0, 1.0);
}

float fastHazeAt(vec3 d, int g) {
    if (NK_HAZE <= 0.0 && NK_DOT <= 0.0) {
        return 0.0;
    }
    int hi = FAST_HAZE[g];
    float k = SCALE[hi];
    vec3 a = AXIS[hi];
    vec2 r = Rot[g];
    vec3 p = d * r.x + cross(a, d) * r.y + a * (dot(a, d) * (1.0 - r.x));
    DOT_UP = SCREEN_UP * r.x + cross(a, SCREEN_UP) * r.y + a * (dot(a, SCREEN_UP) * (1.0 - r.x));
    return dotValFast(p, hi, k, ScaleB[SCALE_IDX[hi]].w);
}

void fastHazeLayer(inout vec3 color, vec3 d, int g) {
    float haze;
#ifdef GUIDED
    if (Guide.w > 0.0) {
        haze = fastHazeAt(guideWarp(d), g) * guideGain(d);
    } else {
        haze = fastHazeAt(d, g);
    }
#else
    haze = fastHazeAt(d, g);
#endif
    color += COLORS[FAST_HAZE[g]] * haze;
}

void fastRuneLayer(inout vec3 color, vec3 d, float culled, int g) {
    int ri = FAST_RUNE[g];
    if (float((ri * 13) % 32) >= culled) {
        color += COLORS[ri] * runeValueFast(d, ri, OCC, 0u);
    }
}

vec3 rubinatedLayers(vec3 d, float culled, float broken) {
    vec3 color = vec3(0.0);
    if (broken < 7.0) {
        fastHazeLayer(color, d, 0);
        fastHazeLayer(color, d, 1);
        fastHazeLayer(color, d, 2);
    }
    fastRuneLayer(color, d, culled, 0);
    fastRuneLayer(color, d, culled, 1);
    return color;
}
#elif defined(FANCY)
void fancyLayer(inout vec3 color, vec3 d, float culled, float broken, int g) {
    float k0 = broken >= 7.0 ? 0.0 : Fade[g];
    float k1 = broken >= 7.0 ? 0.0 : 1.0 - Fade[g];
    vec4 sp = Spin[g];

    int hi = (g & 1) == 0 ? g : g + 4;
    float haze = hazeGuided(d, hi, sp, k0, k1);
    color += COLORS[hi] * haze;

    int ri = g * 2;
    float rv = float((ri * 13) % 32) < culled ? 0.0 : runeValue(d, ri, OCC);
    color += COLORS[ri] * rv;
}

vec3 rubinatedLayers(vec3 d, float culled, float broken) {
    vec3 color = vec3(0.0);
    fancyLayer(color, d, culled, broken, 0);
    fancyLayer(color, d, culled, broken, 1);
    fancyLayer(color, d, culled, broken, 2);
    fancyLayer(color, d, culled, broken, 3);
    return color;
}
#else
void baseLayer(inout vec3 color, vec3 d, float culled, float broken, int i) {
    float k0 = broken >= 7.0 ? 0.0 : Fade[i & 3];
    float k1 = broken >= 7.0 ? 0.0 : 1.0 - Fade[i & 3];
    vec4 sp = Spin[i & 3];
    float haze = hazeGuided(d, i, sp, k0, k1);
    float rv = float((i * 13) % 32) < culled ? 0.0 : runeValue(d, i, OCC);
    color += COLORS[i] * max(rv, haze);
}

vec3 rubinatedLayers(vec3 d, float culled, float broken) {
    vec3 color = vec3(0.0);
    baseLayer(color, d, culled, broken, 0);
    baseLayer(color, d, culled, broken, 4);
    baseLayer(color, d, culled, broken, 1);
    baseLayer(color, d, culled, broken, 5);
    baseLayer(color, d, culled, broken, 2);
    baseLayer(color, d, culled, broken, 6);
    baseLayer(color, d, culled, broken, 3);
    baseLayer(color, d, culled, broken, 7);
    return color;
}
#endif
