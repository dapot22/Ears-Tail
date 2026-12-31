# Ears & Tail 0.6.0-alpha

Minecraft Java 26.3 · Fabric Loader 0.19.5 · Fabric API 0.165.0+26.3 · Java 25

[Скачать мод / Download JAR](https://github.com/dapot22/Ears-Tail/raw/refs/heads/main/dist/ears-and-tail-0.6.0-alpha.jar)

## Русский

Анимированные уши, хвосты, эмоции и пять комплектов с прямым обменом внешностью. Замени старый JAR в mods на каждом клиенте. Используйте один адрес сервера и встаньте рядом. K открывает меню, F5 показывает персонажа, B открывает эмоции, J показывает язык, H переключает огонь, N переключает искры.

Прямая связь включена по умолчанию. Участники видят IP друг друга. Для обнаружения используются LAN multicast, публичный EMQX и Cloudflare STUN. Облики идут по UDP напрямую. При закрытом UDP или несовместимом NAT синхронизация может не работать. TURN не используется. Выключатель находится в K → Общие.

[Инструкция и протокол](docs/ru.md) · [Сравнение технологий](docs/p2p.md) · [Проверки](docs/tests.md)

## English

Animated ears, tails, emotes and five presets with direct cosmetic sharing. Replace the old JAR in mods on each client. Join the same server address and stand nearby. Press K for settings, F5 for third person, B for emotes, J for tongue, H for fire and N for sparks.

P2P is on by default. Peers learn each other's IP addresses. Discovery uses LAN multicast, public EMQX signaling and Cloudflare STUN. Cosmetics travel directly over UDP. Peer identity is not verified. Restrictive NAT or blocked UDP may prevent connections. No TURN fallback. Disable P2P under K → Общие or set network to false in config/fox-character.json before joining.

Build with JDK 25 using sh gradlew clean build or .\gradlew.bat clean build. Optional meshCheck uses LAN multicast. internetCheck uses external signaling and STUN with random test identities. Output is in build/libs.

