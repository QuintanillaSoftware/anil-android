#!/bin/bash
# v0.13.0: avisos del taller en el emulador.
#  1) la portada ofrece los avisos y Android concede el permiso;
#  2) capturas de un aviso de mañana, de tarde y de noche;
#  3) alarmas de verdad: se adelanta el reloj hasta cada aviso, durante dos días, y se
#     comprueba que cada uno cae en su franja y a 4 horas o más del anterior.
# Falla la compilación si un aviso no suena o no respeta el horario.
mkdir -p capturas
PKG=com.quintanillasoftware.anil
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml 2>/dev/null; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d 'anil://debug?$1' $PKG" >/dev/null; }
shot() { adb exec-out screencap -p > "capturas/$1.png"; }
tap() {
  for _ in 1 2 3 4 5 6; do
    b=$(dump | grep -o "<node[^>]*text=\"$1\"[^>]*>" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
    if [ -n "$b" ]; then set -- $b; adb shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); return 0; fi
    sleep 1
  done
  echo "AVISOS: no encontré '$1'"; dump | grep -o 'text="[^"]\+"' | head -20; return 1
}

# Todo lo que hace falta para saber por qué un aviso no sonó.
diagnostico() {
  adb logcat -d -s AnilAvisos | tail
  adb shell date; adb shell dumpsys alarm | grep -A4 NoticeReceiver | head -30
  pid=$(adb shell pidof $PKG); echo "proceso: ${pid:-ninguno}"
  adb shell dumpsys activity broadcasts | grep -B3 -A12 NoticeReceiver | head -80
  # Qué está haciendo cada hilo de la app.
  [ -n "$pid" ] && { adb shell kill -3 $pid; sleep 4; adb shell 'cat $(ls -t /data/anr/trace* | head -1)' | grep -A25 -E '^"(main|Thread-)' | head -160; }
  adb logcat -d | grep -E "$PKG|AndroidRuntime|ANR in|am_proc| ${pid:-xxxxx} " | tail -80
}

adb root >/dev/null; adb wait-for-device; sleep 3
# Pantalla de un teléfono común (la del emulador es diminuta).
adb shell wm size 1080x2340; adb shell wm density 420; sleep 2
# Con «Reducir movimiento» y sin animaciones: con la tina moviéndose, uiautomator no logra leer la pantalla.
adb shell settings put global animator_duration_scale 0
adb logcat -c
link "progreso=5&oferta=1&movimiento=1&pantalla=inicio"; sleep 12; link "progreso=5&oferta=1&movimiento=1&pantalla=inicio"; sleep 5
shot 40-oferta-avisos
if tap "Sí, avísame"; then sleep 3; shot 41-permiso; tap "Allow"; sleep 2; fi
if ! adb shell dumpsys package $PKG | grep -q "POST_NOTIFICATIONS: granted=true"; then
  echo "AVISOS: la ventana de la portada no consiguió el permiso"; exit 1
fi
link "pantalla=ajustes&bajar=80"; sleep 4
for _ in 1 2 3 4 5 6 7 8; do dump | grep -q "Hasta 3 al día, a horas sorpresa" && break; adb shell input swipe 500 1700 500 900 300; sleep 1; done
shot 42-ajustes-avisos

for s in 0 1 2; do
  link "notificar=$s"; sleep 2
  adb shell cmd statusbar expand-notifications; sleep 3
  shot "43-aviso-$s"
  adb shell cmd statusbar collapse; sleep 1
done

adb shell input keyevent 3; sleep 2
adb shell settings put global auto_time 0; adb shell settings put global auto_time_zone 0
adb shell cmd alarm set-timezone America/El_Salvador; sleep 6
# Con la zona nueva la app vuelve a programar; si aún no lo hizo, se abre y se cierra.
adb shell am force-stop $PKG; link "pantalla=inicio"; sleep 5; adb shell input keyevent 3; sleep 2
prev=0
for k in 1 2 3 4 5 6; do
  next=$(adb logcat -d -s AnilAvisos | grep -o 'proximo=[0-9]*' | tail -1 | cut -d= -f2)
  [ -n "$next" ] || { echo "AVISOS: no hay ninguno programado"; exit 1; }
  # Casi al final de los 10 minutos de margen de la alarma: si tocaba a las 20:50, todavía no son las 21:00.
  adb shell cmd alarm set-time $(( next + 585000 )) >/dev/null
  shown=""
  for _ in $(seq 1 30); do
    shown=$(adb logcat -d -s AnilAvisos | grep -o 'mostrado=[0-9]* id=.*' | tail -1)
    at=$(echo "$shown" | grep -o 'mostrado=[0-9]*' | cut -d= -f2)
    [ -n "$at" ] && [ "$at" -ge "$next" ] && break
    shown=""; sleep 2
  done
  [ -n "$shown" ] || { echo "AVISOS: el n.º $k no sonó (tocaba $next)"; diagnostico; exit 1; }
  adb shell dumpsys notification --noredact | grep -q "pkg=$PKG" || { echo "AVISOS: el n.º $k no quedó en la barra"; exit 1; }
  hm=$(TZ=America/El_Salvador date -d "@$(( at / 1000 ))" +%H%M); min=$(( 10#${hm:0:2} * 60 + 10#${hm:2:2} ))
  if ! { [ $min -ge 360 ] && [ $min -le 660 ]; } && ! { [ $min -ge 720 ] && [ $min -le 1260 ]; }; then echo "AVISOS: el n.º $k salió fuera de franja ($hm)"; exit 1; fi
  if [ $prev -gt 0 ] && [ $(( at - prev )) -lt 14400000 ]; then echo "AVISOS: menos de 4 horas entre el $((k-1)) y el $k"; exit 1; fi
  echo "AVISOS: n.º $k a las ${hm:0:2}:${hm:2:2}, $(( prev > 0 ? (at - prev) / 60000 : 0 )) min después del anterior, ${shown#* }"
  prev=$at
  sleep 3
done
adb shell cmd statusbar expand-notifications; sleep 3; shot 44-aviso-real
adb shell cmd statusbar collapse

# Una vez, el primer aviso después de abrir y cerrar el juego no sonó: se repite ese caso con la app recién instalada.
for k in $(seq 1 10); do
  adb shell am force-stop $PKG; adb shell pm clear $PKG >/dev/null; adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
  adb logcat -c
  link "progreso=5&pantalla=inicio"; sleep 5; adb shell input keyevent 3; sleep 2
  next=$(adb logcat -d -s AnilAvisos | grep -o 'proximo=[0-9]*' | tail -1 | cut -d= -f2)
  [ -n "$next" ] || { echo "AVISOS: no hay ninguno programado (vuelta $k)"; exit 1; }
  adb shell cmd alarm set-time $(( next + 585000 )) >/dev/null
  shown=""
  for _ in $(seq 1 20); do shown=$(adb logcat -d -s AnilAvisos | grep -o 'mostrado=.*' | tail -1); [ -n "$shown" ] && break; sleep 2; done
  [ -n "$shown" ] || { echo "AVISOS: el primero no sonó (vuelta $k, tocaba $next)"; diagnostico; exit 1; }
  echo "AVISOS: primer aviso bien, vuelta $k, ${shown#* }"
done
echo "AVISOS: bien, 6 avisos seguidos en su horario"
