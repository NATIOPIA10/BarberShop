# Firestore maps documents to these classes by reflection
-keep class com.natiopia.queue.core.model.** { *; }

# The map page talks to the app through this JavaScript bridge
-keepattributes JavascriptInterface
-keepclassmembers class com.natiopia.queue.core.maps.MapBridge {
    @android.webkit.JavascriptInterface <methods>;
}
