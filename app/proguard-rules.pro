# Keep AIDL interfaces and proxy service used by Nova Launcher / Launcher3 IPC
-keep class com.android.launcher3.** { *; }
-keep interface com.android.launcher3.** { *; }
-keep class com.google.android.libraries.launcherclient.** { *; }
-keep interface com.google.android.libraries.launcherclient.** { *; }
-keep class com.teslacoilsw.launcherclientproxy.** { *; }
