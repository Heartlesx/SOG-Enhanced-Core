# SOG-Enhanced-Core

Sky of Grind 的综合增强与修复模组，简称 SEC。当前版本 **0.0.1**，作者 Extra_RawStyle，采用 [LGPL-3.0-only](LICENSE)。

当前功能集中在 GTCEu 和 GTMUtils 的 ME 样板总成。它减少共享催化剂、电路和代理导致的重复配方搜索与空槽模拟，并把慢配方及服务端停顿写入 `logs/sog-enhanced-core.log`。

## 使用

目标环境为 Minecraft 1.20.1、Forge 47.4.3、GTCEu 7.4.1、GTMUtils 2.7.1。退出游戏后，从 mods 移走旧版 GTCEu Recipe Optimization，再放入 `SOG-Enhanced-Core-1.20.1-0.0.1.jar`。新旧 Mod ID 不同，同时加载会重复注入。
