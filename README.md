# WE Loader 1.0

一款兼容 **Fabric 格式** 与 **NeoForge 格式** 模组的 Minecraft 模组加载器骨架，并提供一套对开发者极简的自有模组 API。目标游戏版本区间：Minecraft 1.20.1 及以上。

## 当前状态

- **1.0 骨架已完成**：模组发现、元数据解析、依赖图拓扑排序、五阶段生命周期调度、事件总线、极简注册表、模组隔离类加载、Fabric/NeoForge 兼容层均已落地。
- **weave w1.0 适配层已接入**：vendored weave w1.0 核心框架经适配器 `io.weloader.integrate.weave.WeaveAdapter` 桥接到 WE Loader 的注入器 SPI；类加载转换接缝、管线挂载、有效性门禁、阶段映射与关闭释放均已落地并由测试覆盖。
- **离屏测试全绿**：内置测试套件共 **61 项检查全部通过**（原 44 项不回归 + 17 项 weave 适配用例，结果见 `dist/test-results.txt`）。
- **不挂载真实游戏**：本环境无 Minecraft 客户端 jar 与 mappings，1.0 不做真实游戏挂接；weave 侧转换链路已打通，但尚未对真实 MC 类做织入实测。

## 目录布局

```
we-loader/
├── README.md                     # 本文件
├── LICENSE                       # MIT 许可证
├── THIRD_PARTY_NOTICES.md        # 第三方构件归属（ASM 9.7，BSD-3-Clause）
├── SECURITY-ASSESSMENT.md        # 安全评估（信任边界 / 隔离局限 / 残余风险）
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
│   ├── integrate/weave/           # weave w1.0 适配器（WeaveAdapter，实现 WeaveInjector）
│   ├── exception/                # 异常分层：根异常 + 解析/依赖/加载/入口四类
│   └── util/                     # 手写极简 JSON / TOML 子集解析、日志、校验
├── src/test/java/io/weloader/test/
│   └── TestSuite.java            # main 驱动内置断言套件（不依赖 JUnit）
├── vendor/weave/                 # vendored weave w1.0 上游源码与 ASM 9.7 构件（仅 main 进生产 jar）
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

1. 用 JDK 17 同时编译 WE 源码与 weave `src/main/java` 核心源码（`--release 17 -Xlint:all`，类路径含 vendored ASM jar，零警告）；
2. 把 ASM 9.7 字节码解压合并（shade）进产物类路径，排除 `module-info.class` 与上游 `META-INF/MANIFEST.MF`；
3. 编译测试套件；
4. 编译三个示例模组并打入 `dist/versions/WE-Loader-1.0.0/mods/`；
5. 打主 jar（manifest `Main-Class: io.weloader.bootstrap.LoaderLauncher`）：生产 jar 仅含 weave 核心 main + WE 类 + 合并后的 ASM，demo/harness 骨架不打入；
6. 生成版本清单 `WE-Loader-1.0.0.json`；
7. 运行测试套件，输出落盘 `dist/test-results.txt`；
8. 组装 `WE-Loader-1.0.0-dist.zip`、`we-loader-wiki-1.0.0.zip` 与 `we-loader-1.0.0-source.zip`。

构建结束打印 `BUILD OK / TESTS PASSED`；任一步失败非零退出。上游独立门禁 `bash vendor/weave/scripts/check.sh` 在本轮结束后仍须编译 clean、退出码 0。

## 使用方法

### 独立主类形态

```bash
$JAVA_HOME/bin/java -jar dist/we-loader-1.0.0.jar --mods ./mods --game-version 1.20.1
```

参数：

- `--mods <目录>`（或 `--mods=<目录>`）：模组目录，缺省 `./mods`；
- `--game-version <版本>`（或 `--game-version=<版本>`）：目标游戏版本，缺省 `1.20.1`。

### Java Agent 形态

```bash
$JAVA_HOME/bin/java -javaagent:we-loader-1.0.0.jar=./mods -jar <游戏客户端>
```

Agent 参数即模组目录，缺省 `./mods`。1.0 Agent 形态完成加载器引导与注入层挂载，不做真实游戏字节码织入。

### 分发包布局（供 HMCL 类启动器一键安装）

```
dist/WE-Loader-1.0.0-dist.zip
└── versions/WE-Loader-1.0.0/
    ├── WE-Loader-1.0.0.json     # 版本清单：id / inheritsFrom(1.20.1) / mainClass / libraries / arguments / mods
    ├── we-loader-1.0.0.jar
    └── mods/                     # 预置三个示例模组 jar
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
- **畸形拒绝**：坏 JSON、缺 id、缺 modId、入口类不存在均产生 typed 异常；
- **兼容层冒烟**：Fabric main 入口、NeoForge 主类初始化方法被兼容层反射调用；
- **分发包清单**：版本清单 JSON 字段完整（id、inheritsFrom、mainClass、libraries、arguments、mods）。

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
| `registerInterceptor(id, matcher, phase, order, methodName, methodDescriptor, hookKind, callback)` | interceptor 绑定（HEAD / RETURN_MODIFY / CANCEL；WRAP 被上游拒绝降级） |
| `registrationCount()` | 三类绑定总数 |
| `createLoader(modId, parent, ownedPrefixes...)` | 按已挂载模组的类加载器创建框架侧转换加载器（排障/后续接入用） |

目标匹配器为函数式接口 `weave.registration.TargetMatcher#matches(TargetType)`；`TargetType` 提供 `internalName()` 与 `superclassInternalName()`。绑定粗阶段为 `MixinPhase.BEFORE_TARGET` / `AFTER_TARGET`，阶段内按 `order` 排序。

### 阶段映射

- WE 生命周期阶段 `CONSTRUCT / PRE_INIT / INIT / POST_INIT / READY` 经注册表 `dispatchStage` 逐阶段调用 `WeaveAdapter.onStage`；适配器记录顺序观测，作为 weave 侧准备/广播时机；
- `onModConstruct` 在 CONSTRUCT 阶段、模组加载器创建之后、入口类加载之前调用，完成转换器挂载；
- `close()` 在加载器关闭钩子中调用，释放框架绑定与缓存引用。

调用顺序与注册顺序一致；适配器自身异常按既有注入器隔离规则记录后继续，不拖垮加载主线。并发语义沿用框架：copy-on-write 绑定、不可变快照、按加载身份缓存转换结果；适配器不新增可变共享状态。

### 已知边界（1.0）

- 不挂接真实 Minecraft 客户端 jar 与 mappings，不做模组 jar 内 weave 描述符的自动解析；
- 不做类重载重定义、跨加载器 Mixin 冲突实测，不提供 NeoForge 版本号矩阵兼容表；
- `AccessorDescriptor` / `InvokerDescriptor` 等部分描述符与回调为 model/contract 形态（声明式元数据，不做反射直取/直调）；HEAD 钩子的回调分发为真实链路，测试断言只针对真实暴露的接缝：注册数、pipeline apply 次数、加载器身份、门禁结果、观测记录；
- 上游 `src/demo` 与 `src/test`（harness）骨架不编译、不打入生产 jar，其断言不在本轮执行；上游 `vendor/weave/docs`、`LICENSE`、`SECURITY-ASSESSMENT.md`、`README` 保留为上游参考，不并入 WE 维基正文。

## 第三方依赖

- **ASM 9.7**：vendored 于 `vendor/weave/libs/asm-9.7.jar`，BSD-3-Clause，SHA-1 `073d7b3086e14beb604ced229c302feff6449723`，共 39 个 `.class`（35 个 `org/objectweb/asm` + 3 个 `org/objectweb/asm/signature` + `module-info.class`）；shade 进主 jar 时排除 `module-info.class`，实际并入 38 个 ASM 类。归属与许可详见 `THIRD_PARTY_NOTICES.md`。
- 运行时不下载任何 Maven 构件；JSON / TOML 解析为手写极简实现；测试套件为 main 驱动内置断言，不依赖 JUnit。

## 残余风险

- 未与真实 Minecraft 客户端联调，世界/注册表挂接点尚未对接；
- 依赖版本范围判定为极简实现（`*`、精确版本、`^主版本`），不支持完整 Maven 范围语法；
- 类隔离基于 URLClassLoader 委派层级，未启用 SecurityManager / 模块沙箱，模组代码仍具备 JVM 同等权限；
- 字节码转换链路虽经有效性门禁校验，但未对真实 MC 类做织入实测，转换产物在复杂类结构下的完整性待后续验证；
- 不处理 Forge 旧版（1.20.1 之前）专属 ASM 钩子。

更多说明见 `wiki/` 目录与 `SECURITY-ASSESSMENT.md`。
