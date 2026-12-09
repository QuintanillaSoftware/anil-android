#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2)); CY=$((H * 40 / 100))
shot 01-portada 3
shot 02-portada-viento 2
# Video tutorial: se juega solo.
link "anil://debug?pantalla=tutorial"; shot 03-tutorial-inicio 2
shot 04-tutorial-paso 3
shot 05-tutorial-tenir 4
shot 06-tutorial-abierto 5
link "anil://debug?pantalla=inicio"; sleep 1
# Tutorial guiado del nivel 1 sobre el taller.
link "anil://debug?nivel=1&modo=tenir"; shot 07-taller-nivel-1 2
# Tela grande que toca el fondo de la tina y se pliega.
link "anil://debug?nivel=40&modo=tenir"; sleep 2
adb shell input swipe $CX $CY $CX $((H - 40)) 1500 &
sleep 1.2; adb exec-out screencap -p > capturas/08-tela-toca-fondo.png; wait
link "anil://debug?nivel=9&modo=doblar&pista=1"; shot 09-pista-doblez 2
link "anil://debug?nivel=40&pasos=3"; shot 10-reto-sin-girar 2
link "anil://debug?nivel=27&resolver=1"; shot 11-estrellas 3
shot 12-confeti 2
link "anil://debug?pantalla=niveles"; shot 13-niveles-pagina 2
