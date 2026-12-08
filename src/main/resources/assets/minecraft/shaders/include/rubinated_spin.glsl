const float[] SPIN_REVS = float[](2.0, -2.0, 3.0);

void rubinatedSpin(float gameTime) {
    for (int g = 0; g < 3; g++) {
        float th = 6.28318530718 * SPIN_REVS[g] * gameTime;
        Rot[g] = vec2(cos(th), sin(th));
    }
}
