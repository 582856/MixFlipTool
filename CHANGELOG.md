# 更新记录

GitHub 原仓库已不可访问。本记录完整保留本地已有更新日志，并补充本地 Git 历史中可恢复的版本与提交记录；无法保证与原 GitHub Release 说明逐字一致。Codeberg 仅发布最新版本安装包，历史版本保留更新记录。

## 本地保留的发布日志

### 1.3.8

- 修复重启后首次打开“外屏应用解锁”仍需等待应用列表加载的问题，优先显示持久缓存，后台更新应用变化。

### 1.3.7

- 修复律动不显示问题
- 新增外屏壁纸限制去除

### 1.3.6

- 修复外屏息屏反复挂起引发的显示合成错误和内屏掉帧，优化外屏刷新调度。
- 外屏音乐亮屏使用 120Hz、息屏使用 60Hz，动画跟随屏幕刷新。
- 修复倒立时的滑动切歌方向：从左往右上一首，从右往左下一首。
- 更新后需正常重启一次，以加载新的系统框架钩子。
- 已知BUG：未知操作导致内屏卡顿

### 1.3.5

- 增加外屏音乐倒置布局与过渡动画，正放保留原有布局。
- 修复半折叠、完全展开及亮息屏切换时的正反方向误判。
- 适配倒置时的文字方向、歌词顺序、唱针位置、播放按钮与切歌手势，改善下一句歌词显示不全。
- 修复外屏息屏刷新时的唤醒锁死锁，避免由此触发系统框架看门狗重启。
- 更新后需正常重启一次，以加载新的系统框架钩子。
- 已知BUG：未知操作导致内屏卡顿

### 1.3.4

- 增加功能主页与基于 LSPosed/Vector 的外屏音乐显示，关闭工具应用后仍可运行。
- 增加外屏独立亮屏、息屏、双击切换和 15 秒自动息屏，合盖恢复系统外屏。
- 增加音乐封面、歌词、歌曲信息及播放控制，支持分别配置亮屏和息屏时显示的元素。
- 适配网易云音乐、小米音乐和波点音乐，改善封面读取、歌曲信息和显示过渡。
- 修复应用列表加载时误显示“没有应用”，完善二级页面的手势导航栏沉浸。
- 增加 GitHub 正式版本自动检查、手动检查和 miuix 风格居中更新弹窗。
- 已知BUG：未知操作导致内屏卡顿

### 1.1.4-root

- 修复首次等待 Root 授权时，透明窗口与 AppCompat 主题不兼容导致的闪退。

### 1.1.3-root

- 首次运行时支持通过 Root 自动授予 DUMP 权限，保留 ADB 和 Shizuku 授权。
- Root 授权在后台线程执行，避免等待授权弹窗时阻塞界面。
- 此 fork 的 APK 使用不同签名，安装前需卸载原版（会清除原版的缩放设置）。

### 1.1.2

[Github Releases page](https://github.com/parallelcc/MixFlipTool/releases)

### 1.1 & 1.1.1

https://www.coolapk.com/feed/58907782

### 1.0

https://www.coolapk.com/feed/58683936

## Git 历史恢复的版本记录

### 1.3.8

- 2026-10-27：Release 1.3.8: restore cached app list before refreshing after reboot（`47ae321`）

### 1.3.7

- 2026-10-27：Keep version 1.3.7 for replacement release APK（`4e8b628`）
- 2026-10-27：Remove redundant Android system scope recommendation（`9f2f44b`）
- 2026-10-27：Release 1.3.7: fix missing rhythm and unlock wallpaper transforms（`19ff6aa`）

### 1.3.6

- 2026-10-25：Release 1.3.6: stabilize outer display refresh and inverted gestures（`4be944f`）

### 1.3.5

- 2026-10-25：Release 1.3.5: stabilize outer music orientation and fix power deadlock（`b6d8ee5`）

### 1.3.4

- 2026-10-24：Release 1.3.4: add outer-screen music module and GitHub updates（`312afc5`）

### 1.3.3

- 2026-10-22：Use a consistent application context for shared app cache（`322f3d8`）
- 2026-10-22：Cache application list and icons across launches（`0f41b03`）

### 1.3.2

- 2026-10-21：Fix permission screen flashing on app resume; release 1.3.2（`d44d03e`）

### 1.3.1-root

- 2026-10-21：Align system app toggle with single row miuix title bar（`3f9b5dd`）

### 1.3.0-root

- 2026-10-21：Draw app content behind transparent gesture navigation bar（`6b97230`）
- 2026-10-21：Skip completed permission setup and rebuild app settings with miuix（`a19ee1f`）

### 1.2.1-root

- 2026-10-21：Keep permission layout stable while rechecking on resume（`f24ff3d`）

### 1.2.0-root

- 2026-10-21：Add miuix permission onboarding with Root or Shizuku and app list checks（`3494323`）

### 1.1.4-root

- 2026-10-21：Fix translucent activity lifecycle while awaiting Root permission（`8e683bb`）

### 1.1.3-root

- 2026-10-21：Use existing hidden API access for the current Android user（`b97368f`）
- 2026-10-21：Add automatic Root permission support（`08395a0`）

### 1.1.2

- 2024-10-24：Merge pull request #1 from keta1/main（`79e84a7`）
- 2024-10-24：Update README.md（`7fc4310`）
- 2024-10-21：Update README.md（`695f850`）
- 2024-10-21：first commit（`7449938`）

## 本地完整提交记录

- 2026-10-27 · `4e8b628` · Keep version 1.3.7 for replacement release APK
- 2026-10-27 · `47ae321` · Release 1.3.8: restore cached app list before refreshing after reboot
- 2026-10-27 · `9f2f44b` · Remove redundant Android system scope recommendation
- 2026-10-27 · `19ff6aa` · Release 1.3.7: fix missing rhythm and unlock wallpaper transforms
- 2026-10-25 · `4be944f` · Release 1.3.6: stabilize outer display refresh and inverted gestures
- 2026-10-25 · `b6d8ee5` · Release 1.3.5: stabilize outer music orientation and fix power deadlock
- 2026-10-24 · `312afc5` · Release 1.3.4: add outer-screen music module and GitHub updates
- 2026-10-22 · `322f3d8` · Use a consistent application context for shared app cache
- 2026-10-22 · `0f41b03` · Cache application list and icons across launches
- 2026-10-21 · `d44d03e` · Fix permission screen flashing on app resume; release 1.3.2
- 2026-10-21 · `3f9b5dd` · Align system app toggle with single row miuix title bar
- 2026-10-21 · `6b97230` · Draw app content behind transparent gesture navigation bar
- 2026-10-21 · `a19ee1f` · Skip completed permission setup and rebuild app settings with miuix
- 2026-10-21 · `f24ff3d` · Keep permission layout stable while rechecking on resume
- 2026-10-21 · `3494323` · Add miuix permission onboarding with Root or Shizuku and app list checks
- 2026-10-21 · `8e683bb` · Fix translucent activity lifecycle while awaiting Root permission
- 2026-10-21 · `b97368f` · Use existing hidden API access for the current Android user
- 2026-10-21 · `08395a0` · Add automatic Root permission support
- 2024-10-24 · `79e84a7` · Merge pull request #1 from keta1/main

Update README.md

- 2024-10-24 · `7fc4310` · Update README.md
- 2024-10-21 · `695f850` · Update README.md
- 2024-10-21 · `7449938` · first commit
