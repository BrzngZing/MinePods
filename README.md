# MinePods

MinePods 是 [LibrePods](https://github.com/librepods-org/librepods) 的非官方 Android 分支，用于在非 Apple 设备上使用 AirPods 的专属功能。本仓库只保留 Android 客户端代码，不包含 Linux 客户端。

> [!IMPORTANT]
> 这是个人维护的分支，不是上游官方项目。
>
> - 上游项目：<https://github.com/librepods-org/librepods>
> - 原作者：Kavish Devar
> - 基于版本：LibrePods `v1.0.4`（`89356c08cea3db0b6b54792d9329d09a87cc85fa`）
> - 本仓库：<https://github.com/BrzngZing/MinePods>
> - 许可证：[GPL-3.0](./LICENSE)，修改记录见 [MODIFICATIONS.md](./MODIFICATIONS.md)

> [!WARNING]
> 当前 **Beta.1.0.7** 为测试版，包含尚未在真机充分验证的实验性功能，**不建议下载用于日常使用**。
> 该版本移植了 [beidaoc/librepods](https://github.com/beidaoc/librepods) `v1.0.10`（`21c3ec0`）的 XiaomiFix 稳定性修复、空间音频与头部追踪输入，并加入 LSPosed 实验性提示。
> 详细修改内容与安装注意事项见 [extras/CHANGELOG.md](./extras/CHANGELOG.md)。

## 功能

- 切换聆听模式：降噪、通透、自适应
- 入耳检测、电量显示、自动连接
- 头部动作、对话感知、个性化音量
- 通透模式自定义、助听器、听力保护
- 按压与长按设置、通话控制、麦克风模式
- 自定义均衡器、空间音频头部追踪
- 单一 Apple 风格界面与完整中文翻译
- 可隐藏最近任务列表中的入口，同时保持后台连接

具体支持情况取决于 AirPods 型号和固件版本。

## 系统要求

- Android 13（API 33）及以上
- 使用部分高级功能需要 Xposed 模块或 root 权限
- 仅提供 `foss` 构建，不包含应用内购买

## 构建

```bash
cd android
./gradlew assembleFossDebug
```

生成的 APK 位于 `android/app/build/outputs/apk/foss/debug/app-foss-debug.apk`。

发布构建：

```bash
cd android
./gradlew collectReleaseArtifacts
```

产物会输出到仓库根目录的 `release/`。如需签名，在 `android/local.properties` 中配置：

```properties
RELEASE_STORE_FILE=../release.keystore
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

未配置签名时，Gradle 只生成未签名或使用调试签名的构建产物。

## 与上游的差异

完整改动记录见 [MODIFICATIONS.md](./MODIFICATIONS.md)，主要包括：

- 应用更名为 MinePods，仅保留 Android 客户端
- 移除 Linux 客户端、Google Play 结算和 Material 3 Expressive 主题
- 重做设置页布局、折叠分组、信息提示和滑块交互
- 统一中文翻译，并重命名部分入口（如「更多功能」）
- 支持将应用从最近任务列表中隐藏
- 保留上游 GPL-3.0 版权与作者署名

## 致谢与捐赠

MinePods 基于 Kavish Devar 与 LibrePods 贡献者的工作。请优先支持原作者：

- 原项目：<https://github.com/librepods-org/librepods>
- 原作者 GitHub：<https://github.com/kavishdevar>
- 支持原作者（Open Collective）：<https://opencollective.com/librepods>

本分支的维护者：<https://github.com/BrzngZing>

## 许可证

LibrePods - AirPods liberated from Apple's ecosystem  
Copyright (C) 2025 LibrePods contributors

本程序是自由软件：你可以依据自由软件基金会发布的 GNU 通用公共许可证第 3 版（或你选择的任何更新版本）重新分发和/或修改它。

本程序基于“有用”的目的分发，但不提供任何担保，甚至不包含适销性或特定用途适用性的默示担保。详情请参阅 GNU 通用公共许可证。

你应该已经收到一份 GNU 通用公共许可证副本。如果没有，请参阅 <https://www.gnu.org/licenses/>。

## 商标声明

GPL 不授予使用 LibrePods 名称、标志或品牌的权利。LibrePods 名称和标志不得用于暗示与官方项目存在关联、认可或隶属关系的软件、网站、域名、产品或服务。

Android 应用使用的 SF Pro 字体归 Apple Inc. 所有。AirPods、AirPods Pro、AirPods Max 和 AirPods 标志是 Apple Inc. 的商标。本项目与 Apple Inc. 无任何关联，也未获得其认可。
