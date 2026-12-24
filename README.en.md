# KeyIsle

[![中文](docs/zh.svg)](README.md) [![English](docs/en.svg)](README.en.md)

**An offline password manager for Android.**

[Download APK · 1.0.5](https://github.com/lichengao666/KeyIsle/releases/download/v1.0.5/KeyIsle-1.0.5.apk) · [Release notes](https://github.com/lichengao666/KeyIsle/releases/tag/v1.0.5) · Android 13+ · [MITNC-1.0](LICENSE)

KeyIsle keeps up to **five separate local vaults** on one Android device. Give each user a name and avatar color, then choose a master password or one-tap access. All parsing and storage stay on the device. No registration or Internet permission is required.

| Choose a user | Personal vault | Expanded group | Security in dark mode |
|:---:|:---:|:---:|:---:|
| ![Choose a user](docs/screenshots/en-welcome.png) | ![Personal vault](docs/screenshots/en-vault.png) | ![Expanded group](docs/screenshots/en-tags.png) | ![Security in dark mode](docs/screenshots/en-settings.png) |

Version 1.0.5 · English interface · Fictional data only.

**KeyIsle has not undergone an independent security audit. Use sample data only. Keep real passwords, banking PINs and recovery codes out of this build.**

### New in 1.0.5

- **Keep your place.** Opening an entry, revealing a password or copying credentials still counts toward usage. Pull down to refresh or return to the vault to update the order.
- **Group entries by name.** Tap a group to expand or collapse it. Favorite, copy, reveal passwords and edit individual entries independently. Search shows matching entries automatically.
- **Resume browsing.** Returning from an existing entry preserves your search and filters.

### Vault features

- **Compact vault cards.** Tap a card to edit it, or copy the login or password directly from its row. Navigation stays visible as you scroll.
- **Smart groups beside Favorites.** Swipe sideways to browse groups by entry count. Tap a group twice to select it and then clear the filter. Numeric names no longer create groups. Manage existing platforms and categories as multi-select tags in Tools → Custom tags.
- **Sort priorities.** Pinned entries come first. New entries get priority until first use or 24 hours, whichever comes first. Opening an entry, revealing its password or copying a login or password updates usage counts. Pull down to reload the active local vault.
- **Improved editing.** Smart paste accepts Chinese input. Custom field names and values wrap across lines. Tap Done to collapse the controls, then save the entry.

### Users and security

- **Choose a user on launch.** Select **＋ Add user** to create a vault. Use **Manage** to rename a user, change the avatar color or permanently delete that user's local data. Back up first.
- **Set security per user.** Open **Settings → Security & privacy** to enable, change or disable the master password and configure idle and background lock timers. Biometric unlock is available for password-protected vaults on supported devices.
- **Choose the interface language.** Use the language button on the welcome screen or **Settings → Language**. Simplified Chinese and English are available. The choice applies to all users and leaves saved entries unchanged.

**One-tap access** uses Android Keystore to protect the vault key on this device. Anyone who can use the unlocked phone can open that vault. Locking it returns to user selection. Set a master password to require authentication.

### What you can do

- **Save a name and password alone.** Login is optional. Add phone numbers, email addresses and recovery codes as needed. Generate passwords in Tools and browse smart groups in the vault.

- **Import with a preview.** Paste one entry and fix its formatting, or paste up to 100 rows from a spreadsheet. Review duplicates before saving. Parsing runs locally.
- **Find an entry as you type.** Pin favorites or browse by usage frequency. Search names, usernames, tags, notes and ordinary custom fields. Passwords and protected fields are excluded.
- **Review changes.** Tap a card to edit it. Expand the history to see only the fields that changed. Previous passwords are masked by default and retained in the encrypted vault and backups.
- **Restore selectively.** Compare a backup with your vault before importing. By default, only missing items are added. For a changed account, keep the local version, update it or save another copy. Full replacement requires separate confirmation.

### Install or update

1. Download the APK above for Android 13 or later. On first launch, tap **English** and choose **＋ Add user**.
2. **Upgrading?** Export an encrypted backup first. Install the official APK over the existing app without uninstalling or clearing its data. Keep using your existing profiles from 1.0.3. For older versions, select **Default user** and use your original master password.
3. **Back up each user separately.** Open **Settings → Backup & restore** in each vault and export a `.kis` file with a separate backup password. Verify the backups before changing devices. There is no cloud sync or password recovery service.

Local vaults use AES-GCM. Password-protected vaults derive the wrapping key with PBKDF2-HMAC-SHA256. Ordinary notes are searchable. Be mindful of the system clipboard and third-party keyboards. Use fictional examples in bug reports and never attach credentials or backup files.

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

## ☕ Support the developer

I’m glad you found KeyIsle. Your support makes this little island warmer. ❤️

<details>
<summary>Show WeChat appreciation code</summary>

<p align="center">
  <img src="docs/wechat-support.png" width="244" alt="WeChat appreciation code for the developer of KeyIsle">
</p>

Tips are entirely optional. Thanks for using KeyIsle!

</details>

## License

Original KeyIsle code and documentation are licensed under the [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE). Except for Anthropic and other parties excluded by the license, users may use, modify, distribute and sell the work subject to its terms. Retain the copyright notice and full license when redistributing. The exclusion makes this project source-available under a license that does not meet section 5 of the [Open Source Definition](https://opensource.org/osd). Third-party components retain their own licenses.

SPDX: `LicenseRef-MITNC-1.0` · [License source](https://github.com/the-shop/mitnc)
