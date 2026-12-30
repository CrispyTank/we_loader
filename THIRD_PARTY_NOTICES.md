# 第三方构件与许可证归属声明（THIRD_PARTY_NOTICES）

本文件列出 WE Loader 产物中涉及的全部组件、其许可证、是否随产物分发、随分发的内容、相应义务与法律边界。许可证全文见根目录 `LICENSES/` 目录。本项目不从 Maven 或其他构件仓库下载任何依赖；许可证文本为合规文档，不构成第三方构件引入。

## 1. 许可矩阵

| # | 组件 | 标识 | 许可证 | 随产物分发 | 来源 | 分发内容 | 许可证全文 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | WE Loader 自有代码 `io.weloader.**` | MIT | MIT | 是 | 本仓库 | 全部自有源码与编译产物 | `LICENSES/LICENSE-MIT.txt`（与根目录 `LICENSE` 正文一致；仅对应 WE Loader 自有代码） |
| 2 | vendored weave `weave.**` | `LicenseRef-Weave-Custom` | Weave Custom License（Weave 自研许可证） | 是（源码 vendored + 编译后类进主 jar） | https://github.com/CrispyTank/weave （main 固定提交 `dfb2d06190bb8df4a82e1f762384d40db39fca15`；本地 `vendor/weave/` 为离线镜像与审计兜底） | `vendor/weave/src/main/java/**` 源码；编译后 `weave.**` 类进入主 jar；上游版权声明保留于 `vendor/weave/LICENSE`。构建基准为上游固定提交，vendor 镜像仅兜底 | `LICENSES/LICENSE-WEAVE-CUSTOM.txt`（与 `vendor/weave/LICENSE` 逐字节一致） |
| 3 | ASM 9.7 | BSD-3-Clause | BSD-3-Clause | 是（shade 38 个类 + vendored jar） | OW2 ASM，http://asm.ow2.org ；本地副本 `vendor/weave/libs/asm-9.7.jar` | 字节码类经 shade 合并进主 jar（38 个 `.class`）；vendored jar 保留在源码树供编译与追溯 | `LICENSES/LICENSE-BSD-3-Clause.txt`（ASM 上游原文） |
| 4 | Fabric Loader / Fabric API | Apache-2.0 | Apache-2.0 | 否（自研兼容门面，非上游分发） | https://github.com/FabricMC/fabric-loader | 不打包 fabric-loader / fabric-api jar；主 jar 内 `net/fabricmc/api/**`、`net/fabricmc/loader/api/**`、`net/fabricmc/loader/util/version/**`、`net/fabricmc/fabric/api/**` 为 WE 独立编写的兼容门面，委托内部容器/上下文/事件总线；不含上游源码字节 | `LICENSES/LICENSE-APACHE-2.0.txt`（备查；产物未包含 Apache 组件代码） |
| 5 | NeoForge | LGPL-2.1-only | LGPL-2.1-only | 否（自研兼容门面，非上游分发） | https://github.com/neoforged/NeoForge | 不打包 NeoForge jar；主 jar 内 `net/neoforged/fml/**`、`net/neoforged/bus/api/**`、`net/neoforged/api/**`、`net/neoforged/neoforge/**`、`net/neoforged/neoforgespi/**` 为 WE 独立编写的兼容门面，委托内部容器/上下文/FML 总线；不含上游源码字节 | `LICENSES/LICENSE-LGPL-2.1.txt`（备查；产物未包含 LGPL 组件代码） |
| 6 | Kotlin 运行时（stdlib + coroutines） | Apache-2.0 | Apache-2.0 | 是（shade 进主 jar，供模组父委派可见） | Maven Central：`org.jetbrains.kotlin:kotlin-stdlib:2.0.21`、`org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.6.4`；本地 `vendor/kotlin/lib/` | `kotlin.**`、`kotlinx.coroutines.**` 运行时类经 shade 合并进主 jar；仅运行时构件，不含编译器/反射/守护进程 | `LICENSES/LICENSE-APACHE-2.0.txt`（Apache-2.0 原文） |
| 7 | Kotlin 编译器工具链（embeddable/reflect/daemon/script-runtime/trove/annotations） | Apache-2.0 | Apache-2.0 | 否（仅离线构建期使用，不打入主 jar，不随产物分发） | Maven Central：`org.jetbrains.kotlin:kotlin-compiler-embeddable:2.0.21` 等；本地 `vendor/kotlin/lib/` | 仅在本机离线编译示例 `.kt` 时入编译器类路径；主 jar 与源码包均不含这些构件的 `.jar` / `.class` 二进制 | `LICENSES/LICENSE-APACHE-2.0.txt`（备查；产物未包含其代码） |

## 2. 各组件义务与法律边界

### 2.1 WE Loader 自有代码（MIT）

- 自有实现，根目录 `LICENSE` 与 `LICENSES/LICENSE-MIT.txt` 为 MIT 正文。
- 义务：再分发时保留版权声明与 MIT 许可声明；按 MIT 条款不提供担保。
- `LICENSES/LICENSE-MIT.txt` 仅对应 WE Loader 自有代码，不适用于 vendored weave。

### 2.2 vendored weave（LicenseRef-Weave-Custom，Weave Custom License）

- 上游源码位于 `vendor/weave/`，包名 `weave.**`；上游许可证与版权声明保留于 `vendor/weave/LICENSE`（版权所有 © 2026 Weave 项目贡献者），全文同步留存于 `LICENSES/LICENSE-WEAVE-CUSTOM.txt`。
- **构建基准**：weave 源码以上述上游仓库固定提交 `dfb2d06190bb8df4a82e1f762384d40db39fca15` 为基准（记录于 `vendor/weave/UPSTREAM.txt`）；本地 `vendor/weave/src` 为离线镜像与审计兜底，构建默认拉取上游固定提交，镜像仅兜底。
- 编译后 `weave.**` 类随主 jar 分发，沿用其自研许可。当前 vendored 源码与上游固定提交一致，本项目未修改 weave 框架源码。
- **自研许可义务（对应上游 LICENSE 第三条 / 第四条）**：
  1. 保留原始版权声明与许可证全文，不得删除或掩盖；
  2. 对源码的修改须在被修改文件或随附说明中注明修改内容、日期与修改人（本项目当前未改动 vendored 源码，故无修改标注项）；
  3. 衍生作品与 weave 重叠的部分继续适用本许可证；
  4. 随二进制副本提供获取对应源码的途径，或公开说明来源；
  5. 对外成果建议署名注明"基于 Weave 自研许可证发布"，并附许可副本或链接。
- **适配层边界**：`io.weloader.integrate.weave.WeaveAdapter` 等 WE 侧适配层是独立编写的胶水层（SPI 挂载、阶段映射与引用桥接），**不是 weave 源码的派生作品**；vendored weave 类本身随主 jar 分发时沿用其自研许可。
- 上游 `src/demo/java`、`src/test/java`（harness）骨架不编译、不打入生产 jar；上游 `vendor/weave/docs`、`README`、`SECURITY-ASSESSMENT.md`、`CONTRIBUTORS.md` 保留为上游参考，不并入 WE 维基正文。

### 2.3 ASM 9.7（BSD-3-Clause）

| 项 | 值 |
| --- | --- |
| 构件 | `org.objectweb.asm:asm:9.7` |
| 本地副本 | `vendor/weave/libs/asm-9.7.jar` |
| SHA-1 | `073d7b3086e14beb604ced229c302feff6449723` |
| 条目构成 | 原始 jar 共 39 个 `.class`（35 个 `org/objectweb/asm/**` + 3 个 `org/objectweb/asm/signature/**` + `module-info.class`）；shade 进主 jar 时排除 `module-info.class` 与上游 `META-INF/MANIFEST.MF`，实际并入 38 个 ASM 类 |
| 项目主页 | http://asm.ow2.org  |
| Maven Central | https://repo1.maven.org/maven2/org/objectweb/asm/asm/9.7/ |

- 义务：再分发保留 BSD 版权声明、三段条件清单与免责声明；不得使用版权持有人或贡献者名义为衍生产品背书。
- 随产物分发的 BSD-3 全文即 ASM 上游许可证原文（`LICENSES/LICENSE-BSD-3-Clause.txt`），版权行 `Copyright (c) 2000-2011 INRIA, France Telecom` 已原样保留，未改写条款、未使用占位符。
- ASM 仅用于类读取、类生成与方法访问者层面的字节码转换，未修改其类内署名信息。

### 2.4 Fabric Loader / Fabric API（Apache-2.0，自研兼容门面，非上游分发）

- 兼容层包含两类自研内容：Fabric 元数据解析（`io.weloader.compat.fabric.*`）与独立编写的 Fabric Loader / Fabric API 兼容门面。门面类沿用上游 API 全限定名以方便模组引用，位于 `net/fabricmc/api/**`、`net/fabricmc/loader/api/**`、`net/fabricmc/loader/util/version/**`、`net/fabricmc/fabric/api/**`，实现类位于 `io/weloader/core/compat/fabric/**`，内部委托 WE 自有容器、元数据、上下文与事件总线。
- **独立编写、不派生**：门面接口签名按上游 API 对齐，但方法体全部由 WE 自行实现；未复制、未反编译、未派生 fabric-loader / fabric-api 任何源码；产物不打包上游 fabric-loader、fabric-api 或其他 Fabric 构件 jar。
- Apache-2.0 的专利授权与署名义务**仅在实际包含 Apache 组件代码时适用**；当前产物不含其代码，该义务不触发。保留 `LICENSES/LICENSE-APACHE-2.0.txt` 仅作合规备查。
- Fabric API 运行时模块门面（网络/渲染/世界/实体/命令/资源/数据生成等）当前为可编译、可引用的引用层：公开方法/构造器/字段/枚举/继承链/可取消标记按上游源码方法级镜像，但 MC 对象以 `Object`/泛型占位，事件静态字段初始化为 null，绑定真实 MC 运行时的回调与求值标注 `BLOCKED-on-real-MC（无头环境未验证）`，不属于已落地实测功能。
- **提供面登记**：`FabricApiRegistry` 中登记的模块 id 仅映射到上述我方自写门面包（包路径可追溯，见 `wiki/08-兼容层说明.md` 登记表）；登记行为不引入任何上游 Fabric API 源码或二进制，也不代表对应模块运行时已实现。

### 2.5 NeoForge（LGPL-2.1-only，自研兼容门面，非上游分发）

- 兼容层包含两类自研内容：NeoForge 元数据解析（`io.weloader.compat.neoforge.*`）与独立编写的 FML / NeoForge 事件兼容门面。门面类沿用上游 API 全限定名，位于 `net/neoforged/fml/**`、`net/neoforged/bus/api/**`、`net/neoforged/api/**`、`net/neoforged/neoforge/**`、`net/neoforged/neoforgespi/**`，实现类位于 `io/weloader/core/compat/neoforge/**`，内部委托 WE 自有容器、元数据、上下文与每模组私有总线。NeoForge E1–E11 游戏事件门面已按上游源码方法级镜像（继承链/可取消标记/枚举/嵌套类型对齐），绑定真实 MC 世界/实体/客户端的回调标注 `BLOCKED-on-real-MC（无头环境未验证）`。
- **独立编写、不派生**：门面接口签名按上游 FML API 对齐，方法体全部由 WE 自行实现；未复制、未反编译、未派生 NeoForge 任何源码；产物不打包 NeoForge、Forge 或其他上游构件 jar。
- **LGPL 传染性边界**：因未包含任何 NeoForge 代码，LGPL copyleft 义务不延伸到本项目，本项目其余代码仍按各自 MIT / Weave Custom / BSD-3-Clause 条款发布。将来若引入任何 NeoForge 派生代码，必须将该部分单独隔离，并按 LGPL-2.1-only 履行对应源码提供、再许可与声明义务。
- 保留 `LICENSES/LICENSE-LGPL-2.1.txt` 仅作合规备查。

### 2.6 Kotlin 运行时与编译器工具链（Apache-2.0，vendored 离线构件）

- **运行时（随主 jar 分发）**：`kotlin-stdlib:2.0.21` 与 `kotlinx-coroutines-core-jvm:1.6.4` 从 Maven Central 拉取，SHA-1 逐字节校验（清单见 `vendor/kotlin/UPSTREAM.txt` 与各 `*.jar.sha1`），经 shade 合并进主 jar，通过模组类加载器父委派对依赖 Kotlin 的模组可见。二者均为 Apache-2.0 许可；再分发保留版权与许可声明，Apache-2.0 全文留存于 `LICENSES/LICENSE-APACHE-2.0.txt`。
- **编译器工具链（不随产物分发）**：`kotlin-compiler-embeddable`、`kotlin-reflect`、`kotlin-daemon-embeddable`、`kotlin-script-runtime`、`trove4j`、`annotations` 仅在离线构建期进入编译器类路径，不打入主 jar，也不进入源码包二进制清单；同样为 Apache-2.0。
- **边界声明**：本项目不打包、不派生上游 `fabric-language-kotlin`（FLK）模组本体的 jar 或源码字节；主 jar 内不含任何 `fabric-language-kotlin` / FLK 包类。Kotlin 入口适配器为 WE 侧独立编写的兼容层（`io.weloader.core.compat.KotlinEntrypointResolver` 等），仅复用 vendored 的标准库运行时。

### 2.7 ModMenu API 门面（自研接口壳，非上游分发）

- 主 jar 内 `com/terraformersmc/modmenu/api/**` 为 WE 按上游 ModMenu API 全限定名独立编写的接口壳（`ModMenuApi`、`ConfigScreenFactory`、`ModConfigScreenFactory`）；签名取自 iris `1.7.6+mc1.20.1` 夹具 jar 的 `javap` 取证，方法体由 WE 自行实现，未复制、未反编译、未派生 ModMenu 上游源码。
- 产物不打包 ModMenu 模组本体 jar 或其资源；真实配置界面渲染依赖运行时 ModMenu 模组与 MC `Screen` 类型，当前为占位门面，`BLOCKED-on-real-MC`。

### 2.8 映射数据（Mojang / Fabric intermediary，不随产物再分发）

- 本地 `mc-sdk/**/client-mappings.txt` 为官方 Mojang named→obf 映射；Fabric intermediary 构件 `net.fabricmc:intermediary:1.20.1:v2`（tiny v2）POM 未声明 license。
- 本项目源码包 / 主 jar / dist / wiki **不含**任何真实 MC 映射样本或 intermediary blob；`io.weloader.resolve.mapping` 仅为解析文本的自研代码，测试夹具全部为虚构符号。映射数据仅在运行时从使用者本地 mc-sdk 路径加载，其再分发与使用须遵守对应上游许可口径。

## 3. 多许可证结构说明

- **随产物分发**：WE 自有代码（MIT）+ vendored weave（Weave Custom License / `LicenseRef-Weave-Custom`）+ ASM（BSD-3-Clause）+ Kotlin stdlib/coroutines 运行时（Apache-2.0）。
- **仅参考、不分发上游构件**：Fabric Loader / Fabric API（Apache-2.0）、NeoForge（LGPL-2.1-only）、Kotlin 编译器工具链（Apache-2.0）；产物不包含其 jar 与源码，主 jar 内出现的 `net/fabricmc/**`、`net/neoforged/**` 类均为 WE 独立编写的兼容门面。其许可证文本留存于 `LICENSES/` 备查。
- **Minecraft EULA 边界**：本加载器不附带、不重分发 Minecraft 客户端、服务端或其资源；使用者运行模组时使用的 Minecraft 副本须自行获取，并遵守 Mojang EULA 与相关商业条款。

## 4. 完整性校验

- 主 jar 扫描：`net/minecraftforge/**` 一律不允许；`net/fabricmc/**`、`net/neoforged/**` 仅允许 WE 自研门面白名单前缀（`net/fabricmc/api/`、`net/fabricmc/loader/api/`、`net/fabricmc/loader/util/version/`、`net/fabricmc/fabric/api/`、`net/neoforged/fml/`、`net/neoforged/bus/api/`、`net/neoforged/api/`、`net/neoforged/neoforge/`、`net/neoforged/neoforgespi/`），白名单外的上游包名/构件即判失败；
- 源码包仅含本仓库自有源码（含自研兼容门面 `.java`）、`vendor/weave` 自有 vendored 源码与 ASM vendored jar，以及离线构建所需的 vendored Kotlin 构件（`vendor/kotlin/lib/`，Apache-2.0，清单与 SHA-1 见 `vendor/kotlin/UPSTREAM.txt`）；不含 Fabric/NeoForge/Forge 上游仓库源码，也不含上游 fabric-language-kotlin（FLK）本体 jar / `.class` 二进制；
- 仓库内不存放任何 token、凭据或机密信息。
- **取证夹具不入库**：离线取证所用的第三方重型模组 jar（如 Create / Iris / JEI / mezz_config / Sodium 等测试夹具）仅保存在仓库外的本机取证目录，不进入源码树、主 jar、source.zip / dist.zip / wiki.zip；离线单测仅以元数据文本片段（`fabric.mod.json` / `mods.toml` 片段）作 fixture，不依赖上述二进制 jar。
