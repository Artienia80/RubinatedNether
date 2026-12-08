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
