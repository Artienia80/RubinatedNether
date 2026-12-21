#version 150

uniform sampler2D DepthSampler;
uniform mat4 InverseProjection;
uniform float Radius;
uniform float Strength;

in vec2 ndc;

out vec4 fragColor;

void main() {
    float depth = texture(DepthSampler, ndc * 0.5 + 0.5).r;
    vec4 view = InverseProjection * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    float dist = depth >= 1.0 ? 1.0e9 : length(view.xyz / view.w);
    fragColor = vec4(0.0, 0.0, 0.0, Strength * smoothstep(Radius - 6.0, Radius + 0.001, dist));
}
