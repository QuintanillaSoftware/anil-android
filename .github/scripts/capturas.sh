#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2)); CY=$((H * 40 / 100))
# Introducción: de la mata de jiquilite al azul (se vuelve a abrir la app para verla desde el principio).
adb shell am force-stop $PKG; adb shell am start -n $PKG/.MainActivity >/dev/null
shot 00a-intro-mata 1
shot 00b-intro-pila 1.3
shot 00c-intro-batido 1.3
shot 00d-intro-nombre 2.6
shot 00e-intro-azul 1
# Portada: el añil sube como refresco en la mitad de abajo.
shot 01-portada-sube 2.5
shot 02-portada-tina 3
adb shell input tap $((W / 8)) $((H * 93 / 100)); sleep 0.4
adb exec-out screencap -p > capturas/03-portada-toque.png
# Con progreso: aviso de recompensa lista en la portada.
link "anil://debug?progreso=10&visto=8&pantalla=inicio"; shot 04-portada-recompensa 3
# Mapa: el añil sube por la cinta del nivel 9 al 11.
link "anil://debug?progreso=10&visto=8&pantalla=niveles"; shot 05-mapa-sube 1.2
shot 05b-mapa-sube 1
shot 06-mapa-lleno 3
link "anil://debug?progreso=10&visto=10&pantalla=inicio"; sleep 1
adb shell input swipe $CX $((H * 30 / 100)) $CX $((H * 80 / 100)) 400
link "anil://debug?progreso=40&reclamadas=3&visto=40&pantalla=niveles"; shot 07-mapa-pilas 3
adb shell input swipe $CX $((H * 30 / 100)) $CX $((H * 85 / 100)) 300; shot 08-mapa-campo 2
link "anil://debug?progreso=40&reclamadas=3&pantalla=recompensas"; shot 09-recompensas 3
# Guía "Cómo jugar".
link "anil://debug?progreso=40&reclamadas=3&pantalla=guia"; shot 10-guia 3
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 20 / 100)) 400; shot 11-guia-abajo 2
link "anil://debug?pantalla=demo&cap=8"; shot 12-guia-amarrar 4
shot 13-guia-amarrar-abierta 6
# Patio y taller con todos los adornos ganados.
link "anil://debug?progreso=60&reclamadas=8&pantalla=inicio"; shot 14-patio-adornos 3
link "anil://debug?progreso=60&reclamadas=8&nivel=61&modo=doblar"; shot 14b-taller-adornos 3
shot 14c-taller-vivo 4
shot 14d-taller-vivo 5
# Aviso de herramienta nueva en el nivel 5.
link "anil://debug?progreso=4&nivel=5"; shot 15-aviso-guia 2
# Resultado que alcanza la primera recompensa.
link "anil://debug?progreso=2&nivel=3&resolver=1"; shot 16-resultado-recompensa 4
# Video de bienvenida (primer Jugar).
link "anil://debug?pantalla=tutorial"; shot 17-video-bienvenida 4
