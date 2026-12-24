<p align="center">
  <img src="app/src/main/res/mipmap-mdpi/icon.webp" width="128" height="128" alt="WeirdTetris 图标，手绘小猫抬头看着紫色 T 形方块">
</p>

<h1 align="center">WeirdTetris</h1>

<p align="center">一款支持无尽、挑战和局内道具的 Android 俄罗斯方块游戏。</p>

<p align="center">
  <a href="https://github.com/SuzakuinAyaka/WeirdTetris/releases">下载 APK</a> ·
  <a href="#手机上怎么玩">手机操作</a> ·
  <a href="CHANGELOG.md">更新日志</a>
</p>

在「设置 → 外观」点选棋盘预览，即可在复古掌机与极简现代之间切换。新安装默认复古掌机，从旧版升级默认极简现代并沿用原配色。

> 自 v1.6.0 起，WeirdTetris 使用新的 Android 包名，可以和旧版同时安装。最高分、金币、道具和设置留在旧版中，不会自动迁移。

## 手机上怎么玩

- **手势模式**下，棋盘和两侧空白都能操作。轻点旋转，横拖移动，下拖并保持可加速，松手恢复。移动时可用另一只手轻点旋转。
- 需要直接落底时，用新的一次手势快速向下甩并松手，或点「落底」。横移后转向下拖只会加速。可调整三档横移灵敏度、快甩落底、落底键位置与显示、操作振动。
- 新安装默认使用手势，升级沿用已有选择。想用完整按键时，在「操作偏好」选择「按钮模式」。

| 双手操作 | 单手操作（右手） | 旧版暂停菜单 |
| :---: | :---: | :---: |
| [<img src="docs/screenshots/two-handed.png" width="220" alt="双手布局，左移和右移分别位于底部两端">](docs/screenshots/two-handed.png) | [<img src="docs/screenshots/one-handed.png" width="220" alt="右手布局，方向键并排靠近右下角">](docs/screenshots/one-handed.png) | [<img src="docs/screenshots/board-gestures.png" width="220" alt="暂停菜单中的惯用手、独立落底键和棋盘手势开关">](docs/screenshots/board-gestures.png) |

- **双手玩**时，用左拇指左移、右拇指右移。轻点移动一格，按住连续移动。轻点下移可以微调，按住下移会加速，点「落底」会立即锁定方块。
- 「操作偏好」有三处入口：选择游戏模式页底部、设置页和暂停菜单，改动即时生效并互相同步。
- 「按键高度」提供原位、抬高和高位，单手和双手分别记住选择。抬高优先利用棋盘之外的空间，高位可以略微缩小棋盘。
- **单手玩**时，在「操作偏好」里开启「单手模式」，选择左手或右手。按键会靠向所选一侧，两个方向键始终按左、右顺序排列。

## 仓库地址

- GitHub: <https://github.com/SuzakuinAyaka/WeirdTetris>

## 功能概览

- 核心对局：方块生成、移动、旋转、消行、计分、升级、结算
- 双模式：无尽模式 / 挑战模式
- 道具体系：商店购买、背包库存、快捷栏配置、局内使用
- 经济系统：金币结算、收入加倍、局内收入提示
- 设置能力：主题模式、动态配色、预设配色、语言切换、偏好开关
- 多语言：`zh` / `en` / 跟随系统
- 设备适配：手机和平板对局支持横竖屏，横屏可用抽屉商店

## 页面结构

- `WelcomeActivity`：应用入口（开始、教程、商店/背包、语言、设置）
- `ModeSelectionActivity`：模式与难度配置、操作偏好入口
- `GameActivity`：主对局与结算
- `ShopActivity`：商店 + 快捷栏配置
- `SettingsActivity`：外观/偏好/系统设置
- `TutorialActivity`：规则说明

## 技术栈

- Android SDK / Kotlin（使用 Android Gradle Plugin 内置支持，JVM 目标为 11）
- AndroidX AppCompat / Activity / ConstraintLayout / DrawerLayout / GridLayout
- Material Components (Material 3)
- SharedPreferences（本地持久化）
- Gradle (Wrapper)

## 运行环境

- Android Studio（建议最新稳定版）
- JDK 21（Gradle 运行环境）
- Android SDK Platform 36.1
- Android minSdk 30

## 快速开始

1. 使用 Android Studio 打开项目根目录。
2. 等待 Gradle Sync 完成。
3. 连接设备或启动模拟器。
4. 运行 `app` 模块。

## 构建

- Debug 构建：`./gradlew :app:assembleDebug`
- 单元测试：`./gradlew testDebugUnitTest`
- 对局回归测试：启动模拟器后运行 `./gradlew :app:connectedDebugAndroidTest`
- Windows 下用 `.\gradlew.bat` 运行上述 Gradle 任务。

## 目录结构

- `app/src/main/kotlin/io/github/suzakuinayaka/weirdtetris/core/`：全局设置、主题/语言、UI 通用工具
- `app/src/main/kotlin/io/github/suzakuinayaka/weirdtetris/game/`：常量、方块模型、随机袋
- `app/src/main/kotlin/io/github/suzakuinayaka/weirdtetris/ui/`：各页面 Activity
- `app/src/main/kotlin/io/github/suzakuinayaka/weirdtetris/ui/widget/`：棋盘/预览自定义 View
- `app/src/test/kotlin/`、`app/src/androidTest/kotlin/`：单元测试与设备测试
- `app/src/main/res/layout/`：默认和矮屏布局
- `app/src/main/res/layout-h640dp/`：较高的竖屏对局布局
- `app/src/main/res/layout-land/`：手机和平板横屏对局布局

## 数据持久化

通过 `AppSettingsManager` 统一管理以下数据：

- 最高分、金币
- 道具库存
- 快捷栏配置
- 主题、语言与偏好设置

## 测试和发布

推送 `main` 或提交指向 `main` 的 PR 时，GitHub Actions 运行单元测试。推送 `vX.Y.Z` 版本标签时，单元测试通过后会构建并签名 APK，随后发布到 GitHub Releases。

### 在 Windows 使用脚本

首次使用备用签名时，在仓库根目录用 PowerShell 7.2 或更新版本运行：

```powershell
.\scripts\New-AndroidSigningKey.ps1 | Format-List
gh auth status
.\scripts\Publish-AndroidRelease.ps1 -ConfigureSigning -WhatIf
```

准备正式发布时运行：

```powershell
.\scripts\Publish-AndroidRelease.ps1 -ConfigureSigning
```

签名脚本使用当前 Windows 账户保护密码，默认保存在 `%LOCALAPPDATA%\WeirdTetris\signing`，重复运行会验证并复用其中的签名库。签名库和密码需要妥善备份，DPAPI 加密的密码文件需要原 Windows 账户才能解密。若 `gh auth status` 显示未登录，先运行 `gh auth login`。

发布脚本从 `main` 最新提交读取 `versionName`，先推送 `main`，等同一提交的 GitHub Actions 测试通过后，再创建并推送同版本的标签。`-WhatIf` 只预览。`-ConfigureSigning` 会在推送前写入仓库签名配置。以后更新并提交 `versionName` 和 `versionCode` 后，直接运行 `.\scripts\Publish-AndroidRelease.ps1`。

### 手动配置签名

首次发布前，在仓库的 **Settings → Secrets and variables → Actions** 配置以下 Secrets。

| Secret | 内容 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | 签名库文件的 Base64 编码 |
| `ANDROID_KEYSTORE_PASSWORD` | 签名库密码 |
| `ANDROID_KEY_ALIAS` | 签名密钥的别名 |
| `ANDROID_KEY_PASSWORD` | 签名密钥密码 |

默认校验 `v1.3.0` 的签名证书。使用原签名可以覆盖升级并保留本地游戏数据。如果启用新的签名，在同一页的 **Variables** 里设置 `ANDROID_SIGNING_CERT_SHA256` 为新证书的 SHA-256 指纹。更换签名后，已安装旧版本的用户需要卸载重装。

发布时先更新 `app/build.gradle.kts` 的 `versionName` 并递增 `versionCode`，推送 `main` 并确认测试通过后，再给该提交打上与 `versionName` 一致的标签，例如 `v1.3.3`，单独推送标签。更新记录见 [CHANGELOG.md](./CHANGELOG.md)。

