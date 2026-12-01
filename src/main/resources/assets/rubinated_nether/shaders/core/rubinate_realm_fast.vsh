#version 150

uniform float GameTime;
uniform float BaseTan;
uniform vec2 ScreenSize;

in vec3 Position;

out vec2 uv;
flat out vec2 Rot[3];

flat out vec4 ScaleA[3];
flat out vec4 ScaleB[3];

#moj_import <rubinated_spin.glsl>
#moj_import <rubinated_scales.glsl>

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv = Position.xy * 0.5 + 0.5;

    rubinatedSpin(GameTime);
    rubinatedScales(2.0 * BaseTan / ScreenSize.y);
}
