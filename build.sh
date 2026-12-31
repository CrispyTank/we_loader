#!/usr/bin/env bash
# WE Loader 1.1 一键构建：编译 WE + weave 核心 / 测试 / 示例模组 → ASM shade 进主 jar
# → 跑测试落盘 → 打主 jar / dist zip / wiki zip / 源码 zip
set -euo pipefail

export JAVA_HOME=/home/user/jdk/jdk-17.0.21.1+2
JH="$JAVA_HOME/bin"
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

# 调试开关（发布通道规则）：默认开启（DEBUG 全量输出）。开启状态下 release.sh 只能产出
# prerelease；关闭调试（WELOADER_DEBUG=0，等价运行期 -Dweloader.debug=false）后才允许打 stable。
WELOADER_DEBUG="${WELOADER_DEBUG:-1}"
PRODUCT_VERSION=2.5.1-beta.6
DIST=dist
MAIN_JAR=we-loader-${PRODUCT_VERSION}.jar
VERSION_DIR=versions/WE-Loader-${PRODUCT_VERSION}
# 加载器 jar 在分发包内的 maven 镜像路径（相对 libraries/ 根）；PCL2 按 libraries/<path> 本地命中，不联网下载。
LIB_PATH=io/weloader/we-loader/${PRODUCT_VERSION}/we-loader-${PRODUCT_VERSION}.jar
LIB_DIR="$DIST/libraries/$(dirname "$LIB_PATH")"
MANIFEST_JSON=WE-Loader-${PRODUCT_VERSION}.json
MODS_DIR="$DIST/$VERSION_DIR/mods"
ASM_JAR="vendor/weave/libs/asm-9.7.jar"
KOTLIN_LIB="vendor/kotlin/lib"
KOTLIN_STDLIB="$KOTLIN_LIB/kotlin-stdlib-2.0.21.jar"
KOTLIN_COROUTINES="$KOTLIN_LIB/kotlinx-coroutines-core-jvm-1.6.4.jar"
KOTLIN_COMPILER_CP="$(ls "$KOTLIN_LIB"/*.jar | tr '\n' ':')"

rm -rf build dist
mkdir -p build/classes build/test-classes build/examples "$MODS_DIR" "$LIB_DIR"

# ---- [0/8] 获取 weave 源码：上游固定提交优先，vendor 镜像离线兜底 ----
UPSTREAM_FILE="vendor/weave/UPSTREAM.txt"
UP_REPO=$(grep '^REPO=' "$UPSTREAM_FILE" | cut -d= -f2-)
UP_BRANCH=$(grep '^BRANCH=' "$UPSTREAM_FILE" | cut -d= -f2-)
UP_COMMIT=$(grep '^COMMIT=' "$UPSTREAM_FILE" | cut -d= -f2-)
UP_ASM_SHA1=$(grep '^ASM_SHA1=' "$UPSTREAM_FILE" | cut -d= -f2-)
UP_DATE=$(grep '^FETCHED_DATE=' "$UPSTREAM_FILE" | cut -d= -f2-)

WEAVE_SRC=build/weave-src
rm -rf "$WEAVE_SRC"
mkdir -p "$WEAVE_SRC"
SOURCE="fallback"
ACTUAL_COMMIT="fallback-vendor-mirror"

if [ "${WE_LOADER_OFFLINE:-0}" != "1" ]; then
  TMP_CLONE=build/weave-clone
  rm -rf "$TMP_CLONE"
  if git clone --depth 1 --branch "$UP_BRANCH" "$UP_REPO" "$TMP_CLONE" 2>/dev/null; then
    HEAD_SHA=$(git -C "$TMP_CLONE" rev-parse HEAD 2>/dev/null || true)
    if [ -n "$HEAD_SHA" ]; then
      ACTUAL_COMMIT="$HEAD_SHA"
      if [ "$HEAD_SHA" != "$UP_COMMIT" ]; then
        echo "WARN: 上游 HEAD $HEAD_SHA 与固定提交 $UP_COMMIT 不一致（非严格模式，继续采用上游副本）" >&2
        if [ "${WE_LOADER_STRICT:-0}" = "1" ]; then
          echo "FAIL: 严格模式下上游提交与基准不一致" >&2
          exit 1
        fi
      fi
      # 编译输入仅取上游 src/，不带入 .git / .gitignore / 文档
      cp -r "$TMP_CLONE/src/." "$WEAVE_SRC/src/"
      rm -rf "$TMP_CLONE"
      SOURCE="upstream"
    else
      echo "WARN: 上游克隆后无法读取 HEAD SHA，回退 vendored 镜像" >&2
    fi
  else
    echo "WARN: 使用 vendored 镜像（上游不可达）" >&2
  fi
else
  echo "WARN: 使用 vendored 镜像（WE_LOADER_OFFLINE=1 强制离线）" >&2
fi

if [ "$SOURCE" != "upstream" ]; then
  cp -r vendor/weave/src/. "$WEAVE_SRC/src/"
  ACTUAL_COMMIT="fallback-vendor-mirror"
fi

# 本地 vendored ASM 二进制离线校验（不联网拉取 ASM 或其他构件）
LOCAL_ASM_SHA1=$(sha1sum "$ASM_JAR" | cut -d' ' -f1)
if [ "$LOCAL_ASM_SHA1" != "$UP_ASM_SHA1" ]; then
  echo "FAIL: 本地 ASM jar SHA-1 与 UPSTREAM.txt 不符: $LOCAL_ASM_SHA1" >&2
  exit 1
fi

cat > build/weave-source.txt <<EOF
SOURCE=$SOURCE
COMMIT=$ACTUAL_COMMIT
FETCHED_DATE=$UP_DATE
EOF
echo "本次 weave 源码来源: $SOURCE（commit=${ACTUAL_COMMIT}）"

echo "[1/8] 编译 WE 与 weave 核心源码（JDK17，类路径含 vendored ASM 9.7）"
find src/main/java "$WEAVE_SRC/src/main/java" -name '*.java' > build/main-sources.txt
"$JH/javac" --release 17 -Xlint:all -encoding UTF-8 -cp "$ASM_JAR" \
  -d build/classes @build/main-sources.txt

# 打包主 jar 前把 main/resources 静态资源（图标纹理等）并入产物类路径
if [ -d src/main/resources ]; then
  cp -r src/main/resources/. build/classes/
fi

echo "[2/8] 合并（shade）ASM 9.7 字节码到产物类路径（排除 module-info 与上游 manifest）"
unzip -o -q "$ASM_JAR" -d build/classes
rm -f build/classes/module-info.class
rm -f build/classes/META-INF/MANIFEST.MF

echo "[2b/8] 合并（shade）Kotlin 运行时（stdlib + coroutines）到产物类路径，供模组父委派可见"
for rt in "$KOTLIN_STDLIB" "$KOTLIN_COROUTINES"; do
  unzip -o -q "$rt" -d build/classes
done
rm -f build/classes/META-INF/MANIFEST.MF

echo "[3/8] 编译测试套件"
find src/test/java -name '*.java' > build/test-sources.txt
"$JH/javac" --release 17 -Xlint:all -encoding UTF-8 -cp build/classes \
  -d build/test-classes @build/test-sources.txt

echo "[4/8] 编译示例模组并打包 jar"
EXAMPLES=(we-native-example fabric-format-example neoforge-format-example)
for ex in "${EXAMPLES[@]}"; do
  mkdir -p "build/examples/$ex/classes"
  mapfile -t KT_SRCS < <(find "examples/$ex/src" -name '*.kt')
  mapfile -t JAVA_SRCS < <(find "examples/$ex/src" -name '*.java')
  if [ "${#KT_SRCS[@]}" -gt 0 ]; then
    "$JH/java" -cp "$KOTLIN_COMPILER_CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
      -cp "build/classes:$KOTLIN_STDLIB" -no-stdlib -no-reflect \
      -d "build/examples/$ex/classes" "${KT_SRCS[@]}"
  fi
  if [ "${#JAVA_SRCS[@]}" -gt 0 ]; then
    printf '%s\n' "${JAVA_SRCS[@]}" > "build/examples/$ex/sources.txt"
    "$JH/javac" --release 17 -Xlint:all -encoding UTF-8 -cp build/classes \
      -d "build/examples/$ex/classes" @"build/examples/$ex/sources.txt"
  fi
  cp -r "examples/$ex/resources/." "build/examples/$ex/classes/"
  "$JH/jar" cf "$ROOT/$MODS_DIR/$ex.jar" -C "build/examples/$ex/classes" .
done

echo "[5/8] 打包主 jar（含 Main-Class 清单；weave 核心 + WE 类 + 合并 ASM）"
cat > build/manifest.mf <<EOF
Manifest-Version: 1.0
Main-Class: io.weloader.bootstrap.LoaderLauncher
Premain-Class: io.weloader.bootstrap.AgentEntry
Agent-Class: io.weloader.bootstrap.AgentEntry
Implementation-Version: ${PRODUCT_VERSION}
Weloader-Debug: ${WELOADER_DEBUG}
EOF
"$JH/jar" cfm "$DIST/$MAIN_JAR" build/manifest.mf -C build/classes .
# 分发包按 .minecraft 根目录镜像：加载器 jar 预置到 libraries/<maven 路径>，
# PCL2 本地命中即跳过下载（取证：ModMinecraft.vb:1712-1713 本地路径；ModNet.vb:1496 本地存在且校验通过则不联网）。
cp "$DIST/$MAIN_JAR" "$DIST/libraries/$LIB_PATH"
LIB_ABS="$DIST/libraries/$LIB_PATH"
LIB_SHA1=$(sha1sum "$LIB_ABS" | cut -d' ' -f1)
LIB_SIZE=$(stat -c%s "$LIB_ABS")

echo "[5b/8] 复核主 jar 不含上游 Fabric / NeoForge / Forge 第三方分发（自研 shim 白名单除外）"
UPSTREAM_HITS=$("$JH/jar" tf "$DIST/$MAIN_JAR" | grep -E '^(net/fabricmc|net/neoforged|net/minecraftforge)/' || true)
SHIM_PREFIX='^(net/fabricmc/api/|net/fabricmc/loader/api/|net/fabricmc/loader/util/version/|net/fabricmc/fabric/api/|net/neoforged/fml/|net/neoforged/bus/api/|net/neoforged/api/|net/neoforged/neoforge/|net/neoforged/neoforgespi/)'
CONCRETE=$(echo "$UPSTREAM_HITS" | grep -E '\.(class|jar)$' || true)
FORBIDDEN=$(echo "$CONCRETE" | grep -vE "$SHIM_PREFIX" || true)
if [ -n "$FORBIDDEN" ]; then
  echo "FAIL: 主 jar 出现非自研 shim 的上游包名/上游分发：" >&2
  echo "$FORBIDDEN" >&2
  exit 1
fi

echo "[6/8] 生成版本清单 JSON（agent 形态：mainClass 沿用原版 Main，加载器经 -javaagent 挂载；本地 libraries 镜像，无远程下载 URL）"
cat > "$DIST/$VERSION_DIR/$MANIFEST_JSON" <<EOF
{
  "id": "WE-Loader-${PRODUCT_VERSION}",
  "inheritsFrom": "1.20.1",
  "mainClass": "net.minecraft.client.main.Main",
  "libraries": [
    {
      "name": "io.weloader:we-loader:${PRODUCT_VERSION}",
      "downloads": {
        "artifact": {
          "path": "${LIB_PATH}",
          "sha1": "${LIB_SHA1}",
          "size": ${LIB_SIZE}
        }
      }
    }
  ],
  "arguments": {
    "game": [],
    "jvm": ["-javaagent:\${libraries_directory}/${LIB_PATH}=\${pure_directory}/mods"]
  },
  "mods": ["we-native-example.jar", "fabric-format-example.jar", "neoforge-format-example.jar"]
}
EOF

echo "[7/8] 运行测试套件，结果落盘 dist/test-results.txt"
set +e
"$JH/java" -cp build/classes:build/test-classes \
  -Dweloader.version="$PRODUCT_VERSION" \
  -Dweloader.debug="$WELOADER_DEBUG" \
  -Dweloader.mods.dir="$ROOT/$MODS_DIR" \
  -Dweloader.manifest="$ROOT/$DIST/$VERSION_DIR/$MANIFEST_JSON" \
  io.weloader.test.TestSuite > "$DIST/test-results.txt" 2>&1
TEST_CODE=$?
set -e
if [ "$TEST_CODE" -ne 0 ]; then
  echo "TESTS FAILED (exit $TEST_CODE)，详见 dist/test-results.txt" >&2
  exit "$TEST_CODE"
fi

echo "[8/8] 组装分发包、维基压缩包与源码压缩包"
( cd "$ROOT" && zip -r -q "$DIST/WE-Loader-${PRODUCT_VERSION}-dist.zip" \
    LICENSE LICENSES THIRD_PARTY_NOTICES.md vendor/weave/LICENSE vendor/weave/UPSTREAM.txt \
    -x 'build/*' -x 'dist/*' )
( cd "$DIST" && zip -r -q "WE-Loader-${PRODUCT_VERSION}-dist.zip" versions libraries )
( cd wiki && zip -r -q "$ROOT/$DIST/we-loader-wiki-${PRODUCT_VERSION}.zip" . )
( cd "$ROOT" && zip -r -q "$DIST/we-loader-${PRODUCT_VERSION}-source.zip" \
    src examples vendor wiki LICENSES build.sh release.sh README.md LICENSE SECURITY-ASSESSMENT.md THIRD_PARTY_NOTICES.md \
    -x 'build/*' -x 'dist/*' )

echo "[8b/8] 复核源码包不含 Forge 上游仓库源码 / 上游第三方二进制（自研 shim 源码除外）"
SRC_FORGE=$(unzip -l "$DIST/we-loader-${PRODUCT_VERSION}-source.zip" | grep -E 'net/minecraftforge/' || true)
if [ -n "$SRC_FORGE" ]; then
  echo "FAIL: 源码包出现 Forge 上游源码：" >&2
  echo "$SRC_FORGE" >&2
  exit 1
fi
SRC_BINARY=$(unzip -l "$DIST/we-loader-${PRODUCT_VERSION}-source.zip" | grep -E '(net/fabricmc|net/neoforged).*\.(jar|class)$' || true)
if [ -n "$SRC_BINARY" ]; then
  echo "FAIL: 源码包出现上游二进制（jar/class）：" >&2
  echo "$SRC_BINARY" >&2
  exit 1
fi

echo "BUILD OK / TESTS PASSED"
