#!/bin/bash
# Recorre Añil en el emulador y saca capturas (para revisar el diseño en cada versión).
# Nunca hace fallar la compilación: si algo no se encuentra, sigue.
# v0.10.0: Cuaderno nuevo. v0.9.1: logo del michi. v0.9.0: Ajustes nuevos e idiomas (español, inglés, francés y portugués).
PKG=com.quintanillasoftware.anil
ADB_BIN=$(command -v adb)
adb() { timeout 60 "$ADB_BIN" "$@" < /dev/null; }
mkdir -p capturas
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
snap() { adb exec-out screencap -p > "capturas/$1.png"; echo "captura $1"; }
link() { adb shell "am start -W -a android.intent.action.VIEW -d '$1' $PKG" >/dev/null; }
SZ=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); W=${SZ%x*}; H=${SZ#*x}
CX=$((W / 2))
# Busca un texto en pantalla (uiautomator) y devuelve el centro "x y".
find_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n' | grep -F "text=\"$1\"" | head -1 \
    | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | grep -oE '[0-9]+' | tr '\n' ' ' \
    | awk '{ if (NF == 4) print int(($1 + $3) / 2), int(($2 + $4) / 2) }'
}
tap_text() { local p; p=$(find_text "$1"); [ -n "$p" ] && adb shell input tap $p && return 0; echo "no se encontró: $1"; return 1; }
# Toca el primer elemento cuyo texto o descripción contenga $1 (los del cuaderno juntan número y nombre).
tap_part() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local p
  # Con «@» delante, el texto tiene que empezar así (p. ej. el botón «↻ Girar», no la barra «Toca ↻ Girar»).
  local rx="(text|content-desc)=\"[^\"]*$1"; [ "${1:0:1}" = "@" ] && rx="(text|content-desc)=\"${1:1}"
  p=$(adb shell cat /sdcard/ui.xml 2>/dev/null | tr '>' '\n' | grep -E "$rx" | head -1 \
    | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | grep -oE '[0-9]+' | tr '\n' ' ' \
    | awk '{ if (NF == 4) print int(($1 + $3) / 2), int(($2 + $4) / 2) }')
  [ -n "$p" ] && adb shell input tap $p && return 0; echo "no se encontró: $1"; return 1
}
lang() { adb shell cmd locale set-app-locales $PKG --locales "$1" || true; sleep 3; }
start() { adb shell am force-stop $PKG; adb shell am start -n $PKG/.MainActivity >/dev/null; sleep 9; }

# --- v0.11.0: redes del estudio en el tendedero (portada y Acerca de) ---
lang es-419
start
link "anil://debug?progreso=12&pantalla=inicio"; sleep 4
adb shell input swipe $CX $((H * 85 / 100)) $CX $((H * 10 / 100)) 400; sleep 1
adb shell input swipe $CX $((H * 85 / 100)) $CX $((H * 10 / 100)) 400; shot redes-portada 3
tap_part "Instagram" && { sleep 0.15; snap redes-portada-sacude; }
sleep 4; adb shell input keyevent KEYCODE_BACK; sleep 2
link "anil://debug?pantalla=acerca"; sleep 4
adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 40 / 100)) 500; shot redes-acerca 3
for L in en fr pt; do lang $L; start; link "anil://debug?pantalla=acerca"; sleep 4; adb shell input swipe $CX $((H * 80 / 100)) $CX $((H * 40 / 100)) 500; shot "redes-acerca-$L" 3; done
lang es-419

# --- v0.10.1: la pista de girar por video es solo girar; y el botón «Tapar la tina» al terminar ---
lang es-419
start
link "anil://debug?progreso=40&giro=1"; shot pista-giro-1-pista 6
tap_part "@↻ Girar" && shot pista-giro-2-girado 3
tap_part "@↻ Girar" && shot pista-giro-3-otro-giro 3
link "anil://debug?nivel=12&resolver=1"; shot resultado-tapar-la-tina 10
tap_text "Tapar la tina" && shot tapar-la-tina-portada 4
link "anil://debug?nivel=12&pasos=0"; sleep 4
for L in en fr pt; do lang $L; start; link "anil://debug?nivel=12&resolver=1"; shot "resultado-tapar-$L" 10; done
lang es-419

# --- v0.10.0: el Cuaderno del tintorero a la luz del candil ---
lang es-419
start
link "anil://debug?progreso=12&numeros=1&pantalla=cuaderno"; shot cuaderno-1-arriba 5
tap_part "Estrellas" && { sleep 0.3; snap cuaderno-2-tocar-estrellas; }
link "anil://debug?pantalla=cuaderno&bajar=30"; shot cuaderno-3-logros 4
tap_part "Aprendiz" && { sleep 0.25; snap cuaderno-4-tenir-verde; sleep 1.6; snap cuaderno-5-oxidado; }
link "anil://debug?pantalla=cuaderno&bajar=60"; shot cuaderno-6-medio 4
link "anil://debug?pantalla=cuaderno&bajar=0"; sleep 3
adb shell input tap $((W / 2)) $((H * 13 / 100)); sleep 0.6; snap cuaderno-7-gota
link "anil://debug?pantalla=cuaderno&bajar=100"; shot cuaderno-8-abajo 4
link "anil://debug?pantalla=cuaderno&movimiento=1&bajar=0"; shot cuaderno-9-movimiento-reducido 4
link "anil://debug?movimiento=0&pantalla=inicio"; sleep 2

# --- v0.9.1: el logo «Michi del taller» en el ícono, la portada y Acerca de ---
lang es-419
start
link "anil://debug?progreso=12&pantalla=inicio"; shot logo-portada 5
link "anil://debug?pantalla=acerca"; shot logo-acerca 4
adb shell input keyevent KEYCODE_HOME; sleep 3
adb shell input swipe $CX $((H * 85 / 100)) $CX $((H * 20 / 100)) 500; shot logo-cajon-de-apps 4
adb shell input keyevent KEYCODE_HOME; sleep 2

# --- Ajustes en español (idioma por defecto del teléfono de prueba) ---
adb shell cmd locale set-app-locales $PKG --locales "" 2>/dev/null || true
lang es-419
start
link "anil://debug?progreso=40&pantalla=ajustes"; shot ajustes-es-1-arriba 5
link "anil://debug?pantalla=ajustes&bajar=35"; shot ajustes-es-2-sonido 4
link "anil://debug?pantalla=ajustes&contraste=1&bajar=60"; shot ajustes-es-3-vista 4
link "anil://debug?pantalla=ajustes&aviso=1&zurdo=1&bajar=85"; shot ajustes-es-4-jugar 4
link "anil://debug?pantalla=ajustes&bajar=100"; shot ajustes-es-5-taller 4
link "anil://debug?pantalla=ajustes&contraste=0&aviso=0&musica=35&bajar=35"; shot ajustes-es-6-volumen 4
# Borrar el progreso: los dos avisos antes de borrar (no se toca la tercera vez).
link "anil://debug?pantalla=ajustes&bajar=100"; sleep 3
tap_text "Borrar el progreso" && shot ajustes-es-7-borrar-1 1
# Modo zurdo en el juego.
link "anil://debug?nivel=7&pasos=2"; shot juego-es-zurdo 6
link "anil://debug?zurdo=0&nivel=7&pasos=2"; shot juego-es-diestro 6

# --- Elegir un idioma tocando su tela (se ve la tela teñirse y la pantalla cambia) ---
link "anil://debug?pantalla=ajustes&bajar=0"; sleep 3
if tap_text "Français"; then snap ajustes-tocar-frances-1; sleep 0.35; snap ajustes-tocar-frances-2; shot ajustes-tocar-frances-3 5; fi

# --- Cada idioma: Ajustes, portada, juego, guía, cuaderno y acerca de ---
for L in fr en pt es; do
  lang $L; start
  link "anil://debug?progreso=40&pantalla=ajustes"; shot "idioma-$L-ajustes" 5
  link "anil://debug?pantalla=ajustes&bajar=85"; shot "idioma-$L-ajustes-abajo" 4
  link "anil://debug?pantalla=inicio"; shot "idioma-$L-portada" 5
  link "anil://debug?nivel=12&pasos=1"; shot "idioma-$L-juego" 6
  link "anil://debug?nivel=12&resolver=1"; shot "idioma-$L-resultado" 10
  link "anil://debug?pantalla=guia"; shot "idioma-$L-guia" 4
  link "anil://debug?numeros=1&pantalla=cuaderno"; shot "idioma-$L-cuaderno" 4
  link "anil://debug?pantalla=acerca"; shot "idioma-$L-acerca" 4
done

# --- Como el teléfono: sin idioma propio, Android usa el del sistema (aquí, inglés si el sistema está en otro idioma) ---
adb shell cmd locale set-app-locales $PKG --locales "" || true; start
link "anil://debug?pantalla=ajustes"; shot ajustes-auto 5
