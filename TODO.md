# MWUI — TODO de desarrollo

Librería de componentes de configuración para Fabric **Minecraft 26.3** sobre **Elementa**, en Java 25.
Plan completo: ver la sección "Plan" al final de este archivo.

Leyenda: `[x]` hecho · `[~]` en progreso · `[ ]` pendiente

## Fase 0 — Investigación
- [x] Confirmar builds para 26.3 en `repo.essential.gg`
  - `gg.essential:elementa:787` (artefacto único, sin versión de MC)
  - `gg.essential:universalcraft-26.3-fabric:555` (evitar versiones `+feature-*`)
  - Fabric Loader `0.20.1`, MC `26.3` estable
- [x] Fabric Loom `1.20.2` (plugin `net.fabricmc.fabric-loom`), Gradle `9.9.4`, Fabric API `0.169.0+26.3`, Fabric Language Kotlin `1.14.4+kotlin.2.5.0`

## Fase 1 — Proyecto base
- [x] `settings.gradle`, `build.gradle`, `gradle.properties`, Gradle wrapper (daemon JVM 25 auto-provisionado)
- [x] Dependencias Elementa + UniversalCraft con `include` (jar-in-jar)
- [x] `fabric.mod.json` (mod `mwui`) y source set `testmod`
- [x] Testmod: comando `/mwui` (cliente) que abre una pantalla con un `UIRoundedRectangle`
- [x] `./gradlew build` y `compileTestmodJava` OK
- [x] `./gradlew runTestmodClient` arranca y carga elementa 787, universalcraft 555, mwui y mwui-test sin errores propios
- [x] Rectángulo redondeado de `/mwui` visible en pantalla (verificado por el usuario)

## Fase 2 — Sistema de temas
- [x] `Theme` + `Token<T>` + `Tokens` (en vez de un record fijo: tokens tipados, parches parciales con `merge`, tokens propios del mod gratis)
- [x] `Themes.DARK` / `Themes.LIGHT`, helpers `Colors`
- [x] `ThemeRoot` y `ThemeOverride` (parches reactivos sobre el tema heredado)
- [x] `ThemeResolver` (nearest source subiendo por los padres)
- [x] `MWComponent` base: `theme()`, `restyle()`, estados hover/pressed/focused/disabled, `style(...)` por instancia
- [x] `RoundedBox` (fill + borde + sombra, radio acotado a la mitad → pill con `RADIUS_FULL`), `Animator`, `FocusManager`
- [x] Tests JUnit de `Theme`/`Colors` (pasan)
- [x] Demo `/mwui` verificada por captura: paneles oscuro/claro, bordes redondeados, píldora con `ThemeOverride` rojo y sombras
- [x] Cambio de tema en caliente con clic confirmado
- [x] Sombra suave (6 capas con degradado; pendiente de revisión visual)

## Fase 3 — Componentes básicos
Implementados y verificados en el juego por capturas, tema oscuro y claro (`/mwui` = galería, `/mwui theme` = demo de temas).
- [x] `Observable<T>` (adelantado desde la fase 6: lo usan todos los inputs) + tests
- [x] Label / Heading / Muted
- [x] Button (PRIMARY/SECONDARY/OUTLINE/GHOST/DANGER, tamaños SM/MD/LG, ancho automático, foco, deshabilitado)
- [x] Checkbox (indeterminado, check dibujado con píxeles, sin assets)
- [x] Toggle / Switch (thumb animado)
- [x] Slider (step, decimales, valor visible, arrastre, teclado) + `ofInt`
- [x] TextInput (placeholder, filtro, maxLength, validador con borde de error, onCommit)
- [x] NumberInput (-/+, rueda, Up/Down, clamp al confirmar)
- [x] Panel / Card (padding por tema, `autoHeight`), Stack (gap por tema), Divider
- [x] ScrollPanel (scrollbar redondeada)
- [x] Verificado: render de todos los componentes, cambio de tema en caliente, texto inicial, filas y espaciado, sliders
- [x] Scroll con contenido largo, navegación con Tab y borde rojo de validación verificados
- [x] TextInput: password, prefijo/sufijo/icono y mensaje de error bajo la fila de `SettingRow` (verificados)
- [x] `Icon` (necesario para IconButton y check con asset, fase 5)

## Fase 4 — Overlays
Implementados y compilando; falta verificarlos en el juego (galería `/mwui`, secciones Dropdown y Overlays).
- [x] Capa overlay: `OverlayBox` (Panel flotante colgado del `ThemeRoot` más cercano → hereda tema y no lo recorta un scroll), `Overlays`, pila de overlays en `ThemeRoot` (`closeTopOverlay()` para Esc), `Deferred` (los desmonta fuera del bucle de Elementa)
- [x] Popover (anclado debajo/encima con auto-flip, clic fuera cierra), Tooltip (`componente.tooltip("texto")` tras 0,4 s de hover)
- [x] Dropdown<T> (búsqueda, teclado Up/Down/Enter/Esc, scroll, `ofEnum`)
- [x] Modal + Dialog (`confirm`/`alert`) con fondo atenuado
- [x] Toast / `Toasts.show` (INFO/SUCCESS/WARNING/DANGER, apilados abajo a la derecha, clic para cerrar)
- [x] `Paragraph` (texto multilínea con ajuste de línea)
- [x] Verificados: dropdown con búsqueda dentro del scroll, cambio de tema con un overlay abierto, clic fuera, Esc, tooltip, dialog y toasts
- [x] Animación de entrada de overlays (toasts desde abajo) y toasts apilados con desplazamiento suave; Esc cierra el overlay superior vía `MWScreen`
- [x] Animación de salida y fundido de overlays; tooltip junto al cursor, se oculta al mover el ratón (verificado)

## Fase 5 — Componentes avanzados
- [x] ColorPicker (SV + Hue + Alpha + HEX + presets) y ColorSwatch (verificados en el juego)
- [x] KeybindInput (teclas con modificadores y botones del ratón 3+; falta verificar en el juego)
- [x] RangeSlider 
- [x] MultiSelect<T> (chips; falta verificar en el juego) y `Flow` (layout con salto de línea)
- [x] EnumCycler
- [x] ListEditor 
- [x] Tabs, Collapsible, SegmentedControl, RadioGroup
- [x] ButtonGroup 
- [x] SearchBar 
- [x] TextArea
- [x] ProgressBar, Badge
- [x] Chip 
- [x] Spinner, Sidebar 
- [x] Icon, Grid

## Fase 6 — Configuración y persistencia
Paquete `dev.mwtty.mwui.config`. 9 tests JUnit (clamp, validación, dependencias, anotaciones, JSON, valores inválidos, archivo corrupto, migraciones). La sección "Phase 6" de la galería genera los controles desde una clase anotada.
- [x] `Observable<T>` + validadores
- [x] `Option<T>` (default, reset, sanitizer/clamp, validator, requiresRestart, dependsOn, meta para la UI)
- [x] `ConfigSpec` + `ConfigCategory` (builder: toggle, sliders, number, text, dropdown, enumOf, color, keybind, stringList, range)
- [x] Anotaciones (`@Category`, `@Toggle`, `@Slider`, `@NumberField`, `@Text`, `@Dropdown`, `@ColorOption`, `@Keybinding`, `@ListOption`, `@RangeOption`, `@Description`, `@DependsOn`, `@RequiresRestart`) + `ConfigScanner` (el campo sigue a la opción)
- [x] `ConfigManager` (Gson, `config/<modid>.json`, escritura atómica, guardado con debounce, migración por versión, archivo corrupto a `.bad`)
- [x] `ControlRegistry` (Option → componente, enlace bidireccional, extensible)
- [x] Verificar en el juego la sección "Phase 6" de la galería (controles generados, reinicio, persistencia en `run/config/mwui-test.json`)

## Fase 7 — Pantallas
Paquetes `dev.mwtty.mwui.screen` e `integration`. Demo: `/mwui config` (y el botón de config de "MWUI Test" en Mod Menu).
- [x] `MWScreen` (WindowScreen + ThemeRoot; Esc cierra primero el overlay superior, Tab inicia el foco, `close()` seguro)
- [x] `SettingRow` (nombre, descripción, badge "Restart", control, botón Reset)
- [x] `ConfigScreen` (sidebar de categorías, búsqueda, filas, Reset all con confirmación, Discard, Done/Esc guarda, aviso de reinicio)
- [x] `ModMenuSupport.screenFactory(spec, manager)` + entrypoint de Mod Menu en el testmod
- [x] Verificado en el juego: `/mwui config` (escalas 3 y 4) y Mod Menu
- [x] Verificados: búsqueda, Discard (no cierra), Done (revierte valores inválidos al último válido), Reset all
- [x] Mensaje de error de validación bajo el campo (pendiente desde la fase 3)
- [x] Mover `ThemeDemoScreen` y la galería a `MWScreen` (Esc)

## Fase 8 — Pulido y verificación
- [x] Galería del testmod con todos los componentes ordenada por fases (`/mwui`); demo de temas (`/mwui theme`) y pantalla generada (`/mwui config`)
- [x] Config de ejemplo del testmod (`run/config/mwui-test.json`)
- [x] Tests JUnit: validación/clamp de Option, dependencias, anotaciones, serialización JSON, valores inválidos, archivo corrupto, migraciones (los de Theme y Observable ya estaban)
- [x] Contadores de depuración fuera de `PixelRoundedRect` y del testmod; galería y demo de temas sobre `MWScreen` (Esc correcto)
- [x] README con ejemplos en Java
- [x] `./gradlew publishToMavenLocal` (`dev.mwtty.mwui:mwui:0.1.0`, con Elementa y UniversalCraft dentro)
- [x] Verificado en el juego: `/mwui config` en escalas 3 y 4 y el botón de Mod Menu de "MWUI Test"
- [x] Verificar en el juego: galería y demo de temas sobre `MWScreen` (Esc)
- [x] Escalas GUI 1–4 verificadas
- [x] Verificado en una sola pasada: scroll largo, dropdown con búsqueda en scroll, cambio de tema con overlay abierto, Tab en la galería. Arreglado tras la prueba: margen inferior del scroll, Tab entre los dos manejadores del `RangeSlider`, parpadeo del selector de tema al cerrar su lista, selector de color a medio dibujar en el primer fotograma (verificado)
- [x] TextArea, EnumCycler, Icon, Grid, modo password en TextInput, mensaje de error de validación bajo la fila; Discard ya no cierra la pantalla (sin verificar en el juego)
- [x] `TextInput.icon/prefix/suffix` y deslizamiento de entrada (6 px, 140 ms) de popovers, toasts y modales (verificados en el juego)
- [x] Verificado: fundido en popover, modal, dialog, toast y tooltip; un overlay que se cierra deja pasar los clics
- [ ] Publicar en JitPack (configurado; falta el primer release)

## Notas / riesgos
- Lecciones de Elementa 787: (1) los eventos de clic/arrastre llegan a TODOS los componentes: filtrar con `isPointInside` y un flag propio; (2) los componentes de tamaño 0 no se dibujan, así que la lógica por frame va en `animationFrame()`; (3) `setText` antes de estar en una Window se pierde; (4) animar antes de estar en una Window lanza excepción (Animator ya lo evita); (5) `ChildBasedSizeConstraint` con texto sale corto: calcular el ancho desde el `Label` medido.
- Herramienta de depuración: el testmod escribe `run/mwui-layout.txt` (árbol con geometría) ~3 s después de abrir `/mwui`.
- Elementa 787 dibuja con `extract()`/`extractComponent`, no con `draw()`: los ganchos por frame de MWComponent van en `extractComponent` (`onFrame()`).
- El código de la librería va en `src/client/java` (source set client, `splitEnvironmentSourceSets`); `src/main` solo recursos. Kotlin lo aporta fabric-language-kotlin.
- Aviso inocuo: Loom dice que `787`/`555` no son semver al hacer jar-in-jar.
- Entorno local: solo hay JDK 21 y no hay Gradle instalado → hace falta JDK 25 (instalarlo o usar toolchain con auto-provisioning de foojay) y generar el Gradle wrapper.
- MC 26.x no está ofuscado: Loom usa nombres oficiales de Mojang, sin Yarn.
- Elementa 26.3 llegó en `774`; usar builds sin sufijo `+feature-*`.

## Plan
Plan aprobado: [PLAN.md](PLAN.md)
