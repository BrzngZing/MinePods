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

### 2026-12-17

- **Ported from beidaoc/librepods v1.0.10 (`21c3ec0`).** The following additions are derived from
  that fork (GPL-3.0) and adapted for MinePods:
  - **Xiaomi Bluetooth stability fix.** Added `xiaomifix/XiaomiFixModule.java` and its
    `xiaomifix/resolve/` helpers (DexKit `org.luckypray:dexkit:2.2.0`, with R8 keep rules), plus
    the `com.xiaomi.bluetooth` scope and `java_init.list` entry. When the Xposed scope is enabled
    it blocks Xiaomi's built-in AirPods fast-connect, scan-result, Activity popup and AirCore
    transport hooks for AirPods/Beats devices, and preserves the helper's self-check logging.
  - **Spatial audio and root head tracking.** Added `SpatialAudioMode`, `RootSpatialAudioController`,
    `SpatializerRootCommand`, `RootHeadTrackerBridge`, `SpatialHeadPoseProcessor` (with JVM unit
    tests) and the `tools/headtracker-uhid` UHID helper. The root module zip now builds and ships
    `system/bin/minepods-headtracker` (with `customize.sh` permissions); helper paths use the
    `minepods` module id. `HeadTracking` feeds the pose processor from its decoded quaternion
    samples without changing the existing diagnostics/orientation decoder, and `AirPodsService`
    streams poses to the helper only while head-tracked spatial audio should run (head-tracked
    mode, local AirPods A2DP playing, AACP connected). A2DP connection/playback broadcasts and
    preference changes update tracking, including the HyperOS UHID recreation workaround.
  - **Settings UI.** Added the three spatial-audio modes (Off/Fixed/Head tracking) with
    availability reasons; non-root or unsupported devices see the section disabled and no root
    command is launched unless the user has selected a root spatial mode.
  - **LSPosed options UI alignment.** Updated the "Act as an Apple device" description and added
    the `Enable PSM 31 accessibility channel` (`vendor_att_socket`) and
    `Allow automatic Smart Routing takeover` (`smart_routing_auto_takeover`) sub-toggles shown
    while Apple identity is enabled. ATT socket creation now requires both preferences, and the
    automatic Smart Routing gate only applies while Apple identity is enabled so non-root
    takeover behaviour is unchanged.
  - **Experimental warnings and Xiaomi contention notice.** The LSPosed section now shows a
    persistent experimental/unverified/bugs notice and asks for confirmation before enabling any
    LSPosed feature. When the device is detected as Xiaomi HyperOS/MIUI with Fusion Device Center
    (MiLink) AirPods support, the warning and confirmation dialog additionally explain 抢控
    (control contention) with Xiaomi's built-in AirPods integration.
- Bumped the version to Beta.1.0.7 (version code `100070101`) as a test build. `versioning.gradle.kts`
  now accepts an optional `versionName` override in `version.properties` while keeping the numeric
  version code derived from `major`/`minor`/`patch`/`stage`/`build`.

### 2026-12-03

- **Adaptive audio slider stability.** Rewrote the slider so the value picked by the user is the
  only source of truth: it is saved as soon as the thumb moves and pushed back to the accessory
  when the screen opens. The restore window, echo-grace timer and retry counters are gone, so a
  transient or reconnect report can no longer initialise the thumb at an end while the saved value
  says otherwise. Device reports are only followed until the user has picked a value for the first
  time.
- **Notification channel for the status card.** The AirPods status notification now uses a new
  high-importance channel. The old channel was created at low importance, which HyperOS filed
  under "More notifications"; channel importance cannot be changed after creation, so the old
  channel is deleted and replaced.
- **Head tracking is off by default.** `head_gestures` now defaults to off for new installs, so
  head tracking is not started unless the user enables it.
- Bumped the version to 1.1.6 build 4 (version code `101060304`).

### 2026-12-02

- **Head gestures and head tracking.** Motion reports are now decoded by locating the
  SensorDataWX protobuf payload instead of reading fixed byte offsets, which fixes the
  flat velocity graph on firmware that sends the 80-byte form (the old offsets were one
  byte off) and keeps working for descriptors and acknowledgement packets. Acceleration is
  published before the neutral pose finishes calibrating, so the graph and gesture detector
  no longer stay at zero for the first ten reports. The service re-sends the start request
  while tracking is active (alternating the normal/alternate packet until data arrives) so
  firmware that stops streaming when the request is not repeated keeps reporting. The delayed
  stop after connecting no longer tears down a stream that the head tracking screen or an
  active gesture test is using. Models that stream head tracking over Apple RemoteHID
  (descriptor `0x00000800`, e.g. AirPods 3) are now supported too: the app sends the
  HostConnect and SetReport (100 Hz) requests, decodes the 58-byte motion input reports, and
  targets the fused motion device announced by the accessory. The head tracking screen also
  distinguishes "no packets" from "packets arrive but are not decodable" and shows the
  descriptor it saw.
- **Head tracking service discovery.** The RTBuddy service ID that streams `devmotion6` is not
  stable: it is 6 on AirPods Max 2 and has been seen as 14 and 16 on other units, and some
  firmware only answers an unknown ID with a short ACK. The app now parses the accessory's
  metadata descriptors (`SensorDataWX` field 5: service + descriptor blob, matched against
  `devmotion6`), sends `request_all_descriptors` when the stream is opened, and starts the
  advertised service at 50 Hz. When no metadata is seen it rotates the known IDs (16/6/14),
  stops rotating once samples arrive, uses a fresh request ID for every start (duplicate
  sequence numbers can be ignored), and stops the service that was actually started. It also
  accepts both the declared frame length and the two-bytes-shorter form the firmware uses when
  `log_type` has bit 4 set, and no longer rejects larger frames.
- **Head tracking diagnostics.** While no sample decodes, the screen keeps a packet-size
  histogram, the advertised service list, the discovered motion service, the ACK services, and
  one full hex dump per distinct frame size (up to 1 KiB), with a "复制诊断信息" action that
  copies them to the clipboard.
- **Gesture detection.** Ported the slow-sample handling (raw values at ~5 Hz during calls)
  and the two-axis confidence comparison (a sideways shake is no longer reported as a nod).
  The test now times out after 10 seconds and always clears the detector, and the screen
  reports whether no data arrived at all.
- **Info dot popup.** Removed the 10 dp drop shadow and replaced it with a hairline border.
- **Adaptive audio slider.** The slider no longer resets to 50% when the AUTO_ANC_STRENGTH
  value is missing or arrives late, ignores the echo of its own command for 1.5 seconds, and
  persists the last user value in the `adaptive_strength` preference. When the earbuds report
  no value at all, the saved value is pushed back to them once the control state has settled.
- **Top title bar.** Removed the flat rectangular haze background and tint. The blur stays
  fully opaque behind the title bar (covering the same area as the old rectangular blur) and
  then fades out over a taller gradient, so there is no hard edge or uniform blurred block.
- **Audio settings list.** Head gestures now appear before the equalizer, and conversation
  awareness shows whether it is currently on or off next to its name, like head gestures.
- **Adaptive audio strength.** The accessory resets `AUTO_ANC_STRENGTH` when the connection is
  re-established, and the slider used to adopt that reset (and store it as its fallback), so it
  jumped to an end after every disconnect. The value picked by the user is now kept in its own
  preference (`adaptive_strength_user`) and pushed back after a reconnect; reports from the
  earbuds are ignored for a short window so neither the reset nor the echo of our own command
  can move the slider. A genuine later change (for example from another device) is still adopted.
- **Plain buttons.** Action buttons no longer use the backdrop glass effect (blur, lens
  refraction, chromatic aberration and the highlight that follows the finger) or the press
  wobble. They are solid rounded buttons with the normal ripple and a short haptic tick.
  Secondary actions use the page surface with normal (black/grey) text instead of the old
  blue-on-blue `secondaryContainer` pair.
- **Plain switch.** The switch next to each setting no longer draws its thumb with the glass
  lens effect (which produced a green bubble with chromatic fringing); it is a normal track
  and white thumb again.
- **Dead style cleanup.** Removed the backdrop layers that only existed for the old glass
  buttons (scaffold top bar, disconnected screen, head tracking screen, confirmation dialog),
  the now unused `DragUtils` helper, and stale imports.
- Bumped the version to 1.1.5 (version code `101050308`).

### 2026-12-01

- **Last known case battery.** The charging case stops reporting its battery once the buds
  are taken out of it, and the AACP packet then reports the case as disconnected, which
  cleared the value from the main screen. The app now remembers the last valid case reading
  per device (`CaseBatteryStore`, persisted in the `settings` preferences), replays it while
  the case has nothing to report, and draws it with a grey ring so it can be told apart from
  a live reading. A 0% reading is only accepted while charging. The notification summary and
  the system Bluetooth battery metadata use the same value.
- Bumped the version to 1.1.3.
- Left and right earbud batteries are now always shown separately; the merged single
  battery ring (used when both buds were within 3% and had the same status) was removed.
  The build number is 2, so the version code is `101030302`.

### 2026-11-30

- Added this `MODIFICATIONS.md`.
- Added a fork notice at the top of `README.md` identifying this repository as an unofficial fork.
- **Changed `applicationId`** from `me.kavishdevar.librepods` to `com.brzngzing.minepods`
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
- Updated the root-module `privapp-permissions` package to `com.brzngzing.minepods`.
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
- **辅助功能 is now 更多功能.** The main-page row and the page title use the new 更多功能 string.
  头部动作 moved out of that page into the device page's 功能 card, below 均衡器 (the 音频 section
  header was renamed 功能). The listening-mode options page title now uses 左耳 / 右耳.
- **Icon buttons are flat and solid.** `StyledIconButton` no longer draws a backdrop, blur, lens or
  press-grow animation; it uses the same solid colour as the listening-mode track
  (`#E3E3E8` light, `#1C1C1E` dark) with rounded corners. The 设置, 返回 and 头部动作 buttons use it,
  and the contact bottom-sheet buttons keep the same style.
- **Hide from recents.** New 设置 → 后台 → 从最近任务中隐藏 toggle (`hide_from_recents`, default off).
  `MainActivity` applies it with `ActivityManager.AppTask.setExcludeFromRecents()` on start and when
  the preference changes, so the app disappears from the recents list while its foreground service
  keeps running.
- **Slider polish:**
  - Dragging now accumulates from the last drag value instead of the last composed value, so the
    thumb and fill no longer lose movement between frames. The drag-stop value rounding that could
    snap the thumb back on release was removed.
  - Sliders with start/end icons position the thumb and snap dots from the icon edge instead of
    adding an extra 24 dp offset; the end icon no longer overwrites the start-icon width.
  - While pressed, a small percentage bubble is shown above the thumb. It is clamped inside the
    slider and hidden on release. Its background matches the listening-mode track (light grey in
    light mode, dark grey in dark mode) with contrasting text, and it now shares the thumb's
    start-icon offset so it sits directly above the thumb on icon sliders such as 提示声音量.
  - New `showSnapDots` flag hides the snap dots without disabling snapping. It is used by the
    自适应音频 slider and by 提示声音量.
- **自适应音频 slider.** The inline slider is now labelled 自适应音频, hides its snap dots, and its
  info dot explains that moving left reduces ambient sound and moving right lets more through. The
  old 自定义自适应音频 strings were removed.
- **Segmented control press feedback.** The selected pill in the listening-mode selector shrinks to
  92% while pressed or dragged, then springs back on release.
- **Full Chinese localisation.** Every remaining user-visible string moved into resources and was
  translated: troubleshooting flow, hearing-aid confirmation, onboarding permissions and privacy
  policy, Quick Settings dialog and tile labels, notifications, head-gesture toasts, widget labels,
  and the quick-settings tile manifest label. The unused `compatibility_check_bypassed` and
  `use_material3e` strings were removed.
- **Consistent settings spacing.** The 设置 page now uses the same 8 dp vertical rhythm as 更多功能.
  Standalone `StyledToggle` cards in that page no longer add their own 12 dp vertical padding
  (`verticalPadding` parameter), so 通知, 小组件, 后台 and the following sections are evenly spaced.
- **Fork contact details.** Removed the Discord entry from 联系方式 and the privacy policy's third-party
  section (all locales). The in-app contact form and privacy policy now use `brzngzing@outlook.com`.
- **MinePods branding.** Renamed the application to MinePods in `app_name` and in every locale's
  resource strings, the Gradle root project and the release artifact names (`MinePods-*`).
  The `applicationId` is now `com.brzngzing.minepods`; the root-module id, name and
  `privapp-permissions-minepods.xml` were updated to match.
- **About app attribution.** Added a project-information card to 关于应用 showing the original
  project, author, fork maintainer, baseline version and links to the original and fork
  repositories. 支持原作者 is now a separate page that explains how to support the author through
  GitHub; the app does not open any donation or payment page.
- **Privacy policy cleanup.** Removed the payments section (Google Play billing and GitHub Sponsors)
  and its now-unused strings.
- **Onboarding rewrite.** Removed the welcome screen, so the first launch opens directly on the
  privacy policy and then the permissions page. Replaced the carousel cards with a plain
  full-height layout: page title, scrollable content and one primary button per page. The
  compatibility notice only appears on unsupported devices.
- **Dead code cleanup.** Deleted the unused `CameraControlScreen`, `ControlCenterButton`,
  `RadareOffsetFinder`, the unused packet-detection helpers and the Linux client.
- **Removed the home-screen widgets.** Deleted `BatteryWidget`, `NoiseControlWidget`, their
  layouts, provider XML, preview image, widget drawables/colours/styles/attrs/dimens, the manifest
  receivers, the widget strings in every locale, the `updateBatteryWidget()` /
  `updateNoiseControlWidget()` service code and the "widget" toggle from the app settings page.
- **Main-screen title follows the earphone name.** The top bar now always shows the connected
  device name instead of `MinePods` when disconnected.
- **Bluetooth name sync.** The displayed name is read from the system Bluetooth alias (falling
  back to the saved name), so renaming the earphones in the system Bluetooth settings updates the
  app title immediately. Changing the name inside the app also writes the system Bluetooth alias
  (`BluetoothDevice.setAlias`) and refreshes the status notification. The service now keeps its
  `device` reference when it connects to an already-paired device at startup, which is required for
  the alias update to work.

## License notice

LibrePods is licensed under the GNU General Public License v3.0. This fork is a derivative work and
remains under the same license. Original copyright notices in source files are preserved.

If binaries built from this fork are distributed, the corresponding source code must be made available
under GPL-3.0 (section 6), and the modifications above must be stated.
