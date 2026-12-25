# Keep Apache POI and XMLBeans classes
-keep class org.apache.poi.** { *; }
-keep class org.openxmlformats.** { *; }
-keep class org.w3c.dom.** { *; }
-dontwarn org.apache.poi.**
-dontwarn org.apache.xmlbeans.**
-dontwarn org.apache.logging.log4j.**
-dontwarn java.awt.**
-dontwarn javax.xml.stream.**

# Keep ML Kit
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
