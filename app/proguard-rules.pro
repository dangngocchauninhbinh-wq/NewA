# Keep JavascriptInterface methods callable from the bundled WebView game
-keepclassmembers class com.dautruong.rogue.AndroidFileBridge {
    @android.webkit.JavascriptInterface <methods>;
}
