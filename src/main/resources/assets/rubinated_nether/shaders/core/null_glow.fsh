#version 150

uniform mat4 InverseProjection;
uniform mat4 InverseView;
uniform vec3 Centre;
uniform float Radius;
uniform float Reveal;

in vec2 ndc;

out vec4 fragColor;

const vec3 TINT = vec3(0.50, 0.18, 0.85);
const float STRENGTH = 0.35;
const int STEPS = 16;

void main() {
    vec4 near = InverseProjection * vec4(ndc, -1.0, 1.0);
    vec4 far = InverseProjection * vec4(ndc, 1.0, 1.0);
    vec3 ray = normalize((InverseView * vec4(far.xyz / far.w - near.xyz / near.w, 0.0)).xyz);
    vec3 origin = ((InverseView * vec4(near.xyz / near.w, 1.0)).xyz - Centre) / Radius;
    vec3 direction = ray / Radius;
    float a = dot(direction, direction);
    float b = dot(origin, direction);
    float h = b * b - a * (dot(origin, origin) - 1.0);
    if (h <= 0.0) discard;
    float enter = max((-b - sqrt(h)) / a, 0.0);
    float leave = (-b + sqrt(h)) / a;
    if (leave <= enter) discard;
    float stride = (leave - enter) / float(STEPS);
    float sum = 0.0;
    for (int i = 0; i < STEPS; i++) {
        vec3 p = origin + direction * (enter + stride * (float(i) + 0.5));
        float fall = max(1.0 - dot(p, p), 0.0);
        sum += fall * fall;
    }
    float glow = sum * stride * sqrt(a) * 0.9375;
    fragColor = vec4(TINT, glow * STRENGTH * Reveal);
}
