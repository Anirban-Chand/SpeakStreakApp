# SpeakStreak Release R8 / ProGuard Hardening Rules

# Keep all model data classes, sealed interfaces, and enums used for JSON parsing,
# Action Ops request/response mapping, Practice coaching debriefs, and persistence.
-keep class com.speakstreak.app.model.** { *; }
-keepclassmembers enum com.speakstreak.app.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep persisted preference enums and centralized configuration constants
-keep class com.speakstreak.app.data.ThemePreference { *; }
-keepclassmembers enum com.speakstreak.app.data.ThemePreference {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.speakstreak.app.config.AppConfig { *; }
-keep class com.speakstreak.app.ui.screens.PracticePathView { *; }

# Keep org.json JSONObject / JSONArray lookups and Coaching / Ops clients intact
-keep class org.json.** { *; }
-keepclassmembers class com.speakstreak.app.ai.** { *; }
-keepclassmembers class com.speakstreak.app.data.ProgressStore { *; }

# Keep Kotlin serialization / reflection metadata for Compose & Firebase AI Logic
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.* <fields>;
}

# Keep Firebase App Check and Google Play Integrity classes intact under R8
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.play.core.integrity.** { *; }

# Preserve Android R.raw, R.drawable, and R.font classes referenced via getIdentifier()
-keepclassmembers class com.example.R$raw {
    public static <fields>;
}
-keepclassmembers class com.example.R$drawable {
    public static <fields>;
}
-keepclassmembers class com.example.R$font {
    public static <fields>;
}
