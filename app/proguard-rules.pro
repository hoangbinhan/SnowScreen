# Snow Screen R8 rules.
# The app has no reflection, JSON models, JNI or Class.forName usage, so no app-package keeps are needed:
#  - MainActivity / SnowService are kept automatically by AAPT-generated manifest rules.
#  - WeatherMode enum is only used via entries/name (no valueOf), safe to rename.
#  - Firebase and Play Billing ship their own consumer rules.

# R8 full mode does NOT keep the implicit no-arg constructor of a "-keep class X" rule, but these
# classes are instantiated by reflection. Without <init>() the app crashes at startup
# (NoSuchMethodException on FirebaseInstallationsKtxRegistrar, "Failed to create an instance of
# androidx.work.impl.WorkDatabase"). WorkManager comes in transitively via play-services-ads.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
-keep class * extends androidx.work.Worker { <init>(...); }
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# Keep line numbers in stack traces; mapping.txt (upload to Play Console) restores original names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
