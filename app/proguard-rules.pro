# Glass Blast — release shrinking rules.
#
# The engine is plain Kotlin with no reflection, so the defaults are sufficient.
# Compose and DataStore ship their own consumer rules.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep enums' valueOf/values used by the save codec (it resolves identifiers by name).
-keepclassmembers enum com.glassblast.engine.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
