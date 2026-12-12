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

# 2) Portada con el logo nuevo (y un poco de progreso).
link "anil://debug?progreso=12&pantalla=inicio"; sleep 3
rec 02-portada 9; sleep 5
adb shell input swipe $CX $((H * 75 / 100)) $CX $((H * 45 / 100)) 900
wait_rec

# 3) El video "Cómo jugar": la tela se dobla, se amarra, se tiñe y se abre de verdad.
link "anil://debug?pantalla=tutorial"; sleep 0.5
rec 03-tutorial 125
wait_rec

# 4) Un nivel más grande: la tela se desata y se abre con su resultado.
link "anil://debug?progreso=30&nivel=24&pasos=99&modo=tenir"; sleep 3
rec 04-abrir 14; sleep 2
link "anil://debug?progreso=30&nivel=24&resolver=1"
wait_rec

# 5) El encargo del día.
link "anil://debug?progreso=30&nivel=0"; sleep 2
rec 05-encargo 7
wait_rec

# 6) El mapa de niveles.
link "anil://debug?progreso=30&pantalla=niveles"; sleep 2
rec 06-mapa 10; sleep 3
adb shell input swipe $CX $((H * 70 / 100)) $CX $((H * 30 / 100)) 1200; sleep 2
adb shell input swipe $CX $((H * 30 / 100)) $CX $((H * 70 / 100)) 1200
wait_rec

# 7) Acerca de, con el logo.
link "anil://debug?pantalla=acerca"; sleep 1
rec 07-acerca 6
wait_rec

for f in 01-intro 02-portada 03-tutorial 04-abrir 05-encargo 06-mapa 07-acerca; do
  adb pull "/sdcard/$f.mp4" "clips/$f.mp4" >/dev/null 2>&1 && echo "clip $f" || echo "sin clip $f"
done
adb shell settings put global animator_duration_scale 0
adb shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null
adb shell wm size reset; adb shell wm density reset
