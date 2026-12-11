# Ukrainian Notification Organizer

[English version](README.md)

Незалежний сторонній Xposed-модуль для української мови в Google Pixel Notification Organizer і Notification Summaries. Модуль не пов’язаний офіційно з Google.

## Можливості

- Локальний переклад українських сповіщень через ML Kit.
- Нативна категоризація Google.
- Нативні підсумки через Gemini Nano.
- Оригінальні сповіщення, extras і результати класифікації не змінюються.
- Автоматичне налаштування DeviceConfig без ADB після активації.
- Простий односторінковий інтерфейс і консервативна діагностика.

## Як це працює

Organizer: український текст → ML Kit Translation → англійський текст лише в третьому аргументі classifier → нативний classifier Android System Intelligence → нативна категорія.

Summaries: український текст → нативний Gemini Nano → нативний підсумок. Модуль не генерує власні підсумки та не втручається в AICore або результати класифікації.

## Сумісність

Фактично перевірено на Google Pixel 9 Pro (caiman), Android 17 QPR2, build `CP4A.261205.008.B2`, KernelSU, Zygisk Next, Vector 2.2 із PCC scope patch і системною мовою English (United States). Інші пристрої, версії Android і LSPosed/Xposed-конфігурації не перевірені. Нативні Organizer та Summaries мають бути доступні й активовані. PCC scope потрібен для завантаження модуля в `com.google.android.as` та `android`.

## Встановлення

1. Завантажте APK із GitHub Releases.
2. Встановіть APK і надайте root через KernelSU Manager.
3. Активуйте модуль у сумісному Xposed framework зі scope `android` і `com.google.android.as`.
4. Відкрийте модуль і натисніть **Перевірити та налаштувати**.
5. Дочекайтеся перевірки або завантаження ML Kit-моделі та виконайте рекомендований soft restart.
6. Натисніть **Тестувати функції** і перевірте нативні результати.

## DeviceConfig

Namespace: `device_personalization_services`. `uk` додається лише до `SmartNotification__bundle_supported_languages` і `SmartNotification__summaries_supported_languages`; `SmartNotification__supported_languages` залишається незмінним. Використовуються постійні локальні `device_config override`, перевірка protobuf, збереження полів і rollback при помилці; глобальна синхронізація не вимикається.

## Приватність

Переклад виконується локально через ML Kit. Механізм перекладу модуля не надсилає текст на зовнішній сервер; інтернет може знадобитися для початкового завантаження моделі. Оригінальне сповіщення не змінюється, його вміст не записується в постійне сховище або debug-логи, кеш перекладу зберігається лише в RAM. Сторонні бібліотеки та сервіси Google можуть мати власну мережеву активність або телеметрію.

## Видалення та обмеження

Деактивуйте scopes і видаліть APK. Поточна реалізація має rollback лише для невдалого поточного застосування, але не має постійної історії відновлення. Перед видаленням збережіть початкові значення двох змінених прапорців і відновіть лише їх через root `device_config override`, не перезаписуючи OEM або користувацькі overrides. Модуль залежить від внутрішньої реалізації ASI, root, Xposed/PCC scope, нативних функцій Google і Gemini Nano; оновлення можуть спричинити несумісність.

## Збірка

Потрібні JDK 21 для Kotlin toolchain, Android SDK platform 36 і Java source/target 11:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK призначений для тестування і не підписаний release-ключем. Для публічних оновлень використовуйте приватний release keystore поза Git і GitHub Actions secrets; не змінюйте ключ у вже опублікованому потоці оновлень.

## Авторство

Підхід до пошуку й hook classifier базується на дослідженнях [KadirJeager/PixelUnbound](https://github.com/KadirJeager/PixelUnbound), GPL-3.0. Для пошуку dex використовується [LuckyPray/DexKit](https://github.com/LuckyPray/DexKit), Apache-2.0. Xposed API, AndroidX/Compose, Kotlin і Google ML Kit використовуються за ліцензіями upstream; див. [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Модуль незалежний і неофіційний.

