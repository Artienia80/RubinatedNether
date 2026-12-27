#version 150

uniform float GameTime;
uniform float BaseTan;
uniform vec2 ScreenSize;
uniform float Progress;

in vec3 Position;

out vec2 uv;
out vec2 leyLevel;
out float nullRay;
flat out uint leyMask;

uniform mat4 InvProjMat;
uniform mat4 InvViewMat;
uniform sampler2D NullField;
uniform sampler2D LeyField;
uniform vec3 NullCamera;
uniform vec3 LeyCamera;
uniform float NullFieldOn;

#moj_import <rubinated_nether:realm_field.glsl>
#moj_import <rubinated_nether:realm_ley_trace.glsl>
#moj_import <rubinated_nether:realm_null_trace.glsl>
#moj_import <rubinated_nether:realm_ley_cull.glsl>
flat out float Fade[4];
flat out vec4 Spin[4];

flat out vec4 ScaleA[3];
flat out vec4 ScaleB[3];
flat out vec4 ExtraO[6];

#define ANIM_DRIFT
#define ANIM_EXTRA
#moj_import <rubinated_nether:rubinated_anim.glsl>

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv = Position.xy * 0.5 + 0.5;

    vec4 rc = InvProjMat * vec4(Position.xy, 1.0, 1.0);
    vec3 d = normalize(mat3(InvViewMat) * normalize(rc.xyz / rc.w));
    traceLeylines(NullField, NullCamera, LeyField, LeyCamera, d, NullFieldOn);
    leyLevel = vec2(LEY_FRONT, LEY_BEHIND);
    leyMask = leyCull(d, length(mat2(InvProjMat) * (2.0 / vec2(64.0, 36.0))));
    nullRay = NullFieldOn > 0.0 ? nullDepthAlong(NullField, NullCamera, d) * NullFieldOn : 0.0;

    rubinatedDrift(GameTime);
    rubinatedScales(2.0 * BaseTan / ScreenSize.y);
    rubinatedExtra(Progress);
}
