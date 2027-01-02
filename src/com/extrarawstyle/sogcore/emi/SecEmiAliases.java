package com.extrarawstyle.sogcore.emi;

/**
 * EMI 搜索别名的判定规则：哪些物品算本模组的，以及登记哪些别名。
 *
 * <p>三个静态部件在自己的命名空间下；八台控制器走 GTCEu 的注册器，id 在 gtceu 命名空间并统一以
 * {@code sec_} 开头。以后新加的机器只要遵循这两条就自动带上，不用改代码。
 *
 * <p>只做字符串判断，不引用 Minecraft / EMI 的类，方便离线回归测试。
 */
public final class SecEmiAliases {
    /** 模组 id（三个静态部件所在命名空间）。 */
    public static final String MOD_ID = "sog_enhanced_core";
    /** 八台控制器所在命名空间。 */
    public static final String GT_NAMESPACE = "gtceu";
    /** 八台控制器的 id 前缀。 */
    public static final String GT_PREFIX = "sec_";

    /** 登记到 EMI 的别名；EMI 的别名匹配不区分大小写，输入其中任意一段都能搜到。 */
    public static final String[] ALIASES = {"SEC", "SOG", "SOG Enhanced Core", "SOG-Enhanced-Core"};

    private SecEmiAliases() {}

    public static boolean isSecItem(String namespace, String path) {
        if (namespace == null || path == null) {
            return false;
        }
        return MOD_ID.equals(namespace) || (GT_NAMESPACE.equals(namespace) && path.startsWith(GT_PREFIX));
    }
}
