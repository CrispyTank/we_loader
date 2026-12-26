# 11 · weave 注入层适配

## 11.1 定位与现状

WE Loader 1.0 通过适配层接入 vendored weave w1.0 框架（包名 `weave.*`）。适配器实现 WE Loader 注入器 SPI，把框架管线、门禁与绑定注册桥接到模组类加载链路：

- 适配器类：`io.weloader.integrate.weave.WeaveAdapter`
- SPI 接口：`io.weloader.inject.WeaveInjector`
- 类加载转换接缝：`io.weloader.classloader.ClassByteTransformer`
- 框架门面：`weave.core.WeaveFramework`

1.0 阶段适配器与挂载链路已打通并由测试覆盖；真实 `euw` 类已在 MC JVM 内被改写并加载；标题屏双区面板已在无头环境实测打开、条目切换与关闭。不挂接真实游戏 jar 与 mappings，不自动解析模组 jar 内的 weave 描述符。另有一条独立于 weave 适配器的 JVM 层 transformer，用于标题屏 MOD 菜单植入（见 11.8）。

## 11.2 适配器与 SPI 对照

| WE SPI 成员 | 适配器实现 | 说明 |
| --- | --- | --- |
| `getId()` | 返回 `"weave-adapter"` | 注入器稳定身份 |
| `onModConstruct(InjectContext)` | 构造 `ClassBytesSource`，把 `pipeline()` 与 `validityGate()` 包装成 `ClassByteTransformer` 挂到模组加载器 | CONSTRUCT 阶段、加载器创建后、入口类加载前调用；记录已挂载观测 |
| `onStage(LoadStage)` | 记录阶段顺序观测 | 五阶段广播后逐阶段调用，作为 weave 侧准备/广播时机 |
| `close()` | 清空已挂载加载器、字节源与缓存引用 | 关闭钩子调用；重复调用不抛异常 |

注册表 `io.weloader.inject.InjectorRegistry` 负责注册、按序派发与异常隔离：单个注入器钩子抛出的 `Throwable` 被捕获记录，不中断其余注入器。挂载上下文 `InjectContext` 为只读视图（`getClassLoader()` / `getMetadata()` / `getStage()`），不暴露可变内部状态。

### 装配路径

- 引导装配：`io.weloader.bootstrap.LoaderLauncher` 启动期调用 `WeaveAdapter.attachTo(loader.getInjectorRegistry())`；
- 手动装配：

```java
InjectorRegistry registry = loader.getInjectorRegistry();
WeaveAdapter adapter = WeaveAdapter.attachTo(registry);
// 或
WeaveAdapter adapter = new WeaveAdapter();
registry.register(adapter);
```

## 11.3 类加载链路

```
模组 jar / 目录
   │  ModClassLoader.findClass（自有 URL 路径，绕过父委派）
   ▼
原始 class 字节（ModClassLoader.readOwnResource）
   │  ClassByteTransformer（WeaveAdapter 包装：TransformPipeline + ValidityGate）
   ▼
weave TransformPipeline.apply
   │  ClassReader 解析 TargetType（internalName / superclassInternalName）
   │  TargetMatcher 匹配 → 按 MixinPhase / order 排序执行 Transformer（ASM 改写）
   ▼
ValidityGate.validate 校验转换后字节（未通过抛 ClassFormatError）
   ▼
defineClass 定义到模组加载器
```

并发语义沿用框架：绑定为 copy-on-write，管线快照不可变，转换结果按加载身份缓存、每目标只转换一次。适配器自身不增加可变共享状态。

## 11.4 三类绑定注册示例

适配器对外暴露与 `WeaveFramework` 门面对齐的三个注册入口，委托内部框架完成登记。

### 目标匹配器

`TargetMatcher` 为函数式接口，`matches(TargetType)` 返回 `boolean`：

```java
TargetMatcher matcher = target -> "com/example/Target".equals(target.internalName());
```

### interceptor（HEAD 钩子，真实链路）

```java
adapter.registerInterceptor(
        "fixture-head",
        matcher,
        MixinPhase.BEFORE_TARGET,
        0,
        "hello",                                   // 目标方法名
        "()Ljava/lang/String;",                    // 目标方法 JVM 描述符
        HookKind.HEAD,                             // HEAD / RETURN_MODIFY / CANCEL；WRAP 拒绝降级
        context -> {
            // context: InterceptionContext(targetInternalName, methodName, methodDescriptor,
            //                             hookKind, argumentDescriptors)
            return InterceptionOutcome.passThrough(); // 或 cancel() / modifyReturn(...)
        });
```

`HookKind` 取值：`HEAD`、`RETURN_MODIFY`、`CANCEL`；`WRAP` 被上游转换器拒绝并降级。`InterceptionOutcome` 工厂：`passThrough()`、`cancel()`、`modifyReturn(Object)`。

### accessor（描述符为 model/contract 形态）

```java
AccessorDescriptor descriptor = new AccessorDescriptor(
        "fieldName",                 // 字段名（非内部名）
        MemberLocation.INSTANCE,     // INSTANCE / STATIC
        AccessorRole.GETTER);        // GETTER / SETTER
adapter.registerAccessor("accessor-id", matcher, MixinPhase.BEFORE_TARGET, 0,
        descriptor, "generated$getField");
```

### invoker（描述符为 model/contract 形态）

```java
InvokerDescriptor descriptor = new InvokerDescriptor(
        "methodName",
        MemberLocation.INSTANCE,
        "(ILjava/lang/String;)V",    // JVM 方法描述符
        "V",                         // 返回类型描述符
        List.of("I", "Ljava/lang/String;"), // 形参描述符有序列表
        true);                       // 是否向调用方透传目标异常
adapter.registerInvoker("invoker-id", matcher, MixinPhase.AFTER_TARGET, 0,
        descriptor, "generated$invokeMethod");
```

### 查询与框架侧加载器

| 方法 | 说明 |
| --- | --- |
| `registrationCount()` | 三类绑定总数 |
| `createLoader(modId, parent, ownedPrefixes...)` | 按已挂载模组的字节源创建框架侧 `TransformingClassLoader`，供排障与后续接入 |

> 说明：`AccessorDescriptor` / `InvokerDescriptor` 等描述符为声明式元数据（model/contract），不做反射直取或直调；HEAD 钩子的回调分发为真实链路。测试断言只针对真实暴露的接缝：注册数、管线 apply 次数、加载器身份、门禁结果、观测记录。

## 11.5 阶段映射

| WE 生命周期阶段 | 适配器动作 | weave 侧时机 |
| --- | --- | --- |
| CONSTRUCT | `onModConstruct` 挂载转换器 | 模组加载器创建后、入口类加载前完成准备 |
| PRE_INIT / INIT / POST_INIT / READY | `onStage` 记录顺序观测 | 阶段广播，供后续 weave 侧挂接 |
| 关闭钩子 | `close()` 释放绑定与缓存引用 | 框架资源回收 |

绑定粗阶段由 `MixinPhase.BEFORE_TARGET` / `AFTER_TARGET` 表示，阶段内按 `order` 整数升序执行。

## 11.6 许可证与归属

- weave 框架本身按 **Weave Custom License**（`LicenseRef-Weave-Custom`，Weave 自研许可证）发布，来源仓库 https://github.com/CrispyTank/weave ；上游许可证全文保留于 `vendor/weave/LICENSE`，WE 侧留存副本见 `LICENSES/LICENSE-WEAVE-CUSTOM.txt`；
- 唯一第三方二进制依赖：vendored ASM 9.7（BSD-3-Clause），本地副本 `vendor/weave/libs/asm-9.7.jar`；
- SHA-1 `073d7b3086e14beb604ced229c302feff6449723`；共 39 个 `.class`，shade 进主 jar 时排除 `module-info.class`，实际并入 38 个；
- 归属、许可文本与主页见根目录 `THIRD_PARTY_NOTICES.md`。

## 11.7 已知边界

- 不挂接真实 Minecraft 客户端 jar / mappings，不做模组 jar 内 weave 描述符自动解析；
- 不做类重载重定义、跨加载器 Mixin 冲突实测，不提供 NeoForge 版本号矩阵兼容表；
- 上游 `src/demo`、`src/test`（harness）骨架不编译、不打入生产 jar，其断言不在本轮执行；
- 上游 `vendor/weave/docs`、`LICENSE`、`README`、`SECURITY-ASSESSMENT.md` 保留为上游参考，不并入本维基正文；
- 有效性门禁仅保证转换后字节码可解析加载，不做语义或恶意行为审查；复杂类结构下的转换完整性待真实客户端联调后补充验证。

## 11.8 JVM 层标题屏植入（MOD 菜单，独立链路）

除上述 weave 适配器链路外，Agent 形态另有一条 JVM 层 `java.lang.instrument.ClassFileTransformer` 链路，用于在标题屏挂载 MOD 菜单：

- 运行时装配：`io.weloader.bootstrap.AgentRuntime` 在 `premain`/`agentmain` 保存收到的 `Instrumentation`，创建并注册 `io.weloader.inject.jvm.TitleScreenClassFileTransformer`；`Instrumentation` 为 null 时跳过注册（测试路径）。
- 字节码匹配：目标 internal name `euw`（TitleScreen）；定位方法 `b` `()V`，在方法体 HEAD 织入 `aload_0` + `INVOKESTATIC io/weloader/inject/ui/ModMenuHook#onTitleScreenInit(Ljava/lang/Object;)V`。其余类直通返回原字节。
- ASM 管线：复用 vendored ASM 9.7，`ClassReader` + `ClassWriter(COMPUTE_MAXS)`；`.git`/`.gitignore` 不进入编译输入与产物。
- 留痕探针：每次 transformer 调用记录目标 internal name；命中时记录转换前后字节长度、`modified` 布尔与时间戳（`TransformObservation`）；未命中类不记为命中。
- 钩子反射：`io.weloader.inject.ui.ModMenuHook` 经反射引用 1.20.1 混淆类（Screen `euq`、Button `epi`、OnPress `epi$c`、narration `epi$b`、Component `sw`/`tj`）；OnPress 用 `java.lang.reflect.Proxy` 生成 `epi$c` 实现，避免跨加载器直接 implements；构造器 protected 经 `setAccessible` 调用，narration 取静态字段 `epi.x`。
- 面板实现：加载器类跑在 agent/系统类加载器，不能继承 MC 类；一个 Proxy 同时实现 `eqh`（渲染）与 `eqt`（点击命中）并叠加 `euq` 渲染表，自绘背景/列表/详情/选中高亮，完成按钮复用 vanilla `epi`；条目点击由 Proxy 命中测试切换右侧详情。
- 列表数据：点击后经 `ActiveLoaderHolder` 取活跃 loader 的真实 `ModContainer` 列表，由视图模型 `io.weloader.ui.ModMenuViewModel` 归一为只读 `ModViewEntry`；不硬编码示例名。

### 能力边界与遗留缺陷

- 面板只能叠加在标题屏当前 Screen 上：`euq` 为 abstract class，本轮不新建独立 Screen / 原生列表子类；
- 未做搜索框、原生滚动列表与真实图标素材（图标为纯色占位槽）；选中高亮由 Proxy 自绘，未走原生焦点导航；
- 仅保留加载期 transformer 路径；已加载类的 `retransformClasses` 补挂未实现（代码注释已说明）；
- hook 内全部反射失败/异常被 catch 并走日志隔离，不抛到 MC 主线程；混淆映射按 1.20.1 实测书写。无头环境已实测面板打开、条目切换详情、完成关闭回标题屏，三态截图留存。
