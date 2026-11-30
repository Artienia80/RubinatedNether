#version 150

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ViewCenter;
uniform float GameTime;

out vec3 viewDir;
flat out float UseRay;
flat out vec4 InvProj[4];
flat out vec3 ViewRot[3];
flat out vec4 Fade[4];
flat out vec4 Spin[8];

#moj_import <rubinated_drift.glsl>

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    viewDir = Position - ViewCenter;

    UseRay = ProjMat[3][3] < 0.5 ? 1.0 : 0.0;
    mat4 invProj = inverse(ProjMat);
    mat3 viewRot = transpose(mat3(ModelViewMat));
    for (int i = 0; i < 4; i++) {
        InvProj[i] = invProj[i];
    }
    for (int i = 0; i < 3; i++) {
        ViewRot[i] = viewRot[i];
    }

    rubinatedDrift(GameTime);
}
