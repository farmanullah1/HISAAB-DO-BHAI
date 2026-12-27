# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Preserve stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Room entities, DAOs, database subclasses, and Room-generated __db field
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * implements com.example.data.database.HisaabDao {
    private final *** __db;
}

# Preserve data models, widgets, and BuildConfig (audited for Room v10: 32 tables including RamadanDailyLogEntity and CsvMappingProfileEntity)
-keep class com.example.data.model.** { *; }
-keep class com.example.widget.** { *; }
-keep class com.example.BuildConfig { *; }

