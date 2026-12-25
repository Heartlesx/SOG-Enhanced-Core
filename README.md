# SOG-Enhanced-Core

Sky of Grind 的综合增强与修复模组，简称 SEC。当前版本 **0.0.1**，作者 Extra_RawStyle，采用 [LGPL-3.0-only](LICENSE)。

当前功能集中在 GTCEu 和 GTMUtils 的 ME 样板总成。它减少共享催化剂、电路和代理导致的重复配方搜索与空槽模拟，并把慢配方及服务端停顿写入 `logs/sog-enhanced-core.log`。

## 使用

目标环境为 Minecraft 1.20.1、Forge 47.4.3、GTCEu 7.4.1、GTMUtils 2.7.1。退出游戏后，从 mods 移走旧版 GTCEu Recipe Optimization，再放入 `SOG-Enhanced-Core-1.20.1-0.0.1.jar`。新旧 Mod ID 不同，同时加载会重复注入。

## 维护

从 [新 AI 接手必读](架构目录/00_新AI接手必读.md) 开始。准备本地 PCL 依赖后，在 Windows PowerShell 中执行

```powershell
.\build.ps1
.\verify.ps1
```

[环境与回退](架构目录/02_开发环境与构建部署.md) · [测试边界](架构目录/05_测试与性能验证.md) · [前身版本实测](架构目录/06_版本历史与优化成果.md)
