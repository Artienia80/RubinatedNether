uniform mat4 LeyFrom0;
uniform mat4 LeyFrom1;
uniform mat4 LeyFrom2;
uniform mat4 LeyTo0;
uniform mat4 LeyTo1;
uniform mat4 LeyTo2;

bool leyReaches(vec3 c, float spread, vec4 from, vec4 to) {
    float wide = abs(to.w);
    if (wide == 0.0) {
        return false;
    }
    vec3 e = to.xyz - from.xyz;
    vec3 q = from.xyz - c * dot(from.xyz, c);
    vec3 f = e - c * dot(e, c);
    vec3 p = from.xyz + e * clamp(-dot(q, f) / max(dot(f, f), 1.0e-6), 0.0, 1.0);
    vec3 o = from.xyz + e * clamp(-dot(from.xyz, e) / max(dot(e, e), 1.0e-6), 0.0, 1.0);
    float gap = min(length(p - c * max(dot(p, c), 0.0)), length(o));
    float far = max(length(from.xyz), length(to.xyz)) + wide;
    return gap <= wide * 1.01 + far * spread;
}

uint leyCull(vec3 c, float spread) {
    uint mask = 0u;
    for (int i = 0; i < 4; i++) {
        if (leyReaches(c, spread, LeyFrom0[i], LeyTo0[i])) {
            mask |= 1u << uint(i * 3 + 0);
        }
        if (leyReaches(c, spread, LeyFrom1[i], LeyTo1[i])) {
            mask |= 1u << uint(i * 3 + 1);
        }
        if (leyReaches(c, spread, LeyFrom2[i], LeyTo2[i])) {
            mask |= 1u << uint(i * 3 + 2);
        }
    }
    return mask;
}
