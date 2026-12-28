-keepattributes *Annotation*, InnerClasses
-dontwarn org.slf4j.**
# Das Sprachmodell greift aus nativem Code auf diese Klassen zu.
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
