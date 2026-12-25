# 第三方构件归属声明（THIRD_PARTY_NOTICES）

本文件列出 WE Loader 1.0 产物中随源码或二进制分发的第三方构件、其来源、许可与校验信息。除下列构件外，运行时不下载、不引用任何其他 Maven 构件、测试框架或运行时依赖。

## 1. ASM 9.7（字节码操作框架）

| 项 | 值 |
| --- | --- |
| 构件 | `org.objectweb.asm:asm:9.7` |
| 本地副本 | `vendor/weave/libs/asm-9.7.jar`（源码树内 vendored，供编译追溯与构建使用） |
| SHA-1 | `073d7b3086e14beb604ced229c302feff6449723` |
| 许可 | BSD 3-Clause（`BSD-3-Clause`） |
| 项目主页 | http://asm.ow2.org |
| 许可文本 | https://asm.ow2.io/LICENSE.txt |
| Maven Central | https://repo1.maven.org/maven2/org/objectweb/asm/asm/9.7/ |
| 条目构成 | 共 39 个 `.class`：35 个 `org/objectweb/asm/**` + 3 个 `org/objectweb/asm/signature/**` + `module-info.class` |

### 在产物中的去向

- 编译期：ASM jar 作为 `javac` 类路径输入；
- 打包期：ASM 字节码解压合并（shade）进主 jar `we-loader-1.0.0.jar`；合并时排除 `module-info.class` 与上游 `META-INF/MANIFEST.MF`，因此实际并入主 jar 的 ASM 类为 **38 个**（35 + 3）；
- 用途：仅用于 weave 核心管线中的类读取、类生成与基于方法访问者（method visitor）的字节码转换。

### BSD 3-Clause 许可（摘要）

在 BSD 3-Clause 条件下允许以源码或二进制形式再分发，无论是否修改：须保留原始版权声明、条件清单与免责声明；未经事先书面许可，不得使用版权持有人或贡献者名义为衍生产品背书或推广；软件按「现状」提供，不提供任何担保。完整约束以上述 URL 发布的 ASL/BSD 许可文本为准，本摘要不构成许可。

## 2. vendored weave w1.0 上游框架

| 项 | 值 |
| --- | --- |
| 位置 | `vendor/weave/src/main/java/**`（包名 `weave.*`） |
| 上游许可 | MIT（见 `vendor/weave/LICENSE`，Copyright (c) 2026 Weave contributors） |
| 上游文档 | `vendor/weave/docs/**`、`vendor/weave/README*`、`vendor/weave/SECURITY-ASSESSMENT.md` 保留为上游参考，不并入 WE 维基正文 |

说明：上游 `src/demo/java`（demo 骨架）与 `src/test/java`（harness 骨架）不编译、不打入生产 jar，其断言不在 WE Loader 本轮测试范围内。

## 3. WE Loader 自身许可

WE Loader 源码与产物以 MIT 许可证发布，见根目录 `LICENSE`。
