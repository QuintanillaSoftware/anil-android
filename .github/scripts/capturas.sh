#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
# Entre comillas simples: si no, el shell del teléfono corta la URL en el "&".
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
# Tamaño de la pantalla, para deslizar el dedo sobre la tela.
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2)); CY=$((H * 45 / 100))
shot 01-portada 3
link "anil://debug?nivel=1&pasos=0"; shot 02-nivel-1-tutorial
# Gesto real: deslizar hacia abajo dobla la tela (nivel 2).
link "anil://debug?nivel=2&pasos=0"; sleep 2
adb shell input swipe $CX $((CY - H / 12)) $CX $((CY + H / 12)) 250; shot 03-gesto-doblar 2
link "anil://debug?nivel=9&pasos=1"; shot 04-nivel-9-doblada
link "anil://debug?nivel=16&pasos=2"; shot 05-nivel-16-a-medias
link "anil://debug?nivel=27&pasos=3"; shot 06-nivel-27-amarrada
link "anil://debug?nivel=27&resolver=1"; shot 07-nivel-27-abierta 8
link "anil://debug?nivel=0&pasos=2"; shot 08-encargo-del-dia
adb shell input keyevent 4; shot 09-portada-con-progreso
