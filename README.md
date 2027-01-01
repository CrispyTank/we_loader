# WE Loader 2.5.1-beta.9（预发布）

一款兼容 **Fabric 格式** 与 **NeoForge 格式** 模组的 Minecraft 模组加载器骨架，并提供一套对开发者极简的自有模组 API。目标游戏版本区间：Minecraft 1.20.1 及以上。

## 当前状态

- **核心骨架已完成**：模组发现、元数据解析、依赖图拓扑排序、五阶段生命周期调度、事件总线、极简注册表、模组隔离类加载、Fabric/NeoForge 兼容层均已落地。
- **weave 框架适配层已接入**：vendored weave 核心框架经适配器 `io.weloader.integrate.weave.WeaveAdapter` 桥接到 WE Loader 的注入器 SPI；类加载转换接缝、管线挂载、有效性门禁、阶段映射与关闭释放均已落地并由测试覆盖。
- **Fabric/NeoForge 惯例对齐**：补齐 description/contributors/recommends、loaderVersion/description、`[[dependencies]]` 必需/可选区分；版本范围支持 `^`、`~`、比较符、开/闭区间与逗号 AND；坏模组默认跳过隔离并产出结构化加载报告，可切换严格模式首败中断。
- **原生开发 API 加厚**：类型化内容描述符注册表（物品/方块/实体类型，自建模型、待世界挂接）、内存态配置门面、可取消事件与订阅优先级、侧别/构造/初始化/就绪/资源重载生命周期事件；上下文暴露类型化注册表、配置与命名空间。兼容门面补齐 Fabric 三侧入口回调（main/client/server）、依赖元数据暴露，NeoForge 总线取消语义映射。
- **内置 MOD 菜单 + 管线驱动字节码植入**：Agent 形态保存 JVM `Instrumentation`，注册单条由内部 weave 管线驱动的 `WeaveJvmTransformer`，在标题屏初始化方法 HEAD 与加载屏 render 方法 RETURN 两条绑定上织入 hook 回调；MOD 菜单 hook 经反射 + Proxy 在标题屏叠加入口按钮，点开进入 Mod Menu 风格双区面板（搜索框 + 可滚动列表 + 右详情 + 完成按钮），展示名称/版本/作者/简介/来源标签；界面文案随游戏语言解析，内置 `en_us` / `zh_cn` / `zh_classical` 并缺译回落 `en_us`。视图模型与 i18n 层为纯 Java 实现，不引用 MC 类型。
- **版本描述层（多版本适配）**：注入层不再硬编码 1.20.1 混淆名，类/字段/方法混淆名按语义键存入 `VersionProfile`，运行时由 `gameVersion` 经 `VersionProfiles` 解析；未收录版本走 warning + no-op 降级，不猜混淆名、不抛到 MC 主线程。版本状态详见 `wiki/12-多版本支持矩阵.md`（历史无头链路实测取证的版本按其证据口径标注；2.5.0 两条绑定仅合成目标探针 + 既有 E2E 探针验证，真机渲染/交互待复核；1.21.2+ `innerBlit`/`ResourceLocation` 签名漂移待适配，26.x 无官方映射，均如实标注）。
- **兼容门面批量对齐（收口轮）**：总线按 EventBus 8.0.5 证据对齐（8 个 `addListener` 重载、`post` 返回事件本身、`EventPriority` 序位、`@SubscribeEvent` 成员）；FML/neoforgespi 门面按 FancyModLoader 源码补齐 `IModInfo/ModInfo`、生命周期事件、配置/扩展点/IMC/文件扫描记录/语言适配器等公开成员；版本谓词支持 OR 组合、预发布判定、通配主版本；AW 落地字节码改写接缝（动作留痕）；Kotlin 补挂起函数判定位/FLK 适配器注册位/模块可见性分类/Neo Kotlin 占位；补 `retransformClasses` 二次挂载接缝。MC 运行时层补齐 79 个 NeoForge 客户端事件壳与 45 个 Fabric `deprecated/` 旧版回调壳，现役 fapi/neo 事件按上游源码方法级镜像；MC 对象仍 `Object`/泛型占位，绑定真实 MC 对象的方法均为占位接缝并标注 `BLOCKED-on-real-MC（无头环境未验证）`。
- **离屏测试全绿**：内置测试套件共 **1202 项检查全部通过**（基线 1175 不回归，本轮净增 27，含 TCCL 切换/恢复、ServiceLoader 服务文件可见、Fabric 事件句柄回填取回、mixin JSON 配置解析与绑定快照离线断言，结果见 `dist/test-results.txt`）。
- **SPI 可见性 / 事件句柄回填 / Mixin 配置接入（beta.9）**：模组入口解析、实例化与入口方法反射调用期间切换 TCCL 到模组自有/聚合共享加载器（finally 恢复），ServiceLoader 经 TCCL 可枚举模组 jar 内 `META-INF/services` provider；Fabric 门面 118 个静态 `Event` 句柄由中央事件注册表回填为真实可注册实例，`register` 委托中央表；新增 mixin JSON 配置解析（`package`/`mixins`/`common`/`client`/`required`/`compatibilityLevel`/`plugin`，条目拼全限定内部名并走 intermediary→obf 翻译）并产出绑定快照。无头环境实测：标题屏 → Singleplayer → 创建新世界 → 世界生成 → 进入世界 → 物品栏链路可达。
- **类加载可见性收口（beta.8）**：引入 Fabric 模组聚合共享类路径（仅 FABRIC，NEOFORGE/WE 保持隔离），per-mod 委派顺序为「自有优先 → 聚合共享 → MC 父链」，跨模组类由共享加载器定义、per-mod 不重复 define；门禁 throwaway loader 的 parent 由「挂载时一次性绑定」改为每次校验前绑到被校验类所属加载器，自有接口/内部类可经所属加载器回链取到字节；结构合法性检查不放宽。
- **类链接链补全（beta.7）**：映射重写转换器补齐 invokedynamic 引导参数（MethodType 描述符、BSM 句柄、bsmArgs 句柄/对象类型/方法类型）、LDC Class 字面量 Type、局部变量描述符与签名、多维数组描述符、栈帧对象类型内部名；类加载/查找/门禁三层加探针留痕（输入名 → intermediary 判定 → 翻译后 obf → 父加载器命中/异常），门禁失败把被阻断模组类与根因 MC/外部缺失类型分开归类；注册表门面仅把 LOADED/INITIALIZED 状态容器视为已成功加载，FAILED/DISCOVERED/RESOLVED 不命中 `isModLoaded/getModContainer/getAllMods`。
- **Fabric Loader 门面对齐 0.16.14（beta.6）**：`FabricLoader` 由 concrete `final class` 改为上游同形态 **interface**，静态 `getInstance()` 返回内部适配器 `FabricLoaderAdapter` 单例，全部数据方法委托 `CompatRegistry` 真实已登记容器/元数据（不造假数据）；补齐上游 `getMappingResolver()/getGameInstance()/File getGameDirectory()/File getConfigDirectory()` 等弃用与遗漏成员；`ModContainer` 补上游弃用默认方法，`ModMetadata` 归位上游真实包名 `net.fabricmc.loader.api.metadata`；`getGameDir()/getConfigDir()` 在未登记时回落游戏目录/`config/` 子路径，不返回 null。
- **映射翻译 C7 补全（beta.6）**：泛型感知描述符/签名解析器重写为递归下降，覆盖 `Lowner<TypeArgs>;`、内部类 `$Inner`、形参表 bound、通配符 `+/-/*`；成员查询三元组改用原始 intermediary 描述符（翻译后 obf 描述符仅用于常量池输出与兜底）；注解访客递归翻译枚举归属、嵌套注解、数组内 Class 类型（适配本仓库 vendored ASM fork 的实际回调）。
- **三向联接 + 类型链接全表面（beta.5）**：本地 Mojang `client-mappings.txt` 解析为 obf↔named 表，与 tiny 表以 obf 内部名 join，resolver 暴露 intermediary→obf（类加载委派仍只走此路）、obf→named、named→obf、intermediary→named；字段/形参/返回/构造器/数组/内部类/签名对象引用/内部类表/注解描述符纳入翻译，失败逐条隔离并留痕三向符号。入口约定补 `onInitializeClient/onInitializeServer/preLaunch` 并加侧别感知。
- **A 残留闭环（beta.5）**：AW 成员改名落地单类内（声明改名 + 同类内引用同步，跨类引用保留原名并标注限制）；`System.out/err` 受控非递归 tee 到文件接收器；嵌套 jar 暂存目录关闭时递归清理；NeoForge TOML / WE JSON 元数据 `jars` 段解析进嵌套 jar 列表（对象/字符串双形态，非法条目安全跳过）。B4/B5 按上游 1.20.1 真实源码补 FML SPI 与 3 个事件/异常门面壳，20 个 1.21 引入候选标待复核，不从 1.21 回填。
- **ModMenu 上游 API 全量镜像（beta.4）**：按上游 `terraformersmc/modmenu` 分支 1.20.1 实际源码逐字核对，镜像 `com.terraformersmc.modmenu.api` 两个公开类型——`ConfigScreenFactory<S>`（`S create(Screen parent)` 函数式接口）与 `ModMenuApi`（静态 `createModsScreen/createModsButtonText`、默认 `getModConfigScreenFactory/getProvidedConfigScreenFactories/attachModpackBadges`）；早先臆造的 `ModConfigScreenFactory` 类型与 `getConfigId()` 已按上游实际签名移除。MC `Screen`/`Text` 类型以 `Object` 占位。
- **modmenu 入口生命周期 + 嵌套 jar 入类路径（beta.4）**：新增 `ModMenuApiRegistry` 单例注册表，入口实例化后识别 `ModMenuApi` 实现并调用工厂/提供表/badge 回调登记，三阶段独立容错留痕；解析 fabric.mod.json `jars` 段（对象/字符串双形态），内嵌 jar 落临时暂存目录后加入对应模组类加载器搜索路径，与既有 AW/映射重写/weave 转换链共存，缺失损坏逐条隔离不阻断其余模组。
- **映射翻译收口（beta.3）**：反射枚举（事件总线扫描、入口实例化、成员引用、约定方法扫描）统一走安全枚举，单条 intermediary 类型链接失败按既有隔离语义跳过不拖垮整模组；新增 ASM 访客转换器把模组类常量池里的 superName/interfaces、字段/方法声明与 TYPE/FIELD/METHOD/LDC 指令的 owner 类名、字段名+描述符、方法名+描述符 intermediary→obf 改写（未命中成员/第三方库引用保留原名并留痕）；`@Mixin(targets)` 目标与事件/回调形参类型走同一翻译入口。
- **发布通道规则（beta.3 新增）**：调试开关（运行期 `weloader.debug` / 构建期 `WELOADER_DEBUG`）开启时，所有产出包只能打**预发布（prerelease）**；只有关闭调试日志/调试模式后才允许打**正式（stable）**发布。本轮默认 DEBUG 全量输出（调试开启），继续 prerelease。切换正式发布：关闭调试后再构建并以 `WELOADER_DEBUG=0` 发版。
- **Fabric API 提供面登记**：自研门面中真实存在对应包的上游 Fabric API 模块 id 与 `fabric-api` 元模块登记为加载器内置提供，依赖解析阶段放行，不再误判 MISSING_DEP；版本谓词按我方名义门面版本 `2.5.0` 判定（名义对齐，不代表与上游 0.92.x 功能等价）。未登记门面包的模块仍判缺失；跨模组依赖（如 iris→sodium）仍按真实模组依赖处理。门面为 API 签名层，方法体多为委托占位，真实运行时/重映射/Mixin 缺口仍 BLOCKED-on-real-MC，详见 `wiki/08-兼容层说明.md`。
- **取证轮解析/隔离补强**：TOML 三引号多行串与点分子表解析；版本谓词单段通配（`0.5.x` 命中 beta/build 后缀版本）；`modmenu`/`jei_mod_plugin` 等非标准入口键保留原始键名登记；FML/NeoForge 元数据读出依赖的 mandatory/versionRange/ordering/side；失败按 `PARSE/RESOLVE/MISSING_DEP/MISSING_CLASS/FACADE/RUNTIME/OTHER` 结构化归类，记录缺失依赖 id 与解析不到的类名，单模组隔离不拖垮其余。真实 Fabric/NeoForge 运行时、MC 类注入与渲染/世界机制仍为 BLOCKED-on-real-MC；离线已落地的 AW 字节改写、Mixin 兼容子集、intermediary 解析器均只在合成目标验证，全量 A/B/C 分类见 `wiki/13-未实现项分类清单.md`。
- **真机探针状态（边界如实标注）**：无头 1.20.1 真实 MC JVM 内两条 JVM 钩子绑定均已挂载——标题屏 HEAD 回调在标题屏叠加入口按钮（日志「模组入口按钮已挂载到标题屏」），加载屏 RETURN 回调注册纹理并在 Mojang 加载屏右下角绘制 WE 图标（日志「加载屏图标纹理已注册」，附截图）；面板视图模型已加载 3 条例子模组（日志「模组面板已打开，条目 3，选中 0」）。面板 overlay 帧在无头截屏内未截到展开态，条目切换/搜索/完成关闭等点击交互仍待真机复核；标题屏在资源重载后会被框架二次 `init()`（先 `clearWidgets` 清空三表再重建 vanilla 挂件），hook 按当前渲染列表成员身份幂等重挂；关闭面板时从渲染/挂件/旁白三表按身份移除我方挂件，重开生成全新面板，不残留旧实例与文字——该幂等/清理语义以代码与探针为准。

## 目录布局

```
we-loader/
├── README.md                     # 本文件
├── LICENSE                       # MIT 许可证（WE Loader 自有代码）
├── LICENSES/                     # 多许可证全文：MIT / Weave Custom / Apache-2.0 / LGPL-2.1 / BSD-3-Clause
├── THIRD_PARTY_NOTICES.md        # 多组件许可证归属表（来源 / SPDX / 分发 / 义务 / 法律边界）
├── SECURITY-ASSESSMENT.md        # 安全评估（信任边界 / 隔离局限 / 残余风险 / 许可合规）
├── build.sh                      # 一键构建：编译 → 测试 → 打 jar / dist zip / wiki zip / 源码 zip
├── src/main/java/io/weloader/
│   ├── bootstrap/                # LoaderLauncher（main 形态）、AgentEntry（-javaagent 形态）、ArgsParser
│   ├── core/                     # ModLoader 引擎：发现/解析/排序/生命周期调度/关闭钩子
│   ├── mod/                      # ModContainer、ModMetadata、ModSide、LoadStage、ModSource、ModState
│   ├── classloader/              # ModClassLoader 隔离类加载器 + ClassByteTransformer 转换接缝
│   ├── api/                      # 对外稳定 API（annotation / event / registry / context）
│   ├── compat/fabric/            # fabric.mod.json 解析与入口点映射
│   ├── compat/neoforge/          # neoforge.mods.toml / mods.toml 解析与 @Mod 映射
│   ├── compat/we/                # we.mod.json 原生格式解析
│   ├── resolve/                  # 依赖图、拓扑排序、缺失/循环/版本范围校验
│   ├── inject/                   # weave 注入层 SPI 扩展点（WeaveInjector / InjectorRegistry / InjectContext）
│   ├── inject/jvm/               # JVM 层 weave 管线 transformer 与字节码留痕（标题屏/加载屏绑定）
│   ├── inject/ui/                # MOD 菜单 hook（反射叠加 Button，异常隔离）
│   ├── ui/                       # 内置 MOD 菜单视图模型（ModViewEntry / ModMenuViewModel）
│   ├── integrate/weave/           # weave 框架适配器（WeaveAdapter，实现 WeaveInjector）
│   ├── exception/                # 异常分层：根异常 + 解析/依赖/加载/入口四类
│   └── util/                     # 手写极简 JSON / TOML 子集解析、日志、校验
├── src/test/java/io/weloader/test/
│   └── TestSuite.java            # main 驱动内置断言套件（不依赖 JUnit）
├── vendor/weave/                 # vendored weave 上游源码与 ASM 9.7 构件（仅 main 进生产 jar）
│   ├── src/main/java/            # weave 核心框架（weave.*）
│   ├── src/demo/java/            # 上游 demo 骨架，不编译、不打入生产 jar
│   ├── src/test/java/            # 上游 harness 骨架，不编译、不打入生产 jar
│   ├── libs/asm-9.7.jar          # vendored ASM 9.7（BSD-3-Clause）
│   └── scripts/check.sh          # 上游独立编译门禁（--release 17 -Xlint:all）
├── examples/                     # 三个可打成 jar 的示例模组
│   ├── we-native-example/         # WE 原生格式（we.mod.json + 注解类）
│   ├── fabric-format-example/    # Fabric 格式（fabric.mod.json）
│   └── neoforge-format-example/  # NeoForge 格式（META-INF/neoforge.mods.toml）
├── wiki/                         # 维基源 Markdown（构建时打成 wiki zip）
└── dist/                         # 构建产物（脚本生成，可清理重建）
```

## 构建方法

前置条件：JDK 17。脚本内部固定使用盘外 JDK 17（`export JAVA_HOME=/home/user/jdk/jdk-17.0.21.1+2`），不依赖 PATH 上的 JRE。

```bash
./build.sh
```

`build.sh` 执行流程：

0. **获取 weave 源码（上游固定提交优先，镜像离线兜底）**：默认从上游仓库 https://github.com/CrispyTank/weave （`main` 分支，固定提交 `dfb2d06190bb8df4a82e1f762384d40db39fca15`）匿名浅克隆并校验 HEAD SHA；不一致打 WARN（非严格模式不阻断，`WE_LOADER_STRICT=1` 时阻断）。克隆/网络失败，或设置 `WE_LOADER_OFFLINE=1` 强制离线时，回退复制本地 `vendor/weave/src` 离线镜像，日志打 `WARN: 使用 vendored 镜像（上游不可达）`。获取结果写入 `build/weave-source.txt`（`SOURCE=upstream|fallback`、`COMMIT`、`FETCHED_DATE`）。上游出处记录见 `vendor/weave/UPSTREAM.txt`；克隆下来的 `.git`、`.gitignore` 不进入编译输入与产物，编译输入仅取 weave `src/main/java`。
1. 用 JDK 17 同时编译 WE 源码与获取到的 weave `src/main/java` 核心源码（`--release 17 -Xlint:all`，类路径含本地 vendored ASM jar，零警告）；
2. 把 ASM 9.7 字节码解压合并（shade）进产物类路径，排除 `module-info.class` 与上游 `META-INF/MANIFEST.MF`；
3. 编译测试套件；
4. 编译三个示例模组并打入 `dist/versions/WE-Loader-2.5.1-beta.9/mods/`；
5. 打主 jar（manifest `Main-Class: io.weloader.bootstrap.LoaderLauncher`、`Premain-Class`/`Agent-Class: io.weloader.bootstrap.AgentEntry`）：生产 jar 仅含 weave 核心 main + WE 类 + 合并后的 ASM，demo/harness 骨架不打入；
6. 生成版本清单 `WE-Loader-2.5.1-beta.9.json`（agent 形态：`mainClass=net.minecraft.client.main.Main`，加载器 jar 预置到 `libraries/` 本地镜像并由 `-javaagent` 挂载，无远程下载 URL）；
7. 运行测试套件，输出落盘 `dist/test-results.txt`；
8. 组装 `WE-Loader-2.5.1-beta.9-dist.zip`、`we-loader-wiki-2.5.1-beta.9.zip` 与 `we-loader-2.5.1-beta.9-source.zip`。

ASM 与其他构件均不从网络拉取：ASM 仅使用本地 vendored `vendor/weave/libs/asm-9.7.jar`（SHA-1 与 `UPSTREAM.txt` 校验一致）。源码分发包保留 `vendor/weave/src` 离线镜像用于离线可构建与审计；**构建默认拉取上游固定提交，vendor 镜像仅兜底**。

构建结束打印 `BUILD OK / TESTS PASSED`；任一步失败非零退出。上游独立门禁 `bash vendor/weave/scripts/check.sh` 在本轮结束后仍须编译 clean、退出码 0。

## 使用方法

### 独立主类形态

```bash
$JAVA_HOME/bin/java -jar dist/we-loader-2.5.1-beta.9.jar --mods ./mods --game-version 1.20.1
```

参数：

- `--mods <目录>`（或 `--mods=<目录>`）：模组目录，缺省 `./mods`；
- `--game-version <版本>`（或 `--game-version=<版本>`）：目标游戏版本，缺省 `1.20.1`。

### Java Agent 形态

```bash
$JAVA_HOME/bin/java -javaagent:we-loader-2.5.1-beta.9.jar=./mods -jar <游戏客户端>
```

Agent 参数即模组目录，缺省 `./mods`。Agent 形态在 `premain`/`agentmain` 保存收到的 `Instrumentation` 并注册单条由 weave 管线驱动的 `WeaveJvmTransformer`：标题屏 HEAD 与加载屏 RETURN 两条绑定经管线织入回调，未命中类直通原字节。

### 内置 MOD 菜单（Mod Menu 风格双区面板）

- 加载完成后，标题屏左上角叠加一个入口按钮（文案随游戏语言解析）；点开后进入叠加在标题屏上的独立面板：顶部标题「已安装模组 (n)」，下方 vanilla 搜索框实时按名称/版本/作者过滤，左侧可滚动条目列表（图标占位槽 + 名称 + 版本 + 来源标签，选中行高亮，带滚动条轨道/滑块，视口外条目裁剪不绘制），右侧选中条目详情（大图标占位、名称、版本、作者、自动换行简介、来源标签），底部「完成」按钮；缺字段显示 `—`。面板打开期间隐藏原生按钮与标题屏原版随机标语（random splash，反射暂存 TitleScreen 的 SplashRenderer 引用并置空其字段，关闭后原样还原），关闭后从渲染表/挂件表/旁白表按身份移除我方挂件并还原原生按钮与标语，不残留面板与文字。
- 数据来自加载器活跃实例的真实 `ModContainer` 列表（视图模型 `io.weloader.ui.ModMenuViewModel`），不硬编码示例名；来源标签：`WE → WE Loader（原生）`、`FABRIC → 兼容 Fabric`、`NEOFORGE → 兼容 NeoForge`。
- 文案本地化：内置纯 Java 解析层 `io.weloader.ui.ModMenuI18n`，内置 `en_us` / `zh_cn` / `zh_classical` 三套文案；运行时经反射从 MC `Options → LanguageManager` 读取当前语言码，缺译回落 `en_us`，不泄漏 key 名、不崩溃；我方界面文案全部走 key 解析，示例模组自身名称/简介属模组数据不在此层翻译。
- 实现边界：加载器类跑在 agent/系统类加载器，不能继承 MC 类，面板以「反射 + Proxy」实现——一个 Proxy 同时实现 `eqh`（渲染）/ `eqt`（点击/滚轮命中测试）/ `esn`（旁白），叠加挂件自绘背景/列表/详情，搜索框复用 vanilla `epr`，完成按钮复用 vanilla Button；未新建独立 Screen / 原生列表子类。hook 内全部反射异常被捕获并记入日志，不抛到 MC 主线程。混淆类名/方法名按 1.20.1 实测映射书写。二次 `init()` 幂等重挂：框架 `clearWidgets` 清空后，我方挂件按成员身份补齐，不重复累积；关闭后重开生成全新面板，不累积旧实例。布局按当前屏宽/高自适应，长简介自动换行并在面板底边界截断。无头环境经 X11 坐标实测：点入口按钮打开面板、点左列条目切换右侧详情、搜索输入过滤（含无匹配提示）、点「完成」关闭面板回标题屏，各态均有截图。残留项：面板列表条目真实图标素材（条目图标为纯色占位槽）。

#### 截图（MC 1.20.1 无头实测）

| 标题屏 Mods 入口按钮 | 双区面板（列表 + 详情） | 选中条目详情跟随 |
| --- | --- | --- |
| ![标题屏 Mods 入口按钮](wiki/assets/entry-button.jpg) | ![双区面板，左侧列表右侧详情](wiki/assets/panel.png) | ![选中 NeoForge 条目，右侧详情跟随](wiki/assets/selected-detail.png) |

| 搜索过滤 | 无匹配提示 | 完成后关闭回标题屏 |
| --- | --- | --- |
| ![搜索框输入 neoforge_ 过滤列表](wiki/assets/search-filter.png) | ![无匹配模组提示](wiki/assets/no-match.png) | ![点完成关闭面板回到标题屏](wiki/assets/closed.jpg) |

未注入时的原版标题屏对照（无 Mods 入口按钮）：

![原版标题屏，无 Mods 入口按钮](wiki/assets/vanilla-title.jpg)

### 启动加载屏右下角图标

- 游戏刚启动时的 Mojang/启动加载屏（1.20.1 `net.minecraft.client.gui.screens.LoadingOverlay`，混淆 `eud`）render 尾部，由单条 weave 管线驱动的 `WeaveJvmTransformer` 以 RETURN 绑定织入 hook；hook 懒加载注册我方纹理后在屏幕右下角绘制 WE Loader 立方体图标：距右/下边缘各约 10px，渲染尺寸 32px，透明底 PNG，不加背景色块、不描边。
- 资源随主 jar 打包：`assets/weloader/textures/icon.png`（256×256）与 `icon-32.png`（32×32，实际上传 GL 用图）；构建脚本在编译后把 `src/main/resources` 拷入编译目录再打主 jar。
- 矢量源：位图由已批准轮廓轨迹的 SVG 导出，矢量源 `wiki/assets/we-loader-icon.svg`（炭灰 `#3A3A3A` / 橙 `#E8762A`，透明底）随 wiki/source 文档包分发；SVG 不进主 jar（GL 只认 PNG）。
- 挂载边界：图标**只**挂在 `LoadingOverlay`（`eud`）。资源重载进度屏 `ProgressScreen`（混淆 `euo`）、模组菜单面板 `ModMenuPanel`、标题屏 `TitleScreen`（`euw`）均不出现图标；transformer 匹配范围由单测断言排除 `euo`/`euw`，hook 代码也无对 `euo` 的引用。
- 实现沿用既有注入模式：反射 + Proxy，不继承 MC 类；织入用 `COMPUTE_FRAMES` 并自定义 `getCommonSuperClass`（不加载 MC 类）；纹理注册、图像解码与 blit 全链路反射，异常 try/catch 隔离记日志，不抛到 MC 主线程。混淆名按 `client-mappings.txt` + javap 实测复核。
- 取证：无头 MC 1.20.1 真机截图确认启动加载屏右下角可见图标；标题屏、模组面板截图确认无图标。`ProgressScreen` 为 F3+T/资源包重载才出现的屏，本无头链路键盘事件未送达 GLFW，未截到该屏真机画面；其排除依据为 transformer 匹配范围单测 + 代码审查（hook 仅由 `eud` 尾部调用）。

![启动加载屏右下角 WE Loader 立方体图标](wiki/assets/loading-overlay-icon.png)

图：启动加载屏（`eud`）右下角 32px 透明底 WE Loader 立方体图标；标题屏与模组面板不出现图标。


### 分发包布局（供 HMCL 类启动器一键安装）

```
dist/WE-Loader-2.5.1-beta.9-dist.zip
├── versions/WE-Loader-2.5.1-beta.9/
│   ├── WE-Loader-2.5.1-beta.9.json   # 版本清单：id / inheritsFrom(1.20.1) / mainClass=net.minecraft.client.main.Main / libraries 本地镜像 / -javaagent jvm 参数 / mods
│   └── mods/                  # 预置三个示例模组 jar
└── libraries/io/weloader/we-loader/2.5.1-beta.9/
    └── we-loader-2.5.1-beta.9.jar     # 加载器 jar（本地 libraries 镜像，-javaagent 目标，无远程下载 URL）
```

## 已验范围

- **发现**：从 jar 与展开目录识别 WE / Fabric / NeoForge 各 1 个模组；
- **元数据解析**：id / name / version / authors 三种格式解析正确；
- **依赖排序**：满足依赖时被依赖者在前；缺失依赖报出缺失 id 与依赖方；循环依赖报出环路径；
- **生命周期**：CONSTRUCT → PRE_INIT → INIT → POST_INIT → READY 五阶段按序触发，示例模组回调被实际调用；
- **事件总线**：订阅者按注册顺序收到事件；单个订阅者抛异常不拖垮总线；
- **类隔离**：两个同名类分属不同模组加载器不串类；核心 API 类经父加载器委派可见；
- **weave 适配器**：
  - 适配器注册到注册表后，`onModConstruct` 在模组加载器上挂载转换器（可观测）；
  - 夹具纯 POJO 目标类经 WE 模组加载器加载，管线对该目标只执行一次，重复加载走已缓存类不重复转换；
  - 目标类由模组加载器定义；有效性门禁校验通过；夹具方法原始返回值未被破坏；
  - interceptor 回调被实际调用，观测记录到绑定身份；`onStage` 按五阶段顺序记录；
  - `close()` 后挂载引用与缓存引用释放；重复 `close()` 不抛异常；
  - 人为注入失败路径：适配器/注入器异常被注册表隔离记录，主线不中断，其余注入器仍被调用；
- **Fabric 字段对齐**：description、contributors、name 默认值、main/client/server 侧别归类、recommends 记为可选依赖不阻断；
- **NeoForge 字段对齐**：modLoader、loaderVersion、description 解析；`[[dependencies]]` required/mandatory 进依赖图、optional 仅记录；
- **版本范围**：`^`、`~`、`>=`、闭/开区间、逗号 AND 的满足/不满足判定；非法版本串给出可读原因；
- **坏模组隔离**：坏 JSON 与缺入口类被跳过并记入报告，正常模组继续加载；严格模式首个失败即中断；加载报告的已加载/跳过/错误计数可观测；
- **畸形拒绝**：坏 JSON、缺 id、缺 modId 仍产生 typed 异常；
- **兼容层冒烟**：Fabric main 入口、NeoForge 主类初始化方法被兼容层反射调用；
- **批次 1（loader/JVM 层，可无头自测）**：Fabric 经典入口三态（`ModInitializer/ClientModInitializer/DedicatedServerModInitializer`）新旧两套 FQN 调度识别；五态依赖/Person/Contact/版本区间谓词/语义版本元数据解析；ObjectShare 与启动参数；Kotlin 适配器歧义成员/实例成员/companion/多参函数式接口代理解析；NeoForge 总线按 8.0.5 证据对齐（重载全集、`post` 返回事件本身、优先级序位、`@SubscribeEvent` 成员、超类型匹配）；FML 容器/上下文/ModList/生命周期事件壳；DeferredRegister/DeferredHolder/能力壳句柄未绑定隔离异常；AccessTransformer 解析与转换接缝结构；非法句柄/歧义成员/缺失类/重复注册/空键/坏 AW 条目等负例均被拦截；
- **批次 2（MC 运行时门面，引用层）**：38 个现役 Fabric API 模块与 NeoForge E1–E11 事件类型可编译、可引用，并按上游源码方法级镜像（继承链/可取消标记/枚举/嵌套类型对齐）；纯 JVM 可测的事件聚合注册、TriState/Identifier/记录访问器/注解元数据/继承链/可取消标记与总线派发经 harness 断言；绑定真实 MC Registry/世界/实体/网络/渲染/客户端运行时的部分仅为委托接缝/占位，**未在无头环境实测**，详见 `wiki/08-兼容层说明.md`「B2 兼容门面残余风险」。
- **MOD 视图模型**：三示例模组名称/版本/作者/简介/来源标签映射正确；缺简介归一为 `—`；空列表与 null 输入返回空列表；未知来源不抛异常；
- **注入注册与匹配**：Agent 运行时保存 `Instrumentation` 并持有单条 `WeaveJvmTransformer`；匹配器命中标题屏 `euw`，不命中 Screen `euq` 与具名 MC 类。2.5.0 两条绑定仅在合成目标探针下验证命中/留痕，真实 MC JVM 内的类改写待真机复测。
- **字节码留痕**：合成 `euw` 类（含 `b()V`）喂入 transformer，记录一条留痕、`modified=true`、前后长度非零；无关类直通且不记命中。
- **分发包清单**：版本清单 JSON 字段完整（id、inheritsFrom、mainClass、libraries、arguments、mods）。
- **兼容门面收口（离线合成目标）**：ModMenu API 门面（`com.terraformersmc.modmenu.api.*`）自研签名并归入提供面；AW 访问加宽已从发现链路接入真实管线——`fabric.mod.json` 的 `accessWidener` 资源在 discover 阶段解析并跨模组聚合到共享注册表，共享加宽器作为链首挂到每条模组加载器（顺序 AW 加宽 → weave 管线 → 有效性门禁），合成类经 ASM 改写并 `ClassReader` 回读断言 public/非 final、未命中直通；最小 Mixin 兼容子集（`@Mixin` 目标解析、`@Inject` HEAD/RETURN 映射到 weave 接缝）离线绑定登记；intermediary tiny v2 解析器（intermediary↔obf）合成夹具自测；版本谓词 OR/预发布数值/构建元数据/互嵌通配边角补齐。真实 MC 类上的 AW 兼容性（父类可见性、桥接方法、接口默认方法、官方映射）仍 `BLOCKED-on-real-MC`，rename 改名与跨类引用更新本轮不落地，详见 `wiki/13-未实现项分类清单.md`。

## 元数据惯例、版本范围与错误隔离

### Fabric / NeoForge 字段对齐

- Fabric：`description`、`contributors`、`name`（缺省取 id）为安全默认值；`entrypoints.main/client/server` 映射 MAIN/CLIENT/SERVER 侧别；`depends` 为必需依赖，`recommends` 为推荐依赖（仅记录不阻断）。
- NeoForge：顶层 `modLoader`、`loaderVersion`；`[[mods]]` 的 `description`；`[[dependencies]]` 中 `type=required` 或 `mandatory=true` 进依赖图，`type=optional` 仅记录。

### 版本范围语法

| 写法 | 含义 |
| --- | --- |
| `*` / 空 | 任意版本 |
| `1.0.0` | 精确版本相等 |
| `^1.2.3` | 主版本兼容（同主版本，不低于基线） |
| `~1.2.3` | 次版本兼容（同主、次版本，不低于基线） |
| `>=` `<=` `>` `<` | 比较符约束 |
| `[a,b]` / `(a,b)` | 闭/开区间（括号可混合） |
| `>=1.0.0, <2.0.0` | 逗号多条件 AND |

版本按主/次/补丁分段数值比较；预发布后缀按点分 token 数值比较（前导零归一、超长数值按大整数比较），构建元数据 `+<build>` 剥离忽略、不参与次序；互嵌通配（通配段后再写固定段）判非法谓词；无法解析的版本记为不满足并给出可读原因。

### 坏模组隔离与严格模式

- 默认策略：坏 JSON/TOML、缺 id、入口类缺失等坏模组收集为跳过记录，继续加载其余模组；生命周期/入口异常按单模组隔离，不拖垮事件总线与其余模组。
- 严格模式：构造加载器时开启，任一阶段首个失败即中断。
- 结构化报告：`ModLoader.getReport()`（`io.weloader.core.LoadReport`）暴露已加载列表、跳过记录（来源名/模组 id/阶段/原因/原始异常）、已加载数、跳过数与错误计数。

## 注入层（weave）适配

### 架构链路

```
模组 jar / 目录
   │  ModClassLoader.findClass（自有 URL 路径，不走父委派）
   ▼
原始 class 字节（readOwnResource）
   │  ClassByteTransformer（适配器包装：TransformPipeline + ValidityGate）
   ▼
weave TransformPipeline.apply：ClassReader 解析 TargetType → TargetMatcher 匹配
   → 按 MixinPhase / order 排序执行 Transformer（ASM 改写）
   ▼
ValidityGate.validate 校验转换后字节（未通过抛 ClassFormatError）
   ▼
defineClass 定义到模组加载器
```

### 扩展点接口（SPI）

| 类型 | 全限定名 | 说明 |
| --- | --- | --- |
| 注入器接口 | `io.weloader.inject.WeaveInjector` | `getId()` / `onModConstruct(InjectContext)` / `onStage(LoadStage)` / `close()`（默认空实现） |
| 注册表 | `io.weloader.inject.InjectorRegistry` | `register` / `dispatchConstruct` / `dispatchStage` / `closeAll`；单注入器抛 Throwable 被捕获记录隔离 |
| 挂载上下文 | `io.weloader.inject.InjectContext` | 只读：`getClassLoader()` / `getMetadata()` / `getStage()`，不暴露可变内部状态 |
| 转换接缝 | `io.weloader.classloader.ClassByteTransformer` | 函数式接口，`byte[] transform(String internalName, byte[] original, ClassLoader loader)`；`IDENTITY` 为直通实现 |
| 适配器 | `io.weloader.integrate.weave.WeaveAdapter` | 实现 `WeaveInjector`，内部持有一个 `weave.core.WeaveFramework` 实例 |

### 适配器装配路径

- 引导装配：`io.weloader.bootstrap.LoaderLauncher` 在启动期调用 `WeaveAdapter.attachTo(loader.getInjectorRegistry())`，把适配器注册进注册表；
- 也可手动装配：`WeaveAdapter adapter = WeaveAdapter.attachTo(registry);` 或 `new WeaveAdapter()` 后 `registry.register(adapter)`。

### 三类绑定注册入口（委托内部框架，签名与 `WeaveFramework` 门面对齐）

| 入口 | 说明 |
| --- | --- |
| `registerAccessor(id, matcher, phase, order, descriptor, generatedMethodName)` | accessor 绑定（字段访问器生成） |
| `registerInvoker(id, matcher, phase, order, descriptor, generatedMethodName)` | invoker 绑定（方法调用包装生成） |
| `registerInterceptor(id, matcher, phase, order, methodName, methodDescriptor, hookKind, callback)` | interceptor 绑定（`HookKind`：HEAD / RETURN_MODIFY / CANCEL / THROW / REDIRECT / MODIFY_ARG / WRAP；部分描述符与回调为 model/contract 形态，见「已知边界」） |
| `registrationCount()` | 三类绑定总数 |
| `createLoader(modId, parent, ownedPrefixes...)` | 按已挂载模组的类加载器创建框架侧转换加载器（排障/后续接入用） |

目标匹配器为函数式接口 `weave.registration.TargetMatcher#matches(TargetType)`；`TargetType` 提供 `internalName()` 与 `superclassInternalName()`。绑定粗阶段为 `MixinPhase.BEFORE_TARGET` / `AFTER_TARGET`，阶段内按 `order` 排序。

### 阶段映射

- WE 生命周期阶段 `CONSTRUCT / PRE_INIT / INIT / POST_INIT / READY` 经注册表 `dispatchStage` 逐阶段调用 `WeaveAdapter.onStage`；适配器记录顺序观测，作为 weave 侧准备/广播时机；
- `onModConstruct` 在 CONSTRUCT 阶段、模组加载器创建之后、入口类加载之前调用，完成转换器挂载；
- `close()` 在加载器关闭钩子中调用，释放框架绑定与缓存引用。

调用顺序与注册顺序一致；适配器自身异常按既有注入器隔离规则记录后继续，不拖垮加载主线。并发语义沿用框架：copy-on-write 绑定、不可变快照、按加载身份缓存转换结果；适配器不新增可变共享状态。

### 已知边界（当前版本）

- 不挂接真实 Minecraft 客户端 jar 与 mappings，不做模组 jar 内 weave 描述符的自动解析；
- 不做类重载重定义、跨加载器 Mixin 冲突实测，不提供 NeoForge 版本号矩阵兼容表；
- `AccessorDescriptor` / `InvokerDescriptor` 等部分描述符与回调为 model/contract 形态（声明式元数据，不做反射直取/直调）；HEAD 钩子的回调分发为真实链路，测试断言只针对真实暴露的接缝：注册数、pipeline apply 次数、加载器身份、门禁结果、观测记录；
- 上游 `src/demo` 与 `src/test`（harness）骨架不编译、不打入生产 jar，其断言不在本轮执行；上游 `vendor/weave/docs`、`LICENSE`、`SECURITY-ASSESSMENT.md`、`README` 保留为上游参考，不并入 WE 维基正文。

## 许可证与合规

### 许可矩阵

| 组件 | 标识 | 分发方式 | 说明 |
| --- | --- | --- | --- |
| WE Loader 自有代码 `io.weloader.**` | MIT | 随产物分发 | 自有实现，根目录 `LICENSE` 与 `LICENSES/LICENSE-MIT.txt` 正文一致（仅对应自有代码） |
| vendored weave `weave.**` | `LicenseRef-Weave-Custom`（Weave Custom License） | 随产物分发 | 来源 https://github.com/CrispyTank/weave ；上游源码在 `vendor/weave/`，版权声明保留于 `vendor/weave/LICENSE`，全文见 `LICENSES/LICENSE-WEAVE-CUSTOM.txt` |
| ASM 9.7 | BSD-3-Clause | 随产物分发 | vendored jar `vendor/weave/libs/asm-9.7.jar`，shade 进主 jar（38 个 `.class`），保留署名与免责声明 |
| Kotlin 运行时（stdlib + coroutines） | Apache-2.0 | 随产物分发 | vendored 于 `vendor/kotlin/lib/`，shade 进主 jar 供模组父委派可见；SHA-1 校验见 `vendor/kotlin/UPSTREAM.txt` |
| Kotlin 编译器工具链 | Apache-2.0 | 仅构建期，不分发 | embeddable/reflect/daemon/script-runtime/trove/annotations 仅离线编译 `.kt` 使用，不打入主 jar |
| Fabric Loader / Fabric API（FabricMC） | Apache-2.0 | 自研兼容门面，非上游分发 | 不打包 fabric-loader / fabric-api jar；`net/fabricmc/**` 门面类为 WE 独立编写、委托内部容器/总线，不含上游源码字节 |
| NeoForge（neoforged） | LGPL-2.1-only | 自研兼容门面，非上游分发 | 不打包 NeoForge jar；`net/neoforged/**` 门面类为 WE 独立编写、委托内部容器/总线，不含上游源码字节 |

完整归属、义务与法律边界见 `THIRD_PARTY_NOTICES.md`；五份许可证全文位于 `LICENSES/`。

### 多许可证结构

- **随产物分发**：自有 MIT 代码 + vendored weave（Weave Custom License / `LicenseRef-Weave-Custom`）+ ASM（BSD-3-Clause）+ Kotlin stdlib/coroutines 运行时（Apache-2.0）。
- **适配层边界**：`io.weloader.integrate.weave.WeaveAdapter` 等 WE 侧适配层是独立编写的胶水层，不是 weave 源码的派生作品；vendored weave 类随主 jar 分发时沿用其自研许可。
- **仅参考、不分发上游构件**：Fabric Loader / Fabric API（Apache-2.0）、NeoForge（LGPL-2.1-only）与 Kotlin 编译器工具链（Apache-2.0）的许可证文本留存于 `LICENSES/` 备查；产物不包含其 jar 与源码，主 jar 内出现的 `net/fabricmc/**`、`net/neoforged/**` 类均为 WE 独立编写的兼容门面。本项目不打包、不派生上游 fabric-language-kotlin（FLK）模组本体。
- **兼容层独立编写**：Fabric / NeoForge 元数据解析、入口映射与 API 门面为本项目独立实现，不复制、不反编译、不派生上游源码；主 jar 经构建后扫描复核：`net/minecraftforge/**` 一律禁止，`net/fabricmc/**`、`net/neoforged/**` 仅允许自研门面白名单前缀。
- **LGPL 边界**：当前未包含 NeoForge 代码，其 LGPL copyleft 不延伸到本项目；将来若引入任何 NeoForge 派生代码，须单独隔离并履行 LGPL 源码提供义务。
- **Apache 边界**：Apache-2.0 专利授权与署名义务仅在实际包含 Apache 组件代码时适用；当前不含其代码，该义务不触发。

### Minecraft EULA 边界

本加载器**不附带、不重分发** Minecraft 客户端、服务端或其资源；使用者运行模组所用的 Minecraft 副本须自行获取，并遵守 Mojang EULA 与相关商业条款。

### 第三方二进制依赖

- **ASM 9.7**：vendored 于 `vendor/weave/libs/asm-9.7.jar`，BSD-3-Clause，SHA-1 `073d7b3086e14beb604ced229c302feff6449723`，共 39 个 `.class`（35 个 `org/objectweb/asm` + 3 个 `org/objectweb/asm/signature` + `module-info.class`）；shade 进主 jar 时排除 `module-info.class`，实际并入 38 个 ASM 类。
- **Kotlin stdlib 2.0.21 / coroutines 1.6.4**：vendored 于 `vendor/kotlin/lib/`，Apache-2.0，SHA-1 逐字节校验（见 `vendor/kotlin/UPSTREAM.txt`）；stdlib 与 coroutines shade 进主 jar，经父委派对模组可见；编译器/反射/守护进程等仅构建期使用，不随产物分发。
- 运行时不下载任何 Maven 构件；JSON / TOML 解析为手写极简实现；测试套件为 main 驱动内置断言，不依赖 JUnit。

## 残余风险

- 未与真实 Minecraft 客户端联调，世界/注册表挂接点尚未对接；
- 版本谓词已实现区间开合、通配段、`^`/`~`/比较符、逗号 AND、OR 组合、通配主版本、预发布数值次序（前导零/大整数）、构建元数据忽略与互嵌通配拒绝；完整 Maven 版本区间与预发布元数据边角仍以真实 Maven 语义为准，未覆盖边界列入 B/C 分类清单。
- 类隔离基于 URLClassLoader 委派层级，未启用 SecurityManager / 模块沙箱，模组代码仍具备 JVM 同等权限；
- 字节码转换链路经有效性门禁校验；2.5.0 两条 JVM 绑定仅在合成目标与既有 E2E 探针下通过，未在真实 MC JVM 复测。未覆盖：行按钮交互未测；复杂类结构下织入完整性与跨加载器挂件派发仍待真机复核。
- **B2 运行时门面为引用层占位**：现役 Fabric API / NeoForge 事件门面（含 79 个客户端事件、45 个 `deprecated/` 旧版回调）已按上游源码做方法级镜像（公开方法/构造器/字段/枚举/继承链/可取消标记对齐），但 MC 对象访问器与回调形参在无头环境仍以 `Object`/泛型占位，方法体未落地 MC 类型；事件静态 `Event` 字段初始化为占位 null，未挂真实总线派发；依赖真实 MC Registry、世界、实体、物品/方块、网络、命令、渲染、客户端输入、声音、粒子、资源/数据生成的回调与求值均 `BLOCKED-on-real-MC（无头环境未验证）`，文档与回报不得视为已落地或已实测。仍有 23 个 NeoForge 注册位/事件候选（网络 payload、数据地图、数据包、权限等）与部分 FML 内部 SPI 列待复核，签名未提取前不编造。
- **待复核签名**：FML 独立仓库源码未取得，`ModInfo/IModInfo` 全量成员、生命周期事件访问器（`enqueueWork` 等）、`@Mod` 除 `value()` 外成员、扩展点/配置/扫描记录类型仍标「待复核」，不计入已对齐；EventBus 8.0.5 重载/序位/注解成员已据 Central 源码核实。
- 不处理 Forge 旧版（1.20.1 之前）专属 ASM 钩子。

更多说明见 `wiki/` 目录与 `SECURITY-ASSESSMENT.md`。
