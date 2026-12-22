# KeyIsle

[![中文](docs/zh.svg)](README.md) [![English](docs/en.svg)](README.en.md)

**An offline password manager for Android.**

[Download APK · 1.0.1](https://github.com/lichengao666/KeyIsle/releases/download/v1.0.1/KeyIsle-1.0.1.apk) · [Release notes](https://github.com/lichengao666/KeyIsle/releases/tag/v1.0.1) · Android 13+ · [MITNC-1.0](LICENSE)

| Welcome | Vault | Groups | Dark mode |
|:---:|:---:|:---:|:---:|
| ![Welcome](docs/screenshots/welcome.png) | ![Vault](docs/screenshots/vault.png) | ![Groups](docs/screenshots/tags.png) | ![Dark mode](docs/screenshots/settings.png) |

Screenshots use fictional data.

## Overview

KeyIsle keeps a personal password vault on your Android device. Save a name and password on their own, or keep several accounts for one service with custom fields for email addresses, phone numbers and recovery codes. No registration is required. The app requests no Internet permission. **The app interface is currently in Simplified Chinese.**

**KeyIsle has not undergone an independent security audit. Use sample data only. Keep real passwords, banking PINs and recovery codes out of this build.**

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

## Build locally

JDK 25 · Android SDK 37 · Gradle Wrapper 9.6.0

~~~sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
~~~

On Windows use gradlew.bat. Supply your own release signing key. Only run UI tests on a clean test device.

~~~sh
./gradlew -PisleTest connectedDebugAndroidTest
~~~

## Star history

[![Star History](https://api.star-history.com/svg?repos=lichengao666/KeyIsle&type=Date)](https://www.star-history.com/#lichengao666/KeyIsle&Date)

## License

Original KeyIsle code and documentation are licensed under the [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE). Except for Anthropic and other parties excluded by the license, users may use, modify, distribute and sell the work subject to its terms. Retain the copyright notice and full license when redistributing. The exclusion makes this project source-available under a license that does not meet section 5 of the [Open Source Definition](https://opensource.org/osd). Third-party components retain their own licenses.

SPDX: `LicenseRef-MITNC-1.0` · [License source](https://github.com/the-shop/mitnc)
