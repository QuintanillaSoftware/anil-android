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
# v0.8.0: el mapa de cada página (31–300). El mapa se centra en el nivel actual.
for n in 34 64 94 124 154 184 214 244 274; do
  link "anil://debug?progreso=$n&reclamadas=99&visto=$n&pantalla=niveles"; shot "mapa-$((n / 30 * 30 + 1))" 6
done
link "anil://debug?progreso=160&reclamadas=99&visto=160&pantalla=niveles"; sleep 4
adb shell input swipe $CX $((H * 30 / 100)) $CX $((H * 75 / 100)) 600; shot mapa-151-letrero 3
# El taller, la tina y la tela de cada página (nivel 7 = el taller de siempre).
for n in 7 37 67 97 127 157 187 217 247 277; do
  link "anil://debug?nivel=$n&pasos=2"; shot "taller-$(printf %03d $n)" 6
done
# Una tela resuelta y abierta en páginas nuevas.
link "anil://debug?nivel=158&resolver=1"; shot tela-abierta-158 10
link "anil://debug?nivel=278&resolver=1"; shot tela-abierta-278 10
# El singular: «1 movida».
adb shell pm clear $PKG >/dev/null
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 8
link "anil://debug?nivel=1&resolver=1"; shot resultado-1-movida 10
