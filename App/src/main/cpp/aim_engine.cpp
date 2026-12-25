#include <jni.h>
#include <cmath>
#include <random>

extern "C" JNIEXPORT jfloat JNICALL
Java_com_fixohex_aim_aim_AimEngine_nativeStep(JNIEnv*, jobject, jfloat dx, jfloat dy, jfloat ceiling) {
    float cx = std::fmax(-ceiling, std::fmin(ceiling, dx));
    float cy = std::fmax(-ceiling, std::fmin(ceiling, dy));
    static std::mt19937 rng(std::random_device{}());
    std::uniform_real_distribution<float> dist(-1.5f, 1.5f);
    return std::sqrt((cx + dist(rng)) * (cx + dist(rng)) + (cy + dist(rng)) * (cy + dist(rng)));
}