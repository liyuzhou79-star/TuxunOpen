# TuxunOpen release rules. The app is a single activity with no
# reflection over its own classes; keep the manifest entry explicit
# so R8 can never strip the launcher component.
-keep class com.tuxunopen.android.MainActivity { *; }
# Slim (v6.26.0): no whole-package keep for data.**;
# the data layer has no reflection over its own
# classes (only framework Transliterator, guarded),
# no serialization framework, JSON via org.json
# literal keys, enums persist by explicit id.
# R8 keeps only reachable code.

-keep class com.tuxunopen.android.StoreWidgetProvider { *; }
-keep class com.tuxunopen.android.TuxunOpenApp { *; }
