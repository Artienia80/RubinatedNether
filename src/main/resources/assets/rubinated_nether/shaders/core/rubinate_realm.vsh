#version 150

uniform float GameTime;

in vec3 Position;

out vec2 uv;
// Per-frame values that do not depend on the pixel, computed once per vertex
// instead of per pixel: fade weights and the cos/sin of each layer's drift angle.
flat out vec4 Fade[4];   // per group: (k0, k1, ph0, ph1)
flat out vec4 Spin[8];   // per layer: (cos th0, sin th0, cos th1, sin th1)

const float WARPP = 800.0;
// Angular travel (radians) per WARPP-tick cycle. 0.41 matches the average speed of the
// old vortex warp, which is very slow (~2 px/s); raise it to make the haze visibly move.
const float DRIFT = 0.41;
const float[] POFF = float[](0.00, 0.37, 0.74, 0.11, 0.48, 0.85, 0.22, 0.59);
const float[] LROT = float[](1.0, -0.8, 0.9, -1.1, 0.7, -0.9, 1.0, -0.7);

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv = Position.xy * 0.5 + 0.5;

    float tick = GameTime * 24000.0;
    for (int g = 0; g < 4; g++) {
        float ph0 = fract(tick / WARPP + POFF[g]);
        float ph1 = fract(ph0 + 0.5);
        Fade[g] = vec4(1.0 - abs(2.0 * ph0 - 1.0), 1.0 - abs(2.0 * ph1 - 1.0), ph0, ph1);
        float th = DRIFT * LROT[g];
        for (int j = 0; j < 2; j++) {
            Spin[g + 4 * j] = vec4(cos(th * ph0), sin(th * ph0), cos(th * ph1), sin(th * ph1));
        }
    }
}
