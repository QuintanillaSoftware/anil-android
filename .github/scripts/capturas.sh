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
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell am force-stop $PKG; adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 9
link "anil://debug?pantalla=inicio"; shot 00-portada 3
# v0.6.4: pistas dinámicas y pistas por video.
# Busca un texto en pantalla (uiautomator) y devuelve el centro "x y".
find_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n' | grep -F "text=\"$1\"" | head -1 \
    | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | grep -oE '[0-9]+' | tr '\n' ' ' \
    | awk '{ if (NF == 4) print int(($1 + $3) / 2), int(($2 + $4) / 2) }'
}
# Pista de doblez (nivel 8, primer paso).
link "anil://debug?progreso=7&nivel=8&pista=1"; shot 01-pista-doblez 3
# Pista de girar varias veces: nivel 8 tras teñir pide girar 3 veces; luego 2.
link "anil://debug?progreso=7&nivel=8&pasos=4&pista=1"; shot 02-pista-girar-3-veces 3
link "anil://debug?progreso=7&nivel=8&pasos=5&pista=1"; shot 03-pista-girar-2-veces 3
# Pista de amarre: la fila o columna del cordón se sombrea (nivel 15, antes y después de tocar Amarrar).
link "anil://debug?progreso=14&nivel=15&pasos=2&pista=1"; shot 04-pista-amarre-sombra 3
link "anil://debug?progreso=14&nivel=15&pasos=2&pista=1&modo=amarrar"; shot 05-pista-amarre-modo 3
# Sin pistas gratis: el botón pasa a "▶ Pista" (una por video).
link "anil://debug?progreso=7&nivel=8&sinpistas=1"; shot 06-boton-pista-video 4
# Tocar "▶ Pista": carga y muestra un video de PRUEBA de Google (si el emulador tiene internet).
XY=$(find_text "▶ Pista"); echo "boton video: $XY"
if [ -n "$XY" ]; then
  adb shell input tap $XY; shot 07-video-cargando 1
  shot 08-video-de-prueba 12
  adb shell input keyevent KEYCODE_BACK; sleep 2; snap 09-despues-del-video
fi
# Lo que se ve al ganar la pista con el video (simulado en debug).
link "anil://debug?progreso=7&nivel=8&pasos=1&sinpistas=1&pista=video"; shot 10-pista-ganada-con-video 3
# Política de privacidad y Acerca de (texto actualizado).
link "anil://debug?pantalla=acerca"; sleep 3
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 25 / 100)) 500; shot 11-acerca-privacidad 2
link "anil://debug?pantalla=privacidad"; sleep 3
adb shell input swipe $CX $((H * 70 / 100)) $CX $((H * 30 / 100)) 400; shot 12-privacidad-videos 2
link "anil://debug?progreso=40&reclamadas=3&pantalla=guia"; shot 13-guia 3
