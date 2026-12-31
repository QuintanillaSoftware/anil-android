#!/bin/bash
# Clips verticales (9:16) para el video de 2027, con la versión de prueba.
P=com.quintanillasoftware.anil
mkdir -p clips-2027
link() { adb shell "am start -W -a android.intent.action.VIEW -d 'anil://debug?$1' $P" >/dev/null; }
adb shell cmd locale set-app-locales $P --locales es-419 || true
adb shell wm size 1080x1920; adb shell wm density 400
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 1; done
adb shell settings put system show_touches 1
adb shell settings put global hide_error_dialogs 1
adb shell settings put global sysui_demo_allowed 1
D="adb shell am broadcast -a com.android.systemui.demo -e command"
$D enter >/dev/null; $D clock -e hhmm 1200 >/dev/null; $D battery -e level 100 -e plugged false >/dev/null; $D notifications -e visible false >/dev/null
sleep 15
rec() { adb shell "screenrecord --bit-rate 16000000 --time-limit $2 /sdcard/$1.mp4" & RP=$!; sleep 1; }
fin() { wait $RP 2>/dev/null; sleep 1; adb pull "/sdcard/$1.mp4" "clips-2027/$1.mp4"; }
snap() { adb exec-out screencap -p > "clips-2027/$1.png"; }
adb shell am start -n $P/.MainActivity >/dev/null; sleep 12
link "progreso=200&pantalla=inicio"; sleep 3; rec inicio 7; adb shell input tap 540 350; fin inicio
link "pantalla=tutorial"; sleep 0.5; rec tutorial 55; fin tutorial
# Niveles de cada taller: se ven los pasos de la solución uno a uno y luego se abre la tela.
for n in 48 78 133 164 225 258 285 297; do
  link "progreso=299&nivel=$n&pasos=0"; sleep 2; snap n$n-0
  rec n$n 16
  adb shell input swipe 540 700 540 1050 350; sleep 1.6
  link "nivel=$n&pasos=0"; sleep 0.6
  for s in 1 2 3; do link "nivel=$n&pasos=$s"; sleep 0.5; done
  link "nivel=$n&pasos=99&modo=tenir"; sleep 0.8
  link "nivel=$n&resolver=1"; fin n$n
done
link "progreso=200&pantalla=niveles"; sleep 2; rec mapa 9
adb shell input swipe 540 500 540 1500 900; sleep 1; adb shell input swipe 540 500 540 1500 900; fin mapa
ls -la clips-2027
exit 0
