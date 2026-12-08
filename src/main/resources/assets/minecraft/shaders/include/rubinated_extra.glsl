#moj_import <rubinated_extra_consts.glsl>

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
