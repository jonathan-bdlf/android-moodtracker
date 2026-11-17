# Glance instantiates ActionCallback implementations by class name when a widget button is tapped.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }

# WorkManager (used internally by Glance to run widget sessions) creates its InputMerger by reflection.
# Its consumer rule keeps the class but not the constructor, which AGP 9's strict R8 full mode
# (android.r8.strictFullModeForKeepRules) no longer keeps implicitly: without this the widget
# stays on its loading screen in release builds.
-keep class * extends androidx.work.InputMerger { <init>(); }
