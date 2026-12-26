#version 150

uniform sampler2D DepthSampler;
uniform sampler2D LowSampler;
uniform mat4 ProjMat;
uniform mat4 InvProjMat;
uniform vec4 Params;

in vec2 uv;

out vec4 fragColor;


// Catmull-Rom through five bilinear taps, clamped to the four nearest texels so edges do not ring
vec3 upscale(vec2 at) {
    vec2 size = vec2(textureSize(LowSampler, 0));
    vec2 pos = at * size;
    vec2 base = floor(pos - 0.5) + 0.5;
    vec2 f = pos - base;
    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));
    vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
    vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));
    vec2 w3 = f * f * (-0.5 + 0.5 * f);
    vec2 w12 = w1 + w2;
    vec2 t0 = (base - 1.0) / size;
    vec2 t12 = (base + w2 / w12) / size;
    vec2 t3 = (base + 2.0) / size;
    vec3 sum = texture(LowSampler, vec2(t12.x, t0.y)).rgb * (w12.x * w0.y)
            + texture(LowSampler, vec2(t0.x, t12.y)).rgb * (w0.x * w12.y)
            + texture(LowSampler, t12).rgb * (w12.x * w12.y)
            + texture(LowSampler, vec2(t3.x, t12.y)).rgb * (w3.x * w12.y)
            + texture(LowSampler, vec2(t12.x, t3.y)).rgb * (w12.x * w3.y);
    float total = w12.x * (w0.y + w12.y + w3.y) + w12.y * (w0.x + w3.x);
    ivec2 i = ivec2(base - 0.5);
    ivec2 last = ivec2(size) - 1;
    vec3 a = texelFetch(LowSampler, clamp(i, ivec2(0), last), 0).rgb;
    vec3 b = texelFetch(LowSampler, clamp(i + ivec2(1, 0), ivec2(0), last), 0).rgb;
    vec3 c = texelFetch(LowSampler, clamp(i + ivec2(0, 1), ivec2(0), last), 0).rgb;
    vec3 d = texelFetch(LowSampler, clamp(i + ivec2(1, 1), ivec2(0), last), 0).rgb;
    return clamp(sum / total, min(min(a, b), min(c, d)), max(max(a, b), max(c, d)));
}

void main() {
    float depth = texture(DepthSampler, uv).r;
    bool sky = depth >= 1.0;
    vec4 vp = InvProjMat * vec4(uv * 2.0 - 1.0, sky ? 1.0 : depth * 2.0 - 1.0, 1.0);
    vec3 viewPos = vp.xyz / vp.w;
    float dist = sky ? 1.0e9 : length(viewPos);
    float outDepth = 1.0;
    if (dist <= Params.w) {
        if (dist > Params.z) {
            discard;
        }
    } else {
        vec4 shell = ProjMat * vec4(normalize(viewPos) * Params.w, 1.0);
        outDepth = shell.z / shell.w * 0.5 + 0.5;
    }
    fragColor = vec4(upscale(uv), 1.0);
    gl_FragDepth = outDepth;
}
