#!/bin/bash
# Graba clips del juego real en el emulador para el video promocional de la web.
# Los clips quedan en clips/ (la CI los publica en la rama "clips-anil").
# Nunca hace fallar la compilación.
PKG=com.quintanillasoftware.anil
mkdir -p clips
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
# El video necesita las animaciones (la CI las apaga para las pruebas).
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
# Video en español, en alta resolución y con la barra de estado limpia (10:00, batería llena).
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell wm size 1080x2160; adb shell wm density 420; sleep 2
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1000 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}; CX=$((W / 2))
# rec NOMBRE SEGUNDOS: graba en segundo plano; luego se baja con pull_all.
rec() { adb shell "screenrecord --bit-rate 12000000 --time-limit $2 /sdcard/$1.mp4" & RP=$!; }
wait_rec() { wait $RP 2>/dev/null; sleep 1; }

# 1) Primera vez: la animación de entrada (el añil sube y sale la manta con el nombre).
adb shell am force-stop $PKG; adb shell pm clear $PKG >/dev/null
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
rec 01-intro 16; sleep 0.3
adb shell am start -n $PKG/.MainActivity >/dev/null
wait_rec

# 2) Portada con el logo del michi (y un poco de progreso).
link "anil://debug?progreso=12&pantalla=inicio"; sleep 3
rec 02-portada 9; sleep 5
adb shell input swipe $CX $((H * 75 / 100)) $CX $((H * 45 / 100)) 900
wait_rec

# 3) El video "Cómo jugar": la tela se dobla, se amarra, se tiñe y se abre de verdad.
link "anil://debug?pantalla=tutorial"; sleep 0.5
rec 03-tutorial 60
wait_rec

# 4) Un nivel en el taller de noche (121-150): la tela se desata y se abre.
link "anil://debug?progreso=140&nivel=133&pasos=99&modo=tenir"; sleep 3
rec 04-abrir-noche 14; sleep 2
link "anil://debug?progreso=140&nivel=133&resolver=1"
wait_rec

# 5) Otro taller: la tienda del tiangue (151-180).
link "anil://debug?progreso=170&nivel=164&pasos=99&modo=tenir"; sleep 3
rec 05-abrir-tiangue 14; sleep 2
link "anil://debug?progreso=170&nivel=164&resolver=1"
wait_rec

# 6) El mapa con sus lugares nuevos.
link "anil://debug?progreso=200&pantalla=niveles"; sleep 2
rec 06-mapa 14; sleep 3
adb shell input swipe $CX $((H * 30 / 100)) $CX $((H * 75 / 100)) 1400; sleep 2
adb shell input swipe $CX $((H * 30 / 100)) $CX $((H * 75 / 100)) 1400; sleep 2
adb shell input swipe $CX $((H * 75 / 100)) $CX $((H * 30 / 100)) 1400
wait_rec

# 7) El encargo del día.
link "anil://debug?progreso=200&nivel=0"; sleep 2
rec 07-encargo 7
wait_rec

# 8) Ajustes: el taller al atardecer, con sus telas y cordones.
link "anil://debug?pantalla=ajustes&musica=70&bajar=0"; sleep 2
rec 08-ajustes 12; sleep 3
adb shell input swipe $CX $((H * 75 / 100)) $CX $((H * 40 / 100)) 1500; sleep 3
adb shell input swipe $CX $((H * 75 / 100)) $CX $((H * 40 / 100)) 1500
wait_rec

# 9) Acerca de, con el logo.
link "anil://debug?pantalla=acerca"; sleep 1
rec 09-acerca 6
wait_rec

for f in 01-intro 02-portada 03-tutorial 04-abrir-noche 05-abrir-tiangue 06-mapa 07-encargo 08-ajustes 09-acerca; do
  adb pull "/sdcard/$f.mp4" "clips/$f.mp4" >/dev/null 2>&1 && echo "clip $f" || echo "sin clip $f"
done
adb shell settings put global animator_duration_scale 0
adb shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null
adb shell wm size reset; adb shell wm density reset
