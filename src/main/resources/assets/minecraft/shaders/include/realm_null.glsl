float NULLD = 0.0;
const float NULL_REACH = 320.0;
const float NULL_FOG = 40.0;
#if defined(FAST)
const int NULL_STEPS = 8;
#elif defined(FANCY)
const int NULL_STEPS = 12;
#else
const int NULL_STEPS = 20;
#endif

const uint BG = 4137349425u;
// Own-position depth only forces a global fade once the player is nearly in the core;
// before that the per-direction ray depth decides, so the world side keeps its dots.
float nullSelf(float own) {
    return own * smoothstep(0.55, 0.95, own);
}

void setNullDepth(float v) {
    NULLD = v;
    NK_RUNE = 1.0 - smoothstep(0.10, 0.50, v);
    NK_DOT = 1.0 - smoothstep(0.35, 0.88, v);
    NK_HAZE = 1.0 - smoothstep(0.50, 0.97, v);
    NK_VOID = 1.0 - smoothstep(0.60, 0.995, v);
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
        deepest = max(deepest, fieldCell(field, camera + d * (s / NULL_CELL), jitter).r * weight);
    }
    return deepest;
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

#if defined(FAST)
vec3 nullField(vec3 d, float zoom) {
    float smoke = 0.35 * RV_HAZE;
    float motes = NO_DOTS ? 0.0 : nullMotes(d) * (0.25 + 0.75 * smoke) * RV_DOT;
    return NULL_BASE * RV_BG + NULL_DEEP * smoke + NULL_PURPLE * motes;
}
#else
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

#if defined(FANCY)
vec3 nullField(vec3 d, float zoom) {
    float angle = GameTime * TAU * 3.0;
    vec3 turned = vec3(d.x * cos(angle) - d.z * sin(angle), d.y, d.x * sin(angle) + d.z * cos(angle));
    float cloud = nullNoise(turned * (3.5 * zoom)) * 0.8 + 0.1;
    float smoke = smoothstep(0.42, 0.78, cloud) * RV_HAZE;
    vec3 side = cross(d, vec3(0.0, 1.0, 0.0));
    side = dot(side, side) > 1.0e-6 ? normalize(side) : vec3(1.0, 0.0, 0.0);
    vec3 up = cross(side, d);
    float shards = NO_DOTS ? 0.0 : 1.3 * nullShards(d, side, up, 0) * RV_DOT;
    return (NULL_BASE * RV_BG + NULL_DEEP * smoke + NULL_PURPLE * (shards * 1.4 + (NO_DOTS ? 0.0 : nullMotes(d) * (0.25 + 0.75 * smoke) * RV_DOT)));
}
#else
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
#endif
#endif

vec3 nullThings(vec3 d, float broken) {
    float n = 0.0;
    float glow = 0.0;
    for (int i = 0; i < 4; i++) {
        glow += nullGlow(d, NullCoresA[i]) + nullGlow(d, NullCoresB[i]);
        n = max(n, max(nullCore(d, NullCoresA[i]), nullCore(d, NullCoresB[i])));
    }
    if (n <= 0.0 || broken >= 7.0) {
        return vec3(0.0);
    }
    return nullField(d, 1.0) * n + vec3(0.50, 0.18, 0.85) * (0.35 * glow);
}
