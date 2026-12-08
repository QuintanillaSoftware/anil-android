#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
# Entre comillas simples: si no, el shell del teléfono corta la URL en el "&".
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2)); CY=$((H * 45 / 100))
shot 01-portada-nivel-1 3
# Tutorial guiado: el botón "Teñir" destella; luego dedo y línea dorada.
link "anil://debug?nivel=1"; shot 02-guia-toca-tenir
link "anil://debug?nivel=1&modo=tenir"; shot 03-guia-linea-dorada 2
# Nivel 2: el dedo muestra el doblez; el gesto real dobla la tela.
link "anil://debug?nivel=2"; shot 04-guia-doblar 2
adb shell input swipe $CX $((CY - H / 12)) $CX $((CY + H / 12)) 250; shot 05-gesto-doblar-hecho 2
# Nivel 3: el tutorial presenta la pista.
link "anil://debug?nivel=3"; shot 06-tutorial-pista 2
link "anil://debug?nivel=9&modo=doblar&pista=1"; shot 07-pista-doblez 2
link "anil://debug?nivel=27&pasos=3&modo=tenir&pista=1"; shot 08-pista-tenir 2
link "anil://debug?nivel=27&resolver=1"; shot 09-nivel-27-abierta 8
adb shell input keyevent 4; shot 10-portada-con-progreso
