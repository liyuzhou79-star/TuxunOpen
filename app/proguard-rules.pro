# TuxunOpen release rules. The app is a single activity with no
# reflection over its own classes; keep the manifest entry explicit
# so R8 can never strip the launcher component.
-keep class com.tuxunopen.android.MainActivity { *; }
-keep class com.tuxunopen.android.data.** { *; }

-keep class com.tuxunopen.android.StoreWidgetProvider { *; }
-keep class com.tuxunopen.android.TuxunOpenApp { *; }
