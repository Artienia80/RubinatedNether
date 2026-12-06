#moj_import <rubinated_extra_consts.glsl>

void rubinatedExtra(float progress) {
    for (int i = 0; i < 24; i++) {
        float s = EXTRA_START + float(i) * EXTRA_STEP;
        float reach = clamp((progress - s) / (1.0 - s), 0.0, 1.0);
        ExtraO[i] = reach > 0.0 ? (exp2(EXTRA_SPAN * reach) - 1.0) / 99.0 : 0.0;
    }
}
