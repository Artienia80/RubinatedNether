const float NULL_CELL = 16.0;
const int NULL_NY = 32;
const int NULL_COLS = 8;
const float NULL_NX = 48.0;
const float NULL_NZ = 48.0;
const float NULL_PAD = 50.0;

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
