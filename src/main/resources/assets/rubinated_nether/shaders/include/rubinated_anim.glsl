const float EXTRA_START = 0.30;
const float EXTRA_STEP = 0.025;
const float EXTRA_SPAN = 6.643856;

#if defined(ANIM_DRIFT) || defined(ANIM_SPIN)
const float[] SCALE_VALS = float[](2.0, 3.0, 4.0);

void rubinatedScales(float pix) {
    for (int s = 0; s < 3; s++) {
        float k = SCALE_VALS[s];
        float ta = k * pix;
        float nr = max(8.0, floor(3.14159265359 / (34.0 * ta) + 0.5));
        float dth = 3.14159265359 / nr;
        float hD = 0.5 * dth;
        float h2 = hD * hD;
        float sinH = hD * (1.0 - h2 * (1.0 / 6.0) * (1.0 - h2 * 0.05));
        float cosH = 1.0 - h2 * 0.5 * (1.0 - h2 * (1.0 / 12.0) * (1.0 - h2 * (1.0 / 30.0)));
        ScaleA[s] = vec4(ta, 1.0 / ta, nr, dth);
        ScaleB[s] = vec4(nr * (1.0 / 3.14159265359), sinH, cosH, 1.0 / (2.0 * k * pix));
    }
}
#endif

#if defined(ANIM_DRIFT)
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
#endif

#if defined(ANIM_SPIN)
const float[] SPIN_REVS = float[](2.0, -2.0, 3.0);

void rubinatedSpin(float gameTime) {
    for (int g = 0; g < 3; g++) {
        float th = 6.28318530718 * SPIN_REVS[g] * gameTime;
        Rot[g] = vec2(cos(th), sin(th));
    }
}
#endif

#if defined(ANIM_EXTRA)
void rubinatedExtra(float progress) {
    for (int g = 0; g < 6; g++) {
        vec4 bundle = vec4(0.0);
        for (int k = 0; k < 4; k++) {
            float s = EXTRA_START + float(g * 4 + k) * EXTRA_STEP;
            float reach = clamp((progress - s) / (1.0 - s), 0.0, 1.0);
            bundle[k] = reach > 0.0 ? (exp2(EXTRA_SPAN * reach) - 1.0) / 99.0 : 0.0;
        }
        ExtraO[g] = bundle;
    }
}
#endif
