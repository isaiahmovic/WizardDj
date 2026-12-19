#include <jni.h>
#include <cstdint>
#include <lame/lame.h>

extern "C" JNIEXPORT jlong JNICALL
Java_com_wizard_dj_Mp3Encoder_nativeCreate(JNIEnv*, jclass, jint sampleRate, jint channels, jint bitrateKbps) {
    lame_t encoder = lame_init();
    if (encoder == nullptr) {
        return 0;
    }

    lame_set_in_samplerate(encoder, sampleRate);
    lame_set_num_channels(encoder, channels);
    lame_set_out_samplerate(encoder, sampleRate);
    lame_set_brate(encoder, bitrateKbps);
    lame_set_mode(encoder, JOINT_STEREO);
    lame_set_quality(encoder, 5);
    lame_set_VBR(encoder, vbr_off);

    if (lame_init_params(encoder) < 0) {
        lame_close(encoder);
        return 0;
    }
    return static_cast<jlong>(reinterpret_cast<intptr_t>(encoder));
}

extern "C" JNIEXPORT jint JNICALL
Java_com_wizard_dj_Mp3Encoder_nativeEncode(JNIEnv* env, jclass, jlong handle, jshortArray pcm,
                                           jint samplesPerChannel, jbyteArray output) {
    if (handle == 0 || pcm == nullptr || output == nullptr || samplesPerChannel < 0 ||
        env->GetArrayLength(pcm) < samplesPerChannel * 2) {
        return -1;
    }

    jshort* input = env->GetShortArrayElements(pcm, nullptr);
    jbyte* encoded = env->GetByteArrayElements(output, nullptr);
    if (input == nullptr || encoded == nullptr) {
        if (input != nullptr) env->ReleaseShortArrayElements(pcm, input, JNI_ABORT);
        if (encoded != nullptr) env->ReleaseByteArrayElements(output, encoded, 0);
        return -1;
    }

    lame_t encoder = reinterpret_cast<lame_t>(static_cast<intptr_t>(handle));
    int result = lame_encode_buffer_interleaved(
        encoder,
        reinterpret_cast<short int*>(input),
        samplesPerChannel,
        reinterpret_cast<unsigned char*>(encoded),
        env->GetArrayLength(output));

    env->ReleaseShortArrayElements(pcm, input, JNI_ABORT);
    env->ReleaseByteArrayElements(output, encoded, 0);
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_wizard_dj_Mp3Encoder_nativeFlush(JNIEnv* env, jclass, jlong handle, jbyteArray output) {
    if (handle == 0 || output == nullptr) {
        return -1;
    }

    jbyte* encoded = env->GetByteArrayElements(output, nullptr);
    if (encoded == nullptr) {
        return -1;
    }
    lame_t encoder = reinterpret_cast<lame_t>(static_cast<intptr_t>(handle));
    int result = lame_encode_flush(encoder, reinterpret_cast<unsigned char*>(encoded), env->GetArrayLength(output));
    env->ReleaseByteArrayElements(output, encoded, 0);
    return result;
}

extern "C" JNIEXPORT void JNICALL
Java_com_wizard_dj_Mp3Encoder_nativeClose(JNIEnv*, jclass, jlong handle) {
    if (handle != 0) {
        lame_close(reinterpret_cast<lame_t>(static_cast<intptr_t>(handle)));
    }
}
