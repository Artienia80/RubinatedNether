const float WARPP = 800.0;
const float DRIFT = 0.41;
const float[] POFF = float[](0.00, 0.37, 0.74, 0.11, 0.48, 0.85, 0.22, 0.59);
const float[] LROT = float[](1.0, -0.8, 0.9, -1.1, 0.7, -0.9, 1.0, -0.7);

void rubinatedDrift(float gameTime) {
    float tick = gameTime * 24000.0;
    for (int g = 0; g < 4; g++) {
        float ph0 = fract(tick / WARPP + POFF[g]);
        float ph1 = fract(ph0 + 0.5);
        Fade[g] = smoothstep(0.3, 0.7, 1.0 - abs(2.0 * ph0 - 1.0));
        float th = DRIFT * LROT[g];
        Spin[g] = vec4(cos(th * ph0), sin(th * ph0), cos(th * ph1), sin(th * ph1));
    }
}
