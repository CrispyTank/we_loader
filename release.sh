#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.5.1-beta.4"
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

BODY="WE Loader ${VERSION}（预发布 prerelease）：ModMenu 上游 1.20.1 API 全量镜像 + modmenu 入口生命周期接线 + Fabric 嵌套 jar 入类路径。

## 本批变更
- ModMenu 门面镜像：按上游 terraformersmc/modmenu 分支 1.20.1 实际源码逐字核对，镜像 com.terraformersmc.modmenu.api 两个公开类型——ConfigScreenFactory 函数式接口（create(Screen)）与 ModMenuApi（静态 createModsScreen/createModsButtonText、默认 getModConfigScreenFactory/getProvidedConfigScreenFactories/attachModpackBadges）；早先臆造的 ModConfigScreenFactory 类型与 getConfigId 已按上游实际签名移除；MC Screen/Text 类型以 Object 占位。
- modmenu 入口生命周期：新增 ModMenuApiRegistry 单例注册表，入口实例化后识别 ModMenuApi 实现，调用工厂/提供表/badge 回调登记进表，三阶段独立容错留痕，供未来 Mods 面板读取。
- 嵌套 jar 入类路径：解析 fabric.mod.json 的 jars 段（对象 file 形态与纯字符串形态），内嵌 jar 落临时暂存目录后加入对应模组类加载器搜索路径，与既有 AW/映射重写/weave 转换链共存；缺失或损坏逐条隔离留痕，不阻断其余模组。
- 延续前轮：反射边界 intermediary 翻译闭环、模组字节码常量池 ASM 重写、Mixin 目标与总线类型翻译；调试开关（weloader.debug / WELOADER_DEBUG）开启时只能打 prerelease，关闭调试后才允许 stable，本批默认 DEBUG 全量输出，继续 prerelease。

## 残余与边界（如实归类，不计功能生效）
- 无头 1.20.1 复测（r6）：iris 的 ModMenuApi 实例被识别并登记、5 个嵌套 jar 已入类路径，getModConfigScreenFactory 被调用，工厂读取在 Screen（class_437→euq）链接处隔离降级为 null；sodium 5 个嵌套 jar 已入类路径、生命周期事件派发到达。sodium/iris 为渲染器模组，真实画面渲染依赖对 MC 渲染类的 Mixin 应用与渲染通道接线，无头环境无真实世界/帧渲染可验，归类为 LOAD/INIT 通过、渲染引擎集成待真机，不计功能生效。jei 仍 MISSING_CLASS class_3300，mezz_config LIFECYCLE 隔离于嵌套接口链接，create 维持 MISSING_DEP forge 隔离。
- 目录形态模组本轮不挂载嵌套 jar；暂存嵌套 jar 落临时目录未做关闭清理；NeoForge/WE 原生元数据本轮不解析嵌套 jar。
- 映射表查不到的成员、第三方库引用如实留痕；intermediary→named→obf 三向联接的 named↔obf 段本轮仍未实现。真实 MC 类字节改写、注入点定位与回调求值 BLOCKED-on-real-MC，离线 harness 仅用合成夹具验证签名与登记链路。
- 离线门禁：973 项检查 0 失败；本 Release 为预发布（prerelease），不建议用于生产存档；wiki/source 包留在 dist/，不挂 Release。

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
