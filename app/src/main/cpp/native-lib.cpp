
#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include "llama.h"

static llama_model* model = nullptr;
static llama_context* context = nullptr;
static bool backend_initialized = false;
static std::mutex model_mutex;

extern "C"
JNIEXPORT jstring JNICALL
Java_com_krusho_ai_MainActivity_nativeGetStatus(
        JNIEnv* env, jobject) {

    std::lock_guard<std::mutex> lock(model_mutex);

    std::string status =
        (model && context)
        ? "Krusho AI: модель загружена."
        : "Krusho AI: выбери GGUF-модель.";

    return env->NewStringUTF(status.c_str());
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_krusho_ai_MainActivity_nativeLoadModel(
        JNIEnv* env, jobject, jstring jpath) {

    std::lock_guard<std::mutex> lock(model_mutex);

    if (!jpath) return JNI_FALSE;

    const char* path = env->GetStringUTFChars(jpath, nullptr);
    if (!path) return JNI_FALSE;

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

    model = llama_model_load_from_file(
        path, llama_model_default_params()
    );

    env->ReleaseStringUTFChars(jpath, path);

    if (!model) return JNI_FALSE;

    llama_context_params params =
        llama_context_default_params();

    params.n_ctx = 128;
    params.n_batch = 16;
    params.n_ubatch = 16;
    params.n_threads = 2;
    params.n_threads_batch = 2;

    context = llama_init_from_model(model, params);

    if (!context) {
        llama_model_free(model);
        model = nullptr;
        return JNI_FALSE;
    }

    return JNI_TRUE;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_krusho_ai_MainActivity_nativeGenerate(
        JNIEnv* env, jobject, jstring jprompt) {

    std::lock_guard<std::mutex> lock(model_mutex);

    if (!model || !context || !jprompt) {
        return env->NewStringUTF("Сначала загрузи модель.");
    }

    const char* input =
        env->GetStringUTFChars(jprompt, nullptr);

    if (!input) return env->NewStringUTF("Ошибка ввода.");

    std::string prompt =
        "<|im_start|>user\n" +
        std::string(input) +
        "\n<|im_end|>\n<|im_start|>assistant\n";

    env->ReleaseStringUTFChars(jprompt, input);

    const llama_vocab* vocab =
        llama_model_get_vocab(model);

    int count = -llama_tokenize(
        vocab, prompt.c_str(), prompt.size(),
        nullptr, 0, true, true
    );

    if (count <= 0 || count > 64) {
        return env->NewStringUTF(
            "Сообщение слишком длинное. Сократи его."
        );
    }

    std::vector<llama_token> tokens(count);

    if (llama_tokenize(
        vocab, prompt.c_str(), prompt.size(),
        tokens.data(), count, true, true
    ) < 0) {
        return env->NewStringUTF("Ошибка обработки текста.");
    }

    llama_memory_clear(
        llama_get_memory(context), true
    );

    llama_batch_ext* batch =
        llama_batch_ext_init(context);

    if (!batch) {
        return env->NewStringUTF("Ошибка создания batch.");
    }

    int position = 0;
    bool failed = false;

    while (position < count) {
        llama_batch_ext_clear(batch);

        int amount = std::min(16, count - position);

        for (int i = 0; i < amount; i++) {
            int index = llama_batch_ext_add_token(
                batch, 0, tokens[position + i]
            );

            if (index < 0) {
                failed = true;
                break;
            }

            llama_pos pos = position + i;

            llama_batch_ext_set_pos(batch, index, &pos);

            if (position + i == count - 1) {
                llama_batch_ext_set_output_logits(
                    batch, index, true
                );
            }
        }

        if (failed || llama_process(
            context, LLAMA_PROCESS_TYPE_DECODE, batch
        ) != 0) {
            failed = true;
            break;
        }

        position += amount;
    }

    std::string answer;

    if (!failed) {
        llama_sampler* sampler =
            llama_sampler_chain_init(
                llama_sampler_chain_default_params()
            );

        if (sampler) {
            llama_sampler_chain_add(
                sampler, llama_sampler_init_greedy()
            );

            for (int i = 0; i < 48; i++) {
                llama_token token =
                    llama_sampler_sample(sampler, context, -1);

                if (llama_vocab_is_eog(vocab, token)) {
                    break;
                }

                char piece[256];

                int size = llama_token_to_piece(
                    vocab, token, piece,
                    sizeof(piece), 0, true
                );

                if (size < 0) break;

                answer.append(piece, size);

                llama_batch_ext_clear(batch);

                int index = llama_batch_ext_add_token(
                    batch, 0, token
                );

                llama_pos pos = count + i;

                if (index < 0) break;

                llama_batch_ext_set_pos(batch, index, &pos);
                llama_batch_ext_set_output_logits(
                    batch, index, true
                );

                if (llama_process(
                    context,
                    LLAMA_PROCESS_TYPE_DECODE,
                    batch
                ) != 0) {
                    break;
                }
            }

            llama_sampler_free(sampler);
        }
    }

    llama_batch_ext_free(batch);

    if (failed) {
        return env->NewStringUTF("Ошибка генерации ответа.");
    }

    if (answer.empty()) {
        answer = "Не удалось получить ответ.";
    }

    return env->NewStringUTF(answer.c_str());
}
