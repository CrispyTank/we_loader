# WE Loader 示例模组（Example-mod 分支）

> 本分支为**独立示例分支**，不带主分支（`main`）的加载器源码、构建历史与编译产物。
> WE Loader 加载器本体、兼容层与 API 实现请见 `main` 分支：
> https://github.com/CrispyTank/we_loader/tree/main

## 分支内容

三个目录分别对应 WE Loader 支持的三种模组格式，每个示例在加载时注册一个名为 **“示例”** 的物品：**无材质、无效果**。

| 目录 | 模组格式 | 入口类 | 元数据文件 |
| --- | --- | --- | --- |
| `we/` | WE 原生格式 | `io.example.itemwe.WeItemMod` | `resources/we.mod.json` |
| `fabric/` | Fabric 格式（`fabric.mod.json`） | `io.example.itemfabric.FabricItemMod` | `resources/fabric.mod.json` |
| `New-Forge/` | NeoForge / New Forge 格式（`neoforge.mods.toml`） | `io.example.itemneoforge.NeoForgeItemMod` | `resources/META-INF/neoforge.mods.toml` |

> `New-Forge/` 即 New Forge（NeoForge）格式示例。

## 示例行为

每个模组在 INIT 阶段把一个物品描述符注册到模组私有注册表：

- 物品显示名：`示例`
- 材质：无（`hasTexture = false`）
- 特殊效果：无（`hasEffect = false`）

物品描述符为纯 Java 记录类（`ExampleItem`），演示入口、注册表与日志写法；真实 Minecraft 物品的模型、材质、耐久、合成与效果，由加载器在 MC 挂接扩展点上接入（见 `main` 分支维基）。

## 编译方式

### 前置条件

- JDK 17（示例源码与 WE Loader API 按 Java 17 编译）。
- WE Loader 主 jar `we-loader-1.0.0.jar`：从 `main` 分支执行 `./build.sh` 生成，或直接取 `main` 分支 `dist/` 下的主 jar。它提供编译所需的 `io.weloader.api.*` 类。

### 以 Fabric 示例为例（其余两个格式相同，替换目录名即可）

1. 设置 JDK 17（本环境专用路径，按需改成你本机的 JDK 17）：

```bash
export JAVA_HOME=/home/user/jdk/jdk-17.0.21.1+2
JAR=<主 jar 路径>/we-loader-1.0.0.jar
```

2. 编译示例源码到私有输出目录：

```bash
mkdir -p build/classes
"$JAVA_HOME/bin/javac" -cp "$JAR" -d build/classes $(find fabric/src -name '*.java')
```

3. 把元数据资源一并放入 classes 根目录，并打成模组 jar：

```bash
cp -r fabric/resources/. build/classes/
"$JAVA_HOME/bin/jar" cf fabric-item-example.jar -C build/classes .
```

4. 将生成的 jar 放入 WE Loader 的 `mods/` 目录，由加载器启动加载。

### 三个格式对照

| 格式 | 源码目录 | 输出 jar 示例名 | 元数据位置 |
| --- | --- | --- | --- |
| WE 原生 | `we/` | `we-item-example.jar` | `we/resources/we.mod.json` |
| Fabric | `fabric/` | `fabric-item-example.jar` | `fabric/resources/fabric.mod.json` |
| NeoForge | `New-Forge/` | `neoforge-item-example.jar` | `New-Forge/resources/META-INF/neoforge.mods.toml` |

## 边界说明

- 本分支**不含**加载器本体、weave 注入层、测试套件与构建脚本；它们在 `main` 分支。
- 示例中的“物品”是注册表描述符，不是真实 Minecraft `Item` 实例；材质模型与游戏内效果需在 MC 挂接完成后实现。
- 编译时如提示找不到 `io.weloader.api.*`，请确认类路径中已加入 `we-loader-1.0.0.jar`。
