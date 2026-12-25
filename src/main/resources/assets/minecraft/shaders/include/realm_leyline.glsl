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

const vec3 RUBY = vec3(1.0, 0.16, 0.25);

vec3 leylineThings(vec3 color) {
    vec3 bg = BASE * 0.475 * RV_BG;
    return bg + (color - bg) * (1.0 + 2.5 * max(LEY_FRONT, LEY_BEHIND));
}

vec3 leylineGlow(vec3 color) {
    return mix(color + BASE * LEY_FRONT * (0.5 + 0.6 * (1.0 - nullVoidK())), RUBY, SQUARE * nullVoidK());
}

#ifdef GUIDED
uniform mat4 LeyField0;
uniform mat4 LeyField1;
uniform mat4 LeyField2;
uniform mat4 LeyFrom0;
uniform mat4 LeyFrom1;
uniform mat4 LeyFrom2;
uniform mat4 LeyTo0;
uniform mat4 LeyTo1;
uniform mat4 LeyTo2;

float LEY_WAY = 1.0;

float leyDriftAlong(vec2 at, float way, float t, float size, float speed, float shift) {
    at.x -= way * GameTime * speed;
    vec2 cell = floor(at / size);
    float seed = fract(sin(dot(cell, vec2(12.9898, 78.233)) + shift) * 43758.5453);
    float radius = 0.3 + 0.9 * fract(seed * 13.0);
    vec2 spot = 0.2 + 0.6 * vec2(fract(seed * 61.0), fract(seed * 127.0));
    float gap = length(at - (cell + spot) * size) / t;
    float reach = max(min(0.55 * radius / t, 0.009), 0.7 * PIX);
    return (1.0 - smoothstep(0.5 * reach, reach + 0.7 * PIX, gap)) * (0.35 + 0.65 * fract(seed * 29.0));
}

float leyDrift(vec2 at, float t, float size, float speed, float shift) {
    float idle = mod(floor(at.y / size), 2.0) * 2.0 - 1.0;
    float free = Guide.w < 1.0 ? leyDriftAlong(at, idle, t, size, speed, shift) : 0.0;
    float led = Guide.w > 0.0 ? leyDriftAlong(at, LEY_WAY, t, size, speed, shift) : 0.0;
    return mix(free, led, Guide.w);
}

float leySwell(float x) {
    float free = sin((x - GameTime * 3000.0) * 0.045) * sin((x + GameTime * 2400.0) * 0.027);
    float led = sin((x - LEY_WAY * GameTime * 3000.0) * 0.045) * sin((x - LEY_WAY * GameTime * 2400.0) * 0.027);
    return 0.65 + 0.35 * mix(free, led, Guide.w);
}

// Field strength at four points along the current strand
vec4 LEY_FIELD;

float leyField(float u, float len) {
    float x = clamp(u / len, 0.0, 1.0) * 3.0;
    if (x < 1.0) {
        return mix(LEY_FIELD.x, LEY_FIELD.y, x);
    }
    return x < 2.0 ? mix(LEY_FIELD.y, LEY_FIELD.z, x - 1.0) : mix(LEY_FIELD.z, LEY_FIELD.w, x - 2.0);
}

float leyShellDots(vec3 d, vec3 from, vec3 axis, vec3 side, vec3 up, float offset, float len, float radius, float t, float k, float miss2, float shift) {
    float half2 = radius * radius - miss2;
    if (half2 <= 0.0) {
        return 0.0;
    }
    float h = sqrt(half2 / k);
    float facing = smoothstep(0.03, 0.2, sqrt(half2) / radius * sqrt(k));
    float rows = max(2.0 * floor(radius * 2.0 * 3.14159265 / 7.0 + 0.5), 2.0);
    float result = 0.0;
#if defined(FAST)
    for (int i = 1; i < 2; i++) {
#else
    for (int i = 0; i < 2; i++) {
#endif
        float s = i == 0 ? t - h : t + h;
        if (s <= 1.0) {
            continue;
        }
        vec3 p = d * s - from;
        float u = dot(p, axis);
        if (u < 0.0 || u >= len) {
            continue;
        }
        #if defined(FAST) || defined(FANCY)
        float turn = fatan2(dot(p, up), dot(p, side)) / 6.28318530 + 0.5;
#else
        float turn = atan(dot(p, up), dot(p, side)) / 6.28318530 + 0.5;
#endif
        vec2 at = vec2((offset + u) * 2.0, turn * rows * 7.0);
        float near = smoothstep(1.0, 7.0, s) * leyFade(s) * (1.0 - smoothstep(500.0, 700.0, s));
        result = max(result, near * leyDrift(at, s * 2.0, 7.0, 12000.0, shift) * leyField(u, len));
    }
    return result * facing;
}

vec2 leyStrand(vec3 d, vec4 from, vec4 to) {
    if (to.w == 0.0) {
        return vec2(0.0);
    }
    LEY_WAY = sign(to.w);
    to.w = abs(to.w);
    vec3 axis = to.xyz - from.xyz;
    float len = length(axis);
    axis /= len;
    float b = dot(d, axis);
    float along = dot(axis, from.xyz);
    float line = length(from.xyz - axis * along);
    float reachTo = length(from.xyz - axis * clamp(along, -len, 0.0));
    float inside = (1.0 - smoothstep(1.0, 1.6, line / to.w)) * (1.0 - smoothstep(3.0 * to.w, 6.0 * to.w, reachTo));
    float k = max(1.0 - b * b, 1.0e-5);
    float t = (dot(d, from.xyz) - b * along) / k;
    float v = dot(from.xyz, normalize(cross(d, axis)));
    if (abs(v) >= to.w) {
        return vec2(0.0);
    }
    vec2 outer = vec2(0.0);
    float u = t * b - along;
    float past = max(max(-u, u - len), 0.0);
    if (inside < 1.0 && k >= 1.0e-4 && t > 8.0 && past < to.w) {
        float across = (v * v + past * past) / (to.w * to.w);
        if (across < 1.0) {
            float body = (1.0 - across) * (1.0 - across) * smoothstep(8.0, 48.0, t) * leyFade(t) * (1.0 - smoothstep(500.0, 700.0, t));
            vec2 at = vec2(from.w + u, v);
            float dots = 0.0;
            if (u >= 0.0 && u < len) {
#if defined(FAST) || defined(FANCY)
                dots = leyDrift(at, t, 7.0, 6000.0, 0.0);
#else
                dots = max(leyDrift(at, t, 7.0, 6000.0, 0.0), 0.7 * leyDrift(at + vec2(3.0, 2.0), t, 11.0, 4200.0, 17.0));
#endif
            }
            float swell = leySwell(at.x);
            outer = vec2(dots, swell) * body * leyField(u, len);
        }
    }
    if (inside <= 0.0) {
        return outer;
    }
    vec2 inner = vec2(0.0);
    float across = v * v / (to.w * to.w);
    if (across < 1.0) {
        float h = sqrt((to.w * to.w - v * v) / k);
        float lo = max(t - h, 0.0);
        float hi = t + h;
        if (abs(b) > 1.0e-4) {
            float s0 = along / b;
            float s1 = (along + len) / b;
            lo = max(lo, min(s0, s1));
            hi = min(hi, max(s0, s1));
        } else if (along > 0.0 || along < -len) {
            hi = lo;
        }
        if (hi > lo) {
            float seen = clamp((hi - lo) / min(2.0 * h, 4.0 * to.w), 0.0, 1.0);
            float mid = lo + min(0.5 * (hi - lo), 2.0 * to.w);
            float x = from.w + mid * b - along;
            float swell = leySwell(x);
            inner.y = swell * (1.0 - across) * (1.0 - across) * seen * leyFade(mid) * (1.0 - smoothstep(500.0, 700.0, mid)) * leyField(x - from.w, len);
        }
    }
    vec3 side = normalize(cross(axis, abs(axis.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
    vec3 up = cross(axis, side);
    float miss2 = v * v;
    float dots = leyShellDots(d, from.xyz, axis, side, up, from.w, len, to.w * 0.95, t, k, miss2, 0.0);
#if !defined(FAST) && !defined(FANCY)
    dots = max(dots, 0.85 * leyShellDots(d, from.xyz, axis, side, up, from.w, len, to.w * 0.68, t, k, miss2, 17.0));
#endif
    inner.x = 0.75 * dots;
    return mix(outer, inner, inside);
}

vec2 leyStrands(vec3 d) {
    vec2 level = vec2(0.0);
    for (int i = 0; i < 4; i++) {
        LEY_FIELD = LeyField0[i];
        level = max(level, leyStrand(d, LeyFrom0[i], LeyTo0[i]));
        LEY_FIELD = LeyField1[i];
        level = max(level, leyStrand(d, LeyFrom1[i], LeyTo1[i]));
        LEY_FIELD = LeyField2[i];
        level = max(level, leyStrand(d, LeyFrom2[i], LeyTo2[i]));
    }
    return level;
}

vec3 leyStreaks(vec3 d) {
    if (Broken >= 8.0) {
        return vec3(0.0);
    }
    vec2 level = leyStrands(d);
    return BASE * (2.2 * level.x + 0.22 * level.y) * nullDotK();
}
#endif
