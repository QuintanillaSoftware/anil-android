# Añil: Doblar, amarrar y teñir

Puzzle de teñido con añil para Android de **Quintanilla Software** (El Salvador).
Kotlin + Jetpack Compose, sin servidores. Sonido 100 % generado con código.

Descarga directa del APK de prueba: rama `apk` → `anil-latest.apk` (con capturas en `capturas/`).

## Novedades de la v0.13.2 (solo la empresa)

- Acerca de nombra únicamente a Quintanilla Software, sin personas.

## Novedades de la v0.13.1 (avisos de Play Console)

- **androidx.fragment 1.9.2.** Los SDK de Google traían la 1.1.0, que Play Console marca como obsoleta. Se sube con una restricción en `app/build.gradle.kts`.
- **Google Play Juegos:** inicio de sesión automático (`play/PlayGames.kt`, ID del proyecto en `res/values/games-ids.xml`). El juego no pide nada ni guarda datos del perfil. Con el APK de prueba no conecta, porque su firma no está registrada en Play Console.
- Política de privacidad con el apartado de Play Juegos, en los 4 idiomas.
- **Aviso del último minuto.** Un aviso que tocaba al final de su franja (como las 8:50 p. m.) podía no sonar, porque Android entrega la alarma justo cuando la franja acaba. Ahora el margen termina 5 minutos antes (`TAIL_MIN`).

## Novedades de la v0.13.0 (avisos del taller)

- **Hasta 3 notificaciones temáticas al día**, a horas sorpresa: una entre 6 y 11 a. m., una entre 12 y 6 p. m. y una entre 6 y 9 p. m., siempre con 4 horas o más entre una y otra. Cada teléfono tiene sus propias horas.
- **Todas distintas:** encargos curiosos de los clientes, historias reales del añil, técnicas de amarrado del mundo, la hora en las ciudades del azul, adivinanzas, refranes, el Michi, fechas señaladas, el día, el mes, la Luna y el avance del jugador. Una prueba recorre un año entero (1.095 avisos) sin que se repita ninguno, en los 4 idiomas.
- El icono grande es cada vez una **tela teñida distinta** (o el Michi). Al tocar el aviso se abre el Encargo del día.
- **Permiso:** la portada los ofrece una sola vez, al ganar el primer nivel. Se apagan en Ajustes. Con ellos encendidos, el Aviso del Encargo del día no suena.
- Sin servidores: horas en `core/notify/Notices.kt`, textos en `NoticeTexts.kt` y `NoticeCraft.kt`, alarmas en `data/WorkshopNotices.kt`.
- **Prueba en el emulador** (`.github/scripts/avisos.sh`): 6 avisos reales seguidos en dos días simulados. Capturas en la rama `avisos-pruebas`.

## Novedades de la v0.12.2 (recompensas aunque no haya video)

- **Pistas y recompensas de estrellas.** Si AdMob no tiene video, no hay internet o el video no se puede mostrar, el juego da la pista o la recompensa igual, gratis y sin límite. Antes esperaba hasta 10 segundos y no daba nada.
- **Menos espera:** deja de esperar en cuanto AdMob dice que no hay video, y como máximo 5 segundos.
- Si el jugador cierra antes del final un video que sí se mostró, sigue sin recibirla.
- **Prueba en el emulador** (`.github/scripts/sinvideo.sh`): sin internet, pide una pista por video y una recompensa, y comprueba que llegan.

## Novedades de la v0.12.1 (Firebase encendido)

- Llega `app/google-services.json` del proyecto de Firebase **quintanilla-software**: desde esta versión el juego manda las estadísticas anónimas y los informes de cierres. Este archivo no es secreto (sus datos van dentro de cada APK), por eso está en el repositorio.

## Novedades de la v0.12.0 (AdMob listo para Play y Firebase)

- **IDs de AdMob en un solo lugar.** Los APK de prueba usan siempre los IDs de prueba de Google (así nunca se tocan los anuncios reales). La versión de Play toma los reales de `gradle.properties`: `admob.appId` y `admob.rewarded`. Si aún no están, sigue con los de prueba.
- **Firebase Analytics y Crashlytics.** Eventos anónimos de juego: `level_start`, `level_end` (salió o no, estrellas, movidas, par, si usó pistas), `pista` (gratis, reserva o video) y `video_recompensa` (pista o recompensa; completo, cerrado o sin video), más el idioma. Crashlytics manda los cierres inesperados con el nivel que se jugaba.
- **Se enciende solo con `app/google-services.json`** (se baja de la consola de Firebase). Sin ese archivo el juego compila y funciona igual, sin mandar nada.
- **Política de privacidad y Acerca de al día** en los 4 idiomas: ya dice que se usan estadísticas anónimas e informes de cierres de Firebase.

## Novedades de la v0.10.1 (una pista por video y «Tapar la tina»)

- **Una pista es un solo movimiento.** Si la pista es girar, la barra dice cuántos giros y el botón late, pero al completar los giros la pista se acaba: ya no muestra después el siguiente paso (teñir, doblar…). Para saber qué sigue hay que pedir otra pista (otro video, cuando ya no quedan gratis). Si la pista era otro movimiento y el jugador gira de más, sigue mostrando ese mismo movimiento, sin adelantar otro.
- **«Tapar la tina» al terminar un encargo:** tercer botón debajo de «Otra vez» y «Siguiente encargo» para dejar de jugar por ahora; vuelve a la portada con el avance guardado. También aparece si el encargo no salió. En los 4 idiomas.

## Novedades de la v0.10.0 (el Cuaderno del tintorero a la luz del candil)

- **Cuaderno rediseñado:** de noche, sobre la mesa de tablones del taller, el cuaderno son hojas de papel crudo cosidas con hilo de añil. Arriba se mece un candil de barro con su llama; su luz respira sobre el papel, cae polvo dorado y tres palomillas lo rondan. Tocar un espacio vacío deja caer una gota de añil que se abre en anillos (y una palomilla vuela a verla).
- **Tus números:** cada uno con su dibujo a tinta y su animación propia (la estrella gira, la llama tiembla, la gota cae en la tina, el cordón se amarra, la tela se dobla…). Al tocarlo, el número se vuelve a escribir contando desde 0.
- **Logros como muestras de tela clavadas con alfiler:** el añil sube en la muestra según el avance (con su ola), el dibujo de amarrado aparece al ganar el logro (antes se ve a lápiz) con costura dorada, y el avance es una costura de hilo con su aguja. Al tocar una muestra a medias se hunde, sale verde y se oxida a azul; una ganada gira y suelta chispas.
- **Cordel de 17 cuentas** (dorada, azul o cruda según el logro): tocar una cuenta lleva a su logro.
- Entre las hojas, un lápiz que rueda, un carrete que gira y unas tijeras que cortan. Con «Reducir movimiento» todo va más lento y las hojas no se ladean.
- Los números, los logros y los textos en los 4 idiomas no cambian.

## Novedades de la v0.8.0 (un lugar, un taller y una tela cada 30 niveles)

- **Mapa:** cinco lugares nuevos para que no se repita la noche de volcanes: el tiangue del pueblo (151–180), el invierno con lluvias (181–210), los cafetales de la neblina (211–240), Joya de Cerén y el azul maya (241–270) y las fiestas patronales (271–300). Cada uno con sus colores, su gente y su movimiento. Del 31 al 150 todo sigue igual. Después del 300 se repiten de la noche de volcanes a las fiestas.
- **Rangos nuevos:** Mayordomo, Maestro mayor, Sabio del añil, Guardián del azul y Leyenda del añil (antes decía «Gran maestro 2, 3…»).
- **Taller donde se juega:** del nivel 31 en adelante, cada página es otro interior de taller de teñido (junto a las pilas, a la orilla del río, el tendedero, de noche, la tienda del tiangue, en invierno, la hacienda de café, el bajareque maya y el día de fiesta). Por la ventana se ve el lugar del mapa. El taller de los niveles 1–30 no cambia.
- **Tina y tela:** cada página tiene su tina (pila de piedra, batea, tinaja, peltre, paila de cobre, vasija maya…) y su tipo de tela (dril, lino, rebozo de seda, telar de cintura, colcha de telar de pedal, henequén, yute, algodón de malacate y tela de gala). Los tres azules del tinte son los mismos, así que el juego se lee igual.
- «Lo lograste en **1 movida**» (antes decía «1 movidas»).

## Novedades de la v0.6.4 (pistas ilimitadas por video)

- **2 pistas gratis por nivel y después, ilimitadas por video.** Cuando se acaban las 2 del nivel (y las de reserva que se ganan con estrellas), el botón cambia a **▶ Pista**: cada video con recompensa visto completo da una pista más, sin límite y en todos los niveles (también en el Encargo del día). Si cierras el video antes o no hay internet, no se gasta nada y la barra lo dice.
- **No se cobra dos veces la misma pista:** si la pista ya está a la vista, tocar el botón otra vez no gasta otra ni pide otro video.
- **Pista de girar con el número de giros:** la barra dice «Toca ↻ Girar 3 veces seguidas» y el botón late con **×3**, que baja a ×2 y ×1 con cada toque. Girar es gratis, así que la pista sigue viva durante los giros y luego muestra el movimiento que sigue. Si giraste de más, la pista cuenta cuántos giros faltan para volver.
- **Pista de amarre sombreada:** la fila o columna donde va el cordón se pinta de dorado (en cualquier modo), además del cordón punteado y el dedo.
- Política de privacidad y Acerca de actualizadas: los videos solo salen cuando el jugador los pide, ahora también con «▶ Pista».
- Videos con los **IDs de prueba de Google** (como hasta ahora). Antes de publicar en Play hay que poner los IDs reales de AdMob.

## Novedades de la v0.6.3 (logo nuevo)

- **Logo «Tela en la tina»:** la tela colgada de su tendedero, teñida a medias en la tina, con la franja blanca del amarre y su moño. Es el ícono de la app (con versión monocroma para Android 13+) y aparece en Acerca de.
- **El nombre «Añil» sale teñido a medias** en la portada y en Acerca de: arriba crudo, abajo añil, con el borde del tinte ondeando, y la tilde de la ñ es el cordón.
- La CI graba clips del juego para el video promocional cuando el commit lleva `[video]` (rama `clips-anil`).

## Novedades de la v0.6.2 (amarre preciso, segunda vuelta)

- **La tela ya no se mece en el modo Amarrar.** Ese vaivén torcía un poco la tela y hacía que el cordón cayera un hilo más arriba o más abajo de donde ponías el dedo. Ahora, con Amarrar elegido, la tela queda quieta y derecha.
- **Se ven las líneas gruesas de cada fila y columna** mientras amarras, así sabes exactamente entre qué líneas cae el cordón.
- **Primeros niveles (1 al 15): línea punteada dorada donde va cada cordón.** Si pusiste uno en otro hilo, la línea sigue marcando el lugar correcto para que lo arrastres ahí.
- **Mover un cordón es más fácil y exacto:**
  - Se agarra tocando **cualquier parte de su fila** (o columna), no solo la cuerda.
  - Si mueves el dedo de lado a lado del cordón, lo corres; si deslizas a lo largo, haces un cordón nuevo (así puedes cruzar uno sobre otro).
  - El cordón **va siempre al hilo que queda bajo el dedo**, sin quedar a medias entre dos hilos y sin saltarse ninguno: vibra en cada hilo que pasa.
  - **Flechas doradas a los dos lados** de la tela marcan el hilo donde caerá, aunque el dedo tape el cordón.

## Novedades de la v0.6.1 (fondo vivo en Acerca de)

- **Acerca de tiene un fondo animado del añil**, elegante y en voz baja para que todo se lea: nubes de tinte que giran despacio en el agua índigo; franjas diagonales que ondulan como el **arashi** (tela amarrada en palo); **gotas de añil que caen y florecen** en anillos y rayos blancos como el amarrado **kumo**, y se apagan; **dos hilos dorados** que se tejen de lado a lado con un brillo que los recorre; **hojas de jiquilite** que bajan girando y pasan de verde a azul; y abajo la **superficie de la tina** con ondas, la flor cobriza y burbujas que suben. El fondo se corre un poco al desplazar la página (paralaje). No cambia nada más del juego.

## Novedades de la v0.6.0 (acerca de y amarre preciso)

- **"Un juego de Quintanilla Software" ahora es un enlace** (abajo en la portada, subrayado y con ›) que abre **Acerca de**:
  - El juego: nombre, versión y compilación, y qué es Añil.
  - **La ficha del estudio con la identidad de marca**: logotipo QS oficial sobre Grafito Núcleo, acento Lima Vector, borde Azul Pulso y la tipografía Inter; el lema "Ideas que cobran vida.", la descripción del estudio y El Salvador.
  - **Soporte** (quintanillasoftware@gmail.com, abre el correo con el asunto "Añil 0.6.0") y **sitio web** (quintanillasoftware.github.io).
  - **Tu privacidad**: resumen, la **política de privacidad completa dentro del juego** (lo que Google Play pide) y el enlace a la política en la web. Si la ley de tu región lo exige, aparece el botón **"Opciones de privacidad de anuncios"** (formulario de Google UMP).
  - **Créditos y licencias**: sonidos y dibujos hechos con código por QS, Lexend e Inter (SIL OFL 1.1, con el texto completo de las licencias), Google Mobile Ads y UMP, AndroidX (Apache 2.0) y el homenaje al jiquilite. "© 2026 Quintanilla Software. Todos los derechos reservados."
- **Amarrar es más preciso.** El hilo lo decide **donde apoyas el dedo**, no el centro del deslizamiento. En cuanto empiezas a deslizar, **la fila o columna exacta se marca en dorado** (en rojo si ahí no se puede) con una vibración corta; si cambias de dirección, cambia la marca. Al soltar, el cordón cae justo ahí.
- **Los cordones se pueden mover.** Apoya el dedo sobre un cordón puesto y arrástralo: **sigue a tu dedo a la velocidad que tú le des** y una marca dorada muestra el hilo donde caerá; **cada vez que pasa a otro hilo vibra**, así puedes contarlos. Salta los hilos que ya tienen cordón y no se sale de la tela. Al soltar se acomoda en su hilo. Mover un cordón no cuenta como movimiento y se deshace con ↶. (En los niveles guiados no se mueven, para no salirse de la guía.)
- La guía "Cómo jugar → Amarrar" y la ayuda de la herramienta explican lo nuevo.

## Novedades de la v0.5.0 (introducción, canal de añil, campesinos y taller vivo)

- **Introducción "de la mata al azul"** (unos 7 segundos, cada vez que se abre el juego; un toque la salta). Amanece sobre una pila de piedra; brota una mata de jiquilite que crece y suelta sus hojas; caen al agua y la tiñen de verde; una paleta bate la pila, sube la espuma cobriza y el agua se vuelve azul (la oxidación del añil). El añil se desborda y llena la pantalla con burbujas, y sale una manta con el nombre: las letras salen verdes y se vuelven azules con un destello. Al terminar, la portada sigue con el añil subiendo en la tina.
- **El mapa ya no es una cinta: es un canal de piedra con pilas.** Cada nivel es una **pila** cuadrada de piedra unida a la siguiente por un canal con su **compuerta de madera**. Al entrar al mapa, **el añil corre por el canal**: sale de la pila madre de abajo, avanza con su corriente, burbujas y espuma cobriza, la compuerta de tu siguiente nivel se levanta y **la pila se llena** (la punta llega verde y se vuelve azul). Si ganaste niveles desde la última vez, corre por todas las pilas nuevas. Las pilas ganadas tienen la tela que teñiste remojando en el añil, con ondas y sus estrellas; las cerradas están secas, agrietadas y con el número tallado.
- **Campesinos animados en el mapa**, con sombrero de palma, camisa de manta y pantalón (o falda) teñido de añil, distintos en cada lugar: en el campo **cortan jiquilite con el corvo** y lo **cargan a la espalda**; en las pilas **baten el añil con la paleta** y cargan cántaros; en el río **enjuagan telas**; en el tendedero las **cuelgan**; de noche caminan con **farol**. Caminan de ida y vuelta y se dan la vuelta en cada punta.
- **El taller se mueve mientras juegas:** un ayudante pasa detrás de la tina con telas o un cántaro, un gato en la ventana mueve la cola y parpadea, una golondrina cruza bajo las vigas, sale vapor de los cántaros, pasan nubes por la ventana y, afuera, un campesino con su carga de jiquilite. Es solo el fondo: no toca el juego y son pocas figuras.
- Arreglo: el mapa a veces abría con tu nivel tapado por la barra de arriba; ahora espera a tener su largo y centra tu pila.

## Novedades de la v0.4.0 (portada viva, mapa de la cinta, guía completa y recompensas)

- **La tina por dentro, en la mitad de abajo de la portada.** Al abrir el juego el añil **sube como un refresco servido**: burbujas en hilera y una corona de espuma cobriza (la "flor" del añil) que se infla y luego se asienta. Después la tina respira: el nivel sube y baja, cada 11 segundos **fermenta** (más burbujas y la flor se esponja), nubes de tinte giran despacio, rayos de luz entran por la superficie, **hojas de jiquilite se hunden soltando su azul** y una **tira de manta baja, se hunde, sale verde y se oxida a azul** con sus gotas. Si tocas el líquido hace onda y suelta burbujas. Los botones son sólidos y los textos pequeños llevan un fondo suave, así todo se lee siempre.
- **El mapa de niveles es "la cinta del tintorero".** Los niveles están cosidos sobre una cinta de manta que sube serpenteando por los lugares del oficio, cada página con su luz del día: **el campo de jiquilite** (mañana, matas y mariposas), **las pilas de fermento** (tanques que burbujean), **el río del enjuague** (corriente y piedras), **el tendedero del obraje** (atardecer, telas al viento) y **la noche de los volcanes** (estrellas, fumarolas y luciérnagas). Cada lugar empieza con su letrero de madera.
  - **El añil sube por la cinta conforme avanzas:** al volver de un nivel ganado, el tinte trepa hasta el siguiente botón, la punta sale verde y se vuelve azul, y un brillo recorre lo ya teñido.
  - Cada nivel ganado muestra **la tela que teñiste** (un muestrario de tus encargos) con sus estrellas. El nivel que toca es tela cruda con borde dorado y **una aguja que cose**. Los cerrados son **botones de madera** cosidos a la cinta. Los retos "sin girar" llevan una etiqueta de barro.
  - Al tocar un nivel, la tela se hunde y se abre; si está cerrado, el botón tiembla y te dice cuál terminar. Arriba, la página siguiente espera **envuelta y amarrada**.
- **"Cómo jugar" es ahora la guía del taller:** 15 capítulos, uno por herramienta, cada uno con su dibujo animado: teñir, desatar y abrir, doblar, girar, pistas, estrellas y par, deshacer y reiniciar, tonos de azul, amarrar, doblez en diagonal, recompensas, encargo del día, teñir entre dobleces, todo junto y reto sin girar. **Se van abriendo** al llegar al nivel donde la herramienta empieza a importar, los nuevos se marcan, y 8 de ellos tienen **video** (la mano lo hace por ti; el video recorre todos los que tengas abiertos). Cuando un nivel estrena herramienta, arriba aparece "Nuevo en la guía: amarrar · Ver cómo", y al terminar el video vuelves al mismo nivel.
- **Las estrellas sirven para algo: recompensas del taller.** Cada cierta cantidad de estrellas se abre un **fardo** (en el mapa, a un lado de la cinta). Se recibe al **ver un video corto**:
  - 9 ★ manojo de jiquilite (2 pistas de reserva) · 21 ★ **el torogoz** · 36 ★ 3 pistas · 54 ★ **telar de cintura** · 75 ★ 3 pistas · 99 ★ **flor de izote** · 126 ★ 4 pistas · 156 ★ **marimba** · 189 ★ 4 pistas · y luego 5 pistas cada 45 ★.
  - Los adornos aparecen en el patio de la portada y en el taller, y se mueven: el torogoz mueve la cola como péndulo, la lanzadera del telar va y viene, el izote se mece y las teclas de la marimba se encienden.
  - Las **pistas de reserva** se usan cuando se acaban las 2 del nivel ("Pista · reserva 3").
  - Para motivar las 3 estrellas: al ganar, la tarjeta muestra cuánto falta para la siguiente recompensa, y si la alcanzaste te lleva a abrirla. El mapa tiene abajo la barra de estrellas, y la portada avisa "¡Tienes una recompensa!".
- **Anuncios:** Añil no tenía anuncios. Se agregó el mismo SDK de Constelia (AdMob Next-Gen y aviso de consentimiento UMP), **solo con videos con recompensa** y solo cuando el jugador toca "Mira un video". Usa los **IDs de prueba de Google** (en `ads/AdService.kt` y en `AndroidManifest.xml`): hay que cambiarlos por los de la cuenta de AdMob antes de publicar. Sin internet no hay video y la recompensa espera.
- La CI también compila las ramas de trabajo (`claude/...`) y deja el APK en la rama `apk-pruebas`; `apk` sigue siendo solo de `main`.

## Novedades de la v0.3.0 (taller, video tutorial y niveles sin fin)

- **Video tutorial "Cómo jugar"** (botón en la portada; se abre solo la primera vez que tocas *Jugar*). Una mano invisible juega 4 ejemplos, de sencillo a complejo, con la misma guía de las pistas (dedo, flecha dorada y tela fantasma). La tela real se dobla, gira, amarra, hunde y abre, y cada paso lleva su explicación:
  1. **Sencillo:** doblez horizontal y teñir (dos franjas simétricas).
  2. **Doblez vertical y girar** (dos franjas a los lados).
  3. **Diagonal y dos tonos** (triángulo y dos inmersiones).
  4. **Complejo:** dos dobleces, cordón, inmersión completa, giro e inmersión corta.

  Tiene botones para ir atrás, pausar, adelantar y **¡Ahora yo!**, que lleva a jugar.
- **El taller de teñido:** el juego ya no está sobre un fondo azul. Detrás de la tina hay una pared de adobe con repello y grietas y vigas de madera en el techo. Por la ventana pasa una rama movida por el viento y entran **rayos de sol con polvo flotando**. Hay un cordel con telas teñidas que se mecen y un estante con **cántaros de barro** y un manojo de **jiquilite**.
- **Tina honda con los controles encima:** el tinte empieza a media pantalla y llega hasta abajo. Los botones flotan sobre el depósito, que se ve a través de ellos. La tina tiene duelas de madera y aros de hierro. Si hundes la tela más de lo que cabe, **toca el fondo y se pliega hacia arriba** como tela real, con sombra en el pliegue. Antes atravesaba la tina.
- **Portada viva:** es el patio del obraje en la mañana, con cielo, sol que respira, nubes y pájaros que cruzan, dos volcanes y una fumarola. Las **ráfagas de viento** se ven como rachas blancas y levantan hojas que vuelan girando. Las telas del lazo se sacuden más o menos según el viento, las matas de jiquilite se mecen y abajo está la tina con su flor cobriza.
- **Niveles sin fin, en páginas de 30:** *1–30 Aprendiz*, *31–60 Oficial*, *61–90 Tintorero*, *91–120 Maestro*, *Gran maestro* y luego *Gran maestro 2, 3…*. La página siguiente se abre al pasar el último nivel de la actual. La dificultad sigue subiendo: telas de 10×10 desde el nivel 61, hasta 5 dobleces, 3 cordones y 4 inmersiones.
- **Retos distintos:** el último nivel de cada decena desde el 40 es un **Reto: sin girar** (con su etiqueta; el botón Girar se apaga).
- **Estrellas más llamativas:** cada estrella entra girando con rebote, suena su propia nota de marimba (más aguda cada vez), lanza un anillo y chispas, y queda con un aura dorada que respira. Con 3 estrellas cae **confeti de tela**, índigo y dorado.
- Los textos sobre el lienzo ("2 filas", "hasta aquí") ya usan la letra del juego.

## Novedades de la v0.2.1 (tutorial interactivo y pistas)

- **Empieza en el nivel 1.** El progreso guardado por la v0.1.0 era de la mecánica anterior (verter tintes) y hacía que el juego arrancara en el nivel 8 con 18 estrellas. Ahora el guardado tiene versión 2 y el progreso viejo se descarta; solo se conserva el ajuste de sonido. En la portada el botón dice **Jugar** la primera vez, y las estrellas se ven dentro de *Niveles*.
- **Niveles 1 y 2 guiados paso a paso, como en los juegos de caramelos:**
  - El botón que hay que tocar **destella** (late y se rodea de dorado): primero el modo (*Teñir*, *Doblar*...), al final **Desatar y abrir**.
  - Sobre la tela, un **dedo animado** recorre una **flecha dorada** en la dirección exacta del gesto, y una **tela fantasma** muestra el doblez que va a pasar.
  - Para teñir aparece una **línea dorada punteada "hasta aquí"**: hay que hundir la tela hasta ese punto.
  - La barra de arriba se pinta de dorado y dice en una frase qué hacer. Solo se acepta el paso indicado; si haces otro, te dice "Sigue la flecha dorada".
- **Pistas (desde el nivel 3):** botón **Pista · 2** junto al mensaje. Cada nivel trae **2 pistas**; tú decides si las usas y cuándo. Al tocarla, el siguiente movimiento del maestro se muestra en bucle, como un video: dedo, flecha y tela fantasma; para amarrar, el cordón punteado; para girar, destella *↻ Girar*. La pista dura un movimiento. Si te desviaste del camino, la pista te regresa al último paso correcto y te lo dice.
- **El tutorial explica las pistas:** en el nivel 3 el botón *Pista* destella y el mensaje explica que hay 2 por nivel y que tú decides cuándo usarlas. La primera es gratis y hay que probarla.
- En los niveles guiados no hay *Deshacer* (no hace falta). El cordón fantasma, la flecha y la línea dorada se dibujan sobre la tina para que se vean bien.

## Novedades de la v0.2.0 (identidad propia)

La v0.1.0 era un "ordena colores" como cualquier otro. La v0.2.0 cambia por completo la mecánica, el dibujo y el sonido. Ahora el juego se basa en cómo se tiñe de verdad con añil.

**Cómo se juega.** Cada nivel es un **encargo** (por ejemplo, "Encargo de doña Rosa: un rebozo") con un diseño de tela. Para lograrlo:

1. **Doblar:** desliza el dedo sobre la tela. A los lados, arriba o abajo dobla por la mitad; en diagonal la dobla en triángulo. El doblez se anima como tela de verdad: la solapa se levanta, proyecta sombra y cae sobre el resto.
2. **Amarrar:** desliza a lo largo de la tela para atar un cordón en una fila o columna. Donde aprieta, el tinte no entra (franjas blancas). Una vez amarrada ya no se dobla.
3. **Teñir:** arrastra la tela hacia la tina. Entre más la hundes, más filas se tiñen; una guía dorada marca la profundidad. Cada inmersión oscurece el azul (3 tonos). El tinte atraviesa todas las capas dobladas.
4. **↻ Girar** no cuenta como movida y sirve para teñir otro borde. **↶ Deshacer** y **Reiniciar** siempre están.
5. **Desatar y abrir:** los cordones se sueltan y la tela se desdobla doblez por doblez, al revés de como la doblaste. Ahí aparece el dibujo.

Hay **par** (las movidas del maestro): 3 estrellas en el par o menos, 2 hasta par + 2 y 1 si se logra con más. Si no coincide, se marcan en dorado los cuadros distintos.

**Lo que no tiene ningún otro juego del género:**
- **La oxidación real del añil.** La tela sale de la tina **verde amarillento** y en segundos se vuelve **azul** frente a tus ojos, con un brillo. Así pasa en los obrajes: el añil se fija al contacto con el aire.
- **Pensar al revés.** El diseño se ve completo hasta abrir la tela, así que hay que imaginar cómo se desdobla. Es el amarrado y doblado tradicional (como el *shibori* japonés o el *amarrado* de los talleres salvadoreños) convertido en puzle de lógica.
- **La tina viva.** La tela cuelga y se mece. La tina tiene la espuma cobriza que el añil forma en la superficie (la "flor"), burbujas que suben, ondas al hundir, gotas que saltan y la tela que gotea al salir. El celular vibra al doblar y en cada fila que se hunde.
- **Sonido propio, nada de Constelia:** agua (chapuzón, "glup" y burbujas), roce de algodón al doblar, cuerda pulsada al amarrar y **marimba** en Sol mayor, con **redobles** al ganar, como la marimba centroamericana. De fondo, agua quieta y una marimba lejana que toca frases cortas que nunca se repiten.

**Contenido:**
- **6 niveles guiados.** Cada uno enseña una idea: teñir, doblar, girar, degradado con dos inmersiones, amarrar y doblez en triángulo.
- **Niveles infinitos generados con semilla:** de tela 6×6 a 8×8 y de 1 a 4 dobleces, con diagonales, cordones e inmersiones entre dobleces. Se aceptan solo si **ninguna acción sobra**, así el par es exigente.
- **Encargo del día:** el mismo para todos en la misma fecha, con racha de días.
- **Pantalla de niveles** con estrellas.
- **Portada animada:** tres telas de encargos reales secándose en un lazo que se mecen y ondulan con el viento, sobre la tina.
- Icono nuevo: tela teñida por dobleces con la franja blanca del amarre y su cordón.
- Textos en **español e inglés**.

**Código:**
- `core/Cloth.kt`: la tela como pilas de cuadritos, dobleces (con su recta, para animarlos), giro, amarres e inmersiones. Todo inmutable, así deshacer es volver al estado anterior.
- `core/Orders.kt`: niveles guiados, generador con semilla, Encargo del día y regla de estrellas.
- `core/Synth.kt`: el sonido nuevo (marimba, redoble, agua, tela y cuerda de Karplus-Strong).
- `ui/ClothStage.kt`: la tina y la tela animadas, y los gestos.
- `ui/Screens.kt`: portada, niveles, juego y resultado.
- 15 pruebas en `core/src/test`. Entre ellas: cada doblez conserva todos los cuadritos, el amarre resiste el tinte, el doblez diagonal es simétrico, 114 niveles generados se resuelven con su solución, ninguna acción sobra, los niveles son deterministas y los sonidos suenan sin saturar.

**Se quitó** la mecánica de verter tintes (Board, Solver, Generator y Progression de la v0.1.0) y los sonidos copiados de Constelia. El guardado de la 0.1.0 se conserva: el progreso del camino viejo sirve como desbloqueo de niveles.

Pendiente para la v0.3.0: anuncios (AdMob con el contrato de Constelia), fichas de los tintes que se desbloquean (empezando por el añil salvadoreño), Firebase Analytics y más tintes (cochinilla, achiote) para encargos de dos colores.

## Historial

### v0.1.0 (primer nivel jugable, mecánica reemplazada en la v0.2.0)

- **App Android (`:app`)**, paquete definitivo `com.quintanillasoftware.anil`, minSdk 24, targetSdk 36.
- **Portada:** Jugar el Camino de niveles, tarjeta del **Tinte del día** (número, racha, mejor resultado de hoy), estrellas totales y ajustes de sonido y de dibujos de color.
- **Juego:** tinas de vidrio dibujadas con código, tocar una tina y luego dónde verter, la tina elegida sube y se marca en dorado. Contador de movimientos y **par** a la vista. **Deshacer** (devuelve el movimiento) y **Reiniciar**.
- **8 tintes naturales:** añil, cochinilla, achiote, nogal, palo de Campeche, cúrcuma, granza y verde de gualda y añil. Cada uno con su **dibujo** (puntos, rayas, cuadros...) para jugar sin depender del color; se puede apagar.
- **Resultado:** estrellas (3 = par perfecto, 2 = hasta un 25 % más), siguiente nivel o reintentar. En el Tinte del día, **compartir** un texto como `Añil #8 · 17/15 mov. · ★★☆`.
- **Camino de niveles:** de 3 tintes al empezar hasta 8 a partir del nivel 91; todos generados con semilla y par calculado.
- **Sonido sintetizado** (copiado de Constelia): campanas al verter, más agudas cuanto más se llena la tina, y activación al ganar.
- **Guardado** local atómico (`save.json`), con copia de seguridad de Android.
- **Textos en inglés y español** (según el idioma del teléfono).
- **CI:** pruebas de `:core`, APK debug, prueba de instalación encima de la versión anterior, recorrido con capturas y publicación en la rama `apk`.

Pendiente para la v0.2.0: anuncios (AdMob con el contrato de Constelia), tutorial de 3 pasos, pedidos de tela, fichas de los tintes y Firebase Analytics.

### v0.0.1 (8 de diciembre de 2026)

- Módulo `:core` (Kotlin puro, sin Android) con:
  - `Board`: la regla base (verter solo sobre el mismo tinte o en tina vacía, se vierte el bloque que cabe).
  - `Solver`: búsqueda en anchura que calcula el **par óptimo** (mínimo real de movimientos) y una solución.
  - `Generator`: niveles con semilla, solución garantizada y par calculado; semilla del **Tinte del día**.
  - `Rng`: copiado de Constelia (SplitMix64, mismo resultado en todos los teléfonos).
- 10 pruebas en `core/src/test`, entre ellas: el par coincide con una fuerza bruta sin podas y 1.000 niveles se generan con solución.
- CI de GitHub Actions que corre las pruebas en cada cambio.

Validación del algoritmo (réplica en Python, 1.000 niveles, capacidad 4, 2 tinas vacías):

| Tintes | Par mínimo | Par medio | Par máximo |
|---|---|---|---|
| 4 | 7 | 11,4 | 15 |
| 5 | 11 | 14,7 | 18 |
| 6 | 14 | 18,0 | 21 |
| 7 | 17 | 21,4 | 25 |

## Probar

```
./gradlew :core:test          # lógica
./gradlew :app:assembleDebug  # APK de prueba
```
