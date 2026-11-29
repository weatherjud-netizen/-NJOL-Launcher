# Сборка и выпуск NJOL 1.0.0

NJOL — неофициальная изменённая версия GPLv3-проектов upstream. Этот документ описывает текущий снимок и не заменяет юридическую проверку конкретной поставки.

## Сборка Debug локально

Нужны JDK 17, Gradle Wrapper 9.4.1, Android SDK Platform `37.0`, Build Tools `36.0.0` и NDK `25.2.9519653`. Минимальная версия Android — API 26. Сборке нужен доступ к Google Maven, Maven Central, Gradle и JitPack.

```bash
./gradlew --no-daemon :ZalithLauncher:testDebugUnitTest
./gradlew --no-daemon :ZalithLauncher:assembleDebug -Darch=arm64
./gradlew --no-daemon :ZalithLauncher:assembleDebug -Darch=all
```

APK появляются в `ZalithLauncher/build/outputs/apk/debug/`. `all` создаёт универсальный вариант. Release Candidate использует versionName **1.0.0**; Debug-суффикс добавляется только сборочной конфигурацией APK.

## GitHub Actions

[`.github/workflows/build.yml`](.github/workflows/build.yml) запускает unit-тесты, собирает arm64 и universal Debug APK, формирует точный ZIP исходников текущего commit/tag и проверяет SHA-256. Для тега вида `debug-v*` workflow автоматически создаёт GitHub **prerelease** с APK, исходниками и контрольными суммами.

Для публикации второй тестовой версии:

```bash
git tag debug-v1-0.R2
git push origin debug-v1-0.R2
```

Такой тег создаёт именно тестовый prerelease, а не production-релиз. Workflow сохраняет `LICENSE`, copyright-заголовки, third-party notices и сведения об upstream в исходном архиве и описании релиза.

## Release Candidate и production-подпись

Debug APK предназначен только для тестирования и подписывается локальным debug-ключом Android Gradle Plugin. Старые upstream/debug keystore не входят в исходный код и не могут использоваться для production.

Production-сборка выполняется только через [`.github/workflows/release.yml`](.github/workflows/release.yml). Она намеренно завершается ошибкой без всех следующих GitHub Secrets: `NJOL_RELEASE_KEYSTORE_B64`, `NJOL_RELEASE_STORE_PASSWORD`, `NJOL_RELEASE_KEY_ALIAS`, `NJOL_RELEASE_KEY_PASSWORD`. Keystore нужно создать один раз под контролем владельца проекта, сохранить резервную копию офлайн, а в GitHub добавить base64-содержимое файла и пароли как Actions Secrets. Сам keystore, пароли и сертификат нельзя коммитить в Git.

Workflow запускается вручную с существующим tag, сначала собирает arm64 и universal Release Candidate, запускает unit-тесты, проверяет package ID `com.napolejavaon.launcher`, versionName `1.0.0`, APK v2-подпись, SHA-256 и исходный ZIP. Поле `publish` нужно оставлять `false` для Release Candidate. Переключать его в `true` можно только после установки на реальный Redmi Note 12 и проверки: первый запуск, вход Microsoft и офлайн-аккаунта, импорт/запуск версии, Forge/Fabric/NeoForge, сохранение мира, skin flow и локальный crash analyzer.

Перед первым production-релизом зафиксируйте SHA-256/SHA-1 отпечаток NJOL-сертификата в release notes и проверьте, что он отличается от upstream/debug сертификатов. После публикации ключ нельзя заменять: смена сертификата ломает обновление уже установленного production-приложения.

Идентификатор Debug-варианта — `com.napolejavaon.launcher.debug`. Данные и локальные аккаунты между Debug и будущим Release автоматически не переносятся; предусмотрите проверенный экспорт/импорт.

## Исходники и лицензии

При публикации APK предоставьте соответствующий исходный комплект, `LICENSE`, notices сторонних компонентов и устойчивую ссылку на исходники. Не включайте в архив приватные ключи, пароли, OAuth-токены и API-ключи. Встроенные JRE/JAR/AAR/SO требуют отдельной проверки полноты соответствующих исходников и условий лицензирования.

Не удаляйте сохранённые copyright notices и сведения о происхождении в [LICENSE_RU.md](LICENSE_RU.md) и [THIRD_PARTY_NOTICES_RU.md](THIRD_PARTY_NOTICES_RU.md). Они нужны для корректного распространения изменённой GPLv3-версии.
