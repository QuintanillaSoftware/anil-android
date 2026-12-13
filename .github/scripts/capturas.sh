#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
ADB_BIN=$(command -v adb)
adb() { timeout 60 "$ADB_BIN" "$@" < /dev/null; }
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
snap() { adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2))
up() { adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 25 / 100)) 500; }
# Busca un texto en pantalla (uiautomator) y devuelve el centro "x y".
find_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n' | grep -F "text=\"$1\"" | head -1 \
    | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | grep -oE '[0-9]+' | tr '\n' ' ' \
    | awk '{ if (NF == 4) print int(($1 + $3) / 2), int(($2 + $4) / 2) }'
}

adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell am force-stop $PKG; adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 9
# v0.7.0: portada con los botones nuevos (Cuaderno y Ajustes).
link "anil://debug?progreso=45&reclamadas=4&numeros=1&pantalla=inicio"; shot 00-portada 4
up; shot 01-portada-cuaderno-ajustes 2
# Ajustes, sin y con alto contraste.
link "anil://debug?pantalla=ajustes"; shot 02-ajustes 3
link "anil://debug?contraste=1&pantalla=ajustes"; shot 03-ajustes-alto-contraste 3
# La tela con alto contraste: 1, 2 o 3 puntos según las inmersiones.
link "anil://debug?nivel=16&pasos=4"; shot 04-tela-alto-contraste 4
link "anil://debug?nivel=16&resolver=1"; shot 05-resultado-alto-contraste 9
link "anil://debug?contraste=0&pantalla=inicio"; sleep 2
# Cuaderno del tintorero: números y logros.
link "anil://debug?pantalla=cuaderno"; shot 06-cuaderno 3
up; shot 07-cuaderno-logros 2
up; shot 08-cuaderno-logros-abajo 2
# Encargo del día resuelto: botón Compartir, hoja de compartir e imagen que se manda.
adb logcat -c
link "anil://debug?nivel=0&resolver=1"; shot 09-encargo-del-dia-resultado 10
XY=$(find_text "↗ Compartir"); echo "compartir: $XY"
if [ -n "$XY" ]; then
  adb shell input tap $XY; shot 10-compartir 4
  # Todo el comando va en una sola cadena: si no, el teléfono recibe "sh -c cat" y cat espera para siempre.
  timeout 30 adb exec-out "run-as $PKG sh -c 'cat cache/compartir/*.png'" < /dev/null > capturas/11-imagen-compartida.png 2>/dev/null || true
  adb logcat -d -s AnilShare:D | sed 's/^.*AnilShare: //' > capturas/12-texto-compartido.txt || true
  adb shell input keyevent KEYCODE_BACK; sleep 2
fi
# Reducir movimiento (los fondos casi quietos) y la portada.
link "anil://debug?movimiento=1&pantalla=inicio"; shot 13-portada-reducir-movimiento 5
link "anil://debug?movimiento=0&pantalla=inicio"; sleep 2
# Jugador nuevo: al ganar el primer nivel aparece su primer logro.
adb shell pm clear $PKG >/dev/null
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 8
link "anil://debug?nivel=1&resolver=1"; shot 14-primer-logro 10
