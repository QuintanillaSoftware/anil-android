# Añil: Color Sort Puzzle

Juego de ordenar tintes para Android de **Quintanilla Software** (El Salvador).
Kotlin + Jetpack Compose, 100 % AdMob, sin servidores. Mismo enfoque que Constelia.

## Novedades de la v0.0.1 (8 de diciembre de 2026)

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

## Siguiente paso

Módulo `:app` (Compose) reutilizando de Constelia: `AdService`, `AdPolicy`, `SaveStore`, `Synth`, `SoundPlayer`, `About`, `Gallery` y la CI con emulador.

## Probar

```
./gradlew :core:test
```
