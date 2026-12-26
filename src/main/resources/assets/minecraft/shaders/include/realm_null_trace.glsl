const float NULL_REACH = 320.0;
#ifdef MARCH_LOW
const int NULL_STEPS = 14;
#else
const int NULL_STEPS = 18;
#endif

float nullDepthAlong(sampler2D field, vec3 camera, vec3 d) {
    float stride = NULL_REACH / float(NULL_STEPS);
    float deepest = 0.0;
    float jitter = 0.5;
    for (int i = 0; i < NULL_STEPS; i++) {
        float s = (float(i) + jitter) * stride;
        if (abs(d.y) * s >= 224.0) {
            break;
        }
        float weight = (1.0 - smoothstep(176.0, 224.0, abs(d.y) * s)) * (1.0 - smoothstep(256.0, NULL_REACH, s));
        if (weight <= deepest) {
            break;
        }
        deepest = max(deepest, fieldCell(field, camera + d * (s / NULL_CELL), jitter).r * weight);
    }
    return deepest;
}
