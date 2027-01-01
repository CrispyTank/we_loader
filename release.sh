#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.5.1-beta.9"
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

BODY="WE Loader ${VERSION}（预发布 prerelease）：TCCL/ServiceLoader 可见性收口 + Fabric 事件句柄回填 + Mixin 配置解析起步。

## 本批变更
- TCCL/ServiceLoader：模组入口解析、实例化（含静态 clinit 与 ServiceLoader）与入口方法反射调用期间，线程上下文类加载器切换到模组自有/聚合共享加载器（finally 恢复）；ServiceLoader 经 TCCL 可枚举模组 jar 内 META-INF/services provider；SPI provider 缺失按 [SPI-PROBE] 分类留痕，不抛裸 NPE。
- Fabric 事件句柄回填：中央事件注册表为 38 个门面共 118 个静态 Event 句柄回填真实可注册实例，register 委托中央表；单监听 invoker 透传，多监听聚合 invoker 仍待真实 MC 派发语义。
- Mixin 配置解析（C1 起步）：解析 mixin JSON 的 package、required、compatibilityLevel、plugin、mixins/common/client 列表，条目拼全限定内部名并走 intermediary 到 obf 翻译，复用既有 MixinSpec/BindingSnapshot 产出绑定快照。
- 离线 harness 新增：TCCL 切换/恢复、服务文件可见、事件句柄回填取回、mixin 配置解析与绑定快照断言；基线 1175 不回归，共 1202 项检查 0 失败。

## 残余与边界（如实归类，不计功能生效）
- 无头 1.20.1 复测（r13，证据 evidence-modtest-r13）：create 维持 MISSING_DEP forge（C4）；jei 越过 ServiceLoader 阶段后卡在 PlatformHelper 引用 class_1011（obf ehk，父委派命中但 intermediary 符号链接残留，C7/C3）；mezz_config common 侧 SERVER_STARTED 注册通过，client 侧 ClientPlayNetworking.registerGlobalReceiver 签名匹配缺口（C5/C7）；sodium 指纹测量取 MC client 单例/User/UUID 为 null（C3，非致命未隔离）；iris ModMenuIntegration 定义成功、FMLCommonSetup 派发、推进 READY。
- 世界/物品栏链路：标题屏 → Singleplayer → 创建新世界 → 世界生成 → 进入世界 → 物品栏可达，世界落盘 saves/New World；仅 vanilla 世界，模组界面与渲染集成未在世界内加载生效。
- C 类硬边界：真实 Mixin 注入 MC 方法体/栈帧参数求值（C1）、Sodium/Iris 渲染通道与 GPU 帧渲染（C2）、世界/实体/物品/方块/网络/命令/配方机制（C3）、Create 外部 flywheel/ponder（C4）、真实 MC 注册表/总线对象绑定（C5）、Kotlin 协程调度恢复（C6），本环境只做接缝与阻塞条件说明，不冒充已通。
- 未覆盖 Mixin 种类：@Overwrite、@Shadow、@Redirect、@ModifyArg/@ModifyVariable、@Accessor/@Invoker、@Inject 的 at=INVOKE/FIELD、Mixin plugin 动态目标、accessors/injectedConstructors 列表。
- 离线门禁：1202 项检查 0 失败；本 Release 为预发布（prerelease），不建议用于生产存档；wiki/source 包留在 dist/，不挂 Release。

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
