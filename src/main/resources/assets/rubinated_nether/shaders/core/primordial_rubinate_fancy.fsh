#version 150

#define FANCY

uniform float GameTime;
uniform vec2 ScreenSize;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float PixOverride;
uniform float BaseTan;
uniform float NullTint;

in vec3 viewDir;
flat in float Fade[4];
flat in vec4 Spin[4];
flat in vec4 ScaleA[3];
flat in vec4 ScaleB[3];

out vec4 fragColor;

#moj_import <rubinated_nether:rubinated_core.glsl>
#moj_import <rubinated_nether:realm_expanse.glsl>
#moj_import <rubinated_nether:realm_null.glsl>

const float BLOCK_OCC = 0.5;

void main() {
    vec3 d;
    if (ProjMat[3][3] < 0.5) {
        vec2 ndc = gl_FragCoord.xy / ScreenSize * 2.0 - 1.0;
        vec3 viewRay = vec3((ndc.x + ProjMat[2][0]) / ProjMat[0][0], (ndc.y + ProjMat[2][1]) / ProjMat[1][1], -1.0);
        d = normalize(viewRay * mat3(ModelViewMat));
        SCREEN_UP = normalize(vec3(0.0, 1.0, 0.0) * mat3(ModelViewMat));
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

    if (NullTint > 0.5) {
        fragColor = vec4(nullField(d, 3.0), 1.0);
        return;
    }

    fragColor = vec4(rubinatedBackground(d) + rubinatedLayers(d, 0.0, 0.0), 1.0);
}
