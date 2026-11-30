#version 150

uniform float GameTime;

in vec3 Position;

out vec2 uv;
flat out vec4 Fade[4];
flat out vec4 Spin[8];

#moj_import <rubinated_drift.glsl>

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv = Position.xy * 0.5 + 0.5;

    rubinatedDrift(GameTime);
}
