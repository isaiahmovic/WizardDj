package com.wizard.dj;

final class Mp3Encoder implements AutoCloseable {
    static {
        System.loadLibrary("wizarddj_mp3");
    }

    private long handle;

    Mp3Encoder(int sampleRate, int channels, int bitrateKbps) {
        handle = nativeCreate(sampleRate, channels, bitrateKbps);
        if (handle == 0) {
            throw new IllegalStateException("Could not initialize the LAME MP3 encoder");
        }
    }

    int encode(short[] interleavedPcm, int samplesPerChannel, byte[] output) {
        if (handle == 0) {
            throw new IllegalStateException("MP3 encoder is closed");
        }
        return nativeEncode(handle, interleavedPcm, samplesPerChannel, output);
    }

    int flush(byte[] output) {
        if (handle == 0) {
            return 0;
        }
        int size = nativeFlush(handle, output);
        nativeClose(handle);
        handle = 0;
        return size;
    }

    @Override
    public void close() {
        if (handle != 0) {
            nativeClose(handle);
            handle = 0;
        }
    }

    private static native long nativeCreate(int sampleRate, int channels, int bitrateKbps);
    private static native int nativeEncode(long handle, short[] pcm, int samplesPerChannel, byte[] output);
    private static native int nativeFlush(long handle, byte[] output);
    private static native void nativeClose(long handle);
}
