# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.spotifeye.app.data.model.** { *; }

# Gson
-keepattributes Signature
-keep class com.google.gson.** { *; }

# Spotify SDK
-keep class com.spotify.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
