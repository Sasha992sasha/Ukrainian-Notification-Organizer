# Ukrainian Notification Organizer — Initial Public Release

## English

This release adds Ukrainian support to native Pixel Notification Organizer and Notification Summaries. It uses local ML Kit translation for Organizer and native Gemini Nano for Summaries. Verified configuration: Pixel 9 Pro (caiman), Android 17 QPR2, build `CP4A.261205.008.B2`, KernelSU, Zygisk Next, Vector 2.2 with PCC scope patch.

Install the APK, grant root in KernelSU, activate scopes `android` and `com.google.android.as`, then run the in-app setup. This debug APK is for testing and is not a release-signed update package.

## Українською

Цей реліз додає українську мову до нативних Pixel Notification Organizer і Notification Summaries. Для Organizer використовується локальний ML Kit, для Summaries — нативний Gemini Nano. Перевірена конфігурація: Pixel 9 Pro (caiman), Android 17 QPR2, build `CP4A.261205.008.B2`, KernelSU, Zygisk Next, Vector 2.2 із PCC scope patch.

Встановіть APK, надайте root у KernelSU, активуйте scopes `android` і `com.google.android.as`, після чого запустіть налаштування в модулі. Це debug APK для тестування, а не release-підписаний пакет оновлення.

## Version note

The source currently reports `versionName 0.2.1-alpha` and `versionCode 3`. The proposed `v0.1.0` tag would not match the APK metadata and would appear to downgrade the existing version line, so the first GitHub release should use `v0.2.1-alpha` unless the maintainer intentionally changes version metadata without lowering `versionCode`.

