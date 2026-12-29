# 保留行号，线上崩溃堆栈才有具体行
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 如果以后用了反射 / Gson / Retrofit 等，需要按库文档补充 -keep 规则
# 本示例没有反射，R8 可以放心裁剪
