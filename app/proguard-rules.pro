# Quy tắc thu gọn mã cho bản phát hành (R8).
# Giữ thông tin dòng để còn đọc được dấu vết lỗi nếu có.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Enum dùng qua .entries/valueOf (trạng thái cá nhân).
-keepclassmembers enum ** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Kotlin: giữ siêu dữ liệu cần cho việc đọc thuộc tính cơ bản.
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-dontwarn org.jetbrains.annotations.**
