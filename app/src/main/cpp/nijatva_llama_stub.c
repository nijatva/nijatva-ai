/*
 * Placeholder runtime for Nijatva AI.
 *
 * It implements the exact JNI surface that a real llama.cpp build must implement, so the
 * Java side (load, generate, stream, cancel, free) can be finished, tested and shipped
 * before the inference library is wired in. It does NOT run a model: it checks the GGUF
 * header and echoes part of the prompt, clearly marked as a stub.
 *
 * Replace this file with llama.cpp's binding; keep the four function names and signatures.
 */
#include <jni.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

typedef struct {
    int loaded;
    int context_size;
    int threads;
} runtime_t;

static int emit(JNIEnv *env, jobject sink, const char *text) {
    jclass cls = (*env)->GetObjectClass(env, sink);
    if (cls == NULL) return 0;
    jmethodID mid = (*env)->GetMethodID(env, cls, "onToken", "(Ljava/lang/String;)Z");
    if (mid == NULL) {
        (*env)->DeleteLocalRef(env, cls);
        return 0;
    }
    jstring piece = (*env)->NewStringUTF(env, text);
    jboolean keep = (*env)->CallBooleanMethod(env, sink, mid, piece);
    (*env)->DeleteLocalRef(env, piece);
    (*env)->DeleteLocalRef(env, cls);
    if ((*env)->ExceptionCheck(env)) return 0;
    return keep == JNI_TRUE;
}

JNIEXPORT jstring JNICALL
Java_com_nijatva_ai_LlamaRuntime_nativeBackend(JNIEnv *env, jclass clazz) {
    (void) clazz;
    return (*env)->NewStringUTF(env, "stub-echo-1");
}

JNIEXPORT jlong JNICALL
Java_com_nijatva_ai_LlamaRuntime_nativeLoad(JNIEnv *env, jobject thiz, jstring path,
                                            jint context_size, jint threads) {
    (void) thiz;
    if (path == NULL) return 0;

    const char *file = (*env)->GetStringUTFChars(env, path, NULL);
    if (file == NULL) return 0;

    FILE *handle = fopen(file, "rb");
    (*env)->ReleaseStringUTFChars(env, path, file);
    if (handle == NULL) return 0;

    unsigned char magic[4] = {0, 0, 0, 0};
    size_t got = fread(magic, 1, 4, handle);
    fclose(handle);
    if (got != 4 || memcmp(magic, "GGUF", 4) != 0) return 0;

    runtime_t *runtime = (runtime_t *) calloc(1, sizeof(runtime_t));
    if (runtime == NULL) return 0;
    runtime->loaded = 1;
    runtime->context_size = context_size;
    runtime->threads = threads;
    return (jlong) (intptr_t) runtime;
}

JNIEXPORT jint JNICALL
Java_com_nijatva_ai_LlamaRuntime_nativeGenerate(JNIEnv *env, jobject thiz, jlong handle,
                                                jstring prompt, jint max_tokens,
                                                jfloat temperature, jobject sink) {
    (void) thiz;
    (void) max_tokens;
    (void) temperature;

    runtime_t *runtime = (runtime_t *) (intptr_t) handle;
    if (runtime == NULL || !runtime->loaded || prompt == NULL || sink == NULL) return -1;

    const char *text = (*env)->GetStringUTFChars(env, prompt, NULL);
    if (text == NULL) return -1;

    /* The user's part is the last block between the user marker and the end marker. */
    const char *user = strstr(text, "<|im_start|>user\n");
    user = user == NULL ? text : user + strlen("<|im_start|>user\n");
    const char *end = strstr(user, "<|im_end|>");
    size_t length = end == NULL ? strlen(user) : (size_t) (end - user);
    if (length > 160) length = 160;

    char head[512];
    snprintf(head, sizeof(head),
             "[stub] Read your text (%zu characters shown). This build carries a placeholder "
             "engine, not llama.cpp, so nothing was actually generated.\n\n",
             length);

    char echo[200];
    size_t copy = length < sizeof(echo) - 1 ? length : sizeof(echo) - 1;
    memcpy(echo, user, copy);
    echo[copy] = '\0';

    (*env)->ReleaseStringUTFChars(env, prompt, text);

    int tokens = 0;
    if (!emit(env, sink, head)) return tokens;
    tokens++;
    if (copy > 0) {
        if (!emit(env, sink, echo)) return tokens;
        tokens++;
        if (!emit(env, sink, "\n\nSet the engine to Rules for real answers today.")) return tokens;
        tokens++;
    }
    return tokens;
}

JNIEXPORT void JNICALL
Java_com_nijatva_ai_LlamaRuntime_nativeFree(JNIEnv *env, jobject thiz, jlong handle) {
    (void) env;
    (void) thiz;
    runtime_t *runtime = (runtime_t *) (intptr_t) handle;
    if (runtime != NULL) {
        runtime->loaded = 0;
        free(runtime);
    }
}
