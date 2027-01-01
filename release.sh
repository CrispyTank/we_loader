#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.5.1-beta.8"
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

BODY="WE Loader ${VERSION}（预发布 prerelease）：类加载可见性收口——Fabric 聚合共享类路径 + 门禁 throwaway 按所属加载器绑 parent。

## 本批变更
- Fabric 聚合共享类路径（仅 FABRIC；NEOFORGE/WE 保持按模组隔离）：per-mod 委派顺序为「自有优先 → 聚合共享 → MC 父链」，跨模组类由共享加载器定义、per-mod 不重复 define；共享链路复用既有 AW 加宽器与映射重写转换器，不另造第二套。
- 门禁 throwaway loader 可见性：共享门禁单例的 parent 由挂载时一次性绑定改为每次校验前绑到被校验类所属的 ModClassLoader，自有接口/内部类可经所属加载器回链取到字节；结构合法性检查不放宽，定义期失败与 ASM 结构解析失败分开留痕。
- 离线 harness 新增：共享类路径正反例（自有优先、跨模组可见、不存在的 intermediary 名回落父链）、门禁自有接口/超类可见性合成夹具。

## 残余与边界（如实归类，不计功能生效）
- 无头 1.20.1 复测（r12，证据 evidence-modtest-r12）：create 维持 MISSING_DEP forge（C4）；r11 的 mezz_config Sender、sodium TextProvider 门禁 CNFE 本轮不再复现（接口均可 defineClass）；jei 退出点前移到 ServiceLoader 查 IPlatformHelper 找不到 provider（C5，Fabric 平台 SPI 服务发现/上下文类加载器），mezz_config 退出在 Fabric 事件静态句柄 ServerLifecycleEvents.SERVER_STARTED 为 null（C5），sodium 继续到 MC 内部指纹对象为 null（C3），iris ModMenuIntegration 定义成功、FMLCommonSetup 派发到达、推进 READY，无门禁阻断。
- C 类硬边界：真实 Mixin 注入 MC 方法体/栈帧参数求值（C1）、Sodium/Iris 渲染通道与 GPU 帧渲染（C2）、世界/实体/物品/方块/网络/命令/配方/生物群系/维度机制（C3）、Create 外部 flywheel/ponder（C4）、真实 MC 注册表/总线对象绑定与跨模组类共享（C5）、Kotlin 协程调度恢复（C6），本环境只做接缝与阻塞条件说明，不冒充已通；无头世界/背包不可达，不强行截图冒充。
- 成员名 obf→named 展示链路、真实 MC 类字节上的完整成员重写与注入点求值仍待真机 + 完整映射 blob 联调；目录形态模组仍不挂载嵌套 jar；TOML 内嵌表对象形态条目安全跳过。
- 离线门禁：1175 项检查 0 失败；本 Release 为预发布（prerelease），不建议用于生产存档；wiki/source 包留在 dist/，不挂 Release。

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
