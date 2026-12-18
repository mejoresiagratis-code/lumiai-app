# LumiAI v2. Hilt, Compose y DataStore traen sus consumer rules: no añadir -keep sin motivo.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
