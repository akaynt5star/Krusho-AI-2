
#include <jni.h>
#include <string>
#include <android/log.h>
#include "llama.h"

#define LOG_TAG "KrushoAI"

static llama_model* model = nullptr;
static llama_context* context = nullptr;
static bool backend_initialized = false;

extern "C"
JNIEXPORT jstring JNICALL
Java_com_krusho_ai_MainActivity_nativeGetStatus(
        JNIEnv* env,
        jobject) {

    std::string status = model && context
        ? "Krusho AI: модель загружена."
        : "Krusho AI: выбери GGUF-модель.";

    return env->NewStringUTF(status.c_str());
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_krusho_ai_MainActivity_nativeLoadModel(
        JNIEnv* env,
        jobject,
        jstring jpath) {

    const char* path = env->GetStringUTFChars(jpath, nullptr);

    if (!backend_initialized) {
        llama_backend_init();
        backend_initialized = true;
    }

    if (context) {
        llama_free(context);
        context = nullptr;
    }

    if (model) {
        llama_model_free(model);
        model = nullptr;
    }

    llama_model_params model_params = llama_model_default_params();
    model = llama_model_load_from_file(path, model_params);

    env->ReleaseStringUTFChars(jpath, path);

    if (!model) {
        return JNI_FALSE;
    }

    llama_context_params ctx_params = llama_context_default_params();

    ctx_params.n_ctx = 512;
    ctx_params.n_batch = 64;
    ctx_params.n_ubatch = 64;
    ctx_params.n_threads = 2;
    ctx_params.n_threads_batch = 2;

    context = llama_init_from_model(model, ctx_params);

    if (!context) {
        llama_model_free(model);
        model = nullptr;
        return JNI_FALSE;
    }

    return JNI_TRUE;
}
