# Modifications

This file records changes made in this fork relative to upstream
[`librepods-org/librepods`](https://github.com/librepods-org/librepods), as required by
GNU GPL-3.0 section 5(a) ("carrying prominent notices stating that you modified it, and giving a relevant date").

Upstream is tracked as the git remote `upstream`. To review every change against upstream:

```bash
git fetch upstream
git log --oneline upstream/main..HEAD
git diff upstream/main...HEAD
```

## Baseline

| Item | Value |
| --- | --- |
| Upstream repository | https://github.com/librepods-org/librepods |
| Baseline commit | `89356c08cea3db0b6b54792d9329d09a87cc85fa` |
| Baseline date | 2026-11-09 |
| License | GPL-3.0 (unchanged, see `LICENSE`) |

## Change log

### 2026-11-30

- Added this `MODIFICATIONS.md`.
- Added a fork notice at the top of `README.md` identifying this repository as an unofficial fork.
- **Changed `applicationId`** from `me.kavishdevar.librepods` to `com.brzngzing.librepods`
  (`namespace` and Kotlin package names are unchanged, so the source tree still matches upstream).
- Replaced hardcoded `me.kavishdevar.librepods` package strings that would break once the
  application id changed:
  - `AirPodsService.kt`: `android.resource://` authority in `resToUri()` and the
    `METADATA_COMPANION_APP` value now use the runtime package name.
  - `PopupWindow.kt`, `IslandWindow.kt`: `android.resource://` video URIs now use the runtime package name
    (both files are deleted later in this log).
  - `KotlinModule.kt`, `XposedRemotePrefImpl.kt`: Xposed remote-preferences group and the resource-URI
    filter now use `BuildConfig.APPLICATION_ID`.
- Pointed the update channel at this fork instead of upstream: root `update_nonpatch.json`,
  `extras/update_nonpatch.json` and `root-module-manual/module.prop` (`author`, `updateJson`).
- Updated the root-module `privapp-permissions` package to `com.brzngzing.librepods`.
- Updated in-app links (`AppSettingsScreen` bug report, `ReleaseNotesScreen`) from the upstream
  repository to this fork.
- **Removed the two overlay popups** (dynamic-island style window and the full-width bottom sheet
  shown when the case lid opens):
  - Deleted `presentation/overlays/IslandWindow.kt` and `presentation/overlays/PopupWindow.kt`,
    plus their layouts (`res/layout/island_window.xml`, `res/layout/popup_window.xml`), the
    `popup_shape` drawable and the `island.mp4` / `connected.mp4` video assets (~600 KB).
  - `AirPodsService.kt`: dropped `showIsland()`/`showPopup()`, the `cross_device_island` broadcast
    receiver, all call sites (lid open, ear detection, takeover, nearby-UI, disconnect-for-CD,
    head-gesture call handling) and the `islandWindow`/`islandOpen`/`popupShown` state.
  - Removed the "Popup animations" settings section (`show_bottom_sheet_popup`,
    `show_island_popup` prefs and their ViewModel setters).
  - Removed the "Display over other apps" onboarding permission card and the
    `SYSTEM_ALERT_WINDOW` manifest permission, since no overlay windows remain.
- **Removed the "unlock advanced features" verification and all premium gating.** The FOSS flavour
  has no purchase, sponsor or verification step any more:
  - Deleted the whole `billing/` package (`BillingManager`, `BillingProvider`,
    `BillingProviderFactory`, `FOSSBillingProvider`, `PlayBillingProvider`).
  - Removed the `com.android.vending.BILLING` manifest permission, the billing library dependency,
    the version-catalog entry and the application-level billing initialisation.
  - `AirPodsViewModel.kt`, `AppSettingsViewModel.kt`: dropped `isPremium`, `observeBilling()`,
    `timeUntilFOSSPremiumExpiry`, the `premium_expiry_time` / `foss_upgraded` countdown and the
    migration logic. Premium-gated features (head gestures, conversation awareness, etc.) are now
    always enabled.
  - Deleted `PurchaseScreen.kt`, `PurchaseViewModel.kt` and the `Screen.Purchase` route.
  - Removed the "Unlock advanced features" buttons and the Play-billing expiry banner from
    `AirPodsSettingsScreen`, `AppSettingsScreen`, `AccessibilitySettingsScreen`,
    `AdaptiveStrengthScreen`, `HeadTrackingScreen`, `HearingProtectionScreen` and
    `PressAndHoldSettingsScreen`, along with their `navigateToPurchase` parameters.
- **Removed the incomplete "Use Material 3 Expressive" appearance.** The fork now always uses the
  finished Apple-style theme, and all Material-only code was deleted:
  - `Theme.kt`: `LibrePodsTheme` no longer takes an `m3eEnabled` flag and always uses
    `AppleTypography`; the dynamic-colour Material branch is gone.
  - Deleted `presentation/theme/LocalDesignSystem.kt` (`DesignSystem`, `LocalDesignSystem`), the
    `MaterialTypography` set and the `MaterialButtonStyle` enum/parameters. `forceApple` and the
    remaining Apple/Material component branches were simplified to the Apple path only.
  - Removed the appearance toggle from `AppSettingsScreen`, the `m3eEnabled` UI state and
    `setm3eEnabled()` preference from `AppSettingsViewModel`, and the `m3e_enabled` listener in
    `MainActivity`.
  - Removed the Material previews, the Material predictive-back transition in `AppNavGraph`, and
    the Material 3 Expressive item from the release notes (`Updates.kt`).
- **Reworked the status notification.** The separate "Background Service Running" notification and
  its channel are gone; the AirPods notification is now the single foreground-service notification:
  - `AirPodsService.kt` always uses notification id 1 on the `airpods_connection_status` channel,
    deletes the unused `background_service_status` channel and updates the same notification instead
    of switching between two ids.
  - Notification text is localized: `左耳：97%  右耳：97%  电池仓：49%` when connected and `未连接`
    when disconnected (English fallbacks in `values/`). Charging no longer adds a ⚡ glyph.
  - Added a `常驻通知` toggle (`persistent_notification`, default on) under 设置 → 通知. When on the
    notification stays visible while disconnected; when off it is only shown while connected.
- **Settings layout.** Device detail pages now follow the same 辅助功能-style row: a white row with a
  chevron that opens a dedicated page.
  - 关于耳机 and 关于应用 are 设置 rows that open `AboutAirPodsScreen` and `AboutAppScreen`; the
    AirPods info (model, serial, firmware) moved there from the device page.
  - 通话控制 is a row on the device page that opens `CallControlSettingsScreen`.
  - 麦克风模式 moved from the device page to 设置 (its row still shows the current mode).
  - 对话感知 moved from 设置 back to the device page's 音频 card as a row (the old inline toggle)
    that opens `ConversationAwarenessScreen`. That page now holds the master 对话感知 toggle,
    暂停音乐, 相对音量 and the 对话感知音量 slider, and the 设置 section was removed.
  - Moved more options off the device page:
    - 自动人耳检测, 优化充电上限 and 入睡时暂停媒体 now sit in 辅助功能, in that order above
      一只 AirPod 入耳时使用降噪. The 聆听模式 section header above that toggle was removed.
    - 自动连接到此设备 moved into 设置, directly above 麦克风模式 (its info dot keeps the long
      explanation). The old `ConnectionSettings` component was deleted.
- **Collapsed long descriptions into info dots.** Rows no longer show a paragraph of gray helper text.
  Instead a small gray circled `!` sits next to the label; tapping it opens the text in a rounded
  popup:
  - New `InfoDot` component.
  - `StyledToggle`, vertical `StyledListItem`, `StyledList` section headers and `StyledSlider` labels
    now render `description` through `InfoDot` instead of below the row.
  - Horizontal `StyledListItem` descriptions are still shown as values (e.g. 麦克风模式, 头部动作).
  - The standalone 助听器 explanation in `HearingAidScreen` moved into its section header's info dot.
  - Obvious descriptions that only restated their label were deleted instead of hidden
    (e.g. 个性化音量, 小组件手机电量, 按住时长, 单只耳机降噪, 各聆听模式选项). Their unused
    string resources were removed from `values/` and `values-zh-rCN/`.
- **Moved the adaptive audio slider inline.** The 自定义自适应音频 slider now appears directly under
  聆听模式 on the device page, and only while the listening mode is 自适应:
  - Removed the "自适应音频" row from the 音频 section and the separate `AdaptiveStrengthScreen`,
    its `Screen.AdaptiveStrength` route and all `navigateToAdaptiveStrength` plumbing.
  - New `AdaptiveAudioSlider` component debounces slider changes (150 ms) before writing
    `AUTO_ANC_STRENGTH`, matching the old screen's behaviour.
- **Grouped the 辅助功能 toggles into one card.** 自动人耳检测, 优化充电上限, 入睡时暂停媒体,
  个性化音量 and 一只 AirPod 入耳时使用降噪 share a single white card with dividers under a new
  功能选项 section header, like the 按住时长 list.
- **个性化音量 moved off the device page.** The toggle now lives in 辅助功能 below 入睡时暂停媒体 and
  gained an info dot explaining that it adjusts the media volume based on surrounding noise.
- **Folded 设备信息 into a row.** The device-info card is no longer shown inline in 设置; 关于耳机,
  关于应用 and 设备信息 now share one card, and 设备信息 opens the new `DeviceInfoScreen`.
  `DeviceInfoCard` lost its own section title because the page top bar already shows it.
- **Unified slider interaction.** `StyledSlider` dropped the backdrop, lens/blur and momentum
  velocity effects. The thumb is now a plain white pill that grows slightly while pressed and can be
  dragged immediately; snap points, haptics, icons and labels are unchanged.
- **Rename from the title bar.** The 名称 row was removed from the device page. Tapping the title
  text on the main page opens `RenameScreen`, and the title always shows the custom name.
- **Gradual top-bar blur.** The blurred header now extends below the bar with a vertical mask, so the
  blur and tint fade out instead of ending on a hard edge.
- **Head gestures, call controls and microphone mode share one 辅助功能 card.** The three rows sit
  directly above 提示声音量 (头部动作 → 通话控制 → 麦克风模式), were removed from the device page and
  设置 respectively, and the head-gestures row is hidden when the device lacks `HEAD_GESTURES`.
  The listening-mode segmented control is also draggable: a horizontal drag moves the selection
  through the visible options and snaps to the nearest one on release.
- **Settings spacing matches 辅助功能.** The 8 dp gap used between the 辅助功能 cards is now used
  between every card on the 设置 page instead of 16 dp.
- **Flat icon buttons.** `StyledIconButton` no longer draws a drop shadow, so the 设置 and back
  buttons are flat.
- **补充中文本地化.** The 头部动作 page (velocity, horizontal, vertical, test prompt and result
  strings) and the 按住 AirPods page title (左耳 / 右耳 instead of the raw "Left"/"Right") are localised.
- **按住 AirPods icons restyled.** The four listening-mode icons on that page now match the icons on
  the 聆听模式 segmented control: black/white tint at 36 dp instead of blue at 42 dp.
- **Snap is proportional.** The slider's snap threshold now scales with its range
  (`snapThreshold * (end - start)`) instead of using an absolute value.

## License notice

LibrePods is licensed under the GNU General Public License v3.0. This fork is a derivative work and
remains under the same license. Original copyright notices in source files are preserved.

If binaries built from this fork are distributed, the corresponding source code must be made available
under GPL-3.0 (section 6), and the modifications above must be stated.
