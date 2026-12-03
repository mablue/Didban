package com.reecedunn.espeak;

import androidx.annotation.Keep;

/**
 * Minimal JNI bridge matching the native symbols exported by libttsespeak.so (eSpeak NG 1.52.0).
 */
@Keep
public class SpeechSynthesis {

    public static final int GENDER_UNSPECIFIED = 0;
    public static final int GENDER_MALE = 1;
    public static final int GENDER_FEMALE = 2;

    public static final int PARAM_RATE = 1;
    public static final int PARAM_VOLUME = 2;
    public static final int PARAM_PITCH = 3;
    public static final int PARAM_RANGE = 4;
    public static final int PARAM_PUNCTUATION = 5;

    public static final int PUNCT_NONE = 0;

    @Keep
    public interface SynthReadyCallback {
        void onSynthDataReady(byte[] audioData);
        void onSynthDataComplete();
    }

    private static volatile boolean sLibraryLoaded = false;

    public static synchronized boolean ensureLoaded() {
        if (sLibraryLoaded) {
            return true;
        }
        System.loadLibrary("ttsespeak");
        nativeClassInit();
        sLibraryLoaded = true;
        return true;
    }

    private final SynthReadyCallback mCallback;
    private int mSampleRate = 0;
    private boolean mInitialized = false;

    public SpeechSynthesis(String dataParentPath, SynthReadyCallback callback) {
        ensureLoaded();
        mCallback = callback;
        mSampleRate = nativeCreate(dataParentPath);
        mInitialized = mSampleRate > 0;
    }

    public boolean isInitialized() {
        return mInitialized;
    }

    public int getSampleRate() {
        return mSampleRate;
    }

    public String getEngineVersion() {
        return nativeGetVersion();
    }

    public String[] getAvailableVoices() {
        return nativeGetAvailableVoices();
    }

    public boolean setVoiceByName(String name) {
        return nativeSetVoiceByName(name);
    }

    public boolean setVoiceByProperties(String language, int gender, int age) {
        return nativeSetVoiceByProperties(language, gender, age);
    }

    public boolean setParameter(int parameter, int value) {
        return nativeSetParameter(parameter, value);
    }

    public int getParameter(int parameter, int current) {
        return nativeGetParameter(parameter, current);
    }

    public boolean setPunctuationCharacters(String characters) {
        return nativeSetPunctuationCharacters(characters);
    }

    public boolean synthesize(String text, boolean isSsml) {
        if (!mInitialized || text == null || text.isEmpty()) {
            return false;
        }
        return nativeSynthesize(text, isSsml);
    }

    public void stop() {
        if (mInitialized) {
            nativeStop();
        }
    }

    @Keep
    @SuppressWarnings("unused")
    private void nativeSynthCallback(byte[] audioData) {
        if (mCallback == null) {
            return;
        }
        if (audioData == null) {
            mCallback.onSynthDataComplete();
        } else {
            mCallback.onSynthDataReady(audioData);
        }
    }

    private static native boolean nativeClassInit();
    private native int nativeCreate(String path);
    private static native String nativeGetVersion();
    private native String[] nativeGetAvailableVoices();
    private native boolean nativeSetVoiceByName(String name);
    private native boolean nativeSetVoiceByProperties(String language, int gender, int age);
    private native boolean nativeSetParameter(int parameter, int value);
    private native int nativeGetParameter(int parameter, int current);
    private native boolean nativeSetPunctuationCharacters(String characters);
    private native boolean nativeSynthesize(String text, boolean isSsml);
    private native boolean nativeStop();
}
