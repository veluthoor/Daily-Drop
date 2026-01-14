# Add project specific ProGuard rules here.

# Keep Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep serializable classes
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Keep Room entities and DAOs
-keep class com.dailydrop.app.data.** { *; }

# Keep Supabase DTOs
-keep class com.dailydrop.app.network.** { *; }

# Ktor client
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }
-dontwarn io.ktor.**

# SLF4J (used by Ktor)
-dontwarn org.slf4j.**

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.** {
    volatile <fields>;
}

# DataStore
-keep class androidx.datastore.*.** { *; }

# Keep widget receiver
-keep class com.dailydrop.app.widget.** { *; }

# Keep worker classes
-keep class com.dailydrop.app.worker.** { *; }
