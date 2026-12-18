# Keep the JS bridge methods reachable from WebView.
-keepclassmembers class com.thrones.plugintester.MainActivity$Bridge {
    public *;
}
