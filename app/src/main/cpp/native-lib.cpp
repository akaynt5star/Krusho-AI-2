
#include <jni.h>
#include <string>
#include <android/log.h>

#define LOG_TAG "KrushoAI"

extern "C"
JNIEXPORT jstring JNICALL
Java_com_krusho_ai_MainActivity_nativeGetStatus(
        JNIEnv* env,
        jobject /* this */) {

    std::string status = "Движок Krusho AI подготовлен.";
    return env->NewStringUTF(status.c_str());
}
