# Aura para Mochy — v2 (pulida y con animaciones)

Aura es el reproductor extra de Mochy: portada a pantalla completa, fondo mesh con los colores de la portada, letras estilo Apple, "ruta de la señal" con el formato real del audio y ajustes propios. Aparece como la **última tarjeta** del selector de estilos del reproductor.

## Cómo llevarlo a tu Android (desde el navegador del celular, sin instalar nada)

**Primera vez**
1. En GitHub abre https://github.com/realidkroo/Mochy-Music y toca **Fork**.
2. En tu fork: **Code → Codespaces → Create codespace** (terminal gratis en el navegador).
3. Sube esta carpeta al codespace (arrastra la carpeta `mochy-aura-fork` completa al explorador de archivos, o súbela el zip y descomprímelo con `unzip mochy-aura-fork.zip`).
4. En la terminal: `bash mochy-aura-fork/aplicar_aura.sh`
5. Luego: `git checkout -B aura && git add -A && git commit -m "Aura v2" && git push -u origin aura`
6. En tu fork abre **Actions**: se ejecuta solo "CI & Debug Build" (si GitHub pide activar Actions, acéptalo). Tarda unos minutos.
7. Al terminar, entra a esa ejecución, baja el artefacto **app-universal-foss-debug** (si el nombre cambió, el que diga *universal*), descomprímelo: dentro está el **APK**.
8. Ábrelo en el celular. Android pedirá permitir "instalar apps desconocidas" para tu navegador o gestor de archivos: acéptalo.
9. En Mochy: reproductor → selector de estilos → **Aura**.

**Si ya tenías la versión anterior de Aura:** haz solo los pasos 2 (abrir tu codespace), 3, 4 y 5. El script actualiza encima sin romper nada y sabe qué ya estaba aplicado.

## Novedad v2.1
- Todos los textos (título, artista, letras, cápsula de letra, tiempos, ruta de la señal) usan un **degradado con los colores de la portada** (`auraTextStyle` en `AuraVisuals.kt`), aclarado para que siempre se lea.

## Qué hay dentro de Aura
- Toca la píldora **"Mochy • Aura"** → ajustes de Aura (se guardan solos).
- La flecha **^** → ruta de la señal. La cápsula de letra → letras estilo Apple.
- **Desliza la portada a los lados** → canción siguiente / anterior.

## Qué mejoré en esta versión
**Errores corregidos**
- Letras: el seguimiento automático se rompía solo después del primer scroll automático (la app creía que lo habías hecho tú). Ahora solo un arrastre real de tu dedo lo pausa y vuelve solo a los 4,5 s.
- Barra de progreso: antes hacía un *seek* por cada milímetro que movías el dedo y saltaba hacia atrás al soltar. Ahora se arrastra fluida y busca una sola vez al soltar.
- Pantallas encima (letras, ruta de la señal, ajustes): dejaban pasar los toques al reproductor de abajo (podías pausar la música sin querer). Ahora los bloquean.
- Portada de 470 dp fijos: ahora ocupa un 58 % de la pantalla, así se ve bien en cualquier tamaño.
- Badge de formato vacío cuando no hay códec: ya no aparece.
- La traducción de letras no se refrescaba al activarla: ahora sí.
- Las tarjetas de vista previa del selector ya no gastan batería con animaciones continuas.

**Diseño y movimiento**
- Fondo mesh vivo: manchas de color de la portada que se mueven despacio; los colores cambian con transición suave al cambiar de canción.
- Portada con transición cruzada, "respira" al reproducir y se desliza con el dedo para cambiar de tema.
- Título y letra de la cápsula se deslizan al cambiar; corazón con salto; botones con rebote y vibración suave; brillo detrás del play.
- Barras luminosas que crecen al tocarlas; modo ondulado con onda que avanza.
- Barra superior con ecualizador animado mientras suena.
- Letras: la línea activa a un tercio de pantalla, las demás se encogen/atenúan/desenfocan por distancia, **tocar una línea salta a ese punto**, máscara suave arriba y abajo, tres estilos (Apple / Suave / Limpio).
- Ruta de la señal: etapas en cascada, pulso de luz que recorre la cadena, sello Lossless que respira.
- Ajustes rediseñados: presets Ahorro / Equilibrado / Ultra, selector de fondo, sliders (brillo, disolución de portada, tiempo de auto-ocultar) y botón Restablecer.
- Mini-reproductor y dock: onda única por canción, se arrastra para buscar, late cerca del cabezal, se desliza para cambiar de canción, anillo de progreso, pestaña activa que se expande con su nombre.

## Importante (leer)
- **No pude compilar aquí** (no tengo el SDK de Android ni acceso al código completo de Mochy). Revisé a mano cada llamada de Compose, llaves, imports y que el instalador funcione, pero el primer build en Actions es la prueba real. Si sale rojo, copia las líneas que empiezan con `e: file:///...` del log y pásamelas: se arregla rápido.
- **El mini-reproductor y el dock siguen sin conectarse a la barra inferior de la app.** Quedaron listos y pulidos como pieza independiente (`AuraLiquidGlassDockWithMiniPlayer.kt`), pero para que se vean hay que tocar la navegación principal de Mochy, que no puedo leer desde aquí. Para la siguiente ronda: en tu codespace ejecuta `grep -ril "miniplayer\|BottomNav" app/src/main/kotlin | head -20` y pásame los nombres de archivo (y el contenido del principal).
- La onda del mini-reproductor es decorativa (cada canción tiene la suya, pero no es el audio real).
- "Animaciones fluidas" (antes "120 Hz") ahora controla el fondo en movimiento y las ondas; el preset Ahorro las apaga.
- Crédito: sigue siendo Mochy Music (GPL-3.0) de realidkroo; no toqué AGENTS.md, README ni LICENSE. Si renombras tu fork, hay que mantener el crédito.

## Qué toca cada archivo (por si algo falla)
- Modificados en Mochy (2 líneas c/u): `PreferenceKeys.kt` (valor `AURA`), `AlternatePlayerStyles.kt` (dibuja Aura).
- Nuevos: carpeta `ui/player/aura/` (incluye `AuraVisuals.kt`, con el fondo mesh, la paleta animada y el rebote de botones), `ui/player/styles/AuraPlayerStyle.kt`, `AuraLiquidGlassDockWithMiniPlayer.kt` y `ui/screens/settings/aura/`.
