#!/bin/bash
# Capturas para la ficha de Google Play: 1080x1920 (9:16), en español, barra de estado limpia.
# Quedan en play-capturas/*.png. Nunca hace fallar el flujo.
PKG=com.quintanillasoftware.anil
mkdir -p play-capturas
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
snap() { sleep 1; adb exec-out screencap -p > "play-capturas/$1.png"; echo "captura $1"; }
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb shell wm size 1080x1920; adb shell wm density 420; sleep 2
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1000 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 >/dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
adb shell am force-stop $PKG; adb shell pm clear $PKG >/dev/null
adb shell cmd locale set-app-locales $PKG --locales es-419 || true
adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 9
snap 00-intro
link "anil://debug?progreso=12&pantalla=inicio"; sleep 4; snap 01-portada
link "anil://debug?pantalla=tutorial"; sleep 12; snap 02-tutorial
link "anil://debug?progreso=20&nivel=9"; sleep 4; snap 03-nivel-9
link "anil://debug?progreso=140&nivel=133&pasos=99&modo=tenir"; sleep 4; snap 04-noche-tenir
link "anil://debug?progreso=140&nivel=133&resolver=1"; sleep 5; snap 05-noche-abierta
link "anil://debug?progreso=170&nivel=164&pasos=99&modo=tenir"; sleep 4; snap 06-tiangue-tenir
link "anil://debug?progreso=170&nivel=164&resolver=1"; sleep 5; snap 07-tiangue-abierta
link "anil://debug?progreso=200&pantalla=niveles"; sleep 4; snap 08-mapa
link "anil://debug?progreso=200&nivel=0"; sleep 4; snap 09-encargo
link "anil://debug?pantalla=ajustes&musica=70&bajar=0"; sleep 3; snap 10-ajustes
ls -la play-capturas
exit 0
