package dev.emi.emi.api;

/** 与真实 EMI 一致：不带 @Retention（默认 CLASS），运行时反射看不到，靠类文件扫描发现。 */
public @interface EmiEntrypoint {
}
