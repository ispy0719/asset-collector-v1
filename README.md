# 资产盘点 v1（独立版）

资产盘点扫码采集 App 的 **v1 独立版**：功能与主线版本同源，但使用独立的应用身份（包名、名称、图标、签名），
可以和主线版本（v2）装在同一台手机上，互不覆盖、数据各自独立。

配合用的构建工具（安卓离线打包脚本、图标生成脚本）也收在本仓库里。

## 版本身份

| 项 | 值 |
| --- | --- |
| 应用包名 | `cn.shanghai.xiangshan.assetcollect.v1` |
| 桌面名称 | 资产盘点v1 |
| 图标 | 青绿底色清单图标（`tools/make_icon.py --variant checklist --palette teal`） |
| 当前版本 | 0.3.6（versionCode 206） |
| 签名 | 独立自签名证书（与本机 out/ 下证书绑定，不入库） |

> 包名与 v2（`cn.shanghai.xiangshan.assetcollect`）不同，v2 的安装包无法覆盖本 App；
> 反过来 v1 也不会动到 v2 的数据。换包名后是全新 App，旧包数据不会自动迁移，需要重新导入清单。

## 目录结构

```text
asset-collector-v1/          HBuilderX 工程（uni-app x）
  App.uvue / main.uts
  manifest.json              包名、应用名、版本号
  pages/                     首页、扫码、采集记录、设置等页面
  core/                      业务核心（导入、采集、导出 xlsx、照片、版本常量等）
  platform/                  各端适配（Android / HarmonyOS 的分享、打开、公共目录等）
tools/
  build_android_apk.py       安卓离线打包脚本（从 DCloud SDK 模板产出可安装 APK）
  make_icon.py               图标生成（支持 --variant / --palette）
  assets/app.ico             v1 青绿图标源文件
```

## 功能要点（0.3.6）

- 导入资产清单（按源表真实表头，二维码字段可选）、扫码 / 手输编号采集、拍照
- 采集记录页支持三种 Excel 导出，导出原版列：
  - **导出已采集**：只有采集过的资产
  - **导出未采集**：清单里还没采集的资产
  - **导出有改动**：相对导入清单有改动的记录，改动单元格用**红色字体**标注，附「改动说明」和「改动前 / 改动后」对照表
- 导出后可从系统分享面板发送，或用其他应用（WPS 等）打开；安卓端会先复制一份到公共下载目录 `Download/资产盘点导出/`
- 防丢失三件套：首页恢复归档、退出前未导出提醒、设置公共备份目录后自动另存
- 横拍照片保存自动转正（由系统相机写入方向，App 不改像素）

## 构建安卓安装包

前置：HBuilderX 5.38（带 launcher 插件）、DCloud uni-app x 离线 SDK 5.38、JDK 17、Android SDK（platform 36 / build-tools 36）。

```bash
# 1) 在 HBuilderX 里打开 asset-collector-v1 工程，先编译本地打包资源：
#    cli.exe publish app-android --type appResource --project <本仓库>/asset-collector-v1

# 2) 打包并签名（--reuse 为增量构建，首次约 8 分钟，之后 2~3 分钟）
ASSET_APPLICATION_ID=cn.shanghai.xiangshan.assetcollect.v1 \
ASSET_APP_NAME=资产盘点v1 \
ASSET_VERSION_CODE=206 \
python tools/build_android_apk.py \
  --sdk-root "D:/Apps/DCloud/uni-app-x-SDK-5.38/Android-uni-app-x-SDK@15236-5.38" \
  --project <本仓库>/asset-collector-v1 \
  --out D:/work/wb/build/v1-out \
  --jdk D:/Android/jdk --android-sdk D:/Android/Sdk --reuse
```

产物在 `<out>/apk/资产盘点v1-0.3.6-signed.apk`。

> 升级版本号时要**三处同步**：`asset-collector-v1/core/version.uts`（APP_VERSION）、
> `asset-collector-v1/manifest.json`（versionName）、`tools/build_android_apk.py`（VERSION_NAME），
> 脚本启动时会自检，不一致直接报错退出；versionCode 通过 `ASSET_VERSION_CODE` 指定。

小米手机（MIUI）通过 adb 覆盖安装时如被拦截，用：

```bash
adb install -r -i com.miui.packageinstaller 资产盘点v1-0.3.6-signed.apk
```

## 备注

- 本仓库只维护 v1 独立版；v2 / 主线版本的源码在单独的仓库，不要互相合并或同步。
- `unpackage/`、`out/`、构建产物均不入库。
