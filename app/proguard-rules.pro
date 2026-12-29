# Keep Shizuku UserService and AIDL interfaces
-keep class org.trashremoval.app.engine.TrashRemovalUserService { *; }
-keep interface org.trashremoval.app.engine.ITrashRemovalUserService { *; }
-keep class org.trashremoval.app.engine.ITrashRemovalUserService$* { *; }

# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class org.trashremoval.app.**$$serializer { *; }
-keepclassmembers class org.trashremoval.app.** {
    *** Companion;
}
-keepclasseswithmembers class org.trashremoval.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
