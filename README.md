# Ears & Tail

**Minecraft Java 26.3 · Fabric · 0.4.2-alpha**

[Скачать мод / Download JAR](https://github.com/dapot22/Ears-Tail/raw/refs/heads/main/dist/ears-and-tail-0.4.2-alpha.jar) · [English](#english) · [Русский](#русский)

## Русский

Добавь персонажу объёмные уши и хвост, сохранив свой скин. Выбирай один из пяти комплектов — Дапот, Иней, рыжий лис, амурский тигр или белый кролик. Уши двигаются независимо, а длинные хвосты реагируют на повороты, прыжки и препятствия. В меню можно повернуть персонажа мышью, настроить цвет меха и включить тёмную тему.

### Установка

1. Установи Java 25, [Fabric Loader](https://fabricmc.net/use/installer/) 0.19.5 или новее и [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=26.3) 0.165.0+26.3.
2. Положи JAR мода и Fabric API в папку `mods` своего профиля. Удали предыдущий JAR Fox Character или Ears & Tail из этого профиля. На сервер ничего устанавливать не нужно.
3. Открой мир и нажми **K**. При первом запуске уши и хвост выключены. Включи их отдельно или нажми на название комплекта. Нажми **F5**, чтобы посмотреть на персонажа со стороны.

**Сеть и приватность.** Автообмен включён по умолчанию. Когда рядом появляются игроки, мод подключается к публичному тестовому сервису [Eclipse Mosquitto](https://test.mosquitto.org/) через TLS. Сервис видит IP, а сообщения с параметрами внешности и эмоциями доступны другим подписчикам и могут быть подменены. Идентификаторы тем вычисляются из UUID и даты. Доступность не гарантирована. Отключение через **K → Сеть → Автообмен**. [Подробности и настройки](docs/ru.md).

Версия в разработке. В тесных местах хвост может пересекать блоки. Совместимость с Ears настраивается отдельно. Интерфейс мода преимущественно на русском.

## English

Add animated ears and a tail without replacing your Minecraft skin. Choose Dapot, Frost, Red Fox, Amur Tiger or White Rabbit. Each ear moves independently. Long tails react to turns, jumps and nearby blocks. Drag the preview to rotate your character, choose a fur colour and switch between light and dark themes.

### Installation

1. Install Java 25, [Fabric Loader](https://fabricmc.net/use/installer/) 0.19.5 or later and [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=26.3) 0.165.0+26.3.
2. Place the mod JAR and Fabric API in your profile’s `mods` folder. Remove older Fox Character or Ears & Tail JARs from that profile. No Minecraft server installation is required.
3. Join a world and press **K**. Ears and tails start disabled. Turn them on separately or click the outfit name to cycle presets. Press **F5** for third-person view.

**Network and privacy.** Automatic sharing is on by default. When players are nearby, the mod connects to the public [Eclipse Mosquitto test broker](https://test.mosquitto.org/) over TLS on TCP port 8886. The broker sees your IP. Subscribers can read or spoof cosmetic and emote messages. Topic identifiers use daily hashes of player UUIDs. Anyone who knows a UUID can calculate its identifier. The service can go offline. Disable sharing under **K → Сеть → Автообмен**. Existing private UDP settings take precedence. Keep `config/fox-character.json` private because it contains a group key.

This is an alpha. Tails may clip in tight spaces. Optional Ears compatibility is available under Совместимость. Most in-game menus are in Russian.

## Управление / Controls

| Key | Действие | Action |
| --- | --- | --- |
| K | Персонаж | Character menu |
| B | Эмоции | Emotes |
| J | Показать язык | Stick out tongue |
| H | Огонёк хвоста | Tail flame |
| N | Искры | Sparks |

## Сборка / Build

JDK 25 · Gradle Wrapper

```sh
./gradlew clean build
```

Windows PowerShell — `.\gradlew.bat clean build`

Результат сборки / Build output — `build/libs/`. Для локальных тестов нужны свободные порты UDP 42171–42173. Local tests require UDP ports 42171–42173.

SHA-256 · `ears-and-tail-0.4.2-alpha.jar`

```
1cdeb6f7b9a8ffca5dba3c7b16208aa8f3f994b952a69e247f4cc51ffd53a559
```
