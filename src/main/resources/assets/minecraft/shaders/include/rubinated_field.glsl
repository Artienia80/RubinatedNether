const vec2 NULL_ATLAS = vec2(400.0, 200.0);

vec2 fieldSlice(sampler2D field, int slot, vec2 xz) {
    vec2 origin = vec2(float(slot % NULL_COLS) * NULL_PAD, float(slot / NULL_COLS) * NULL_PAD);
    return textureLod(field, (origin + 1.0 + xz) / NULL_ATLAS, 0.0).rg;
}

vec2 fieldCell(sampler2D field, vec3 p, float dither) {
    vec2 xz = vec2(mod(p.x, NULL_NX), mod(p.z, NULL_NZ));
    float uy = p.y - 0.5;
#if defined(FAST)
    return fieldSlice(field, int(mod(floor(uy + dither), float(NULL_NY))), xz);
#else
    float base = floor(uy);
    int k0 = int(mod(base, float(NULL_NY)));
    int k1 = (k0 + 1) % NULL_NY;
    return mix(fieldSlice(field, k0, xz), fieldSlice(field, k1, xz), uy - base);
#endif
}

float nullJitter() {
    return fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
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

const float LEY_NEAR = 320.0;
const float LEY_REACH = 1100.0;
const float LEY_DIM_FROM = 300.0;
const float LEY_FAR_CELL = 48.0;
#if defined(FAST)
const int LEY_NEAR_STEPS = 10;
const int LEY_FAR_STEPS = 8;
#elif defined(FANCY)
const int LEY_NEAR_STEPS = 18;
const int LEY_FAR_STEPS = 12;
#else
const int LEY_NEAR_STEPS = 40;
const int LEY_FAR_STEPS = 32;
#endif
float LEY_FRONT = 0.0;
float LEY_BEHIND = 0.0;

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
#if defined(FAST) || defined(FANCY)
    float phase = nullJitter();
#else
    float phase = 0.5;
#endif
    float stride = LEY_NEAR / float(LEY_NEAR_STEPS);
    for (int i = 0; i < LEY_NEAR_STEPS; i++) {
        float s = (float(i) + phase) * stride;
        if (abs(d.y) * s >= 224.0) {
            break;
        }
        vec3 p = camera + d * (s / NULL_CELL);
        vec2 here = fieldCell(field, p, phase);
        cover = max(cover, smoothstep(0.1, 0.6, here.r));
        float h = here.g * leyFade(s);
        LEY_FRONT = max(LEY_FRONT, h * (1.0 - cover));
        LEY_BEHIND = max(LEY_BEHIND, h * cover);
    }
    stride = (LEY_REACH - LEY_NEAR) / float(LEY_FAR_STEPS);
    for (int i = 0; i < LEY_FAR_STEPS; i++) {
        float s = LEY_NEAR + (float(i) + phase) * stride;
        if (abs(d.y) * s >= 640.0) {
            break;
        }
        float h = fieldCell(farField, farCamera + d * (s / LEY_FAR_CELL), phase).r * leyFade(s);
        LEY_FRONT = max(LEY_FRONT, h * (1.0 - cover));
        LEY_BEHIND = max(LEY_BEHIND, h * cover);
    }
    LEY_FRONT *= on;
    LEY_BEHIND *= on;
}
