# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.spotifeye.app.data.model.** { *; }

# Gson
-keepattributes Signature
-keep class com.google.gson.** { *; }

# Spotify SDK
-keep class com.spotify.** { *; }
# The Spotify App Remote AAR references Jackson and its own optional annotation
# classes from code paths we never exercise; silence R8 so release builds don't
# blow up on "Missing class com.fasterxml.jackson.*" / "com.spotify.base.annotations.NotNull".
-dontwarn com.spotify.**
-dontwarn com.fasterxml.jackson.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
