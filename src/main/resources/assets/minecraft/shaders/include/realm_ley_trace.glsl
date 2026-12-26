const float LEY_NEAR = 320.0;
const float LEY_REACH = 1100.0;
const float LEY_DIM_FROM = 300.0;
const float LEY_FAR_CELL = 48.0;
#ifdef MARCH_LOW
const int LEY_NEAR_STEPS = 20;
const int LEY_FAR_STEPS = 16;
#else
const int LEY_NEAR_STEPS = 28;
const int LEY_FAR_STEPS = 22;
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
    float phase = 0.5;
    float stride = LEY_NEAR / float(LEY_NEAR_STEPS);
    for (int i = 0; i < LEY_NEAR_STEPS; i++) {
        float s = (float(i) + phase) * stride;
        if (abs(d.y) * s >= 224.0) {
            break;
        }
        if (cover >= 1.0 && leyFade(s) <= LEY_BEHIND) {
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
        float fade = leyFade(s);
        if (fade * (1.0 - cover) <= LEY_FRONT && fade * cover <= LEY_BEHIND) {
            break;
        }
        float h = fieldCell(farField, farCamera + d * (s / LEY_FAR_CELL), phase).r * fade;
        LEY_FRONT = max(LEY_FRONT, h * (1.0 - cover));
        LEY_BEHIND = max(LEY_BEHIND, h * cover);
    }
    LEY_FRONT *= on;
    LEY_BEHIND *= on;
}
