#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.5.0"
TAG="v${VERSION}"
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

BODY="WE Loader ${VERSION}：真实 MC 钩子改由 weave 管线驱动，回调取值链路贯通。

## 本批变更
- JVM 层只挂一条由内部 `WeaveFramework` 管线驱动的 `WeaveJvmTransformer`；未命中类直通返回 `null`，转换后再过有效性门禁，门禁失败或任意异常一律回落原字节，不在 MC 主线程抛错。
- 按活动版本描述层（`VersionProfiles`）混淆名登记两条绑定：标题屏 init 方法 `()V` HEAD 回调 `ModMenuHook.onTitleScreenInit(receiver)`；启动加载屏 render 方法 `(L<guiGraphics>;IIF)V` RETURN 回调 `LoadingIconHook.onRender(overlay, graphics, mouseX, mouseY, partialTick)`。
- 回调拿到取值载体 `InterceptionInvocation`：目标实例 `this` 与装箱形参；HEAD/RETURN 均带值，观测日志保留。
- 下线早先两条手写 ASM transformer 访客；补 matcher 命中/留痕/门禁失败/绑定数探针，既有检查不回归（270 项检查 0 失败）。
- 离线构建钉版 weave `dfb2d06`（取值链路补全提交），ASM 9.7 SHA-1 不变。

## 残余与边界
- 无头 Linux 无法运行真实 MC：本轮仅合成目标 + 既有 E2E 探针验证，真机注入行为待实机复核。
- 内容描述符待 MC 世界挂接；ModConfig 内存态待配置文件挂接；NeoForge 总线优先级/泛型超类型匹配尚未实现。

## 安装方式
解压 `WE-Loader-${VERSION}-dist.zip`，把其中的 `versions/` 与 `libraries/` 两个目录一并覆盖到启动器游戏根目录（.minecraft），前置 1.20.1 原版资产与 JDK 17；详见 wiki 包与 README。"

# 说明：本 Release 只挂可运行主 jar 与 dist 分发包；wiki/source 压缩包留在 dist/，不挂 Release。

if [ -z "$RELEASE_ID" ]; then
  echo "==> 创建 Release ${TAG}"
  PAYLOAD=$(python3 -c "import json,sys;
print(json.dumps({'tag_name':'$TAG','name':'WE Loader $VERSION','body':'''$BODY''','target_commitish':'main','draft':False,'prerelease':False}))")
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
