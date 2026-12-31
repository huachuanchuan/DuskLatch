# DuskLatch 1.2.0

Android 9 及以上版本的自律应用，包名 `app.dusklatch`。每个应用可单独设置每天的多个时段。未取得设备所有者的手机优先使用兼容模式，已受 DuskLatch 管理的手机继续使用强制模式。

**从 1.0.0 或 1.1.0 升级**时，直接点开同签名的 `DuskLatch-1.2.0.apk`，选择更新。无需先卸载或清除数据。安装器替换旧版应用并保留计划。若曾用无线调试配对，请在系统无线调试中忘记本次新增的 DuskLatch 记录并关闭无线调试。更新不会删除系统记录或手机「下载」目录中的旧 APK。

## 小米 17 Pro Max 快速设置

可以保留微信双开及现有账号。无需电脑、ADB、Root、无障碍或重置手机。不要为开通兼容模式删除微信副本，关闭双开可能造成副本数据丢失。[小米双开说明](https://www.mi.com/global/support/article/KA-12531/)

1. 点首页「开启兼容模式」。在下表各项右侧点「去设置」，选择 DuskLatch 并允许，返回后检查是否显示「已开启」。澎湃 OS 不同版本的设置名称可能稍有不同，找不到时可在设置中搜索对应名称。

| 项目 | 用途 |
| --- | --- |
| 使用情况访问 | 识别当前应用。设置中也可能称为「使用情况访问权限」或「查看使用情况」 |
| 显示悬浮窗 | 在命中的目标应用上显示锁链和倒计时。部分系统称为「显示在其他应用上层」 |
| 精准定时 | 在「闹钟和提醒」中允许按计划唤醒 |
| 运行通知 | 建议允许，便于查看前台服务是否工作。非必要授权 |

2. 前三项齐全后点「启用兼容模式」。点目标应用右侧开关，先设置一个从两分钟后开始、持续一分钟的时段，保存并让目标应用处于前台。检查锁链页能否出现及到期消失，再设置正式时段。
3. 若在后台没有生效，回到 DuskLatch 检查服务状态。长按桌面图标打开「应用信息」，检查悬浮窗、允许后台自启动，并按需将该应用的省电策略设为「无限制」。这可能增加耗电。系统强行停止应用后，请重新打开 DuskLatch。[小米后台限制说明](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1628)
4. 要停用，点「设备管理 → 停止兼容模式并保留计划」。可在系统设置撤权或卸载。系统中属于其他管理者的设备请勿更改管理设置。

**实际效果**　兼容模式在限制时段内运行带通知的前台服务。仅在本机读取应用切换事件，首次查询最多回看 24 小时，以识别到点前已经打开的应用。不保存使用历史，不读取聊天内容，不上传数据。亮屏解锁时约每 450 毫秒检查一次，打开应用后可能短暂显示其内容，视频、音频和通知仍可能继续。切换应用或点「返回桌面」会撤下遮挡。图标上的交叉锁链和各自的秒级倒计时显示在 DuskLatch 应用列表和拦截页，不会改写其他应用在小米桌面上的图标。

兼容模式不提供系统级防卸载。隐藏入口无法阻止通过系统设置卸载，因此 DuskLatch 的桌面入口保留。系统限制悬浮窗、停止后台服务、撤权、应用分身、工作资料、网页、分屏或画中画均可能影响拦截。本版在 Android 15 模拟器中测试，未在小米真机验证。

## 可选的强制模式

仅在兼容模式未启用时，可从兼容模式页面底部点「配置强制模式」。此模式由 Android 设备所有者暂停应用。Android 11 及以上支持本机无线 ADB，Android 9 和 10 保留电脑配置。已启用兼容模式的手机可以跳过下方的设备管理授权说明。

### 强制模式的退出条件

**建议先用备用机验证能正常退出，勿在唯一的日用机上直接尝试。** 设备所有者拥有整台设备的管理权限。即使处于空闲时间，也要先在 DuskLatch 中退出设备管理，再通过系统卸载。Android 从 API 26 起已弃用无损解除接口，官方将其限定为测试用途。某些手机配置或解除管理可能需要恢复出厂设置，可能丢失本机数据。DuskLatch 不会自动执行恢复出厂设置。

请只在本人拥有和管理的设备上使用，先备份重要数据。不要在公司、学校已管理的设备上操作。若没有可靠备份、仍需使用现有账号或不能接受重置风险，请先停在未授权状态。

### 在手机上授权强制模式

1. 在手机上点开 APK 安装，打开 DuskLatch 的「设备管理」，阅读风险提示后点「手机直接授权」。若已经显示「已授权设备所有者」，直接检查精准定时即可。
2. 连接可信 Wi-Fi，先在系统设置中启用开发者选项。通常在「关于手机」中连续点 7 次「版本号」，具体位置因品牌而异。[Android 开发者选项说明](https://developer.android.com/studio/debug/dev-options)。回到配对页，点右上角「开发者选项」，找到并打开「无线调试」。仅在本人信任的网络上允许调试。记下无线调试主页「IP 地址和端口」中冒号后的**连接端口**。
3. 在最近任务中把 DuskLatch 与系统设置分屏。进入「无线调试」并点「使用配对码配对设备」。让弹窗保持可见，切走后配对码可能失效。
4. 两个端口会尝试自动填写。若留空或不符，请手动填写。**配对端口**取自配对弹窗，**连接端口**取自第 2 步。只填冒号后的数字。换码后核对端口，可点「恢复自动填写」。
5. 在 DuskLatch 输入系统生成的 6 位配对码。确认是本人的设备并接受设备所有者权限后，点「确认配对并授权」。以应用显示「已授权设备所有者」为准。仅完成调试配对并不会自动获得管理权限。
6. 无论授权是否成功，都请在「无线调试」中忘记本次新增的配对记录并关闭无线调试。DuskLatch 自动断开会话，系统配对记录由机主处理。日常锁定不需要继续打开调试。
7. 在「设备管理」检查「精准定时」。如有提示，点「前往授权」允许「闹钟和提醒」。**初次配置请先在没有计划时验证一次退出**，确认设备支持退出后再重新配对、制定计划。

### 常见问题

- 端口可能短暂显示上一次的数值，请以当前的系统页面为准。配对失败时关掉旧弹窗，重新获取配对码和配对端口。配对后连接失败时重新核对无线调试主页的连接端口。操作超时后不会在后台重试，先回设备管理页核对实际状态。
- 手机不支持分屏、没有无线调试、厂商禁止本机连接时，可尝试下面的电脑方式。若系统因已有账号、工作资料、其他管理者或多用户而拒绝，改用符合条件的备用机。电脑方式也受设备资格限制。DuskLatch 不会删除账号、清除设备或强制解除既有管理。
- 本版增加 Android 网络权限，用于系统局域网服务发现与本机无线 ADB。发现结果只采纳本机地址，两个连接都固定使用 `127.0.0.1`。仅可提交下方列出的固定授权命令，不提供其他主机、命令输入或远程控制入口。配对码和临时密钥不写入本地文件，不上传计划和应用列表。无账号登录、广告、无障碍服务或录屏。
- 第三方库有证书信任检查警告，详见源码包的 `ACCEPTANCE.md`。请在可信网络上操作，核对两个端口，勿把配对码发给他人。

### 用电脑授权强制模式

1. 在电脑下载并解压 [Google Android Platform Tools](https://developer.android.com/tools/releases/platform-tools)。用 USB 连接一台测试手机，开启开发者选项中的 USB 调试，仅在信任的电脑上接受连接。
2. 将 APK 放进解压后的 platform-tools 文件夹。在此文件夹打开 PowerShell，运行以下命令。确认列表只有目标设备且状态为 `device`，再安装。已在手机上点开 APK 安装时，可省略安装命令。

```powershell
.\adb.exe devices
.\adb.exe install -r .\DuskLatch-1.2.0.apk
```

3. 先打开 DuskLatch 阅读「设备管理」。Google 的开发配置方式要求设备没有已登录的账号。请使用符合条件且没有其他设备所有者、工作资料或额外用户的测试机。确认接受管理风险后运行以下命令。

```powershell
.\adb.exe shell dpm set-device-owner app.dusklatch/.AdminReceiver
```

4. 出现 `Success: Device owner set` 后，回到桌面再打开 DuskLatch。若看到精准定时提示，点「设备管理 - 前往授权」，允许「闹钟和提醒」。配置完成后可关闭 USB 调试。若设置失败，按原始报错核对设备资格。请勿为完成安装直接删除账号或抹除设备。
5. **建议首次先退出一次**。没有启用计划时，在「设备管理」点「退出设备管理」，确认可以解除管理。测试成功后需要重新执行第3步才能再次使用。没有退出选项时先检查是否还有处于锁定时段内的应用。

## 制定计划

- 点击应用名称或第一次打开开关，点时间输入24小时制的小时和分钟。点「添加时段」继续增加，点「删除」移除对应时段。保存后自动启用。关闭开关会保留时段。
- 例如给视频应用设置23:00至次日07:00、12:00至13:00，再给游戏设置22:30至次日06:30。06:30后游戏可用，视频仍须等到07:00。建议先安排不会立即生效的计划。
- 每个区间包含开始时刻，不含结束时刻。相邻或重叠的时段连续执行。两端相同的时段和所有计划合起来覆盖全天的设置会被拒绝。请留出充足的共同空闲时间。
- 任意一项生效时，计划暂时不可修改。强制模式同时限制退出管理。若保存会立即锁定，需再次点「确认锁定」。首页倒计时指向下一次解锁，各行分别显示恢复时间。
- 仅列出当前用户下有桌面入口的第三方应用，排除系统预装应用、DuskLatch、当前桌面、默认电话、短信和已启用的输入法。请勿选择承担医疗、紧急通信、身份验证等必要功能的应用。

## 强制模式的到期与卸载

锁定结束后由系统定时唤醒并恢复应用。所有时段结束后打开「设备管理 - 退出设备管理 - 确认退出」。成功后计划会被清除，点「前往应用信息卸载」。如果设备拒绝解除，应用会保留管理状态并提示失败，请依据厂商的设备管理说明处理。

若到期仍未恢复，先打开 DuskLatch 触发复核，检查「闹钟和提醒」授权和系统时间。失败项会显示提示并安排重试。锁定期间改变时钟或时区，同一次开机内会继续按实际经过时间执行本轮计划。重启后按当时的本地时间重新计算。

## 强制模式的限制

设备所有者防止常规卸载。无法保证所有厂商固件、系统休眠、时钟更改并重启、特权操作、卸载重装目标应用、应用分身、其他用户、网页或恢复出厂设置下的效果。失去精准定时授权、系统省电限制或很短的连续时段可能导致执行延迟。设备拒绝暂停时应以失败提示为准。本版本只在 Android 15 模拟器上做过设备测试。

## 从源码构建

使用 JDK 17、Android SDK Platform 35、Build Tools 35.0.0。Android Studio 打开项目根目录，或在 Windows PowerShell 执行以下命令。建议使用较短的纯英文路径，避免部分 Windows 构建工具的路径编码问题。

```powershell
.\gradlew.bat testDebugUnitTest testReleaseUnitTest lintDebug :app:assembleRelease
.\gradlew.bat :app:assembleDebug
```

编译产物在 `app/build/outputs/apk/`。发行构建默认未签名，调试版会自动使用本机调试证书。交付 APK 使用独立本地发布证书，源码包不包含私钥。升级已受管的应用必须使用相同的发布签名。不要在已启用管理时用不同证书的构建覆盖。

## 依赖与依据

- 兼容模式复用现有 Kotlin 时段模型及 Android 系统 API，未增加第三方运行库。核对 [Google AppUsageStatistics 示例](https://github.com/googlesamples/android-AppUsageStatistics) 中的使用统计授权方式及 [LockIn](https://github.com/asperavl/LockIn) 的事件查询逻辑。前者是旧的统计展示示例，后者基于 Flutter，测试目录未覆盖 Android 拦截流程。未复制两者源码。使用 [UsageEvents](https://developer.android.com/reference/android/app/usage/UsageEvents.Event)、[系统悬浮窗](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_APPLICATION_OVERLAY) 和 [specialUse 前台服务](https://developer.android.com/develop/background-work/services/fgs/service-types#special-use)。

- 手机配对使用 [LibADB Android 3.1.1](https://github.com/MuntashirAkon/libadb-android/tree/3.1.1) 及其 [SPAKE2 Android 2.2.1](https://github.com/MuntashirAkon/spake2-java/tree/2.2.1) 依赖、[Conscrypt Android 2.5.3](https://github.com/google/conscrypt/tree/2.5.3) 与 [Bouncy Castle 1.81](https://github.com/bcgit/bc-java/tree/r1rv81)。参考 Android [无线调试](https://developer.android.com/tools/adb#connect-to-a-device-over-wi-fi)、[服务发现](https://developer.android.com/develop/connectivity/wifi/use-nsd)和[绑定服务](https://developer.android.com/develop/background-work/services/bound-services)文档，以及 [LADB](https://github.com/tytydraco/LADB) 的分屏操作方式。未复制 LADB 的命令终端。
- 源码包的 `third-party` 目录含 LGPLv3 库 spake2-java 及 spake2-c 对应版本源码。允许替换、重新链接这些库和为调试修改而逆向分析。可从库的 android 模块生成 AAR，在 app/build.gradle 的 LibADB 依赖中排除传递模块 `spake2-android` 并用 `implementation files('libs/spake2-android-release.aar')` 引入替代文件。用自己的签名在未受管理的测试设备上安装。版权与许可证见 `app/src/main/assets`。

- 使用 Android Gradle Plugin 8.9.2、Gradle 8.11.1、Kotlin 2.1.20、Activity Compose 1.10.1、Compose BOM 2025.04.01、Material 3 1.3.2。使用 Material 3 的 TimeInput、Switch 和 AlertDialog。JUnit 4.13.2 仅用于测试。
- 参考 [Google Test DPC](https://github.com/googlesamples/android-testdpc/blob/master/src/main/java/com/afwsamples/testdpc/DevicePolicyManagerGatewayImpl.java) 的系统接口用法、[AndroidX TimePicker 源码](https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/TimePicker.kt)和[控件测试](https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/androidDeviceTest/kotlin/androidx/compose/material3/TimePickerTest.kt)。通过正式依赖调用控件，未复制示例项目源码。许可文件位于 app/src/main/assets 和 gradle/wrapper。
- Android 官方说明涵盖[设备所有者测试配置](https://developer.android.com/work/dpc/dedicated-devices/cookbook#development-setup)、[暂停应用](https://developer.android.com/reference/android/app/admin/DevicePolicyManager#setPackagesSuspended(android.content.ComponentName,%20java.lang.String[],%20boolean))、[解除管理限制](https://developer.android.com/reference/android/app/admin/DevicePolicyManager#clearDeviceOwnerApp(java.lang.String))和[精准定时权限](https://developer.android.com/develop/background-work/services/alarms)。
