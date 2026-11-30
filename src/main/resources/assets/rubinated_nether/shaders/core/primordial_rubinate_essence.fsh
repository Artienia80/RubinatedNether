#version 150

uniform float GameTime;
uniform vec2 ScreenSize;
uniform mat4 ProjMat;
uniform float PixOverride;
uniform float BaseTan;

in vec3 viewDir;
flat in float UseRay;
flat in vec4 InvProj[4];
flat in vec3 ViewRot[3];
flat in vec4 Fade[4];
flat in vec4 Spin[8];

out vec4 fragColor;

#moj_import <rubinated_core.glsl>

const float BLOCK_OCC = 0.45;

void main() {
    vec3 d;
    if (UseRay > 0.5) {
        vec2 ndc = gl_FragCoord.xy / ScreenSize * 2.0 - 1.0;
        vec4 rayClip = mat4(InvProj[0], InvProj[1], InvProj[2], InvProj[3]) * vec4(ndc, 1.0, 1.0);
        d = normalize(mat3(ViewRot[0], ViewRot[1], ViewRot[2]) * normalize(rayClip.xyz / rayClip.w));
    } else {
        d = normalize(viewDir);
    }
    OCC = BLOCK_OCC;
    FILL = 0.0;
    NO_DOTS = false;
    if (PixOverride > 0.0) {
        PIX = PixOverride;
    } else if (BaseTan > 0.0) {
        PIX = 2.0 * BaseTan / ScreenSize.y;
    } else {
        PIX = 2.0 / (ProjMat[1][1] * ScreenSize.y);
    }

    fragColor = vec4(rubinatedBackground(d) + rubinatedLayers(d, 0.0, 0.0), 1.0);
}
