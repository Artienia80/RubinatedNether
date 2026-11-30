#version 150

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ViewCenter;
uniform float GameTime;

out vec3 viewDir;
flat out vec2 Rot[3];

#moj_import <rubinated_spin.glsl>

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    viewDir = Position - ViewCenter;

    rubinatedSpin(GameTime);
}
