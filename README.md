# 密屿 KeyIsle

**你的密码，你的孤岛。** · An offline password manager for Android.

[下载 Android 测试版 / Download beta](https://github.com/lichengao666/KeyIsle/releases/tag/v1.0.0-beta.1) · [English](#english) · Android 13+ · Kotlin / Jetpack Compose

[源码可用 · Source available · MITNC-1.0](LICENSE)

## 界面预览 · Screenshots

新版界面预览，使用虚构数据，已发布的 Beta 1 外观略有不同。  
Preview of the upcoming design with sample data. The Beta 1 release looks slightly different.

| 创建保险库 · Welcome | 保险库 · Vault | 智能分类 · Groups | 深色模式 · Dark mode |
|:---:|:---:|:---:|:---:|
| ![创建保险库](docs/screenshots/welcome.png) | ![保险库](docs/screenshots/vault.png) | ![智能分类](docs/screenshots/tags.png) | ![深色设置](docs/screenshots/settings.png) |

## 中文介绍

密屿是一款个人使用的离线密码管理器。你可以只填名称和密码，也可以为同一平台保存多个账号，再按需要添加邮箱、手机号、恢复码或自定义字段。应用无需注册，不申请联网权限，界面为简体中文。

**当前版本为公开测试版，尚未完成独立安全审计。请使用虚构数据试用，暂勿存放真实密码、银行卡 PIN 或恢复码。**

### 从录入到找回

- **少打几次字。** 粘贴一条账号信息，修改格式后再识别。也可从表格一次粘贴最多 100 条，核对重复项后再保存。识别在设备上完成。
- **快速找到常用条目。** 手动置顶或按使用频率排序。输入名称、账号、标签、备注或普通自定义字段的片段即可联想搜索。密码及保密字段不参与搜索。
- **查看哪里改了。** 点击卡片直接编辑，展开底部修改记录查看字段变化。历史密码默认遮挡，仍会保存在加密库和备份中。
- **自己决定如何恢复。** 导出带独立密码的本地备份。恢复时先比较差异，默认只新增缺失项。有变化的账号可保留本地、用备份更新或另存一份。全量覆盖需要再次确认。

### 开始试用

1. 在上方发布页的 Assets 中下载 APK，在 Android 13 或更高版本上安装。
2. 首次打开时创建主密码。可在设置中启用系统生物识别，并分别设置闲置和后台锁定时间。
3. 在「设置 → 备份与恢复」导出加密的 .kis 文件，另行保管备份密码。没有云端同步或密码找回服务。卸载或更换设备前，请确认备份可用。

应用使用 AES-GCM 加密本地保险库，通过 PBKDF2-HMAC-SHA256 派生主密码保护密钥。普通备注可搜索。复制或粘贴时，请留意系统剪贴板和第三方输入法。反馈问题请用虚构示例，不要上传真实凭据、备份文件或包含隐私的截图。

## English

KeyIsle keeps a personal password vault on your Android device. Save a name and password on their own, or keep several accounts for one service with custom fields for email addresses, phone numbers and recovery codes. No registration is required. The app requests no Internet permission. **The app interface is currently in Simplified Chinese.**

**Public beta. KeyIsle has not undergone an independent security audit. Use sample data only. Keep real passwords, banking PINs and recovery codes out of this build.**

### What you can do

- **Import with a preview.** Paste one entry and fix its formatting, or paste up to 100 rows from a spreadsheet. Review duplicates before saving. Parsing runs locally.
- **Find an entry as you type.** Pin favorites or browse by usage frequency. Search names, usernames, tags, notes and ordinary custom fields. Passwords and protected fields are excluded.
- **Review changes.** Tap a card to edit it. Expand the history to see only the fields that changed. Previous passwords are masked by default and retained in the encrypted vault and backups.
- **Restore selectively.** Compare a backup with your vault before importing. By default, only missing items are added. For a changed account, keep the local version, update it or save another copy. Full replacement requires separate confirmation.

### Try it

1. Download the APK from the release assets above and install it on Android 13 or later.
2. Create a master password. Settings offer optional biometric unlock and separate idle and background lock timers.
3. Open 设置 → 备份与恢复 to export an encrypted .kis file. Store the backup password separately. There is no cloud sync or password recovery service. Verify your backup before uninstalling or switching devices.

KeyIsle encrypts the local vault with AES-GCM and derives a key from the master password using PBKDF2-HMAC-SHA256. Ordinary notes are searchable. Be mindful of the system clipboard and third-party keyboards. Use fictional examples in bug reports and never attach credentials or backup files.

## 本地构建 / Build locally

JDK 25 · Android SDK 37 · Gradle Wrapper 9.6.0

~~~sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
~~~

Windows 用户请使用 gradlew.bat。发布签名需自行配置。仅在空白测试设备上运行界面测试。

On Windows use gradlew.bat. Release signing keys are not included. Run the following only on a clean test device. It creates sample data under a separate QA application ID.

~~~sh
./gradlew -PisleTest connectedDebugAndroidTest
~~~

## 许可证 · License

密屿的原创代码与文档采用 [MIT + NO CLAUDE License（MITNC-1.0）](LICENSE)。除协议列明的 Anthropic 及相关排除对象外，使用者可依照许可条款使用、修改、分发和销售本项目。分发时请保留版权声明和完整许可文本。由于对特定主体有限制，本项目属于源码可用项目，不符合 [OSI 开源定义](https://opensource.org/osd)第 5 条。第三方组件仍适用各自的许可证。

Original KeyIsle code and documentation are licensed under the [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE). Except for Anthropic and other parties excluded by the license, users may use, modify, distribute and sell the work subject to its terms. Retain the copyright notice and full license when redistributing. The exclusion makes this project source-available under a license that does not meet section 5 of the [Open Source Definition](https://opensource.org/osd). Third-party components retain their own licenses.

SPDX: `LicenseRef-MITNC-1.0` · [协议来源 / License source](https://github.com/the-shop/mitnc)
