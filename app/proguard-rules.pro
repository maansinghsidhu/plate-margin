# Keep kotlinx.serialization models & companion serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.northfield.platemargin.**$$serializer { *; }
-keepclassmembers class com.northfield.platemargin.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.platemargin.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities & schema verification
-keep class com.northfield.platemargin.data.local.** { *; }

# Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }

# Firebase AI Logic & Auth / Firestore
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
