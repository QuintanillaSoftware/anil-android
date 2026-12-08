# Añil: Color Sort Puzzle

Juego de ordenar tintes para Android de **Quintanilla Software** (El Salvador).
Kotlin + Jetpack Compose, 100 % AdMob, sin servidores. Mismo enfoque que Constelia.

Descarga directa del APK de prueba: rama `apk` → `anil-latest.apk` (con capturas en `capturas/`).

## Novedades de la v0.1.0 (primer nivel jugable)

- **App Android (`:app`)**, paquete definitivo `com.quintanillasoftware.anil`, minSdk 24, targetSdk 36.
- **Portada:** Jugar el Camino de niveles, tarjeta del **Tinte del día** (número, racha, mejor resultado de hoy), estrellas totales y ajustes de sonido y de dibujos de color.
- **Juego:** tinas de vidrio dibujadas con código, tocar una tina y luego dónde verter, la tina elegida sube y se marca en dorado. Contador de movimientos y **par** a la vista. **Deshacer** (devuelve el movimiento) y **Reiniciar**.
- **8 tintes naturales:** añil, cochinilla, achiote, nogal, palo de Campeche, cúrcuma, granza y verde de gualda y añil. Cada uno con su **dibujo** (puntos, rayas, cuadros...) para jugar sin depender del color; se puede apagar.
- **Resultado:** estrellas (3 = par perfecto, 2 = hasta un 25 % más), siguiente nivel o reintentar. En el Tinte del día, **compartir** un texto como `Añil #8 · 17/15 mov. · ★★☆`.
- **Camino de niveles:** de 3 tintes al empezar hasta 8 a partir del nivel 91; todos generados con semilla y par calculado.
- **Sonido sintetizado** (copiado de Constelia): campanas al verter, más agudas cuanto más se llena la tina, y activación al ganar.
- **Guardado** local atómico (`save.json`), con copia de seguridad de Android.
- **Textos en inglés y español** (según el idioma del teléfono).
- **CI:** pruebas de `:core`, APK debug, prueba de instalación encima de la versión anterior, recorrido con capturas y publicación en la rama `apk`.

Pendiente para la v0.2.0: anuncios (AdMob con el contrato de Constelia), tutorial de 3 pasos, pedidos de tela, fichas de los tintes y Firebase Analytics.

## Historial

### v0.0.1 (8 de diciembre de 2026)

- Módulo `:core` (Kotlin puro, sin Android) con:
  - `Board`: la regla base (verter solo sobre el mismo tinte o en tina vacía, se vierte el bloque que cabe).
  - `Solver`: búsqueda en anchura que calcula el **par óptimo** (mínimo real de movimientos) y una solución.
  - `Generator`: niveles con semilla, solución garantizada y par calculado; semilla del **Tinte del día**.
  - `Rng`: copiado de Constelia (SplitMix64, mismo resultado en todos los teléfonos).
- 10 pruebas en `core/src/test`, entre ellas: el par coincide con una fuerza bruta sin podas y 1.000 niveles se generan con solución.
- CI de GitHub Actions que corre las pruebas en cada cambio.

Validación del algoritmo (réplica en Python, 1.000 niveles, capacidad 4, 2 tinas vacías):

| Tintes | Par mínimo | Par medio | Par máximo |
|---|---|---|---|
| 4 | 7 | 11,4 | 15 |
| 5 | 11 | 14,7 | 18 |
| 6 | 14 | 18,0 | 21 |
| 7 | 17 | 21,4 | 25 |

## Probar

```
./gradlew :core:test          # lógica
./gradlew :app:assembleDebug  # APK de prueba
```
