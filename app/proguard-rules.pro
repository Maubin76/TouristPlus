# Règles R8 de TouristPlus.
# osmdroid charge certaines classes par réflexion et référence des API absentes d'Android.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
