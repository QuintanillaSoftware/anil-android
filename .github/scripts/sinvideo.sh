#!/bin/bash
# v0.12.2: pista y recompensa SIN video disponible (emulador sin internet): las dos deben llegar gratis.
# Falla la compilación solo si, tras tocar el botón, el juego no da lo que ofreció.
PKG=com.quintanillasoftware.anil
ADB_BIN=$(command -v adb)
adb() { timeout 60 "$ADB_BIN" "$@" < /dev/null; }
mkdir -p capturas
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n'; }
snap() { adb exec-out screencap -p > "capturas/$1.png"; }
tap() {
  local p
  for _ in 1 2 3 4 5 6 7 8; do
    p=$(ui | grep -F "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]*"' | grep -oE '[0-9]+' | tr '\n' ' ' | awk '{ if (NF == 4) print int(($1 + $3) / 2), int(($2 + $4) / 2) }')
    [ -n "$p" ] && adb shell input tap $p && return 0
    sleep 1
  done
  echo "SIN VIDEO: no encontré '$1'"; return 1
}
trap 'adb shell svc wifi enable; adb shell svc data enable; sleep 5' EXIT
adb shell cmd locale set-app-locales $PKG --locales es-419
adb shell am force-stop $PKG
adb shell svc wifi disable; adb shell svc data disable; sleep 4
adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 9
fallo=0

# Pista: nivel sin pistas gratis; al llegar, la barra explica el siguiente movimiento.
GUIA='Desliza el dedo como indica|Arrastra la tela hacia la tina, hasta|Desliza a lo largo de la línea|Girar es gratis|Primero toca «'
link "anil://debug?progreso=40&nivel=12&pasos=0&sinpistas=1"; sleep 6
snap sin-video-1-antes
if ui | grep -qE "$GUIA"; then echo "SIN VIDEO: la guía ya estaba a la vista, la prueba de la pista no vale"
elif tap "▶ Pista"; then
  sleep 9; snap sin-video-2-pista
  if ui | grep -qE "$GUIA"; then echo "SIN VIDEO: bien, la pista llegó"
  else echo "SIN VIDEO: FALLÓ, la pista no llegó"; fallo=1; fi
fi

# Recompensa de estrellas: el primer fardo listo para abrir.
link "anil://debug?progreso=40&pantalla=recompensas"; sleep 5
if tap "▶ Mira un video y recíbela"; then
  sleep 9; snap sin-video-3-recompensa
  if ui | grep -q "¡Recompensa recibida!"; then echo "SIN VIDEO: bien, la recompensa llegó"
  else echo "SIN VIDEO: FALLÓ, la recompensa no llegó"; fallo=1; fi
fi
exit $fallo
