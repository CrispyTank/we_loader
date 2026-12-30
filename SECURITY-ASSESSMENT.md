# WE Loader 2.5.0 安全评估

## 1. 信任边界

- **模组代码即任意代码**：模组 jar 中的类在 JVM 内被加载并执行，加载器不对模组代码做语义审查。任何能够放入 `mods` 目录的模组，本质上拥有与加载器进程同等的代码执行权限。
- **加载器自身可信**：`io.weloader.core`、`io.weloader.compat`、`io.weloader.resolve`、`io.weloader.inject`、`io.weloader.integrate.weave` 属于加载器内部，不向模组暴露；模组仅可见 `io.weloader.api.*` 公开 API。
- **元数据输入不可信**：`we.mod.json`、`fabric.mod.json`、`neoforge.mods.toml` 均视为外部输入，解析失败按 typed 异常拒绝，不抛出未定位的裸异常。
- **字节码转换信任边界**：weave 适配器在模组类被 `defineClass` 之前，经 `ClassByteTransformer` 接缝把原始 class 字节交给 weave `TransformPipeline` 做 ASM 改写；转换后的字节必须先通过 `ValidityGate` 有效性门禁，校验未通过则抛 `ClassFormatError` 拒绝定义。转换链路作用于模组自有类，目标类与绑定规则仍属于不可信模组侧输入；门禁只保证产物字节码可被解析加载，**不做语义审查或恶意行为识别**。
- **边界结论**：本加载器解决的是「模组格式兼容、依赖排序、生命周期调度、注入层挂载接缝」问题，**不构成对模组代码的安全沙箱**。安装第三方模组的风险由使用者承担。

## 2. 隔离措施与局限

### 已实现的隔离措施

- **模组隔离类加载器**：每个模组持有一个 `ModClassLoader`，父加载器为加载器核心类加载器；模组自有类从本加载器路径查找，模组之间默认不可见，避免同名类冲突。
- **API 父委派可见**：`io.weloader.api.*` 经父加载器委派对模组可见，核心内部类不向下泄漏。
- **事件订阅异常隔离**：事件总线捕获单个订阅者抛出的异常并记录，不中断其余订阅者派发。
- **注入器异常隔离**：weave SPI 注册表对单个注入器钩子异常做同样的捕获隔离，不中断其余注入器派发。
- **转换前有效性门禁**：适配器包装的转换器在 `defineClass` 前调用 weave `ValidityGate.validate` 校验转换后字节，未通过即拒绝定义；门禁结果在适配器观测探针中留痕。
- **入口调用异常封装**：入口类不存在、实例化失败、入口方法抛错均封装为 `ModEntrypointException`，携带模组 id 与类名。

### 已知局限

- 未启用 SecurityManager、模块系统或独立进程隔离；模组代码可反射访问 JVM 内部、读取进程可访问的文件与网络资源。
- 类加载器隔离仅防止「同名类互相串类」，不阻止模组主动加载他人类或反射突破。
- 有效性门禁只校验转换后字节码可解析/可加载，不校验转换语义是否符合预期；2.5.0 两条 JVM 钩子绑定（标题屏 HEAD、加载屏 RETURN）尚未在真实 MC JVM 内复测，复杂/真实 MC 类结构下的织入完整性待真机复核。
- 转换后加载的模组代码仍具备 JVM 同等权限，转换链路本身不提供额外沙箱。
- 坏模组隔离（跳过失败模组、单模组生命周期异常隔离、结构化报告）只作用于加载流程的错误处理，不扩大也不缩小信任边界；被跳过的模组若已被其他途径载入 JVM，其代码权限不受该隔离策略影响。

## 3. 依赖姿态（vendored 离线构件，零运行时下载）

- 运行时**不下载任何 Maven 构件**；JSON 解析、TOML 子集解析均为手写极简实现，随源码一同编译。
- 随主 jar 分发的第三方二进制依赖有两类：
  - **ASM 9.7**（BSD-3-Clause，SHA-1 `073d7b3086e14beb604ced229c302feff6449723`），本地副本 `vendor/weave/libs/asm-9.7.jar`，编译期入类路径、打包期 shade 进主 jar；
  - **Kotlin 运行时**：`kotlin-stdlib:2.0.21` 与 `kotlinx-coroutines-core-jvm:1.6.4`（Apache-2.0），本地副本 `vendor/kotlin/lib/`，shade 进主 jar 供模组父委派可见。
  - Kotlin 编译器工具链（compiler-embeddable、reflect、daemon-embeddable、script-runtime、trove4j、annotations）**仅构建期使用，不打入主 jar、不随产物分发**；归属、条目构成与许可文本见 `THIRD_PARTY_NOTICES.md`。
- **供应链来源**：weave 框架源码构建基准为上游仓库 https://github.com/CrispyTank/weave 固定提交 `dfb2d06190bb8df4a82e1f762384d40db39fca15`（记录于 `vendor/weave/UPSTREAM.txt`），本地 `vendor/weave/src` 为离线镜像与审计兜底；构建默认克隆上游固定提交，镜像仅兜底；构建过程不联网拉取 ASM、Kotlin 或任何其他构件。
- **JVM 钩子链路**：Agent 形态保存 `Instrumentation`，只注册单条由内部 `WeaveFramework` 管线驱动的 `WeaveJvmTransformer`；按活动版本描述层混淆名登记两条绑定——标题屏 init 方法 HEAD 回调 ModMenu 入口挂载，加载屏 render 方法 RETURN 回调图标绘制。未命中类直通返回 `null`；管线转换后再过有效性门禁，门禁失败或任意异常回落原字节，不在 MC 主线程抛错。hook 内反射失败/异常被 catch 并走日志隔离，该链路不联网、不下载构件。
- Fabric Loader（Apache-2.0）、NeoForge（LGPL-2.1-only）仅作为元数据格式与入口惯例的只读参考，**无代码随产物分发**；其许可证全文留存于 `LICENSES/` 备查。
- **Fabric API 提供面口径**：自研门面中真实存在对应包的上游 Fabric API 模块 id 与 `fabric-api` 元模块在依赖解析阶段视为内置提供（登记表见 `wiki/08-兼容层说明.md`）。该登记只放行解析阶段的依赖缺失判断；门面为 API 签名层，方法体多为委托占位/空实现，**不代表上游模块完整运行时已落地**，版本谓词按我方名义门面版本 `2.5.0` 判定，不构成与上游 0.92.x 的功能等价声明。
- 测试套件为 main 驱动内置断言，不依赖 JUnit 或任何测试框架。
- 构建仅依赖 JDK 17 自带的 `javac` / `jar` / `java` 与系统 `zip`，无其他第三方库引入面。

## 4. 许可证合规与法律边界

### 4.1 许可矩阵

| 组件 | 标识 | 随产物分发 | 来源 / 随分发内容 |
| --- | --- | --- | --- |
| WE Loader 自有代码 `io.weloader.**` | MIT | 是 | 本仓库；全部自有源码与编译产物 |
| vendored weave `weave.**` | `LicenseRef-Weave-Custom`（Weave Custom License） | 是 | https://github.com/CrispyTank/weave ；`vendor/weave/src/main/java/**` 源码及编译后 `weave.**` 类 |
| ASM 9.7 | BSD-3-Clause | 是 | OW2 ASM；shade 进主 jar 的 38 个 ASM 类 + vendored jar |
| Kotlin 运行时（stdlib + coroutines） | Apache-2.0 | 是 | Maven Central：`kotlin-stdlib:2.0.21`、`kotlinx-coroutines-core-jvm:1.6.4`；shade 进主 jar |
| Fabric Loader（FabricMC） | Apache-2.0 | 否 | 无；仅格式/惯例参考 |
| NeoForge（neoforged） | LGPL-2.1-only | 否 | 无；仅格式/惯例参考 |

### 4.2 多许可证结构

- **随产物分发**：自有 MIT 代码 + vendored weave（Weave Custom License / `LicenseRef-Weave-Custom`）+ ASM（BSD-3-Clause）+ Kotlin stdlib/coroutines 运行时（Apache-2.0）；再分发须保留对应版权声明、许可声明与免责条款。
- **适配层边界**：`io.weloader.integrate.weave.WeaveAdapter` 等 WE 侧适配层是独立编写的胶水层，不是 weave 源码的派生作品；vendored weave 类随主 jar 分发时沿用其自研许可。
- **仅参考、不分发**：Fabric Loader / Fabric API 与 NeoForge 的上游 jar / `.class` / 源码均未进入主 jar 或源码包；构建后扫描复核：`net/minecraftforge/**` 一律禁止，`net/fabricmc/**`、`net/neoforged/**` 仅允许 WE 自研门面白名单前缀（见 THIRD_PARTY_NOTICES 第 4 节），白名单外的上游包名/构件即判失败。
- **兼容层独立编写**：元数据格式解析与入口映射为本项目独立实现，不复制、不派生上游源码。
- **LGPL 传染性边界**：未包含任何 NeoForge 代码，LGPL copyleft 义务不延伸到本项目；将来若引入 NeoForge 派生代码，须单独隔离并按 LGPL-2.1-only 履行源码提供、再许可与声明义务。
- **Apache 边界**：Apache-2.0 专利授权与署名义务仅在实际包含 Apache 组件代码时适用；当前产物不含其代码，该义务不触发。

### 4.3 Minecraft EULA 边界

本加载器不附带、不重分发 Minecraft 客户端、服务端或其资源；使用者所用 Minecraft 副本须自行获取，并遵守 Mojang EULA 与相关商业条款。

## 5. 日志与秘密处理

- 日志统一走内部 `Log` 工具，级别 INFO / WARN / ERROR，带阶段前缀（`[BOOT] [DISCOVER] [LOAD] [INIT] [EVENT]`）与模组 id 前缀。
- 日志记录模组 id、类名、依赖关系与异常原因；**不记录**文件内容、凭据、网络令牌或系统环境变量。
- 本版本不提供联网功能，不存在上传模组代码或日志的通道；内存探针日志仅用于测试断言，不持久化到用户目录。

## 6. 评审模式

- **异常分层清晰**：`WeLoaderException` 为根，下分 `ModParseException`（元数据解析）、`DependencyException`（依赖缺失/环/版本）、`ModLoadException`（类加载/状态/注册表）、`ModEntrypointException`（入口反射调用）。
- **失败可观测**：解析失败、依赖失败、入口失败均携带模组 id 与原因，日志可回溯到具体模组。
- **公开 API 收敛**：模组面向 `io.weloader.api.context.ModContext`、`io.weloader.api.event.*`（`EventBus` / `Event` / `CancelableEvent` / `EventPriority` 与生命周期/注册表事件）、`io.weloader.api.registry.*`（`Registry` 与物品/方块/实体类型化描述符、`ContentRegistry`）、`io.weloader.api.config.ModConfig` / `ConfigValue` 与注解编程；core/compat 不暴露给模组。
- **测试覆盖负例**：坏 JSON、缺 id、缺 modId、入口类不存在、循环依赖、缺失依赖、订阅者抛错均有对应用例。

## 7. 残余风险

| 风险项 | 等级 | 说明 | 后续动作 |
| --- | --- | --- | --- |
| 第三方模组任意代码执行 | 高 | 加载器不提供沙箱，模组权限等同进程 | 文档明确提示；必要时提供独立进程/受限沙箱模式 |
| 类加载器隔离被反射绕过 | 中 | 未封反射入口 | 视安全需求引入模块封装或 SecurityManager 策略 |
| 极简版本范围判定 | 低 | 支持 `*`、精确版本、`x`/`*` 单段通配、`^主版本`、`~次版本`、比较符、闭/开区间、逗号 AND、OR 备选、预发布数值次序（前导零归一/大整数）、构建元数据忽略、互嵌通配拒绝；不支持完整 Maven 范围语法（复合通配、完整预发布范围算子等） | 后续按需扩展范围语法 |
| 未对接真实 MC 环境 | 中 | 无客户端 jar / mappings，世界与注册表挂接未联调 | weave 注入层与游戏挂接点落地后补充集成测试 |
| 字节码转换产物完整性 | 中 | 门禁仅校验可解析性；2.5.0 两条 JVM 绑定尚未在真实 MC JVM 复测，复杂/真实 MC 类结构下织入完整性待复核 | 接入真实客户端后补充转换前后类结构对比与回归用例 |
| MOD 菜单真机视觉未采集 | 中 | 混淆类名/方法名按 1.20.1 实测映射；2.5.0 管线绑定未在真机复测，按钮/列表渲染与交互待真机核对；列表叠加在标题屏当前 Screen，无独立 Screen | 真机联调后核对按钮挂载、列表渲染与反射异常隔离 |
| 元数据恶意字段 | 低 | 解析器对类型非法字段抛 typed 异常 | 持续补充畸形用例 |

## 8. 范围外事项（2.5.0 未覆盖）

- 真实 Minecraft 客户端 jar / mappings 挂接、模组 jar 内 weave 描述符自动解析；
- 真实游戏类上的 Mixin 织入实测、类重载重定义、跨加载器 Mixin 冲突处理；离线最小 Mixin 兼容子集仅做规格解析与 weave 接缝绑定登记；
- mappings 运行时重映射：离线 intermediary tiny v2 解析器已落地（intermediary↔obf，合成夹具自测）；真实三向 join（intermediary→obf→named）需运行时本地 Mojang + intermediary 映射数据，不随产物再分发；联网下载依赖；
- Forge 旧版（1.20.1 之前）专属 ASM 钩子；
- GUI 配置界面与模组签名校验。
