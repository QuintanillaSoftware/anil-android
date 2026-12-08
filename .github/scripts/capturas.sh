#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
# Entre comillas simples: si no, el shell del teléfono corta la URL en el "&".
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
shot 01-portada 2
link "anil://debug?nivel=1&pasos=0"; shot 02-nivel-1
link "anil://debug?nivel=12&pasos=0"; shot 03-nivel-12-cinco-tintes
link "anil://debug?nivel=12&pasos=4"; shot 04-nivel-12-a-medias
link "anil://debug?nivel=60&pasos=0"; shot 05-nivel-60-siete-tintes
link "anil://debug?nivel=12&resolver=1"; shot 06-resultado-par-perfecto 4
adb shell input keyevent 4; shot 07-portada-con-progreso
