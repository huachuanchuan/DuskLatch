# DuskLatch v1.2.0

**[下载签名 APK / Download the signed APK](https://github.com/huachuanchuan/DuskLatch/releases/download/v1.2.0/DuskLatch-1.2.0.apk)** · [SHA-256](https://github.com/huachuanchuan/DuskLatch/releases/download/v1.2.0/SHA256SUMS.txt) · [使用指南](https://github.com/huachuanchuan/DuskLatch/blob/v1.2.0/docs/guide-zh.md)

## 中文

首个公开版本。为每个 Android 应用设置独立的每日限制时段，支持跨夜、分段、重叠合并和秒级倒计时。

- **兼容模式** 在目标应用上显示锁链、倒计时和「返回桌面」。不需要 ADB 或电脑。安装后授予使用情况访问、悬浮窗和精准定时权限，建议开启运行通知。
- **强制模式** 通过设备所有者权限暂停应用。管理期间不能直接卸载。请先备份并在自己的备用机上测试退出流程，部分设备可能需要恢复出厂设置。
- **升级** 支持 Android 9 及以上。已安装同签名旧版的用户可以直接覆盖升级，保留计划。

### 未实现与限制

兼容模式不会自动退回桌面、强行停止目标应用、清除后台进程或最近任务。音视频和下载可能继续。兼容模式不能防卸载或撤权，未接入 Shizuku。没有隐藏 DuskLatch 图标或修改其他应用的桌面图标。双开、分屏、画中画、工作资料和禁止悬浮窗的页面不保证生效。

仅在 Android 15 模拟器上完成设备测试，未验证小米 17 Pro Max 等真机。Debug 与 Release 各 21 项单元测试通过。Lint 有 11 条警告，包含无线配对依赖的证书信任提示。[详细测试记录](https://github.com/huachuanchuan/DuskLatch/blob/v1.2.0/ACCEPTANCE.md)

## English

The first public release of DuskLatch lets you give each Android app its own daily schedule. Add multiple windows, cross midnight, and see the time remaining for each app. Overlapping intervals run continuously.

- **Compatibility mode** shows a lock overlay, countdown and Home button. Grant Usage Access, Display over other apps and Alarms & reminders. Notifications are recommended. No ADB or computer is required.
- **Device Owner mode** uses system app suspension and prevents normal uninstallation while enrolled. Back up your own spare device and test unenrollment first. A factory reset may be necessary on some devices.
- **Upgrading** requires Android 9 or later. Install over a previous version signed with the same key to keep your schedules. The app UI is in Simplified Chinese.

### Known limitations

Compatibility mode does not automatically return home, force-stop apps, kill background processes or clear recent tasks. Playback and downloads may continue. Users can revoke permissions or uninstall the app. There is no Shizuku integration, launcher icon hiding or modification of other apps' icons. Cloned apps, split screen, picture-in-picture, work profiles and screens that disallow overlays may not be covered.

Device testing used an Android 15 emulator. Physical devices, including Xiaomi 17 Pro Max, remain unverified. Both Debug and Release passed 21 unit tests each. Lint reported 11 warnings, including TLS trust checks in wireless pairing dependencies.

## 文件与许可 / Files and license

- `DuskLatch-1.2.0.apk` — 已签名安装包 / Signed Android installer
- `DuskLatch-1.2.0-source.zip` — 应用及 LGPL 依赖对应源码 / App and corresponding LGPL library sources
- `SHA256SUMS.txt` — 以上两个文件的 SHA-256 / Checksums for both files

APK SHA-256

```text
946b96a3f0a3f11b46465db2a8e1a9a2d66d5dec7545e183ae81487e965cdbd4
```

原创代码与文档采用 [Apache-2.0](https://github.com/huachuanchuan/DuskLatch/blob/v1.2.0/LICENSE)。第三方组件保留各自许可。Original code and documentation are licensed under Apache-2.0. Third-party components retain their own licenses.
