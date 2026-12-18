## v2.15.0 — Compresión adaptativa con presupuesto real de bytes
- La lectura secuencial y la vista rápida conservan hasta 120 cuadros según memoria. La exportación ya no falla solo por exigir que todos entren en 500 KB: analiza varias configuraciones de detalle/calidad, combina cuadros idénticos, codifica rectángulos visibles independientes cuando hay transparencia y calcula el costo real de cada fotograma ANMF.
- Si no caben todos los cuadros, elige una secuencia equilibrada dentro del presupuesto real, manteniendo la duración total exacta y los reposos largos (como el final de ¡Grito!) siempre que el presupuesto permita separados. El resultado final conserva el lienzo 512 × 512 y se reproduce con el mismo reloj; el audio no cambia. El editor informa cuántos cuadros se exportaron, sin afirmar que no se descartaron.
- Validación del archivo, duraciones RIFF y límite de tamaño antes de guardar. Pruebas JVM de 120 cuadros/8,73 s, reducción a 85 bajo un presupuesto de prueba, reposos, tamaños variables y duraciones. El peso, la calidad y la fluidez del video observado quedan por comprobar en Android real.

## v2.14.0 — Reproducción original recuperable y lectura secuencial
- Reproductor original: no se pierde la referencia al cambiar de herramienta. Se vuelve a vincular cuando Android recrea la superficie; las búsquedas y solicitudes de reproducción se conservan durante la preparación. Recuperación acotada de búsquedas sin respuesta y restablecimiento de botones; no se reinicializa el recorte ni el borrador al volver a Recorte.
- Video: decodificación secuencial por PTS reales desde el cuadro de sincronización previo. Se muestrea el cuadro visible en cada instante, conservando la duración del tramo y evitando búsquedas aleatorias repetidas. Hasta 120 cuadros según memoria, con intervalos objetivo de 42 ms; si el dispositivo no expone YUV compatible, se conserva el lector anterior de 60 cuadros. Color y rotación del video respetados en el nuevo camino; HDR usa lector del sistema.
- Se diferencian explícitamente la duración del sticker y el tiempo de procesamiento. Pruebas de muestreo VFR, bordes, tramo de 8,73 s y presupuesto de memoria; decodificación y recuperación en Android físico pendientes de validar con el original observado.

## v2.13.0 — Fluidez de videos y tiempos exactos
- Todos los editores de medios (video, GIF, WebP, imágenes animadas y capas) usan la codificación que conserva los fotogramas ya preparados. No hay reducción silenciosa de FPS durante la compresión. Si no entra en 500 KB, reduce primero calidad y luego detalle espacial, manteniendo 512 × 512; si sigue sin entrar, pide un tramo más corto o una composición más simple.
- Video y GIF: muestreo equilibrado dentro del límite anterior de 60 fotogramas por tramo, sin un último cuadro demasiado breve. Velocidad, cortes de subtítulos, rectángulos y capas mantienen duración total exacta, repartiendo los intervalos demasiado cortos (preferencia de 20 ms cuando es posible, mínimo 8); no se eliminan imágenes compuestas ni se agrega tiempo al audio.
- Comprobar resultado final decodifica los fotogramas reales del WebP sin remuestreo temporal y los reproduce con el mismo reloj de la vista rápida. Muestra cantidad de cuadros conservados, avisa si se optimizó el detalle visual o si solo la vista previa usa menor resolución por memoria.
- Pruebas JVM de intervalos equilibrados, velocidades, subdivisiones de subtítulos y conservación exacta de la secuencia RIFF/ANMF; validación de límites y presupuesto de memoria. Comparación de los dos videos observados por el usuario pendiente en Android real.

## v2.12.0 — Grito breve y movimiento fiel en la exportación
- ¡Grito! comienza al 12% del tamaño elegido, crece con aceleración suave durante 240 ms, sacude brevemente con energía decreciente hasta 640 ms y permanece quieto el resto del bucle. Intervalos de 40 ms durante el movimiento y un único fotograma de reposo; el audio y la duración del sticker no estiran las fases activas. Se conserva el identificador de efecto.
- Solo texto y el efecto ¡Grito! aplicado a imágenes fijas: exportación con todos los fotogramas y tiempos preservados; primero se reduce la calidad de compresión y, si no alcanza, el detalle espacial, nunca los cuadros de movimiento. El resultado sigue siendo WebP 512 × 512 dentro de los límites existentes. Si no entra, se informa en lugar de exportar una animación ralentizada.
- Comprobar resultado final decodifica los cuadros reales del WebP ya comprimido sin el muestreo del importador, con el mismo reproductor de reloj de la vista rápida. Verifica duraciones ANMF una por una y avisa si se optimizó el detalle. Audio independiente, mismos efectos de voz.
- Pruebas JVM de crecimiento, golpe, amortiguación, reposo y tiempos invariantes de 1 a 9,8 s; verificación RIFF/ANMF y duración total. Comprobación audiovisual en Android real pendiente.

## v2.11.0 — Texto unificado y lienzo libre
- Videos, GIF y WebP animados: un único sistema de frases por momentos y subtítulos automáticos. Frase en todo el tramo usa los mismos controles de color, fuente y posición; una frase única de tramo completo se ajusta al cambiar el recorte o velocidad. Borradores con texto fijo anterior se convierten a esa frase; si ya tenían diálogos, se conserva el resultado anterior (prioridad de diálogos). Fotos fijas conservan su texto opcional.
- Solo texto: lienzo cuadrado 512 × 512, arrastre y pellizco, restablecer al centro y tamaño inicial, posición/escala persistidas en borradores. Vista en directo y render utilizan el mismo encuadre y límites, con espacio para los efectos animados.
- Contorno de contraste más grueso, relieve tridimensional diagonal más profundo y sombra realmente difuminada, con tres ajustes independientes. Los borradores previos usan valores medios reforzados.
- Pruebas JVM de ubicación, ampliación, límites y relación de aspecto. Prueba táctil y valoración visual en Android real pendientes.

## v2.10.0 — Onda editable, grito y animación por momentos
- Recorte interactivo sobre la onda de audio en ambos editores: inicio cian, final rosa, arrastre del intervalo completo y toque fuera para recolocar. Ventanas de hasta 24 s, exploración/acercamiento; cache de picos por ventana y no por gesto. Respeta límites de audio importado, velocidad y retraso, y permite recortar el audio original dentro del tramo del video. Guardado en borradores compatible con rangos anteriores. Barras de respaldo para fuentes sin duración conocida.
- Efecto ¡Grito! con anticipación, golpe de escala inmediato, sacudidas alternadas y giro, manteniendo la figura dentro del lienzo. Disponible en Solo texto y animación de imagen.
- Animación por momentos en cada capa: hasta 16 puntos con posición, tamaño, giro y opacidad; interpolación suavizada, acceso directo al instante, eliminación de puntos y duración de composiciones estáticas. Guarda puntos en borradores y utiliza la misma transformación para lienzo y exportación. Compatible con rostro previamente vinculado; antes de revincular o quitar seguimiento se pide quitar los puntos para evitar cambiar sistemas de coordenadas.
- Pruebas JVM de límites, desplazamientos, interpolación, inmutabilidad, duración, opacidad e identificadores previos. Prueba táctil en Android real pendiente.

## v2.9.0 — Subtítulos y transformador de voz
- Subtítulos automáticos en Texto > Diálogo por momentos. Reconocimiento Vosk en español con tiempos por palabra, sobre el recorte del video original (aunque esté silenciado) o el sonido seleccionado. Modelo pequeño Apache 2.0 de aproximadamente 39 MB, descarga HTTPS única desde https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip y después uso local. No se envía audio. Las frases son editables, ordenadas, sin solapamientos, respetan velocidad y retraso seleccionados; si cambia el tramo o velocidad, regenerar. Conserva las frases previas ante error/cancelación o ausencia de diálogo y permite deshacer si se reemplazan.
- Transformador de voz en Sonido de ambos editores: Original, Gigante, Helio, Ardilla, Robot, Megáfono, Fantasma, Monstruo; intensidad regulable. Efectos DSP locales, pitch con granos solapados, conservan duración y retraso. Escucha del recorte y guardado en Mis audios emplean los mismos efectos; ajustes persistidos en borradores. No clona voces. Se mantiene el límite de Opus y la compatibilidad existente.
- Pruebas JVM de duración/identidad del audio y agrupación de palabras/velocidad/retraso del diálogo. Primera descarga, precisión del diálogo y acabado de las voces pendientes de validar en Android real.

## v2.8.0 — Seguimiento de rostros y preparación de capas
- Modelo facial ML Kit incluido en APK: análisis local de fotogramas del tramo, selección visual del rostro de referencia (incluye múltiples rostros) y vínculo 2D de una capa independiente. Sigue posición, tamaño y rotación en el plano; tamaño y giro opcionales. El ajuste manual se interpreta relativo al rostro. No identifica personas ni realiza intercambio facial generativo.
- Trayectoria en coordenadas temporales del material original, almacenada en borradores; cambios de texto, capa, zoom, posición, velocidad o encuadre no repiten la detección. Se pueden acortar tramos dentro del análisis; al extenderlos se pide reanalizar. Interpolación de pérdidas breves y ocultamiento si se pierde un rostro por más tiempo. Evita migrar entre IDs en clips con múltiples rostros.
- Barra temporal en Capas aunque la capa sea fija, vista rápida y exportación comparten la transformación. Fijar la capa al quitar seguimiento.
- Edición de imagen fija dentro de Capas: recortar por rectángulo, separar persona u objeto con el motor existente y ajustar a la transparencia. La copia editada se guarda en el borrador sin alterar el original.
- Conserva las mejoras de rendimiento: reutilización de fotogramas cuando hay memoria y sin inferencia repetida durante la composición. Pruebas JVM de selección, pérdidas, cruces, interpolación, rotación y transformación. Validación visual con videos reales pendiente.

## v2.7.0 — Colecciones editables, voz y animaciones
- Editar contenido permite seleccionar varios stickers para quitar del pack, sin modificar Mis stickers ni otros packs. IDs de archivo de los restantes y audios intactos; índice explícito compatible con packs antiguos, próximo identificador monotónico y revisión incrementada. El tray y el ID del pack no cambian. Se conserva al menos uno; WhatsApp puede exigir tres.
- Solo texto: grabación de voz local de hasta nueve segundos, recorte, volumen, retraso, escucha y guardado en Mis audios. Animaciones de hasta 9,8 s, ajuste automático de duración si la voz grabada es más larga.
- Nuevos efectos de texto e imagen fija: impacto cómic, glitch RGB, neón eléctrico, revelado láser, giro 3D, estela fantasma y explosión pixel. Fondo transparente conservado salvo el fondo elegido. Los borradores antiguos mantienen su efecto histórico como opción adicional.
- Solo texto utiliza la vista rápida de fotogramas y compresión diferida de la 2.6.1, con comprobación opcional del resultado definitivo. Hasta 60 fotogramas, exportación adaptativa y validación WhatsApp.

## v2.6.0 — Composición multicapa (17/12/2026)
- Se reemplazaron las pestañas del editor por tarjetas sin iconos compuestos y de altura adaptable, con padding superior/inferior independiente.
- Packs y stickers: cambio de nombre desde el menú de tres puntos. Se conserva ID, archivos de imagen/audio y favoritos; se notifica el cambio de metadata de packs a WhatsApp. Se retiró Crear copia XL de las opciones.
- Composición libre desde Crear, o pestaña Capas dentro del editor de medios. Cinco capas adicionales (máximo tres visuales) sobre el original: imágenes/GIF/WebP/videos de galería, stickers guardados y texto editable con estilos/fuentes. Ajustes individuales de posición, tamaño, rotación, opacidad, orden y visibilidad.
- Animaciones de capas: primeros diez segundos del archivo, repetición dentro del tramo principal; una base estática adopta la duración de la capa animada más larga. El audio sigue siendo el de la sección Sonido. El recorte inteligente del editor original se mantiene; se puede convertir primero el video recortado en sticker transparente y usarlo como capa.
- Los borradores incluyen archivos y propiedades de capas; los anteriores siguen siendo compatibles. Capas adicionales de video se decodifican a resolución acotada para limitar memoria. Se conserva el formato final WhatsApp de 512 × 512 y 10 s máximo.

## v2.5.0 — Biblioteca visual y borradores (16/12/2026)
- Editor: se conservan los márgenes entre tarjetas al moverlas a secciones, con separación del lienzo, campos y barra inferior.
- Mis stickers: grilla de miniaturas estáticas con reproducción bajo demanda, búsqueda por nombre (sin distinguir acentos), favoritos persistentes y filtros animados, estáticos y con audio. Carga de 24 en 24.
- Packs: vista compacta de cuatro miniaturas, expansión y selección visual con compatibilidad de tipo y límite de 30.
- Borradores manuales desde los dos editores: conservan el original local, texto, recorte, velocidad, color, tipografía, fondo, animación, diálogo, rectángulo, audio y ajustes correspondientes. Un proyecto reabierto se puede guardar sobre sí mismo. Los stickers exportados no se modifican al editar/borrar un borrador. Los proyectos se almacenan en el dispositivo (no se incluyen todavía en el respaldo ZIP de packs).
- La composición multicapa con medios independientes queda para una próxima versión. Se conserva el motor de conversión y de recorte inteligente.

# Sirena Stickers

Android 9+, v0.3.0. Importación local de packs WebP, previsualización animada, exportación ZIP y alta en WhatsApp. Confirmado por el usuario en v0.1.0: animación y transparencia correctas; la colección XL mejora el tamaño.

## Novedades
- Eliminar una colección local con confirmación. Consulta el estado en WhatsApp y Business, guía al usuario para quitar el pack desde Mis stickers y permite borrarlo solo de Sirena si lo desea.
- Guardar ZIP de cada colección.
- Catálogo remoto: enumera los ZIP de catalog/packs en main, comprueba integridad (Git blob SHA), valida y guarda cada versión por separado. No instala automáticamente en WhatsApp.
- Sin cuentas ni servidor propio. Internet se usa solo cuando el usuario consulta o descarga del catálogo.
- La API pública de WhatsApp documenta alta y consulta de estado, no una operación de baja remota. No se borran chats, favoritos ni caché de WhatsApp.

## Taller (v0.3.0)
- Crea un pack nuevo a partir de 3–30 videos, GIF, imágenes o WebP. Videos/GIF: tramo común de 1–3 segundos a 10 fps; WebP conserva la duración (hasta 60 cuadros).
- Fondo verde opcional (chroma key simple, no segmentación IA), encuadre XL común a toda la animación y salida WebP compatible. La compresión puede reducir calidad; si no entra en el límite se solicita un tramo más corto.
- Crear copia XL de packs existentes sin modificar el original. Si ya ocupa casi todo el lienzo, conserva los bytes originales.
- No incluye aún texto personalizado, vista previa del recorte ni edición individual; se valida y previsualiza el resultado en la colección creada.
- Procesamiento local, no sube imágenes ni videos.

## Firma de la APK
La v0.1.0 se compiló con firma debug del runner, que puede variar. NO desinstalar antes de conservar los ZIP. Si Android rechaza la actualización, respaldar los ZIP y reinstalar Sirena (no WhatsApp). La firma persistente se configura mediante secretos del repositorio SIRENA_KEYSTORE_B64, SIRENA_KEYSTORE_PASSWORD, SIRENA_KEY_ALIAS y SIRENA_KEY_PASSWORD. Guardar una copia privada del keystore. Sin ellos se genera APK debug temporal, no apta para garantizar futuras actualizaciones.

## Catálogo
Subir un ZIP (3–30 WebP compatibles, todos estáticos o todos animados) a catalog/packs, con un nombre ASCII de letras, números, guiones y guiones bajos. La aplicación lo descubre al tocar Buscar colecciones. No incluir datos privados: el repositorio es público. Los archivos gráficos del pack XL y las fichas maestras todavía no están subidos. Ver character/IDENTIDAD.md.

## Pruebas
En GitHub Actions descargar el artefacto. Probar en Android alta, borrado local, consulta de estado, eliminación manual en WhatsApp y descarga desde catálogo. Taller inicial: prueba pendiente en Android real.

Referencia: https://github.com/WhatsApp/stickers/tree/main/Android

## v0.3.1 — stickers individuales
El taller selecciona un único video, GIF o imagen. Guarda WebP en Mis stickers, con vista previa, exportación y eliminación local. No obliga a crear una colección. Para WhatsApp, la integración de packs sigue requiriendo 3–30: permite seleccionar creaciones individuales o crear una copia de un pack existente con un sticker adicional. Los originales permanecen intactos. Falta probar conversión y nueva interfaz en Android real. La firma persistente sigue pendiente de configuración.

## v0.4.0 — taller visual y texto
Selección de archivo primero; vista original, controles deslizantes de inicio/duración (video y GIF), reproducción del tramo de video sin sonido, fondo verde opcional, texto de hasta 140 caracteres con degradado/relieve, cuatro paletas, tres posiciones y tamaño. Vista previa del WebP final con fondo ajedrezado y tamaño de archivo, guardar solo después de generar; cambios invalidan la vista previa. Las variantes de stickers individuales preservan el original. GIF muestra la animación original completa; el resultado respeta el recorte. WebP animado conserva duración. Texto superior/inferior reserva espacio, centro superpone. Sin IA de eliminación de fondos complejos. Pendiente prueba en dispositivo y firma fija.

## v0.4.1 — Solo texto
El taller incluye una entrada independiente para crear frases sin archivo base. Cuatro paletas, tres familias tipográficas del sistema, tamaño, posición, borde oscuro, relieve y sombra opcionales. Estático o animado (pop, rebote, pulso, vibración, entrada lateral, brillo), 1–3 s a 10 fps. Exporta WebP transparente 512 × 512 mediante el codificador y los límites existentes; la vista previa muestra los bytes reales. Se guarda en Mis stickers y puede exportarse o incorporarse a packs compatibles. Prueba en Android pendiente; firma persistente aún no configurada.

## v0.5.0 — Biblioteca y laboratorio local
Importar videos base al almacenamiento privado, conservarlos sin conexión, reutilizar con el taller y exportar copia. El video de aplausos se importa manualmente; no se publica en el repositorio. Laboratorio experimental de personaje vectorial (no idéntico a la mascota original): movimientos de brazos, rostro y cabeza calculados independientemente, vista en vivo, exportación WebP de 2 s con 15 fps y reducción a 10/8 fps si excede límite. Tres gestos, ritmo, sonrisa, parpadeo, vestimenta y texto. Pendiente prueba en dispositivo y adaptación del personaje definitivo.

## v0.5.1 — Corrección del saludo
Trayectoria lateral de la mano, codo reposicionado y brazo levantado renderizado por delante del cabello. No se modifican los demás gestos.

## v0.5.2 — Sirena clásica, primer rig ilustrado
El laboratorio admite importar una vez el PNG de 512 × 512 preparado a partir de la ficha maestra, con geometría calibrada. El rostro se deforma localmente con una malla para sonrisa, parpadeo y movimiento suave; los brazos se dibujan de forma independiente por encima del retrato. Solo aplausos en este modo; el prototipo previo mantiene sus tres gestos y vestimenta navideña. No es un rig 3D ni una separación completa de la ilustración original: los brazos son gráficos y el retrato es un recorte. El PNG se distribuye aparte y queda guardado localmente. Validación visual en teléfono pendiente.

## v0.5.3 — Brazos ilustrados y sonrisa
Admite atlas PNG 1024×512 preparado con retrato, brazo, antebrazo y mano recortados de la ficha original. Articulaciones independientes, manos orientadas hacia arriba al aplaudir; la v1 de 512×512 sigue disponible. Sonrisa con malla de 64 subdivisiones y deformación localizada de labios y comisuras, sin cambiar la lógica de cabeza/parpadeo. Importar el atlas v2 manualmente. Pendiente validación visual de uniones, manos y sonrisa en Android.

## v0.6.0 — StickerLab
Nueva identidad general, se conservan el applicationId, los datos y el proveedor de WhatsApp. Inicio con Imagen, Video/GIF, Solo texto y Texto gracioso. El laboratorio de personaje queda fuera del inicio; código y datos intactos. Recorte temporal hasta 6 s con ajuste de 100 ms y audio de referencia; encuadre completo/cuadrado, zoom y posición, velocidad, subtítulo superpuesto, animación de imágenes fijas, compresión adaptativa con reducción de cuadros conservando duración. Texto con nuevas paletas, fuentes del sistema y fondos. Comparte imagen/video desde Android al editor. Sin transcripción automática ni búsqueda de videos: el usuario aporta el archivo. Sticker final WebP sin audio. Pendiente compilación, prueba de dispositivo y firma persistente.

## v0.7.0 — Edición de stickers existentes
Importación WebP estático/animado, imagen, GIF y video. Recorte temporal WebP, lectura de animaciones de más de 60 cuadros con muestreo hasta aproximadamente 60 cuadros conservando duración. Línea de tiempo de salida con frases independientes, inicio/fin, color, posición y tamaño; pausas sin texto. Compresión adaptativa protege los cambios de frase. Parche rectangular negro, blanco o transparente seleccionado en la vista previa; no reconstruye el fondo ni borra texto con IA. Edición no destructiva; guardar crea una copia. Pendiente validar en dispositivo. Biblioteca pública y transcripción quedan para más adelante.

## v0.7.1 — Parche sincronizado
El mismo rectángulo puede aplicarse a todo el sticker, a todos los intervalos de diálogo o a una frase elegida. El vínculo con la frase sigue sus cambios de inicio/fin; al eliminarla se requiere elegir otra. El parche se dibuja antes del subtítulo, después de dividir los cuadros en sus fronteras temporales. La compresión preserva las transiciones de diálogo. Se mantiene una sola zona de parche por edición. Pendiente prueba en dispositivo.

## v0.8.0 — Importación desde Internet
Enlace HTTPS directo a JPG, PNG, GIF, WebP o MP4, pegar manualmente del portapapeles o compartir texto desde Android. Páginas HTML públicas: detectar candidatos en metadatos Open Graph, etiquetas multimedia y enlaces directos; el usuario selecciona. No ejecuta JavaScript, no usa sesiones, no resuelve plataformas protegidas. Descarga temporal de hasta 50 MB, limpieza de caché al importar después de 24 h. Se abre el editor existente. Audio de stickers pendiente de integración oficial (documentación WhatsApp/stickers publicada el 10/12/2026). Sin cambios en los packs existentes.

## v0.8.1 — Importación MP4 explícita
Selector local separado para videos y GIF; opción buscar solo videos MP4 desde Internet. Prioriza URLs MP4 públicas explícitas, también en datos incrustados en HTML, y evita confundir miniaturas con videos. Los reproductores protegidos, manifiestos de streaming y páginas sin URL pública directa siguen sin soporte. Pendiente validar en Android y con enlaces reales.

## v0.8.2 — Diagnóstico de descargas
Preserva las URLs de candidatos y el referente estándar de páginas públicas, verifica respuestas completas y pista de video MP4 antes de abrir el editor, distingue errores HTTP, contenido HTML y archivos ilegibles. Botón de MP4 público de prueba de MDN y copia del diagnóstico. No incorpora extracción de streams protegidos ni autenticación. Pendiente probar enlaces concretos del usuario y APK en dispositivo.

## v0.9.0 — Sonidos experimentales
Editor: sin sonido, audio original del video recortado a velocidad normal, o archivo de audio desde el inicio. Android 10+ con encoder Opus disponible, conversión local mono 48 kHz/32 kbps en Ogg; máximo 9,8 s y 256 KiB. Vista previa de audio, archivo separado por sticker, metadato oficial sticker_sound_file_name, proveedor sirve .opus, creación y ampliación de packs y ZIP local conservan audio. Exportar WebP individual exporta solo imagen. WhatsApp >= 2.26.48.10 y función habilitada; pendiente verificar dispositivo/encoder y recepción WhatsApp. No grabación ni efectos todavía.

## v0.9.1 — Diagnóstico de importación sonora
Selector explícito de WhatsApp normal/Business si ambos están instalados, informe copiable con versión, respuesta y lecturas observadas por el proveedor durante la importación. Validación Opus de cabecera y duración descontando pre-skip. Copia silenciosa del pack con identificador nuevo conserva los originales. El proveedor mantiene el contrato oficial; el despliegue de sonidos depende de WhatsApp. Las lecturas observadas no prueban reproducción ni aceptación posterior. Pendiente prueba real.

## v0.9.2 — Firma permanente
Las compilaciones oficiales de GitHub requieren el secreto `STICKERLAB_SIGNING_BUNDLE` con el almacén PKCS12 y sus credenciales. No se publica la clave. El workflow rechaza la falta del secreto y verifica el certificado SHA-256 antes de subir la APK. Conservar un respaldo privado de la clave; la transición inicial desde una firma temporal requiere reinstalación. Las siguientes actualizaciones deben mantener el certificado, identificador y un versionCode no inferior. Sin cambios funcionales.

## v0.9.3 — Compatibilidad de audio Ogg
Reconstrucción de páginas Ogg desde las duraciones reales de los paquetes Opus, con secuencias y CRC calculados nuevamente. Se aplica a nuevos sonidos. En packs existentes, Pruebas de sonido permite crear una copia reconstruida o una copia con tono de referencia FFmpeg en el primer sticker, sin tocar el original. CI comprueba igualdad de PCM decodificado en una muestra de control y la firma permanente. Pendiente confirmar aceptación por WhatsApp.

## v0.9.4 — Recorte visual y edición sonora
Búsqueda MediaPlayer SEEK_CLOSEST serializada, vista del inicio/fin mientras se mueve cada control, reproducción después de completar la búsqueda y parada al final. Botones de ajuste fino en ambos extremos. Sonido: volumen, inicio de archivo, duración, retardo, grabación local con permiso explícito y cuatro efectos sintéticos. El audio original sigue la velocidad del video por remuestreo (cambia el tono); conserva normalización Ogg y firma. Pendiente comprobar UI, micrófono y sincronía real en dispositivo.

## v1.0.0 — Identidad StickerLab
Marca pop/meme, ilustraciones vectoriales originales, icono y arranque. Tres pestañas: Crear, Mis stickers y Packs. Sin catálogo Sirena ni acceso al constructor de personaje. Importar archivos para crear se mantiene; restauración ZIP secundaria. Menús de acciones, firma e ID sin cambios.

## v1.1.0 — Y0Sticker, editor visual
Nombre visible, lema y personajes vectoriales inspirados en referencias del usuario; mismo identificador y firma. Lienzo 512, gesto de pan y pellizco, texto libre fijo y por frases, historial de gestos, cámara con FileProvider, recorte libre y ML Kit para fotos. El exportador comparte coordenadas del lienzo. Vista de video por fotogramas muestreados (reproductor original separado). Animación final, parche transparente y sonido requieren comprobación en vista previa. No incluye aún pincel de recuperación ni reemplazo fotográfico exacto de la marca aprobada. Pendiente pruebas físicas.

## v1.1.1 — Arte de Y0Sticker
Sustituye los dibujos simplificados por las cuatro imágenes aprobadas en drawable-nodpi: y0_banner.webp, y0_splash.webp, y0_wallpaper.webp, y0_icon.png. Fondo fijo detrás del contenido desplazable con una ligera capa oscura. Cabecera proporcional y presentación de pantalla completa sin deformación. No cambia editor, datos, aplicación ID ni firma. Subir los cuatro recursos para completar esta revisión y activar CI.

### Corrección de integración gráfica v1.1.1
Se confirmaron los cuatro recursos originales. La cabecera y la presentación usan ImageView estándar (sin subclase innecesaria). Brand.fixed administra una sola vez las áreas seguras del sistema (estado, navegación, recortes de pantalla y teclado) en todas las pantallas, por fuera del ScrollView; el fondo queda fijo. Se conserva la firma, datos y motor de edición. Validación visual en dispositivo pendiente.

## v1.2.0 — Extractor experimental de enlaces
Integra el paquete Python yt-dlp 2026.12.12 mediante Chaquopy 17.0.0/Python 3.11, en lugar del wrapper GPL y sus binarios FFmpeg. Referencias: https://pypi.org/project/yt-dlp/2026.12.12/ y https://chaquo.com/chaquopy/doc/current/android.html . Solo para contenido con descarga autorizada. Selección de archivos HTTPS directos sin DRM, H.264/AAC hasta 720p, video individual máximo 180 s y 50 MB. MediaMuxer une pistas separadas cuando existen. Sin autenticación, importación de cookies, JS externo, actualización remota del motor ni manifiestos de streaming. Los archivos se descargan con el cliente HTTPS de la app, validación de URL y redirecciones; no se garantiza compatibilidad de plataformas o servidores. Capturador clásico intacto. Pruebas de selección en CI; pendiente prueba real del extractor y tamaños/compatibilidad de APK. No se cambia la firma ni la licencia del proyecto.

Corrección de compilación v1.2.0: el runner no pudo resolver el plugin Chaquopy 17.2.0; se fija 17.0.0, publicado en Maven Central y compatible con AGP 8.7.3. Sin cambios funcionales.

## v1.2.1 — Enlaces de Instagram
Normaliza URLs HTTPS de reels/publicaciones individuales, elimina parámetros de seguimiento y admite redirecciones públicas de /share/ que permanecen en Instagram y llegan a una publicación. Si se exige login, no se intenta eludirlo. El fallo comunicado («No suitable extractor found») es compatible con un enlace de formato no reconocido; no se conoce la URL exacta. Se mantienen yt-dlp y la ruta de descarga de v1.2.0. Se agregan pruebas sin red de reconocimiento de URL y selección de extractores. Validación real en dispositivo pendiente.

## v1.2.2 — Formatos verticales de Instagram
Se conserva el selector existente y se añade un fallback específico de Instagram para MP4 HTTPS directos sin manifiesto ni DRM, con metadatos de codec ausentes y dimensiones de hasta 1080 × 1920 (ambas orientaciones). Prioriza lado corto hasta 720; Android verifica H.264, AAC si hay audio, dimensiones reales y decodifica un fotograma antes de abrir el editor. Se mantienen 50 MB/180 s. Diagnóstico técnico sin URLs de formatos rechazados. Pruebas de selección ampliadas; prueba en dispositivo pendiente. No modifica el tratamiento de restricciones de acceso.

## v1.3.0 — Importación de videos sin topes artificiales
Elimina el tope de 50 MB, 180 segundos y resolución máxima de los videos de origen en selector y descarga. Selecciona el MP4 H.264/AAC compatible de mayor altura entre los completos, o pistas compatibles cuando no haya archivo completo; fallback de Instagram sin límite de dimensiones. Valida archivos de alta resolución mediante decodificación. Transferencia en bloques de 64 KiB con contadores long, progreso y cancelación en ambos importadores; comprueba espacio disponible y reserva 64 MiB para el sistema, así como espacio de salida antes del mux. Pruebas CI de selección de video 4K/4 GiB/1h (metadatos sintéticos) y transferencia local de 52 MiB. El editor conserva sus límites de fotogramas, tramo y formato de sticker, y sus restricciones para imágenes animadas. No se habilitan DRM, autenticación, manifiestos, listas o emisiones en directo. Compatibilidad depende del dispositivo, servidor, formato y APIs Android. Sin cambios de firma o datos.

## v1.3.1 — Reproducción y duración
Barra independiente del original, reproducción desde su posición hasta el fin, reproducción del tramo a 1× independientemente de velocidad final, y margen temporal contra posiciones antiguas después del seek. Elimina la decodificación paralela periódica durante la reproducción para reducir carga. Selector permite hasta 10 s finales (7.5 s de origen a 0.75×, 20 s a 2×) con redondeo acumulado de duración de frames. Pruebas de tiempos en CI. La causa concreta del salto observado necesita prueba física, no está confirmada. Identidad gráfica Y0sTick3r pendiente de regeneración y aprobación; en esta revisión se conserva la marca actual. Firma y almacenamiento sin cambios.

## v1.3.2 — Contador en vivo del original
Separa el contador visual del guardado de fin del tramo. Prefiere la posición real del reproductor y recurre al reloj monotónico de reproducción activa si el timestamp se congela o es incompatible con el tiempo transcurrido. Actualiza cada 60 ms, no retrocede entre seeks y se detiene durante pausa/buffering. Mantiene el control de fin del tramo y los límites finales de v1.3.1. Tests de contador en ClipTimingTest. La reproducción en el dispositivo debe comprobarse; no se conoce el motivo específico de los timestamps observados. Marca gráfica pendiente; firma y datos intactos.

## v1.4.0 — Y0sTick3r
Cambio exclusivamente gráfico y del nombre visible: Y0, T y 3 en celeste, s, ick y r en violeta. Nuevos recursos aprobados y0t3_banner.webp, y0t3_splash.webp y y0t3_icon.png en app/src/main/res/drawable-nodpi. Se mantiene y0_wallpaper.webp sin modificaciones. Se conservan package ID com.sirena.stickers, autoridad del proveedor, firma permanente, almacenamiento, editor y capturador de v1.3.2. La compilación queda pendiente hasta subir los tres recursos gráficos; la CI comprueba su existencia.

## v1.5.0 — Navegador integrado
Desde Internet mantiene el diálogo de enlaces y agrega Navegador. WebView HTTPS con búsqueda Google, navegación atrás/adelante, actualización y accesos rápidos. Sondeo de elementos HTML video visibles del documento principal cada 850 ms, detecta video y posición; botón de importación completa o desde el momento actual (envía posición inicial al editor, descarga el original completo). En redes se exige publicación identificable; no se interceptan solicitudes, no se transfieren cookies ni se accede a DRM. Pulsación prolongada de imagen HTTPS y opción manual de página. El navegador se mantiene en la pila al abrir el editor y guarda estado al recrearse. Permisos web denegados, acceso a archivos locales desactivado, HTTPS y Safe Browsing. No se implementa captura de pantalla/audio en tiempo real, reproductores de iframes de otros orígenes, grabación ni fullscreen personalizado. Prueba física de sitios pendiente; se conserva firma y datos. CI añade pruebas de URL y posición.

## v1.6.0 — Tipografías para memes
17 estilos de letra: cinco del sistema y doce fuentes locales de Google Fonts con sus licencias SIL OFL, copiadas desde la revisión 99c71a05dd6b9e1224bd42d3ecef52ad91f72f65 y verificadas por hash de blob. Selector con muestra en la propia tipografía, independiente del color; disponible en Solo texto, texto sobre foto/video y cada frase del diálogo temporal. Conserva la fuente al mover y escalar una frase y al exportar. Quita Mis videos base de Crear; solo muestra Videos base guardados en Mis stickers si hay archivos previos, sin eliminar nada. No cambia navegador, firma, editor de video ni datos. Prueba visual en dispositivo pendiente.

## v1.7.0 — Audio independiente
Modo Buscar audio en navegador y enlace pegado desde editores. Selecciona pista AAC separada si está disponible; si solo hay MP4, separa AAC mediante MediaExtractor/Muxer, sin conservar video. Enlaces directos de audio validados por Android. Regresa al editor con posición de origen; recorte audible, volumen, retraso, biblioteca local de clips Opus y previsualización. Solo texto incorpora audio local/Internet/biblioteca/efectos; conserva su duración visual y recorta sonido al límite cuando es animado. Grabación de voz continúa en editor de imagen/video; forma de onda visual aún no incluida. Audio requiere Android 10+. Estáticos con audio: sidecar soportado por almacenamiento, reproducción en WhatsApp debe verificarse. Sin capturar contenido protegido, cuentas ni cookies. Firma, navegador de video y datos existentes intactos.

## v2.0.0 — Reorganización y actualización de packs
Cuatro accesos en Crear (galería, Internet, cámara, texto); el modo meme se configura en Texto. Importación por enlace decide automáticamente el capturador, conserva alternativa ante error; se quitan opciones de prueba del flujo normal. Editor multimedia con lienzo, pestañas contextuales, barra inferior fija de vista previa/guardar, sonido agrupado y controles según tipo de archivo. Solo texto incorpora vista previa rápida y pestañas. Se preservan las herramientas de edición, navegador, biblioteca y marca. Los packs conservan el ID, nombre y archivos previos al añadir; el nuevo archivo de imagen/audio se publica antes de actualizar metadatos mediante reemplazo atómico, con incremento de image_data_version (packs anteriores parten de 1). Duplicado idéntico de imagen y sonido no incrementa revisión. Prueba de recuperación de escritura en CI. Se conserva límite oficial de 3–30 por pack y tipo homogéneo. Botón Añadir/actualizar invoca el flujo oficial; si WhatsApp no lo acepta, usar Actualizar pack en su interfaz si está disponible. No se puede consultar la revisión instalada, solo la existencia del pack. Envío individual experimental mediante SEND_STICKER con URI de lectura del FileProvider; puede no estar disponible en todas las versiones, no transfiere sonido y no instala un pack individual. El usuario elige el chat en WhatsApp y puede marcar favorito allí. No crea copias ni elimina colecciones antiguas. Herramientas de diagnóstico y copia XL pasan a menú avanzado. Documentación oficial: https://github.com/WhatsApp/stickers/blob/main/Android/README.md#update-image-data-version. Contrato individual no oficial: https://github.com/7ucg/whatsapp-docs/blob/main/WA_STICKERS.md. Verificación en dispositivo de actualización, envío individual y nuevo editor pendiente.

## v2.0.1 — Añadir individual y Hasta aquí
Se elimina SEND_STICKER. Se permite crear packs de 1–30 stickers reales; en Mis stickers, Añadir a WhatsApp crea o reutiliza un pack nombrado con el ID de la creación, conservando audio y usando ENABLE_STICKER_PACK. WhatsApp documenta un mínimo de tres: aceptar uno es experimental, si falla se conserva el pack para ampliarlo sin copias. Se retira el permiso FileProvider para compartir singles. El navegador reemplaza Desde aquí por Hasta aquí: entrega el fin seleccionado, el editor limita el tramo al punto visto y propone los últimos 10 s (según velocidad). El archivo fuente puede descargarse completo; no se implementa descarga parcial. En modo audio limita recortes hasta el punto visto, con precisión de 0,1 s. Video completo y audio completo no cambian. Prueba real de WhatsApp pendiente.

## v2.1.0 — Marcadores y recorte visual
Desde aquí marca inicio sin descargar, Hasta aquí marca fin y solicita rango. Video completo sigue disponible. Recorte local AVC/AAC por remux con cuadro clave previo y límites lógicos para excluir margen; si no es compatible se conserva original y se restringe edición. La descarga de red puede seguir siendo completa. Audio conserva origen con límites de selección. Editor de video con tira de siete fotogramas, tiradores inicio/fin, indicador de tiempo y zoom, sin tres barras antiguas visibles; GIF/WebP mantienen controles anteriores. Se conserva límite final de 10 s, velocidad y packs. Prueba física pendiente.


## v2.3.0 — Quitar fondo en animaciones
La pestaña Imagen del editor de video, GIF y WebP animado ofrece Quitar fondo inteligente: Persona en movimiento (ML Kit Selfie Segmentation, STREAM_MODE, modelo incluido, procesa el tramo elegido en orden temporal) y Objeto o personaje (segmentación de primer plano por fotograma con el modelo de fotos, experimental; no sigue una identidad específica y puede variar entre cuadros, requiere Google Play Services/modelo disponible). Aplica las máscaras suaves a cada cuadro conservando el alfa previo y la posición de la figura; luego respeta encuadre, velocidad, rectángulo, texto, audio y formato WebP. No modifica el archivo original. Resultado reproduce el WebP real sobre un fondo ajedrezado; el lienzo de encuadre conserva el fotograma original. Se puede restaurar el fondo o deshacer el modo de recorte, y regenerar después de cambiar el tramo. El recorte inteligente y libre de fotos y el fondo verde uniforme continúan disponibles. Procesamiento local después de grabar/importar; mantiene el límite de 10 s y la compresión adaptativa de WhatsApp. Prueba de composición de alfa en CI; rendimiento, calidad de pelo/bordes, modelos y movimiento requieren prueba en Android real. No incluye composición de dos videos ni borrado manual con seguimiento de un objeto seleccionado.

## v2.4.0 — Renovación visual
Menús de opciones con tarjetas, iconos vectoriales, tipografía y colores propios, confirmaciones y progreso con tema de la app. Cámara conserva la captura del sistema; Internet ofrece Abrir navegador y Pegar enlace, y los enlaces compartidos pasan directo al formulario. Inicio, navegación y pestañas del editor con iconos, estados activos y deshabilitados; campos y selectores con marco, muestras de color y fuentes. Velocidad en Recorte mediante cinco botones, no cambia los valores ni el motor; Imagen y Texto del lienzo abren sus secciones, Rectángulo queda accesible y modo activo resaltado. Sonido muestra forma de onda del recorte original real mediante el decodificador existente, análisis diferido local e independiente de exportación, no simula amplitud ni cambia tiempos. Navegador reserva más espacio para el contenido y muestra controles de video solo si hay un medio utilizable; enlace/página sigue disponible. Bibliotecas de audio y bases con cabecera coherente. Se conserva la base de datos, codecs, IA, cámara, navegación web, lógica de packs, firma y valores de exportación de v2.3.0. La galería, filtros, favoritos, selección por imágenes, borradores y superposición de contenidos se reservan para futuras versiones. CI incluye prueba de picos PCM; falta comprobar apariencia y recorridos en Android real.

### 2.6.1 — Rendimiento
- Calidad de descarga persistente: rápida (480p), equilibrada (720p, por defecto), original. Selecciona formatos compatibles existentes sin transcodificar; los enlaces directos conservan su formato.
- Editor multimedia: vista rápida de fotogramas compuestos, comprobación opcional del WebP final y compresión al guardar. El mismo conjunto de fotogramas se reutiliza al exportar.
- Caché acotada por memoria de un tramo original o separado por IA, independiente de texto, zoom y capas.
- Compresión con muestreo conservador y validación final de WhatsApp; tiempos de importación, vista y exportación.
