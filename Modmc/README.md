# Alerta de objetos tirados (Fabric 1.21.1)

Mod de Minecraft para un jugador. Marca los objetos que tiras, se te caen, sueltas al morir,
salen al picar bloques o sueltan los mobs que matas, y te ayuda a encontrarlos:
flechas en el HUD (máx. 3 + «+»), haz de luz y brillo visibles a través de los bloques,
y una lista con la tecla **F6**.

- Mod id: `objetostirados` · Java 21 · Fabric Loader + Fabric API
- Configuración: `config/objetostirados.json` y la pantalla de ajustes (F6 → Ajustes)
- La lista se guarda con el mundo (`data/objetostirados_marcas.dat`)

## Compilar

GitHub Actions: cada `push` (o *Run workflow* en la pestaña Actions) ejecuta `gradle build`
y sube el `.jar` como artefacto `objetostirados`. Usa el que **no** lleva `-sources` ni `-dev`.

Local (Java 21 + Gradle instalado): `gradle build` → `build/libs/objetostirados-1.0.0.jar`.

## Versiones usadas

Minecraft 1.21.1 · Yarn `1.21.1+build.3` · Loader `0.16.13` · Fabric API `0.115.4+1.21.1` ·
Loom `1.10-SNAPSHOT` · Gradle `8.12.1`. Confírmalas en https://fabricmc.net/develop.

## Estructura

- `ServidorMarcas`: detección, seguimiento, reloj, sincronización. `MarcasEstado`: guardado con el mundo.
- `red/`: paquetes (sincronizar, eliminar, reordenar, orden automático).
- `mixin/`: tirar objetos, edad del objeto, fusión, brillo en el cliente.
- `cliente/`: HUD, haces de luz, pantalla F6, pantalla de ajustes, selección de haces.
