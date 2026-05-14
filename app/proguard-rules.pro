# Standard Android optimize rules supply most defaults via proguard-android-optimize.txt
-keepattributes *Annotation*, Signature, Exceptions, InnerClasses

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep,includedescriptorclasses class com.spentry.app.**$$serializer { *; }
-keepclassmembers class com.spentry.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.spentry.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
