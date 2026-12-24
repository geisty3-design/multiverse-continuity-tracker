# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.multiverse.continuity.**$$serializer { *; }
-keepclassmembers class com.multiverse.continuity.** { *** Companion; }
-keepclasseswithmembers class com.multiverse.continuity.** { kotlinx.serialization.KSerializer serializer(...); }
