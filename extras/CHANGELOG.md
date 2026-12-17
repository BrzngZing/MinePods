## Beta.1.0.7（测试版）

> **警告：不建议下载用于日常使用。** 本版本是测试版，包含大量尚未在真机上充分验证的实验性改动，可能存在影响正常使用的 Bug。请仅在愿意承担风险的测试设备上安装，并在升级前备份数据。
>
> **安装提示：** 本版本的 versionCode（`100070101`）低于 `v1.1.6`（`101060304`），无法直接覆盖安装 `v1.1.6` 及以上版本；需要先卸载旧版本（会清除应用数据）。

### 修改内容

- **小米蓝牙稳定性修复（XiaomiFix）**：在 Xposed 作用域中新增 `com.xiaomi.bluetooth`，拦截小米系统蓝牙对 AirPods/Beats 的快连、扫描结果、弹窗 Activity 和 AirCore 控制链路。
- **空间音频与头部追踪（需要 Root）**：新增“关闭 / 固定 / 头部追踪”三种空间音频模式；新增 UHID 头部追踪 helper `minepods-headtracker`、姿态处理与单元测试。仅在头部追踪模式、AirPods A2DP 正在播放且 AACP 已连接时启动，非 Root 用户不会触发 root 命令。
- **LSPosed 设置对齐**：更新“模拟为 Apple 设备”说明，新增“启用 PSM 31 辅助通道”（`vendor_att_socket`）和“允许自动 Smart Routing 接管”（`smart_routing_auto_takeover`）两个子开关。
- **实验性提示与抢控警告**：开启任意 LSPosed 开关前会先提示该功能为实验性、缺乏验证、可能存在 Bug，并要求确认；检测到小米 HyperOS/MIUI 融合设备中心支持 AirPods 时，额外提示可能与系统内置 AirPods 功能发生抢控。
- 版本号：`Beta.1.0.7`（versionCode `100070101`）。

### 参考仓库

- 改动参考实现：[beidaoc/librepods](https://github.com/beidaoc/librepods) `v1.0.10`（commit `21c3ec0`）
- 上游项目：[librepods-org/librepods](https://github.com/librepods-org/librepods)
- 本仓库完整修改记录：[MODIFICATIONS.md](https://github.com/BrzngZing/MinePods/blob/main/MODIFICATIONS.md)

## MinePods 更新日志

完整版本说明见 [GitHub Releases](https://github.com/BrzngZing/MinePods/releases)。
