#version 150

uniform sampler2D DepthSampler;
uniform mat4 InverseViewProjection;
uniform vec3 Center;
uniform float Radius;
uniform float Strength;

in vec2 ndc;

out vec4 fragColor;

void main() {
    float depth = texture(DepthSampler, ndc * 0.5 + 0.5).r;
    vec4 h = InverseViewProjection * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    vec3 world = h.xyz / h.w;
    vec3 dir = normalize(world);
    float len = depth >= 1.0 ? 1.0e6 : length(world);
    float surface = depth >= 1.0 ? 0.0 : 1.0 - smoothstep(Radius - 4.0, Radius, distance(world, Center));
    float b = dot(dir, Center);
    float disc = b * b - dot(Center, Center) + Radius * Radius;
    float chord = 0.0;
    if (disc > 0.0) {
        float root = sqrt(disc);
        chord = max(0.0, min(len, b + root) - max(0.0, b - root));
    }
    float haze = smoothstep(0.0, Radius, chord);
    fragColor = vec4(0.0, 0.0, 0.0, Strength * max(surface, haze));
}
