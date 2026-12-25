# 第三方构件与许可证归属声明（THIRD_PARTY_NOTICES）

本文件列出 WE Loader 产物中涉及的全部组件、其许可证、是否随产物分发、随分发的内容、相应义务与法律边界。许可证全文见根目录 `LICENSES/` 目录。本项目不从 Maven 或其他构件仓库下载任何依赖；许可证文本为合规文档，不构成第三方构件引入。

## 1. 许可矩阵

| # | 组件 | 标识 | 许可证 | 随产物分发 | 来源 | 分发内容 | 许可证全文 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | WE Loader 自有代码 `io.weloader.**` | MIT | MIT | 是 | 本仓库 | 全部自有源码与编译产物 | `LICENSES/LICENSE-MIT.txt`（与根目录 `LICENSE` 正文一致；仅对应 WE Loader 自有代码） |
| 2 | vendored weave `weave.**` | `LicenseRef-Weave-Custom` | Weave Custom License（Weave 自研许可证） | 是（源码 vendored + 编译后类进主 jar） | https://github.com/CrispyTank/weave （main 固定提交 `9fd209ab6d579b433ca907108d97165cc2a83c53`；本地 `vendor/weave/` 为离线镜像与审计兜底） | `vendor/weave/src/main/java/**` 源码；编译后 `weave.**` 类进入主 jar；上游版权声明保留于 `vendor/weave/LICENSE`。构建基准为上游固定提交，vendor 镜像仅兜底 | `LICENSES/LICENSE-WEAVE-CUSTOM.txt`（与 `vendor/weave/LICENSE` 逐字节一致） |
| 3 | ASM 9.7 | BSD-3-Clause | BSD-3-Clause | 是（shade 38 个类 + vendored jar） | OW2 ASM，http://asm.ow2.org ；本地副本 `vendor/weave/libs/asm-9.7.jar` | 字节码类经 shade 合并进主 jar（38 个 `.class`）；vendored jar 保留在源码树供编译与追溯 | `LICENSES/LICENSE-BSD-3-Clause.txt`（ASM 上游原文） |
| 4 | Fabric Loader | Apache-2.0 | Apache-2.0 | 否，仅只读参考 | https://github.com/FabricMC/fabric-loader | 无代码入产物；仅作为 `fabric.mod.json` 字段与入口惯例的只读参考 | `LICENSES/LICENSE-APACHE-2.0.txt`（备查；当前产物未包含其代码） |
| 5 | NeoForge | LGPL-2.1-only | LGPL-2.1-only | 否，仅只读参考 | https://github.com/neoforged/NeoForge | 无代码入产物；仅作为 `neoforge.mods.toml` 字段与依赖块惯例的只读参考 | `LICENSES/LICENSE-LGPL-2.1.txt`（备查；当前产物未包含其代码） |

## 2. 各组件义务与法律边界

### 2.1 WE Loader 自有代码（MIT）

- 自有实现，根目录 `LICENSE` 与 `LICENSES/LICENSE-MIT.txt` 为 MIT 正文。
- 义务：再分发时保留版权声明与 MIT 许可声明；按 MIT 条款不提供担保。
- `LICENSES/LICENSE-MIT.txt` 仅对应 WE Loader 自有代码，不适用于 vendored weave。

### 2.2 vendored weave（LicenseRef-Weave-Custom，Weave Custom License）

- 上游源码位于 `vendor/weave/`，包名 `weave.**`；上游许可证与版权声明保留于 `vendor/weave/LICENSE`（版权所有 © 2026 Weave 项目贡献者），全文同步留存于 `LICENSES/LICENSE-WEAVE-CUSTOM.txt`。
- **构建基准**：weave 源码以上述上游仓库固定提交 `9fd209ab6d579b433ca907108d97165cc2a83c53` 为基准（记录于 `vendor/weave/UPSTREAM.txt`）；本地 `vendor/weave/src` 为离线镜像与审计兜底，构建默认拉取上游固定提交，镜像仅兜底。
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

### 2.4 Fabric Loader（Apache-2.0，仅参考，不分发）

- 兼容层的 Fabric 元数据解析与入口映射为**独立编写**，不复制、不派生 Fabric Loader 源码；主 jar 与源码包中不出现 `net/fabricmc/**`、`net/fabricmc/fabric-loader/**` 等上游类或包名。
- Apache-2.0 的专利授权与署名义务**仅在实际包含 Apache 组件代码时适用**；当前产物不含其代码，该义务不触发。保留 `LICENSES/LICENSE-APACHE-2.0.txt` 仅作合规备查。

### 2.5 NeoForge（LGPL-2.1-only，仅参考，不分发）

- 兼容层的 NeoForge 元数据解析与依赖块映射为**独立编写**，不包含、不复制、不修改 NeoForge 源码；主 jar 与源码包中不出现 `net/neoforged/**`、`net/minecraftforge/**` 等上游类或包名。
- **LGPL 传染性边界**：因未包含任何 NeoForge 代码，LGPL copyleft 义务不延伸到本项目，本项目其余代码仍按各自 MIT / Weave Custom / BSD-3-Clause 条款发布。将来若引入任何 NeoForge 派生代码，必须将该部分单独隔离，并按 LGPL-2.1-only 履行对应源码提供、再许可与声明义务。
- 保留 `LICENSES/LICENSE-LGPL-2.1.txt` 仅作合规备查。

## 3. 多许可证结构说明

- **随产物分发**：WE 自有代码（MIT）+ vendored weave（Weave Custom License / `LicenseRef-Weave-Custom`）+ ASM（BSD-3-Clause）。
- **仅参考、不分发**：Fabric Loader（Apache-2.0）、NeoForge（LGPL-2.1-only）；其许可证文本留存于 `LICENSES/` 备查，产物中无其代码。
- **Minecraft EULA 边界**：本加载器不附带、不重分发 Minecraft 客户端、服务端或其资源；使用者运行模组时使用的 Minecraft 副本须自行获取，并遵守 Mojang EULA 与相关商业条款。

## 4. 完整性校验

- 主 jar 上游包名扫描：不存在 `net/fabricmc`、`net/neoforged`、`net/minecraftforge` 条目；
- 源码包仅含本仓库自有源码、`vendor/weave` 自有 vendored 源码与 ASM vendored jar，不含 Fabric/NeoForge 上游仓库源码；
- 仓库内不存放任何 token、凭据或机密信息。
