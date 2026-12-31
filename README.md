# DuskLatch

为每个 Android 应用安排休息时间。可以让短视频在晚上 23:00 到次日 07:00 暂停使用，同时让游戏在 22:30 到次日 06:30 休息。

Set a daily schedule for each Android app. Put videos aside from 23:00 to 07:00 and games from 22:30 to 06:30. Each app has its own countdown.

**[下载 APK · Download v1.2.0](https://github.com/huachuanchuan/DuskLatch/releases/download/v1.2.0/DuskLatch-1.2.0.apk)**　[发布说明 · Release notes](https://github.com/huachuanchuan/DuskLatch/releases/tag/v1.2.0)　[中文指南](docs/guide-zh.md)　[English](#english)

Android 9+ · Kotlin · Jetpack Compose · Apache-2.0

<table>
  <tr>
    <td width="33%"><img src="docs/setup.png" alt="兼容模式权限设置 / Permission setup"></td>
    <td width="33%"><img src="docs/locked.png" alt="按应用显示锁链与倒计时 / Per-app countdowns"></td>
    <td width="33%"><img src="docs/cover.png" alt="拦截页与返回桌面按钮 / Overlay with a Home button"></td>
  </tr>
  <tr>
    <td align="center">权限设置 / Setup</td>
    <td align="center">应用计划 / Schedules</td>
    <td align="center">锁定提示 / Overlay</td>
  </tr>
</table>

## 中文

给每个应用单独开关计划。一个应用可以有多个时段，跨午夜、重叠或首尾相接的时段会连续执行。关闭开关可以保留已设好的时间。应用会拒绝所有计划合起来覆盖全天的设置，留出修改计划的时间。

| 模式 | 怎么工作 | 使用条件 |
| --- | --- | --- |
| 兼容模式，建议先用 | 选中的应用进入前台时，显示锁链、剩余时间和「返回桌面」。时段结束后自动撤下遮挡 | 需要使用情况访问、显示悬浮窗、精准定时。建议开启运行通知。无需 ADB、Root 或电脑 |
| 强制模式，可选 | 由 Android 暂停选中的应用。管理期间无法直接卸载 DuskLatch | 需要设备所有者权限。设备必须符合 Android 的配置条件。Android 11 及以上可尝试本机无线 ADB 配对 |

### 开始使用

1. 下载上方 APK 并安装。使用原发布签名的旧版可直接覆盖升级，保留计划。
2. 点击「开启兼容模式」，按提示授权，再点「启用兼容模式」。
3. 选一个非必要应用，设置一个两分钟后开始、持续一分钟的时段。保持该应用在前台，检查遮挡能否按时出现和消失。
4. 在「设备管理」中可以停止兼容模式并保留计划。请勿限制承担紧急通信、健康监护或身份验证的应用。

**强制模式有设备管理风险。** 只在自己拥有、已备份的测试设备上尝试。已有账号、工作资料、额外用户或厂商策略可能导致授权失败。先验证能够退出管理，再设计划。需要卸载时，等所有时段结束，再从应用内退出设备管理。退出会清空计划。部分设备可能需要恢复出厂设置。DuskLatch 不会代你删除账号或重置手机。详见[强制模式配置与退出指南](docs/guide-zh.md)。

### 未实现与限制

- 兼容模式只遮挡画面。不会自动返回桌面、强行停止其他应用、结束后台进程或清除最近任务。音视频、下载和通知可能继续。
- 兼容模式不能防止卸载、撤销权限或强行停止 DuskLatch。没有集成 Shizuku。
- 不隐藏自身桌面图标，也不修改其他应用的桌面图标。交叉锁链与秒级倒计时仅在 DuskLatch 内和拦截页显示。
- 双开副本、工作资料、分屏、画中画、网页和禁止悬浮窗的页面不保证拦截。系统省电限制可能导致延迟或中断。
- 仅在 Android 15 模拟器上完成设备测试。未验证小米 17 Pro Max 等真机和其他 Android 版本。应用界面目前为简体中文。

计划保存在本机。兼容模式在生效期间读取系统应用切换事件，不保存使用历史或上传应用列表。可选的无线配对使用局域网服务发现，ADB 连接限定在本机。配对后请忘记本次配对记录并关闭无线调试。[测试记录及已知警告](ACCEPTANCE.md)

## English

Each app has an independent switch and one or more daily time windows. Overlapping and adjacent windows run continuously, including across midnight. Turning a schedule off preserves its times. DuskLatch rejects plans that collectively cover the entire day so there is always time to edit them.

### Quick start

1. Install the [signed APK](https://github.com/huachuanchuan/DuskLatch/releases/download/v1.2.0/DuskLatch-1.2.0.apk). Users of earlier builds signed with the same key can update in place. The app UI is in Simplified Chinese.
2. Select **开启兼容模式** (Compatibility mode). Grant Usage Access, Display over other apps, and Alarms & reminders. Notifications are recommended for monitoring service status.
3. Tap **启用兼容模式** (Enable). Give a nonessential app a one-minute window starting two minutes from now. Leave it open and check that the overlay appears and disappears on schedule.
4. Tap **返回桌面** to go home. To stop monitoring without losing schedules, open **设备管理** (Device management) and select **停止兼容模式并保留计划**.

**Compatibility mode** uses a foreground service and an overlay. It requires no computer, root or ADB. Schedules stay on the device. During active windows the service checks app-switch events locally. DuskLatch does not store a usage log or upload your app list.

**Device Owner mode** is optional. It uses Android's system suspension policy and prevents normal uninstallation while enrolled. Only try it on a backed-up spare device you own. Accounts, extra users, work profiles or firmware policies may prevent enrollment. On Android 11+ the optional wireless setup uses local service discovery and connects ADB to loopback only. Forget the pairing and disable wireless debugging afterward.

Test unenrollment before creating any schedules. Wait for all active windows to end, then exit management in the app before uninstalling. Exiting clears schedules. Some devices may require a factory reset. DuskLatch does not reset the device or remove accounts. Keep essential communication, medical and authentication apps available.

### What v1.2.0 does not do

- Compatibility mode does not automatically send an app home, force-stop it, kill its background processes or clear its recent task. Playback, downloads and notifications may continue.
- Users can uninstall DuskLatch or revoke permissions in Compatibility mode. There is no Shizuku integration.
- DuskLatch keeps its launcher icon visible. Chain graphics and countdowns appear inside DuskLatch and on the overlay. Other apps' launcher icons remain unchanged.
- Coverage is not guaranteed for cloned apps, work profiles, split screen, picture-in-picture, web versions or apps that prohibit overlays. Battery management may interrupt monitoring.
- Device tests used an Android 15 emulator. Other Android versions and physical devices, including Xiaomi 17 Pro Max, remain unverified.

## 构建与验证 / Build and verification

Use JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. On Windows use `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew testDebugUnitTest testReleaseUnitTest lintDebug :app:assembleRelease
./gradlew :app:assembleDebug
```

发行构建默认未签名。自编译版本无法覆盖不同签名的已安装版本。请在未受管的测试设备上验证。

Release builds are unsigned by default. The publishing key is private. Test your own builds on an unmanaged device. The [test report in Chinese](ACCEPTANCE.md) records 21 tests per build variant and 11 lint warnings, including certificate-trust warnings in dependencies used for wireless setup.

[SHA-256 校验文件 / Checksums](https://github.com/huachuanchuan/DuskLatch/releases/download/v1.2.0/SHA256SUMS.txt) · [v1.2.0 发布说明 / Release notes](docs/release-v1.2.0.md)

## 许可 / License

DuskLatch 原创代码及文档采用 [Apache-2.0](LICENSE)。第三方组件保留各自许可。参见 [NOTICE](NOTICE)、[依赖说明](app/src/main/assets/NOTICES.txt)和 [Gradle Wrapper 许可](gradle/wrapper/LICENSE)。

The original code and documentation are licensed under [Apache-2.0](LICENSE). Third-party components retain their own licenses. For the corresponding LGPL library sources, download [DuskLatch-1.2.0-source.zip](https://github.com/huachuanchuan/DuskLatch/releases/download/v1.2.0/DuskLatch-1.2.0-source.zip). This release asset includes `third-party/spake2-java-2.2.1` with its pinned C submodule. GitHub's automatic source archives contain only the repository files.

To relink a modified library, build its Android AAR, place it in `app/libs/`, exclude the transitive `spake2-android` module from the LibADB dependency in `app/build.gradle`, and add `implementation files('libs/spake2-android-release.aar')` using the actual AAR filename. Rebuild and sign with your own key. See [LGPL-3.0](app/src/main/assets/LGPL-3.0.txt) and [GPL-3.0](app/src/main/assets/GPL-3.0.txt).
