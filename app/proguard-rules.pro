# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.example.ourdraft.domain.model.**$$serializer { *; }
-keepclassmembers class com.example.ourdraft.domain.model.** {
    *** Companion;
}
