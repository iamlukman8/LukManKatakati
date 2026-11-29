# Keep kotlinx.serialization generated serializers (only matters if you enable minify for release).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.lukman.katakati.**$$serializer { *; }
-keepclassmembers class com.lukman.katakati.** { *** Companion; }
-keepclasseswithmembers class com.lukman.katakati.** { kotlinx.serialization.KSerializer serializer(...); }
