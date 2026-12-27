const vec3 BASE = vec3(0.1400, 0.0200, 0.0400);

const float PI = 3.14159265359;
const float TAU = 6.28318530718;
float OCC;
float FILL;
bool NO_DOTS;
#moj_import <rubinated_nether:realm_field.glsl>

float nullJitter() {
    return fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
}

float NK_RUNE = 1.0;
float NK_DOT = 1.0;
float NK_HAZE = 1.0;
float NK_VOID = 1.0;

float RV_BG = 1.0;
float RV_HAZE = 1.0;
float RV_DOT = 1.0;

void setReveal(vec4 r) {
    RV_BG = r.x;
    RV_HAZE = r.y;
    RV_DOT = r.z;
    NK_HAZE *= r.y;
    NK_DOT *= r.z;
    NK_RUNE *= r.w;
}

float nullRuneK() {
    return NK_RUNE;
}

float nullDotK() {
    return NK_DOT;
}

float nullHazeK() {
    return NK_HAZE;
}

float nullVoidK() {
    return NK_VOID;
}

float SQUARE = 0.0;
float SQUARE_WEIGHT = 1.0;

float PIX;

uint pcg(uint v) {
    uint s = v * 747796405u + 2891336453u;
    uint w = ((s >> ((s >> 28u) + 4u)) ^ s) * 277803737u;
    return (w >> 22u) ^ w;
}

uint hash3(uint x, uint y, uint z, uint salt) {
    return pcg(x * 73856093u + y * 19349663u + z * 83492791u + salt);
}

const uint[] PD = uint[](925481064u, 1545893443u, 2958027837u, 2121767226u, 2516632699u, 4065510590u, 3555477399u, 643054526u);

float fatan2(float y, float x) {
    float ax = abs(x);
    float ay = abs(y);
    float a = min(ax, ay) / max(max(ax, ay), 1e-30);
    float s = a * a;
    float r = a * (0.9998660 + s * (-0.3302995 + s * (0.1801410 + s * (-0.0851330 + s * 0.0208351))));
    r = ay > ax ? 1.5707963 - r : r;
    r = x < 0.0 ? PI - r : r;
    return y < 0.0 ? -r : r;
}

float facos(float x) {
    float a = abs(x);
    float r = sqrt(max(1.0 - a, 0.0)) * (1.5707288 + a * (-0.2121144 + a * (0.0742610 - a * 0.0187293)));
    return x < 0.0 ? PI - r : r;
}

float rnd(uint h) {
    return float(h & 16777215u) / 16777216.0;
}
