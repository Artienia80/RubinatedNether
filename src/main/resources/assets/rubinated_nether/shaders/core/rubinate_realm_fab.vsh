#version 150

uniform float GameTime;
uniform float BaseTan;
uniform vec2 ScreenSize;
uniform float Progress;

in vec3 Position;

out vec2 uv;
flat out float Fade[4];
flat out vec4 Spin[4];

flat out vec4 ScaleA[3];
flat out vec4 ScaleB[3];
flat out float ExtraO[24];

#moj_import <rubinated_drift.glsl>
#moj_import <rubinated_scales.glsl>
#moj_import <rubinated_extra.glsl>

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv = Position.xy * 0.5 + 0.5;

    rubinatedDrift(GameTime);
    rubinatedScales(2.0 * BaseTan / ScreenSize.y);
    rubinatedExtra(Progress);
}
