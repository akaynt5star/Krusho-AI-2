
#include <jni.h>
#include <string>
#include <android/log.h>
#include "llama.h"

#define LOG_TAG "KrushoAI"

static llama_model* model = nullptr;
static llama_context* context = nullptr;

extern "C"
JNIEXPORT jstring JNICALL
Java_com_krusho_ai_MainActivity_nativeGetStatus(
        JNIEnv* env,
        jobject /* this */) {

    std::string status;

    if (model == nullptr || context == nullptr) {
        status = "Krusho AI: движок llama.cpp подключён. Модель пока не загружена.";
    } else {
        status = "Krusho AI готов к работе.";
    }

    return env->NewStringUTF(status.c_str());
}
