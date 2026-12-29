# The JNI bridge resolves LameEncoder's native methods by name at runtime
# (Java_com_ssilencce_encoder_lame_LameEncoder_* in libssilencce-lame.so),
# so neither the class nor its native methods may be renamed or removed
# when the consuming app is minified.
-keep class com.ssilencce.encoder.lame.LameEncoder {
    public static boolean isAvailable();
    public static java.lang.String getVersion();
    private static native <methods>;
    private native <methods>;
}
