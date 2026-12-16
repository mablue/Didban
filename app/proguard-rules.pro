# R8 optimization & keep rules for Didban Vision

-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*

# Preserve @Keep annotated classes and members
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Embedded offline eSpeak-NG 1.52.0 JNI bridge
-keep class com.reecedunn.espeak.SpeechSynthesis { *; }
-keep interface com.reecedunn.espeak.SpeechSynthesis$SynthReadyCallback { *; }

# ONNX Runtime Android JNI classes
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# CameraX / Camera2Interop reflection hooks
-keep class androidx.camera.camera2.** { *; }
-keepclassmembers class * extends androidx.camera.core.impl.Config$Option { *; }
