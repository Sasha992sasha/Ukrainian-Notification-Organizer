# Ukrainian Notification Organizer

[Українська версія](README.uk.md)

An independent third-party Xposed module that adds Ukrainian language support to Google Pixel Notification Organizer and Notification Summaries. It is not affiliated with Google.

## Features

- Local Ukrainian-to-English translation with on-device ML Kit.
- Native Google notification classification.
- Native Notification Summaries through Gemini Nano.
- Original notification text, extras, and classification result are preserved.
- Automatic, narrow DeviceConfig setup without ADB after activation.
- One-page Ukrainian UI and conservative functional diagnostics.

## How it works

Organizer: Ukrainian text → ML Kit Translation → English text supplied only as the classifier's third argument → native Android System Intelligence classifier → native category.

Summaries: Ukrainian text → native Gemini Nano → native summary. This module does not generate summaries, modify AICore, or replace classifier results.

## Compatibility

Verified on Google Pixel 9 Pro (caiman), Android 17 QPR2, build `CP4A.261205.008.B2`, KernelSU, Zygisk Next, Vector 2.2 with PCC scope patch, and English (United States) system language. Other devices, Android versions, and LSPosed/Xposed configurations are unverified. Native Organizer and Summaries must be available and enabled. PCC scope support is required because the module loads in `com.google.android.as` and `android`; the latter is used only for the narrow association hook.

## Installation

1. Download an APK from GitHub Releases.
2. Install it and grant root manually in KernelSU Manager.
3. Activate it in a compatible Xposed framework with scopes `android` and `com.google.android.as`.
4. Open the module and tap **Перевірити та налаштувати**.
5. Wait for the ML Kit model check/download, then perform a recommended soft restart.
6. Use **Тестувати функції** and verify native results.

## DeviceConfig

Namespace: `device_personalization_services`. The module adds `uk` only to `SmartNotification__bundle_supported_languages` and `SmartNotification__summaries_supported_languages`; `SmartNotification__supported_languages` remains unchanged. It uses persistent local `device_config override` values, validates protobuf structure, preserves fields, backs up values in memory for rollback, and does not disable global synchronization.

## Privacy

Translation is local with ML Kit. This translation path does not send notification text to an external server; network access may be required for the initial model download. Notifications are not modified, real notification content is not written to persistent storage or debug logs, and the translation cache is RAM-only. Third-party libraries and Google services may have their own network or telemetry behavior.

## Removal and limitations

Disable the scopes and uninstall the APK. The implementation rolls back a failed current override operation but has no persistent in-app restore history. Before removal, record and restore only the original values of the two module-managed flags via root `device_config override`, taking care not to overwrite existing OEM or user overrides. The module depends on undocumented ASI internals, root, compatible Xposed/PCC scope, native Google features, and Gemini Nano; updates may break compatibility.

## Build

Requirements: JDK 21 for the Kotlin toolchain, Android SDK platform 36, and Java source/target 11. Run:

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is for testing and is not signed with a release key. For public updates, use a private release keystore stored outside Git and GitHub Actions secrets; never replace the signing key for an existing update stream.

## Credits and licensing

Classifier discovery and hooking are based on research and implementation patterns from [KadirJeager/PixelUnbound](https://github.com/KadirJeager/PixelUnbound), GPL-3.0. Runtime dex lookup uses [LuckyPray/DexKit](https://github.com/LuckyPray/DexKit), Apache-2.0. Xposed API, AndroidX/Compose, Kotlin, and Google ML Kit retain their upstream licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). This project is independent and unofficial.

