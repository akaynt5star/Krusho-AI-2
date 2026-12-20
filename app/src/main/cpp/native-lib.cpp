
#include <jni.h>
#include <string>
#include <android/log.h>
#include <mutex>
#include "llama.h"

#define LOG_TAG "KrushoAI"

static llama_model* model = nullptr;
static llama_context* context = nullptr;
static bool backend_initialized = false;
static std::mutex model_mutex;

extern "C"
JNIEXPORT jstring JNICALL
Java_com_krusho_ai_MainActivity_nativeGetStatus(
        JNIEnv* env,
        jobject) {

    std::lock_guard<std::mutex> lock(model_mutex);

    std::string status;

    if (model != nullptr && context != nullptr) {
        status = "Krusho AI: модель загружена.";
    } else {
        status = "Krusho AI: выбери GGUF-модель.";
    }

    return env->NewStringUTF(status.c_str());
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_krusho_ai_MainActivity_nativeLoadModel(
        JNIEnv* env,
        jobject,
        jstring jpath) {

    std::lock_guard<std::mutex> lock(model_mutex);

    if (jpath == nullptr) {
        return JNI_FALSE;
    }

    const char* path = env->GetStringUTFChars(jpath, nullptr);

    if (path == nullptr) {
        return JNI_FALSE;
    }

    if (!backend_initialized) {
        llama_backend_init();
        backend_initialized = true;
    }

    if (context != nullptr) {
        llama_free(context);
        context = nullptr;
    }

    if (model != nullptr) {
        llama_model_free(model);
        model = nullptr;
    }

    llama_model_params model_params =
        llama_model_default_params();

    model_params.use_mmap = true;
    model_params.use_mlock = false;

    model = llama_model_load_from_file(
        path,
        model_params
    );

    env->ReleaseStringUTFChars(jpath, path);

    if (model == nullptr) {
        return JNI_FALSE;
    }

    llama_context_params ctx_params =
        llama_context_default_params();

    ctx_params.n_ctx = 128;
    ctx_params.n_batch = 16;
    ctx_params.n_ubatch = 16;
    ctx_params.n_threads = 2;
    ctx_params.n_threads_batch = 2;

    context = llama_init_from_model(
        model,
        ctx_params
    );

    if (context == nullptr) {
        llama_model_free(model);
        model = nullptr;
        return JNI_FALSE;
    }

    return JNI_TRUE;
}

