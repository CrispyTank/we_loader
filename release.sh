#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.5.1-beta.5"
TAG="v${VERSION}"
# 发布通道规则：调试开关开启 → 只能打 prerelease；只有关闭调试才允许打 stable。
# 调试开关与运行期 -Dweloader.debug 同一语义：WELOADER_DEBUG=0/false/off/disabled 视为关闭。
# 缺省（未显式关闭）按调试开启处理，保持 prerelease。
DEBUG_FLAG="${WELOADER_DEBUG:-1}"
case "$DEBUG_FLAG" in
  0|false|off|disabled|no)
    PRERELEASE=false
    PRERELEASE_PY=False
    ;;
  *)
    PRERELEASE=true
    PRERELEASE_PY=True
    ;;
esac
# 防御：调试开启时禁止产出 stable Release。
if [ "$PRERELEASE" = "false" ] && [ "$DEBUG_FLAG" != "0" ] \
   && [ "$DEBUG_FLAG" != "false" ] && [ "$DEBUG_FLAG" != "off" ]; then
  echo "FAIL: 调试开关开启时不允许打 stable Release；请先关闭调试（WELOADER_DEBUG=0）再发布" >&2
  exit 1
fi
echo "==> 发布通道: VERSION=${VERSION} DEBUG=${DEBUG_FLAG} PRERELEASE=${PRERELEASE}"
JAR="dist/we-loader-${VERSION}.jar"
DIST_ZIP="dist/WE-Loader-${VERSION}-dist.zip"

[ -f ACCESS.local.env ] || { echo "FAIL: 缺少 ACCESS.local.env"; exit 1; }
set -a
# shellcheck disable=SC1091
. ./ACCESS.local.env
set +a
[ -n "${GITHUB_TOKEN:-}" ] || { echo "FAIL: GITHUB_TOKEN 未设置"; exit 1; }

for f in "$JAR" "$DIST_ZIP"; do
  [ -f "$f" ] || { echo "FAIL: 缺少可运行件 $f"; exit 1; }
done

API="https://api.github.com"
AUTH=(-H "Authorization: Bearer ${GITHUB_TOKEN}" -H "Accept: application/vnd.github+json")

echo "==> 检查 Release ${TAG}"
EXISTING=$(curl -s "${AUTH[@]}" "$API/repos/$REPO/releases/tags/$TAG" || true)
RELEASE_ID=$(echo "$EXISTING" | python3 -c "import sys,json;
try:
  d=json.load(sys.stdin); print(d.get('id',''))
except Exception:
  print('')")

BODY="WE Loader ${VERSION}（预发布 prerelease）：三向联接 + 类型链接全表面 + 入口侧别约定 + A 残留闭环 + B4/B5 门面壳取证补全。

## 本批变更
- 三向联接（类级别）：解析本地 Mojang client-mappings 为 obf↔named 表，与 intermediary tiny 表以 obf 内部名唯一键 join；resolver 暴露 intermediary→obf（类加载委派仍只走此路）、obf→named、named→obf、intermediary→named（经 obf 中转）；映射 blob 与 Mojang 映射均不入产物。
- 类型链接全表面：字段类型、方法形参/返回、构造器描述符、数组元素、嵌套/内部类、泛型签名内对象引用、内部类表名、类/字段/方法注解描述符纳入翻译；链接失败逐条隔离并留痕 intermediary 原名 + 已尝试 obf/named 名。
- 入口约定侧别感知：补 onInitializeClient/onInitializeServer/preLaunch；client 约定不在 SERVER 侧派发、server 约定不在 CLIENT 侧派发，MAIN/缺省任意侧放行。
- A 残留闭环：AW 成员改名落地单类内（声明改名 + 同类内引用同步，跨类引用保留原名并标注限制）；System.out/err 受控非递归 tee 到文件接收器；嵌套 jar 暂存目录关闭时递归清理；NeoForge TOML / WE JSON 元数据 jars 段解析进嵌套 jar 列表（对象/字符串双形态，非法条目安全跳过）。
- B4/B5 门面壳：按上游 1.20.1 真实源码对齐 FML SPI（ModFileInfo/ModFile/LoadingModList/FMLLoader/FMLPaths/ModWorkManager/EffectiveSide 与 SPI 定位器）与 3 个确有事件/异常壳（GatherDataEvent/PermissionGatherEvent/UnregisteredPermissionException）；20 个属 1.21 引入的候选标待复核，不从 1.21 回填；MC 类型一律 Object/泛型占位，方法体标 BLOCKED-on-real-MC。

## 残余与边界（如实归类，不计功能生效）
- 无头 1.20.1 复测（r7，证据 evidence-modtest-r7）：create 维持 MISSING_DEP forge（C4）；jei MISSING_CLASS class_3300；mezz_config LOAD/INSTANTIATE 通过、onInitialize 触发后 LIFECYCLE 隔离于嵌套接口 Sender（class_3222）；sodium onInitializeClient 客户端约定回调本轮已派发，随后在 FabricLoader.getInstance() 静态句柄解析处 OTHER 隔离（C5 真实 Fabric Loader 运行时），渲染集成仍待真机（C2）；iris ModMenuApi 识别路径到达、5 嵌套 jar 入类路径、FMLCommonSetup 派发到达，主工厂在 Screen（class_437→euq）链接处隔离为 null。
- C 类硬边界：真实 Mixin 注入 MC 方法体/栈帧参数求值（C1）、Sodium/Iris 渲染通道与 GPU 帧渲染（C2）、世界/实体/物品/方块/网络/命令/配方/生物群系/维度机制（C3）、Create 外部 flywheel/ponder（C4）、真实 MC 注册表/总线对象绑定（C5）、Kotlin 协程调度恢复（C6），本环境只做接缝与阻塞条件说明，不冒充已通；无头世界/背包不可达，不强行截图冒充。
- 成员名 obf→named 翻译链路、注解成员值、签名形参表/通配符边界仍待真实 MC 类字节 + 完整映射 blob 联调；目录形态模组仍不挂载嵌套 jar；TOML 内嵌表对象形态条目安全跳过。
- 离线门禁：1082 项检查 0 失败；本 Release 为预发布（prerelease），不建议用于生产存档；wiki/source 包留在 dist/，不挂 Release。

## 安装方式
解压 WE-Loader-${VERSION}-dist.zip，把其中的 versions/ 与 libraries/ 两个目录一并覆盖到启动器游戏根目录（.minecraft），前置 1.20.1 原版资产与 JDK 17；详见 wiki 包与 README。"

# 说明：本 Release 只挂可运行主 jar 与 dist 分发包；wiki/source 压缩包留在 dist/，不挂 Release。

export VERSION TAG BODY PRERELEASE_PY

if [ -z "$RELEASE_ID" ]; then
  echo "==> 创建 Release ${TAG}"
  PAYLOAD=$(python3 -c "import os,json;
print(json.dumps({'tag_name':os.environ['TAG'],'name':'WE Loader '+os.environ['VERSION'],'body':os.environ['BODY'],'target_commitish':'main','draft':False,'prerelease':os.environ['PRERELEASE_PY']=='True'}))")
  RESP=$(curl -s "${AUTH[@]}" -X POST "$API/repos/$REPO/releases" -d "$PAYLOAD")
  RELEASE_ID=$(echo "$RESP" | python3 -c "import sys,json; print(json.load(sys.stdin).get('id',''))")
  [ -n "$RELEASE_ID" ] || { echo "FAIL: 创建 Release 失败: $RESP"; exit 1; }
else
  echo "==> Release ${TAG} 已存在 (id=$RELEASE_ID)，追加/覆盖资产"
fi

upload_asset() {
  local file="$1"
  local name
  name="$(basename "$file")"
  local size
  size="$(stat -c%s "$file")"
  echo "==> 上传资产 $name (${size} bytes)"
  # 若同名资产已存在则先删除
  ASSET_ID=$(curl -s "${AUTH[@]}" "$API/repos/$REPO/releases/$RELEASE_ID/assets" \
    | python3 -c "import sys,json;
name='$name'
for a in json.load(sys.stdin):
  if a['name']==name: print(a['id']); break")
  if [ -n "${ASSET_ID:-}" ]; then
    curl -s "${AUTH[@]}" -X DELETE "$API/repos/$REPO/releases/assets/$ASSET_ID" >/dev/null
  fi
  curl -s "${AUTH[@]}" -X POST \
    -H "Content-Type: application/octet-stream" \
    --data-binary "@$file" \
    "https://uploads.github.com/repos/$REPO/releases/$RELEASE_ID/assets?name=$name" \
    | python3 -c "import sys,json; d=json.load(sys.stdin); print('   asset:', d.get('name'), d.get('size'), 'bytes')"
}

upload_asset "$JAR"
upload_asset "$DIST_ZIP"

echo "==> Release URL:"
curl -s "${AUTH[@]}" "$API/repos/$REPO/releases/$RELEASE_ID" \
  | python3 -c "import sys,json; print(json.load(sys.stdin).get('html_url',''))"
