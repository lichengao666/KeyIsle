# 密屿 KeyIsle

[![中文](docs/zh.svg)](README.md) [![English](docs/en.svg)](README.en.md)

**你的密码，你的孤岛。**

[下载 APK · 1.0.3](https://github.com/lichengao666/KeyIsle/releases/download/v1.0.3/KeyIsle-1.0.3.apk) · [更新日志](https://github.com/lichengao666/KeyIsle/releases/tag/v1.0.3) · Android 13+ · [MITNC-1.0](LICENSE)

密屿是一款离线密码管理器。一台 Android 设备最多可创建 **5 个本地用户**，每个用户都有独立的加密保险库。可以按个人、工作等用途分开保存账号，分别设置解锁方式。无需注册，应用不申请联网权限。

| 选择用户 | 个人保险库 | 智能分类 | 深色模式与安全设置 |
|:---:|:---:|:---:|:---:|
| ![选择用户](docs/screenshots/welcome.png) | ![个人保险库](docs/screenshots/vault.png) | ![智能分类](docs/screenshots/tags.png) | ![深色模式与安全设置](docs/screenshots/settings.png) |

以上为 1.0.3 简体中文界面，使用虚构数据。

**尚未完成独立安全审计。请使用虚构数据试用，暂勿存放真实密码、银行卡 PIN 或恢复码。**

### 1.0.3 新功能

- **在首页选择用户。** 点击「＋ 添加用户」创建保险库，在「管理」里修改用户名、头像颜色或删除用户。删除会永久清除该用户的本地数据，请先备份。
- **每个用户单独设置安全选项。** 在「设置 → 安全与隐私」开启、修改或关闭主密码，分别设置闲置和后台自动锁定时间。开启主密码后，支持的设备还可启用生物识别。
- **简体中文和 English 随时切换。** 点击首页右上角的语言按钮，或进入「设置 → 语言」。语言选择对所有用户生效，已保存的条目内容保持原样。

**免密用户**点击即可进入。应用使用 Android Keystore 保护该设备上的保险库密钥。任何可以操作已解锁手机的人都能打开这个库，锁定后也可再次点击进入。需要身份验证时，请开启主密码。

### 从录入到找回

- **按需填写。** 只填名称和密码即可保存，账号选填。支持备用邮箱、绑定手机、恢复码等自定义字段。「工具」可生成密码，「标签」会按名称自动归类。

- **少打几次字。** 粘贴一条账号信息，修改格式后再识别。也可从表格一次粘贴最多 100 条，核对重复项后再保存。识别在设备上完成。
- **快速找到常用条目。** 手动置顶或按使用频率排序。输入名称、账号、标签、备注或普通自定义字段的片段即可联想搜索。密码及保密字段不参与搜索。
- **查看哪里改了。** 点击卡片直接编辑，展开底部修改记录查看字段变化。历史密码默认遮挡，仍会保存在加密库和备份中。
- **自己决定如何恢复。** 导出带独立密码的本地备份。恢复时先比较差异，默认只新增缺失项。有变化的账号可保留本地、用备份更新或另存一份。全量覆盖需要再次确认。

### 安装与升级

1. 在 Android 13 或更高版本上安装上方 APK。首次使用时点击「＋ 添加用户」，按需设置主密码。
2. **从 1.0.2 升级**，请先导出加密备份，再直接安装官方新版 APK。不要卸载旧版或清除应用数据。选择「默认用户」，用原主密码解锁。旧库保留在原位置，占用 1 个用户名额。
3. **每个用户分别备份。** 进入对应保险库，在「设置 → 备份与恢复」导出带独立备份密码的 `.kis` 文件。换机前请确认备份可用。应用没有云同步和密码找回服务。

本地保险库使用 AES-GCM 加密。启用主密码时，使用 PBKDF2-HMAC-SHA256 从主密码派生加密密钥。普通备注可搜索。复制或粘贴时，请留意系统剪贴板和第三方输入法。反馈问题请用虚构示例，不要上传真实凭据、备份文件或包含隐私的截图。

## 本地构建

JDK 25 · Android SDK 37 · Gradle Wrapper 9.6.0

~~~sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
~~~

Windows 用户请使用 gradlew.bat。发布签名需自行配置。仅在空白测试设备上运行界面测试。

~~~sh
./gradlew -PisleTest connectedDebugAndroidTest
~~~

## Star 变化曲线

[![Star History](https://api.star-history.com/svg?repos=lichengao666/KeyIsle&type=Date)](https://www.star-history.com/#lichengao666/KeyIsle&Date)

## ☕ 支持作者

感谢与你相遇，你的支持让密屿更温暖。❤️

<details>
<summary>微信赞赏 · 点击展开</summary>

<p align="center">
  <img src="docs/wechat-support.png" width="244" alt="密屿作者的微信赞赏码">
</p>

赞赏完全自愿。谢谢你使用密屿！

</details>

## 许可证

密屿的原创代码与文档采用 [MIT + NO CLAUDE License（MITNC-1.0）](LICENSE)。除协议列明的 Anthropic 及相关排除对象外，使用者可依照许可条款使用、修改、分发和销售本项目。分发时请保留版权声明和完整许可文本。由于对特定主体有限制，本项目属于源码可用项目，不符合 [OSI 开源定义](https://opensource.org/osd)第 5 条。第三方组件仍适用各自的许可证。

SPDX: `LicenseRef-MITNC-1.0` · [协议来源](https://github.com/the-shop/mitnc)
