# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /home/vaibhav/Android/Sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.

# For more details, see
#   http://developer.android.com/guide/developing/tools-proguard.html

# Add any project specific keep rules here:

# Keep Ktor classes
-keep class io.ktor.** { *; }

# Keep Health Connect classes
-keep class androidx.health.connect.** { *; }

# Keep Kotlin Serialization classes
-keep class kotlinx.serialization.** { *; }
