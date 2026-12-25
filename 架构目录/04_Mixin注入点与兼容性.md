# Mixin 注入点与兼容性

[源码索引](03_源码结构与模块索引.md) · [配置](../resources/sog_enhanced_core.mixins.json) · [真实类检查](../tests/mixin/Check.java)

11 个 Mixin 覆盖 15 个目标类。配置 required 为 true，defaultRequire 为 1。目标以 GTCEu 7.4.1 和 GTMUtils 2.7.1 字节码为准。`@Pseudo` 用于可选目标，目标存在时仍需字段与方法相符。

| Mixin | 目标及注入位置 | 用途和升级风险 |
|---|---|---|
| LookupMixin | GTRecipeLookup.fromHolder 首个 List.iterator 与返回点，recurseIngredientTreeFindRecipe 入口参数 index 4 | 过滤处理器并计数。第二次遍历已是原料，ordinal 变更会过滤错对象 |
| LogicMixin | RecipeLogic.findAndHandleRecipe、searchRecipe、onRecipeFinish 首尾，完成阶段内调用前后 | 测量搜索、修改、检查及启动。检查调用顺序和提前返回 |
| ModifiersMixin | GTRecipeModifiers.hatchParallel、batchMode 首尾 | 记录并行及批处理阶段，注意嵌套计时 |
| HandlerListMixin | RecipeHandlerList.handleRecipe 重定向 IRecipeHandler.handleRecipe | 空私有输入返回剩余需求，依赖调用方复制列表。排查其他 Redirect 冲突 |
| ParallelInputsMixin | ItemRecipeCapability 与 FluidRecipeCapability 的 getInputContents，包装 hasCapability 和两处 getContents | 独立组按最大值计算，检查共享处理器顺序及调用次数 |
| RunnerMixin | RecipeRunner.handleContents 首个 RecipeHandlerList.handleRecipe，局部 Map ordinal 0 | 只复用输入模拟失败，必须重新确认局部表是分组表，后续扣料调用不能被拦截 |
| SlotMixin | InternalSlotRecipeHandler$SlotItemRecipeHandler 的 slot 字段 | 暴露 isItemEmpty，核对内部槽类型 |
| FluidSlotMixin | InternalSlotRecipeHandler$SlotFluidRecipeHandler 的 slot 字段 | 暴露 isFluidEmpty，不能用物品状态代替 |
| ExpandedSlotMixin | ExpandedInternalSlotRecipeHandler$SlotItemRecipeHandler 的 slot 字段 | 对应 GTMUtils 扩展物品槽 |
| ExpandedFluidSlotMixin | ExpandedInternalSlotRecipeHandler$SlotFluidRecipeHandler 的 slot 字段 | 对应扩展流体槽，注意与普通槽的类名差异 |
| ProxyMixin | ProxySlotRecipeHandler 和 ExpandedProxySlotRecipeHandler 各自的 ProxyItemRecipeHandler、ProxyFluidRecipeHandler，Shadow getProxy | 每次解析真实库存。重绑后不能沿用旧引用 |

升级时用 `javap -p -c` 检查目标和调用顺序，再跑离线变换。启动失败先看 latest.log 最早的注入异常、实际模组版本与重复 Jar。避免调低 require 来掩盖失效。
