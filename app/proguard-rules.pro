# LumiAI v2. Hilt, Compose y DataStore traen sus consumer rules: no añadir -keep sin motivo.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# play-services-ads trae WorkManager 2.7 / Room 2.2.5, cuyas reglas no sirven con R8 en modo completo:
# sin esto R8 quita el constructor de WorkDatabase_Impl y la app se cierra al arrancar (versión 507807).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
