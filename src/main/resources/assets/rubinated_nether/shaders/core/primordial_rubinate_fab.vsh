#version 150

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ViewCenter;
uniform float GameTime;
uniform float BaseTan;
uniform float PixOverride;
uniform vec2 ScreenSize;

out vec3 viewDir;
flat out float Fade[4];
flat out vec4 Spin[4];

flat out vec4 ScaleA[3];
flat out vec4 ScaleB[3];

#moj_import <rubinated_drift.glsl>
#moj_import <rubinated_scales.glsl>

invariant gl_Position;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    viewDir = Position - ViewCenter;

    rubinatedDrift(GameTime);
    rubinatedScales(PixOverride > 0.0 ? PixOverride : (BaseTan > 0.0 ? 2.0 * BaseTan / ScreenSize.y : 2.0 / (ProjMat[1][1] * ScreenSize.y)));
}
