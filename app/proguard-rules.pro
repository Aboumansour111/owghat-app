# Compose and kotlinx ship their own consumer rules. Nothing reflective in app code.
-assumenosideeffects class android.util.Log { public static *** d(...); public static *** v(...); }
