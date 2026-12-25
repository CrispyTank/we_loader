#!/usr/bin/env bash
# WE Loader 1.1 一键构建：编译 WE + weave 核心 / 测试 / 示例模组 → ASM shade 进主 jar
# → 跑测试落盘 → 打主 jar / dist zip / wiki zip / 源码 zip
set -euo pipefail

export JAVA_HOME=/home/user/jdk/jdk-17.0.21.1+2
JH="$JAVA_HOME/bin"
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

MAIN_JAR=we-loader-1.0.0.jar
DIST=dist
VERSION_DIR=versions/WE-Loader-1.0.0
MODS_DIR="$DIST/$VERSION_DIR/mods"
ASM_JAR="vendor/weave/libs/asm-9.7.jar"

rm -rf build dist
mkdir -p build/classes build/test-classes build/examples "$DIST/$VERSION_DIR/mods"

echo "[1/8] 编译 WE 与 weave 核心源码（JDK17，类路径含 vendored ASM 9.7）"
find src/main/java "$ROOT/vendor/weave/src/main/java" -name '*.java' > build/main-sources.txt
"$JH/javac" --release 17 -Xlint:all -encoding UTF-8 -cp "$ASM_JAR" \
  -d build/classes @build/main-sources.txt

echo "[2/8] 合并（shade）ASM 9.7 字节码到产物类路径（排除 module-info 与上游 manifest）"
unzip -o -q "$ASM_JAR" -d build/classes
rm -f build/classes/module-info.class
rm -f build/classes/META-INF/MANIFEST.MF

echo "[3/8] 编译测试套件"
find src/test/java -name '*.java' > build/test-sources.txt
"$JH/javac" --release 17 -Xlint:all -encoding UTF-8 -cp build/classes \
  -d build/test-classes @build/test-sources.txt

echo "[4/8] 编译示例模组并打包 jar"
EXAMPLES=(we-native-example fabric-format-example neoforge-format-example)
for ex in "${EXAMPLES[@]}"; do
  mkdir -p "build/examples/$ex/classes"
  find "examples/$ex/src" -name '*.java' > "build/examples/$ex/sources.txt"
  "$JH/javac" --release 17 -Xlint:all -encoding UTF-8 -cp build/classes \
    -d "build/examples/$ex/classes" @"build/examples/$ex/sources.txt"
  cp -r "examples/$ex/resources/." "build/examples/$ex/classes/"
  "$JH/jar" cf "$ROOT/$MODS_DIR/$ex.jar" -C "build/examples/$ex/classes" .
done

echo "[5/8] 打包主 jar（含 Main-Class 清单；weave 核心 + WE 类 + 合并 ASM）"
cat > build/manifest.mf <<'EOF'
Manifest-Version: 1.0
Main-Class: io.weloader.bootstrap.LoaderLauncher
EOF
"$JH/jar" cfm "$DIST/$MAIN_JAR" build/manifest.mf -C build/classes .
cp "$DIST/$MAIN_JAR" "$DIST/$VERSION_DIR/$MAIN_JAR"

echo "[5b/8] 复核主 jar 不含 Fabric / NeoForge / Forge 上游包名"
LEAK_HITS=$("$JH/jar" tf "$DIST/$MAIN_JAR" | grep -E '^(net/fabricmc|net/neoforged|net/minecraftforge)/' || true)
if [ -n "$LEAK_HITS" ]; then
  echo "FAIL: 主 jar 出现上游包名：" >&2
  echo "$LEAK_HITS" >&2
  exit 1
fi

echo "[6/8] 生成版本清单 JSON"
cat > "$DIST/$VERSION_DIR/WE-Loader-1.0.0.json" <<EOF
{
  "id": "WE-Loader-1.0.0",
  "inheritsFrom": "1.20.1",
  "mainClass": "io.weloader.bootstrap.LoaderLauncher",
  "libraries": [],
  "arguments": {
    "game": ["--mods", "\${version_directory}/mods"],
    "jvm": []
  },
  "mods": ["we-native-example.jar", "fabric-format-example.jar", "neoforge-format-example.jar"]
}
EOF

echo "[7/8] 运行测试套件，结果落盘 dist/test-results.txt"
set +e
"$JH/java" -cp build/classes:build/test-classes \
  -Dweloader.mods.dir="$ROOT/$MODS_DIR" \
  -Dweloader.manifest="$ROOT/$DIST/$VERSION_DIR/WE-Loader-1.0.0.json" \
  io.weloader.test.TestSuite > "$DIST/test-results.txt" 2>&1
TEST_CODE=$?
set -e
if [ "$TEST_CODE" -ne 0 ]; then
  echo "TESTS FAILED (exit $TEST_CODE)，详见 dist/test-results.txt" >&2
  exit "$TEST_CODE"
fi

echo "[8/8] 组装分发包、维基压缩包与源码压缩包"
( cd "$ROOT" && zip -r -q "$DIST/WE-Loader-1.0.0-dist.zip" \
    LICENSE LICENSES THIRD_PARTY_NOTICES.md vendor/weave/LICENSE \
    -x 'build/*' -x 'dist/*' )
( cd "$DIST" && zip -r -q "WE-Loader-1.0.0-dist.zip" versions )
( cd wiki && zip -r -q "$ROOT/$DIST/we-loader-wiki-1.0.0.zip" . )
( cd "$ROOT" && zip -r -q "$DIST/we-loader-1.0.0-source.zip" \
    src examples vendor wiki LICENSES build.sh README.md LICENSE SECURITY-ASSESSMENT.md THIRD_PARTY_NOTICES.md \
    -x 'build/*' -x 'dist/*' )

echo "[8b/8] 复核源码包不含 Fabric / NeoForge / Forge 上游仓库源码"
SRC_LEAK=$(unzip -l "$DIST/we-loader-1.0.0-source.zip" | grep -E '(net/fabricmc|net/neoforged|net/minecraftforge)/' || true)
if [ -n "$SRC_LEAK" ]; then
  echo "FAIL: 源码包出现上游仓库源码：" >&2
  echo "$SRC_LEAK" >&2
  exit 1
fi

echo "BUILD OK / TESTS PASSED"
