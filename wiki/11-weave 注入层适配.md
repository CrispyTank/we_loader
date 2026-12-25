# 11 · weave 注入层适配

## 11.1 定位与现状

WE Loader 1.0 通过适配层接入 vendored weave w1.0 框架（包名 `weave.*`）。适配器实现 WE Loader 注入器 SPI，把框架管线、门禁与绑定注册桥接到模组类加载链路：

- 适配器类：`io.weloader.integrate.weave.WeaveAdapter`
- SPI 接口：`io.weloader.inject.WeaveInjector`
- 类加载转换接缝：`io.weloader.classloader.ClassByteTransformer`
- 框架门面：`weave.core.WeaveFramework`

1.0 阶段适配器与挂载链路已打通并由测试覆盖，但**尚未在真实 Minecraft 客户端类上做织入实测**；不挂接真实游戏 jar 与 mappings，不自动解析模组 jar 内的 weave 描述符。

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
