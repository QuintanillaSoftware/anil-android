#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
PKG=com.quintanillasoftware.anil
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
snap() { adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
mev() { adb shell input motionevent "$1" "$2" "$3"; }
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2))
# Lee del registro dónde quedó la tela y el primer cordón (lo escribe la app en modo debug).
geo() {
  sleep 2
  G=$(adb logcat -d -s AnilGeo:D | grep -oE 'box=[^ ]+ cs=[0-9]+ tie=[^ ]+' | tail -1)
  echo "geo: $G"
  BOX=${G#box=}; BOX=${BOX%% *}; IFS=, read BX BY BW BH <<< "$BOX"
  CS=${G#*cs=}; CS=${CS%% *}
  TIE=${G#*tie=}; IFS=, read TA TX TY <<< "$TIE"
}
# Arrastra el dedo de (x1,y1) a (x2,y2) en pasos, sin soltar.
slide() { local i; for i in $(seq 1 "$5"); do mev MOVE $(( $1 + ($3 - $1) * i / $5 )) $(( $2 + ($4 - $2) * i / $5 )); done; }

# Portada: el crédito del estudio ahora es un enlace.
adb shell am force-stop $PKG; adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 9
link "anil://debug?pantalla=inicio"; shot 01-portada 3
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 15 / 100)) 300; shot 02-portada-enlace 2
# Acerca de y política de privacidad.
link "anil://debug?pantalla=acerca"; shot 03-acerca 3
shot 03b-acerca-vivo 2.5
shot 03c-acerca-vivo 3.5
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 25 / 100)) 500; shot 04-acerca-privacidad 2
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 15 / 100)) 300; shot 05-acerca-creditos 2
link "anil://debug?pantalla=privacidad"; shot 06-privacidad 3
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 20 / 100)) 400; shot 07-privacidad-abajo 2

# Amarre, primeros niveles: línea punteada donde va el cordón.
link "anil://debug?progreso=4&nivel=5&modo=amarrar"; shot 07b-amarre-guia 3
# Amarre: nivel 5 con su cordón puesto en la columna 2.
adb logcat -c
link "anil://debug?progreso=4&nivel=5&pasos=1&modo=amarrar"; shot 08-amarre-puesto 3
geo
if [ -n "$CS" ] && [ "$TA" = "COL" ]; then
  # Agarrar el cordón y correrlo despacio hacia la derecha: cae hilo por hilo.
  mev DOWN $TX $TY; sleep 0.3
  slide $TX $TY $((TX + CS * 13 / 10)) $TY 8; sleep 0.4
  snap 09-amarre-arrastrando
  slide $((TX + CS * 13 / 10)) $TY $((TX + CS * 2)) $TY 4; sleep 0.2
  mev UP $((TX + CS * 2)) $TY
  shot 10-amarre-movido 1.5
  # Cordón nuevo: el dedo se apoya en la fila 2 y desliza; antes de soltar se marca el hilo.
  RY=$((BY + CS * 3 / 2)); RX=$((BX + CS / 3))
  mev DOWN $RX $RY; sleep 0.2
  slide $RX $RY $((RX + CS * 3)) $((RY + CS / 3)) 6; sleep 0.4
  snap 11-amarre-nuevo-marca
  mev UP $((RX + CS * 3)) $((RY + CS / 3))
  shot 12-amarre-nuevo-puesto 1.5
fi
# Guía de amarrar (texto nuevo).
link "anil://debug?progreso=40&reclamadas=3&pantalla=guia"; shot 13-guia 3
link "anil://debug?pantalla=demo&cap=8"; shot 14-guia-amarrar 4
