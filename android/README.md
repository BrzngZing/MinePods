## 概述

这是 MinePods 的 Android 客户端代码。MinePods 是 [LibrePods](https://github.com/librepods-org/librepods) 的分支，完整说明、许可证和改动记录见仓库根目录的 [README](../README.md) 与 [MODIFICATIONS.md](../MODIFICATIONS.md)。

## 系统要求

- Android 13（API 33）及以上
- 部分功能需要 Xposed/LSPosed 模块或 root 权限
- 仅提供 `foss` 构建

## 构建

```bash
./gradlew assembleFossDebug
```

发布构建：

```bash
./gradlew collectReleaseArtifacts
```

产物输出到仓库根目录的 `release/`。签名配置写在 `local.properties` 中，未配置时只生成未签名产物。

## 安装

从 [GitHub Releases](https://github.com/BrzngZing/librepods-mine/releases/latest) 下载 APK。需要 Xposed 或 root 模块时，也可以下载同一发布中的 zip。

### 作为系统应用（root 模块）

安装 root 模块可以让 MinePods 获得特权蓝牙权限，从而：

- 在系统设置和小组件中显示电量
- 在系统设置中显示 AirPods 图标（当前仍需要 Xposed）
- 摘下耳机时把音频切换回手机扬声器

root 模块是可选的，不安装也能正常使用应用本体。

> [!IMPORTANT]
> 安装 root 模块后，请勿再安装其他签名的版本，否则可能因签名不一致而出现问题。

## 故障排查

- 确认 LSPosed/Vector 中已勾选正确的作用域。
- 确认没有 root 隐藏模块阻止蓝牙应用的 hook。
- 修改作用域后重启手机。

## 说明

- 较新的 AirPods 固件需要开启“关闭”聆听模式才能切换到关闭状态。
- 在应用内重命名 AirPods 后，需要重新配对耳机才能让新名称生效，这是 Android 蓝牙命名机制的限制。
