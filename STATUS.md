# MWUI — Estado actual

Última actualización: 2026-12-13. El detalle fase a fase está en [TODO.md](TODO.md) y el diseño original en [PLAN.md](PLAN.md).

## Qué es
Librería de componentes de configuración para mods de Minecraft (Fabric, **MC 26.3**, **Java 25**), con estilo web moderno (bordes redondeados, hover/foco animados) sobre **Elementa**. Tiene un sistema de temas heredable (un `ThemeRoot` define el tema y todos los descendientes lo usan) y, más adelante, binding de valores, persistencia JSON y pantalla de config autogenerada.

## Progreso por fases
| Fase | Contenido | Estado |
|---|---|---|
| 0–1 | Gradle/Loom, dependencias, testmod | Hecha y verificada en el juego |
| 2 | Temas: `Theme`, `ThemeRoot`, `ThemeOverride`, `MWComponent`, `RoundedBox`, `Animator`, `FocusManager` | Hecha y verificada (oscuro/claro, cambio en caliente) |
| 3 | Label, Button, Checkbox, Toggle, Slider, TextInput, NumberInput, Panel, Stack, ScrollPanel | Hecha y verificada |
| 4 | Overlays: Popover, Tooltip, Dropdown, Modal/Dialog, Toast | Implementada; **parcialmente verificada** (ver abajo) |
| 5 | Tabs, Collapsible, SegmentedControl, RadioGroup, ProgressBar, Badge | Hecha y verificada en el juego |
| 5 | ColorPicker, ColorSwatch (`component/color`, `core/GradientView`) | Hecha y verificada en el juego |
| 5 | KeybindInput, RangeSlider, Chip (`state/Keybind`, `state/Range`) | Hecha y verificada en el juego (tras corregir captura de teclas, pulgares solapados y quitar chips) |
| 5 | MultiSelect, ListEditor, SearchBar, ButtonGroup, Spinner, Sidebar, Flow | Hecha y verificada en el juego |
| 5 (resto) | TextArea, EnumCycler, Icon, Grid, `TextInput.password/icon/prefix/suffix` | Hecha y verificada en el juego |
| 6 | Option, ConfigSpec, anotaciones, ConfigManager (JSON), ControlRegistry (`dev.mwtty.mwui.config`) | Implementada, 9 tests pasan; probada en el galería tras corregir un crash de layout |
| 7 | MWScreen, ConfigScreen, SettingRow, integración ModMenu (`dev.mwtty.mwui.screen`, `integration`) | Hecha y verificada en el juego (`/mwui config` en escalas 3 y 4, Mod Menu); sin confirmar búsqueda, Discard/Done y Reset all |
| 8 | Pulido, README, tests de config, publicación Maven local | Hecha salvo verificación en el juego y pendientes menores (ver TODO.md) |

## Estado de la fase 4
- Funciona (confirmado por el usuario): apertura de overlays, Esc cierra solo la UI y no abre la pausa, Esc ya no cierra los toasts, el menú vuelve a responder tras cerrar el diálogo de confirmación.
- Entrada animada de overlays (`OverlayBox.slideIn`; los toasts suben desde abajo) y toasts apilados que se desplazan con suavidad: verificado.
- Sin confirmar visualmente: tooltip, desplegable con búsqueda dentro del scroll, cambio de tema con un overlay abierto.
- Verificado: animación de salida y fundido de overlays (`OverlayBox`: 140 ms entrada, 110 ms salida, `FadedColor` envuelve los colores del subárbol); tooltip junto al cursor que desaparece al mover el ratón.

## Render de esquinas y sombras (resuelto)
- **Bug:** el shader de esquinas de `UIRoundedRectangle` (Elementa 787) oscurecía los píxeles del suavizado y dejaba puntos grises en bordes claros. La causa exacta (Elementa, UniversalCraft o el blending de MC 26.3) **no está confirmada**; solo se midió el síntoma.
- **Solución:** `core/PixelRoundedRect` dibuja con rellenos normales con transparencia. Las esquinas salen de una máscara de transparencia cacheada por radio (1 textura pequeña) y se dibujan con 4 `blit` y 3 rellenos por rectángulo.
- **Rendimiento:** la primera versión (relleno por píxel) bajaba a 17 fps (~6.200 rellenos/fotograma). Con la textura cacheada: ~119 fps (~930 rellenos/fotograma).
- **Sombra:** 12 capas con opacidad que decae hacia fuera y 1 px de separación, desplazadas 3 px hacia abajo. Confirmada por el usuario como "perfecta".
- Si la textura falla, cae al dibujo píxel a píxel y lo imprime en el log.

## Lecciones de Elementa 787 (para no repetir errores)
1. El render nuevo dibuja con `extract()/extractComponent`, no con `draw()`.
2. Los eventos de clic/arrastre llegan a **todos** los componentes: proteger con `isPointInside` y una marca propia de `dragging`.
3. Los componentes 0×0 no se dibujan: la lógica por fotograma va en `animationFrame()`.
4. `setText` antes de estar en una `Window` se pierde (TextInput usa `pendingSync`).
5. Animar antes de adjuntar lanza `No window parent?` (el `Animator` lo comprueba).
6. `ChildBasedSizeConstraint` con texto sale demasiado estrecho: se calcula el ancho desde un `Label` medido.
7. No cambiar los hijos de un componente durante un evento o un fotograma (`Cannot modify children while iterating`): los overlays se montan y desmontan con `Deferred` al final del tick.
8. `setFloating(false)` hay que llamarlo siempre al cerrar (no depende de `isFloating()`); si no, queda un bloque invisible tragándose los clics.
9. "100 % menos padding" puede dar tamaño negativo y el renderizador lanza `Failed requirement`: usar `Sizes.relativeMinus(px)`.
10. Cerrar una pantalla dentro del evento de Esc deja que la misma pulsación abra la pausa: usar `Screens.closeLater()`.

11. Un hijo con ancho relativo (`RelativeConstraint`, p. ej. un `Stack` vertical) dentro de un padre con ancho `ChildBased` (p. ej. un `Stack` horizontal) provoca `StackOverflowError`; Elementa cierra entonces su renderizador y el juego se cae con "ElementaRenderer has already been closed". El error original está en `run/logs/latest.log`, no en el informe de crash. Los componentes que van dentro de filas deben tener ancho fijo o `ChildBasedMax`.
12. (Hipótesis, sin confirmar) Un `ScrollPanel` con contenido de altura 0 en el primer fotograma da límites NaN (`Cannot round NaN value`) y Elementa aborta el dibujo; `ConfigScreen` rellena la lista al construirse en vez de diferirlo. Si reaparece, mirar primero el primer `STDERR` de `run/logs/latest.log`.
13. Las pantallas deben probarse con escala de GUI 3 y 4 (ventana de ~640 y ~480 px): reservas fijas de ancho dejan el texto en una columna de un carácter. `SettingRow` apila el control bajo el texto si no cabe al lado, y `ConfigScreen` reduce la columna de categorías (96–150 px).

14. Elementa actualiza al padre antes que a los hijos: un contenedor que mide a sus hijos en `onFrame` se dibujaría un fotograma con tamaños sin calcular (parpadeo). `MWComponent.measureNew()` mide los componentes nuevos de dentro afuera antes de dibujar, y `RoundedBox` no limita el radio con un tamaño aún desconocido. `runOverlayTest` lo comprueba (`FirstFrames`).

## HUD por mod (0.3.0)
- Paquete `hud/`: `ModHud` (uno por mod), `HudWidget` (cada elemento tiene su `Window` y su `ThemeRoot`), `HudEditor`, `HudInput`. Componentes en `component/hud/`.
- Los elementos se crean con un `Supplier`: durante la inicialización del mod Minecraft aún no tiene fuentes y `UIText` falla con "font must not be null".
- `ScissorEffect` de Elementa usa la escala del juego y no `getGuiScale()`: `ScaledExtractor` multiplica el recorte por la escala del elemento.
- Los objetos se dibujan sobre la textura del overlay; por eso las listas abiertas y las notificaciones van en una segunda capa.
- Si un componente falla al dibujarse, Elementa además escribe un aviso en el chat y cierra la pantalla abierta; no se puede evitar desde MWUI.
- `mwui.accesswidener` abre `MouseHandler.xpos/ypos`, que `HudPointer` cambia mientras un elemento procesa el ratón.

## Estructura relevante
- `src/client/java/dev/mwtty/mwui/theme/` — tokens, temas, colores.
- `src/client/java/dev/mwtty/mwui/icon/` — `IconSet` (carpeta de SVG que elige el tema con `Tokens.ICONS`) y `SvgShape` (lee el SVG y calcula la cobertura por píxel). Los SVG están en `src/client/resources/assets/mwui/icons/` (`modern`, por defecto, y `minecraft`, pixelado); `Icon` guarda una textura por forma y tamaño.
- `src/client/java/dev/mwtty/mwui/font/` — `FontFamily` (lista de archivos de fuente que elige el tema con `Tokens.FONT`, y con `Tokens.FONT_DISPLAY` para títulos y botones), `FontFiles` (carpetas de fuentes del sistema), `FontFace` (FreeType), `GlyphAtlas` y `SmoothFont` (el `FontProvider` de Elementa). `mixin/` corrige los campos de texto de Elementa, que miden siempre con la fuente de Minecraft (sin esos mixins solo se descoloca el cursor).
- `src/client/java/dev/mwtty/mwui/core/` — `MWComponent`, `ThemeRoot` (pila de overlays y foco), `RoundedBox`, `PixelRoundedRect`, `Animator`, `Deferred`, `Overlays`, `Screens`, `Sizes`.
- `src/client/java/dev/mwtty/mwui/component/` — `display`, `button`, `toggle`, `slider`, `input`, `layout`, `select` (Dropdown), `feedback` (OverlayBox, Popover, Tooltip, Modal, Dialog, Toast).
- `src/testmod/` — galería `/mwui` (una pestaña por grupo; cada una entra en una captura a 1600×900 con escala 2) y demo de temas `/mwui theme`. `Showcase` saca las capturas del README; la del HUD usa `ShowcaseHud`, cuyo código es el de los ejemplos del README. `EditorDemo` graba el editor de HUD y la tarea `hudGif` (necesita ffmpeg) arma `docs/images/hud-editor.gif`; corre sola después de `updateScreenshots`. `ShowcaseSettings` es la pantalla de ajustes de ejemplo; `settingsImage` (también con ffmpeg) une sus cuatro temas en `docs/images/settings.png`.

## Cómo probar
```powershell
./gradlew build            # compila y pasa los tests (ThemeTest, ObservableTest)
./gradlew runOverlayTest   # overlays y memoria, en el juego
./gradlew runHudTest       # HUD y editor, en un mundo nuevo; capturas en run/hud-test/screenshots
./gradlew updateScreenshots # rehace las capturas del README en docs/images
./gradlew runTestmodClient # abre el cliente de prueba; en el juego: /mwui
```
Los tests en vivo se ejecutan a 1280×720 con escala de GUI 2 (`LiveTests`) e ignoran el ratón y el teclado reales (mixins del testmod); la ventana sí se puede cerrar para pararlos. `/mwui hud` muestra los overlays de prueba y `/mwui hud edit` los mueve.

Al abrir `/mwui` el testmod escribe `run/mwui-layout.txt` (árbol de componentes con geometría). `/mwui theme` abre la demo de temas y `/mwui config` la pantalla de configuración generada. `./gradlew publishToMavenLocal` publica `dev.mwtty.mwui:mwui:<mod_version>`. Con `"-Pmc=26.2"` cualquiera de estas tareas se hace para Minecraft 26.2 (`build/mc26.2/`, artefacto `mwui-mc26.2`); sus dependencias están en `gradle/versions/26.2.properties`. Uso de la librería: [README.md](README.md).

## Publicación
- JitPack compila cada tag con `jitpack.yml` → `.github/scripts/jitpack-build.sh` (descarga Java 25 y publica las dos versiones de Minecraft). Coordenadas: `com.github.MattyHD0.mwui-fabric:mwui` y `:mwui-mc26.2`. El tag es igual a `mod_version`, sin `v`.
- Al publicar un release en GitHub, el workflow `readme-version.yml` espera a que JitPack lo compile y pone esa versión en el README con `.github/scripts/readme-version.sh`. También se puede lanzar a mano.

## Pendiente conocido
- Verificado: escalas GUI 1 a 4, búsqueda, Discard (no cierra), Done (vuelve al último valor válido) y Reset all de `/mwui config`, mensaje de validación, Esc.
- Verificado en una pasada completa: Tab (incluido el `RangeSlider`, que recorre sus dos manejadores), tooltip, desplegable con búsqueda dentro del scroll, cambio de tema con un overlay abierto, scroll largo, márgenes del scroll y de las listas.
- Verificados en el juego: TextArea, EnumCycler, Icon, Grid, password, `TextInput.icon/prefix/suffix`, Discard sin cerrar y deslizamiento de entrada de overlays. El mensaje de error de validación en `SettingRow` no se ha visto (el demo no tiene opciones con validador).

## Versiones
Minecraft 26.3 · Java 25 · Gradle 9.9.4 · Fabric Loom 1.20.2 · Fabric Loader 0.20.1 · Fabric API 0.169.0+26.3 · Elementa 787 · UniversalCraft 555 · fabric-language-kotlin 1.14.4+kotlin.2.5.0 · ModMenu 21.0.3.

Para 26.2 cambian: Fabric API 0.161.2+26.2 · UniversalCraft 555 (26.2) · ModMenu 20.0.5.
