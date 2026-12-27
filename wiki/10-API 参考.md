# 10 · API 参考

## 包结构

| 包 | 可见性 | 说明 |
| --- | --- | --- |
| `io.weloader.api.annotation` | 模组可见 | 注解：`@Mod`、`@Entrypoint`、`@EventHandler` |
| `io.weloader.api.event` | 模组可见 | 事件总线与事件：`EventBus`、`Event`、`CancelableEvent`、`EventPriority`、`LifecycleEvent`、`RegistryEvent`、`ModConstructEvent`/`ModInitEvent`/`ModReadyEvent`、`ResourceReloadEvent` |
| `io.weloader.api.registry` | 模组可见 | `Registry<T>` 与内容描述符：`ContentRegistry`、`ContentCategory`、`ContentDescriptor`、`ItemDescriptor`、`BlockDescriptor`、`EntityTypeDescriptor` |
| `io.weloader.api.config` | 模组可见 | 配置门面：`ModConfig`、`ConfigValue<T>` |
| `io.weloader.api.context` | 模组可见 | `ModContext`、`ModLogger` |
| `io.weloader.core` | 内部 | 加载器引擎，不对模组暴露 |
| `io.weloader.compat` | 内部 | 格式兼容层 |
| `io.weloader.resolve` | 内部 | 依赖图、拓扑排序与版本范围判定（`VersionRange`） |
| `io.weloader.core` | 内部 | 加载器引擎与结构化加载报告（`LoadReport`） |
| `io.weloader.inject` | SPI | weave 注入层扩展点（`WeaveInjector` / `InjectorRegistry` / `InjectContext`） |
| `io.weloader.integrate.weave` | 内部 | weave w1.0 适配器 `WeaveAdapter`，实现注入器 SPI |
| `io.weloader.classloader` | 内部 | 隔离类加载器 `ModClassLoader` 与转换接缝 `ClassByteTransformer` |
| `io.weloader.exception` | 内部 | 异常分层 |
| `io.weloader.util` | 内部 | 日志、解析工具 |
| `weave.*` | 内部 | vendored weave w1.0 框架核心（适配器委托调用，不对模组直接暴露） |

## 注解

### `@Mod`

| 元素 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `id` | `String` | — | 模组唯一 id |
| `name` | `String` | `""` | 显示名 |
| `version` | `String` | `"1.0.0"` | 版本号 |
| `authors` | `String` | `""` | 作者 |

### `@Entrypoint`

| 元素 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `stage` | `LoadStage` | `INIT` | 绑定的生命周期阶段 |

### `@EventHandler`

标注事件订阅方法，参数为 `Event` 子类。`priority` 可选，默认 `NORMAL`（`HIGHEST`/`HIGH`/`NORMAL`/`LOW`/`LOWEST`），数值越大越先派发。

## 上下文 `ModContext`

| 方法 | 返回类型 | 说明 |
| --- | --- | --- |
| `getModId()` | `String` | 模组 id |
| `getNamespace()` | `String` | 模组命名空间（同模组 id） |
| `getName()` | `String` | 显示名 |
| `getVersion()` | `String` | 版本号 |
| `getLogger()` | `ModLogger` | 日志门面 |
| `getBus()` | `EventBus` | 全局事件总线 |
| `getRegistry()` | `Registry<Object>` | 通用模组私有注册表 |
| `getContentRegistry()` | `ContentRegistry` | 内容描述符注册表（待世界挂接） |
| `getConfig()` | `ModConfig` | 内存态配置门面（待配置文件挂接） |

## 事件

### `Event`

事件基类，`getSource()` 返回发布者（可为 null）。

### `LifecycleEvent`

- `getStage()` → `LoadStage`（CONSTRUCT / PRE_INIT / INIT / POST_INIT / READY）。

### `RegistryEvent`

- `getRegistryName()` → 注册表名称（可为 null）。

### `CancelableEvent`

可取消事件基类：`isCanceled()` / `cancel()` / `setCanceled(boolean)`。

### 生命周期事件

- `ModConstructEvent` / `ModInitEvent` / `ModReadyEvent`：均为 `ModLifecycleEvent` 子类，`getStage()` 返回 `LoadStage`，`getSide()` 返回 `ModSide`。
- `ResourceReloadEvent`：继承 `CancelableEvent`，`getReason()` 返回重载原因。

### `EventBus`

| 方法 | 说明 |
| --- | --- |
| `subscribe(Object instance)` | 扫描实例上的 `@EventHandler` 方法并订阅（取注解优先级） |
| `post(Event event)` | 按优先级（高→低）派发，订阅者异常隔离 |
| `subscriberCount()` | 当前订阅者数量（探针用） |

## 内容描述符注册表 `ContentRegistry`

| 方法 | 说明 |
| --- | --- |
| `register(ContentDescriptor)` | 登记；同类别重复 id 抛 `DuplicateRegistrationException` |
| `get(ContentCategory, id)` | 按类别 + id 取回，不存在返回 null |
| `list(ContentCategory)` | 指定类别描述符列表（注册顺序） |
| `contains(ContentCategory, id)` | 是否已登记 |
| `all()` | 全部描述符不可变列表 |

描述符：`ItemDescriptor`（`ITEM`）、`BlockDescriptor`（`BLOCK`）、`EntityTypeDescriptor`（`ENTITY_TYPE`）、`ContentDescriptor`（基类，`property(key,value)` 自定义属性）。

## 配置门面 `ModConfig`

| 方法 | 说明 |
| --- | --- |
| `defineString/defineInt/defineBoolean(key, default)` | 定义带默认值配置项 |
| `getString/getInt/getBoolean(key, default)` | 读取；缺键/类型不符回退默认 |
| `getNamespace()` | 配置命名空间（模组 id） |

## 注册表 `Registry<T>`

| 方法 | 说明 |
| --- | --- |
| `register(String id, T value)` | 注册；重复 id 抛 `DuplicateRegistrationException` |
| `get(String id)` | 查询，不存在返回 null |
| `contains(String id)` | 是否已注册 |
| `ids()` | id 不可变集合 |
| `values()` | 值不可变列表 |

## 元数据 `ModMetadata`

| 方法 | 说明 |
| --- | --- |
| `getId()` / `getName()` / `getVersion()` / `getAuthors()` | 基础元数据 |
| `getDescription()` / `getContributors()` | 描述与贡献者（可选，缺省空串） |
| `getSide()` | 侧别：`MAIN` / `CLIENT` / `SERVER` |
| `getDepends()` | 必需依赖表：id → 版本范围 |
| `getOptionalDepends()` | 可选/推荐依赖表（仅记录，不阻断） |
| `getModLoader()` / `getLoaderVersion()` | NeoForge 加载器标识与版本范围（可选） |
| `getEntrypointClasses()` | 主入口类列表 |
| `getEntrypointsBySide()` | 按侧别分组的入口类（保留入口类型与类名对应关系） |

## 加载报告 `LoadReport`

| 方法 | 说明 |
| --- | --- |
| `getLoaded()` / `getLoadedCount()` | 成功加载的模组容器及数量 |
| `getSkipped()` / `getSkippedCount()` | 跳过/失败记录及数量 |
| `getErrorCount()` | 错误计数（等于跳过记录数） |
| `isStrictMode()` | 是否严格模式 |

`SkipRecord` 字段：`getSourceName()`、`getModId()`（可空）、`getStage()`（DISCOVER/RESOLVE/LOAD/LIFECYCLE）、`getReason()`、`getCause()`（原始异常，可空）。

## 版本范围 `VersionRange`

| 方法 | 说明 |
| --- | --- |
| `VersionRange.matches(range, version)` | 版本是否满足范围 |
| `VersionRange.explain(range, version)` | 不满足时返回可读原因；满足返回 null |

支持语法：`*`、精确版本、`^`、`~`、`>=`/`<=`/`>`/`<`、闭/开区间 `[a,b]`/`(a,b)`、逗号多条件 AND。

## 异常分层

```
WeLoaderException
├── ModParseException          元数据解析失败
├── DependencyException        依赖缺失 / 成环 / 版本不匹配
├── ModLoadException           类加载 / 状态 / 注册表失败
│   └── DuplicateRegistrationException  重复注册
└── ModEntrypointException     入口类/方法反射调用失败
```

## weave 注入层 SPI 与适配器

### SPI 接口

| 类型 | 全限定名 | 说明 |
| --- | --- | --- |
| 注入器接口 | `io.weloader.inject.WeaveInjector` | `getId()` / `onModConstruct(InjectContext)` / `onStage(LoadStage)` / `close()`（默认空实现） |
| 注册表 | `io.weloader.inject.InjectorRegistry` | `register` / `dispatchConstruct` / `dispatchStage` / `closeAll`，单注入器异常隔离 |
| 上下文 | `io.weloader.inject.InjectContext` | 只读：类加载器、元数据、当前阶段 |
| 转换接缝 | `io.weloader.classloader.ClassByteTransformer` | 函数式接口 `transform(internalName, original, loader)`；`IDENTITY` 直通实现 |
| 适配器 | `io.weloader.integrate.weave.WeaveAdapter` | 实现 `WeaveInjector`，内部持有 `weave.core.WeaveFramework` |

### 适配器绑定注册入口

| 方法 | 说明 |
| --- | --- |
| `registerAccessor(id, matcher, phase, order, descriptor, generatedMethodName)` | accessor 绑定 |
| `registerInvoker(id, matcher, phase, order, descriptor, generatedMethodName)` | invoker 绑定 |
| `registerInterceptor(id, matcher, phase, order, methodName, methodDescriptor, hookKind, callback)` | interceptor 绑定（HEAD / RETURN_MODIFY / CANCEL；WRAP 拒绝降级） |
| `registrationCount()` | 三类绑定总数 |
| `createLoader(modId, parent, ownedPrefixes...)` | 创建框架侧转换加载器 |

挂载时机：CONSTRUCT 阶段类加载器创建后、入口类加载前 `onModConstruct` 挂载转换器；五阶段广播后 `onStage`；关闭钩子 `close` 释放引用。链路、示例与边界见 [11-weave 注入层适配](11-weave%20注入层适配.md)。
