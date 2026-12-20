# Светяшке

Коллекция анимированных эффектов для Glyph Matrix на **Nothing Phone (3)**.

Иногда вместо таймера на задней панели хочется видеть чёрную дыру.

**[Скачать APK · 0.2.0](https://github.com/Fiudeus/Svetyashke/releases/download/v0.2.0/Svetyashke-0.2.0.apk)** · [Все версии](https://github.com/Fiudeus/Svetyashke/releases)

![Демонстрация всех 12 эффектов](docs/effects.gif)

## Возможности

- 12 процедурно генерируемых анимаций
- Предварительный просмотр эффектов
- Регулировка яркости в реальном времени
- Переключение эффектов без остановки воспроизведения
- Автоматическое сохранение настроек

## Эффекты

| Эффект | Описание |
| --- | --- |
| Чёрная дыра | Аккреционный диск с имитацией гравитационного линзирования. |
| Магический круг | Вращающаяся печать с независимыми кольцами и световыми импульсами. |
| Пламя | Динамическая симуляция огня с восходящими искрами. |
| Звездопад | Метеорный поток с затухающими следами и частицами. |
| Пульсар | Вращающаяся нейтронная звезда с двумя полярными лучами. |
| Око | Анимированный глаз с движением зрачка и морганием. |
| Сверхновая | Гравитационный коллапс звезды с последующей вспышкой и расширением ударной волны. |
| Тессеракт | Проекция четырёхмерного гиперкуба с вращением в двух плоскостях. |
| Высшая печать | Многослойная магическая печать с периодической синхронизацией колец. |
| Фрактальный портал | Спиральная воронка с повторяющимися геометрическими структурами. |
| Разлом | Пространственная трещина с ветвящимися электрическими разрядами. |
| ДНК | Вращающаяся двойная спираль с имитацией глубины. |

## Принцип работы

Все анимации генерируются в реальном времени на сетке 25×25 с учётом геометрии круглой матрицы из 489 светодиодов.

Предварительный просмотр и физическая матрица используют единый движок рендеринга. Целевая частота обновления составляет 25 кадров в секунду.

Во время воспроизведения экран смартфона остаётся включённым. При сворачивании приложения или блокировке устройства воспроизведение прекращается.

## Совместимость

- Nothing Phone (3)
- Nothing OS с системной сборкой от 01.08.2025 или новее
- Включённая Glyph Matrix

Для взаимодействия с матрицей используется [Glyph Matrix SDK 2.0](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/tree/999b1143a6bff0dd79db11d21b92c15c56a346b1).

Приложение работает независимо от Glyph Toys. Открытие системной карусели Glyph Toys может временно прервать воспроизведение.

## Архитектура

Приложение написано на Java с использованием Android SDK и XML-разметки.

| Компонент | Назначение |
| --- | --- |
| [MatrixEngine](app/src/main/java/com/fiudeus/svetyashke/MatrixEngine.java) | Генерация кадров и управление анимациями |
| [LedCanvas](app/src/main/java/com/fiudeus/svetyashke/LedCanvas.java) | Растеризация графических примитивов и управление яркостью |
| [SkyEffects](app/src/main/java/com/fiudeus/svetyashke/SkyEffects.java) | Астрономические эффекты |
| [ArcaneEffects](app/src/main/java/com/fiudeus/svetyashke/ArcaneEffects.java) | Магические эффекты |
| [GeometryEffects](app/src/main/java/com/fiudeus/svetyashke/GeometryEffects.java) | Геометрические эффекты |
| [OrganicEffects](app/src/main/java/com/fiudeus/svetyashke/OrganicEffects.java) | Органические эффекты |
| [GlyphMatrixView](app/src/main/java/com/fiudeus/svetyashke/GlyphMatrixView.java) | Визуализация матрицы в интерфейсе |
| [GlyphSession](app/src/main/java/com/fiudeus/svetyashke/GlyphSession.java) | Управление подключением к Glyph Matrix SDK |

## Сборка

### Требования

- JDK 17 или 21
- Android SDK Platform 36
- Android Build Tools 35.0.0

Путь к Android SDK задаётся через Android Studio или переменную окружения `ANDROID_HOME`.

### Debug APK

```sh
./gradlew :app:assembleDebug
```

Результат сборки — `app/build/outputs/apk/debug/app-debug.apk`.

### Тестирование

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
```

На Windows используется `gradlew.bat`.

## Лицензии

Исходный код «Светяшке» распространяется под [лицензией MIT](LICENSE).

[Glyph Matrix SDK](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit) распространяется на условиях [лицензии Nothing](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/blob/999b1143a6bff0dd79db11d21b92c15c56a346b1/LICENSE.md).

---

Завайбкожено [@Fiudeus](https://github.com/Fiudeus) вместе с Codex.
