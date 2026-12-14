# MWUI — Librería de componentes de configuración para Minecraft (Fabric + Elementa, Java)

## Contexto
Los mods de Fabric necesitan pantallas de configuración ricas, pero las opciones existentes (widgets vanilla, Cloth Config) se ven anticuadas. MWUI es una librería de componentes con estilo web moderno (bordes redondeados, hover/focus animados, sombras suaves) construida sobre **Elementa** (todos los componentes extienden `UIComponent`). Tiene un **sistema de temas heredable**: un componente raíz define un tema y todos sus descendientes lo usan, con overrides parciales por subárbol. Además incluye **binding de valores + persistencia JSON + generador automático de pantallas de config**, para que un mod completo declare sus opciones y obtenga la UI gratis.

El directorio `C:\Users\Matty\Desktop\mwui` está vacío: es un proyecto nuevo.

Decisiones tomadas: **Fabric para Minecraft 26.3**, **Java**, alcance **UI + binding + persistencia**.

Notas sobre 26.3:
- Desde 26.1 Minecraft ya no está ofuscado: Loom trabaja con los nombres oficiales de Mojang (sin Yarn/mappings) y requiere **Java 25**. Ajustar `build.gradle` a la versión de Loom que soporte 26.3.
- **Riesgo clave**: confirmar en la fase 1 que existe una build de **UniversalCraft para 26.3-fabric** (y Elementa compatible) en `repo.essential.gg`. Si aún no existe: usar la build de UniversalCraft más cercana (26.x) si es binariamente compatible, o como último recurso aislar el acceso a Minecraft detrás de una capa propia mínima (`MWRender`) para poder parchearlo. Esto se valida antes de escribir cualquier componente.

## 1. Estructura del proyecto
```
mwui/
  build.gradle, settings.gradle, gradle.properties   (Fabric Loom, Java 25, MC 26.3)
  src/main/java/dev/mwtty/mwui/
    theme/        Theme, ThemeTokens, ThemeOverride, ThemeResolver, Themes (Dark/Light)
    core/         MWComponent (base), ThemeRoot, FocusManager, Animator, RoundedBox
    component/    button/ input/ select/ toggle/ slider/ color/ layout/ feedback/ display/
    state/        Observable<T> (wrapper de Elementa State), Validators
    config/       Option<T>, ConfigCategory, ConfigSpec (builder), ConfigManager (Gson), annotations/
    screen/       MWScreen (WindowScreen), ConfigScreen (auto-generada), SettingRow
    integration/  ModMenuIntegration (opcional, si ModMenu está presente)
  src/main/resources/fabric.mod.json, assets/mwui/ (iconos PNG: check, chevron, reset, search…)
  src/testmod/java/dev/mwtty/mwui/test/   Mod de demostración (galería de componentes + config de ejemplo)
```
Dependencias (repo `https://repo.essential.gg/repository/maven-public`):
- `gg.essential:elementa` (último estable) y `gg.essential:universalcraft-26.3-fabric` (verificar nombre exacto del artefacto y versión al montar el build).
- Incluirlas con `include` (jar-in-jar) para que los mods usuarios no tengan que bundlearlas.
- Gson (ya viene con Minecraft). ModMenu como `modCompileOnly`.

## 2. Sistema de temas (núcleo)
**`ThemeTokens`** (inmutable, con builder `toBuilder()`): tokens estilo design-system:
- Colores: `background, surface, surfaceVariant, primary, onPrimary, secondary, accent, danger, warning, success, text, textMuted, textDisabled, border, borderFocus, overlay, shadow`.
- Forma: `radiusSm/Md/Lg/Full`, `borderWidth`, `focusRingWidth`.
- Espaciado: `spacingXs..Xl`, `controlHeight` (sm/md/lg), `fontScale`.
- Motion: `animDuration`, `animStrategy` (`Animations.OUT_EXP`).
- Mapa extensible `Map<String,Object> custom` para tokens del mod usuario.

**Herencia:**
- `ThemeRoot extends UIContainer`: guarda un `BasicState<ThemeTokens>`. Se puede poner en cualquier lugar del árbol (también anidado).
- `ThemeOverride`: un `ThemeRoot` que solo sobrescribe algunos tokens (`Function<ThemeTokens,ThemeTokens>`), derivado reactivamente del tema del padre.
- `ThemeResolver.resolve(UIComponent c)`: sube por `c.getParent()` hasta encontrar un `ThemeRoot`; si no hay, usa `Themes.DEFAULT_DARK`.
- `MWComponent extends UIComponent` (base de todos): resuelve su tema perezosamente la primera vez que se dibuja / en `afterInitialization`, y se suscribe al `State` del root. Expone `theme()` y un hook `onThemeChanged(ThemeTokens)` que cada componente usa para re-aplicar colores/radios (con animación). Re-resuelve si cambia de padre.
- Cambio de tema en caliente: `themeRoot.setTheme(Themes.LIGHT)` → todo el subárbol se actualiza animado.
- Override por instancia: `button.style(s -> s.bg(Color.RED).radius(4))` para excepciones puntuales sin crear un root.

## 3. Primitivas de render
- `RoundedBox extends MWComponent`: rectángulo redondeado con fill + borde (dos `UIRoundedRectangle` anidados: exterior = color de borde, interior inset `borderWidth` = fill) + sombra suave opcional (2–3 capas translúcidas). Reutilizado por casi todos los componentes.
- `Animator`: helpers Java sobre `makeAnimation()` / `animateTo()` de Elementa para color, tamaño y posición, usando tokens de motion.
- Estados interactivos comunes en `MWComponent`: `hovered, pressed, focused, disabled` → recalculan colores (hover = mezcla del color con blanco/negro según tema).
- `FocusManager`: foco por teclado (Tab/Shift+Tab, Enter/Space para activar, Esc para desenfocar) y anillo de foco (`borderFocus`).
- Tipografía: `UIText`/`UIWrappedText` de Elementa escalados por `fontScale`.

## 4. Catálogo de componentes
Todos con API fluida, tamaños (`SM/MD/LG`), `setDisabled`, `tooltip(...)`, y binding a `Observable<T>`.

| Grupo | Componentes |
|---|---|
| Botones | `Button` (variantes PRIMARY/SECONDARY/OUTLINE/GHOST/DANGER, icono, loading), `IconButton`, `ButtonGroup`, `SegmentedControl` |
| Booleanos | `Checkbox` (con estado indeterminado), `Toggle`/Switch animado, `RadioGroup` |
| Numéricos | `Slider` (int/float/double, step, min/max, marcas, valor editable), `RangeSlider` (dos thumbs), `NumberInput` (botones +/-, rueda del mouse, clamp, decimales) |
| Texto | `TextInput` (placeholder, validación con mensaje de error, password, max length, prefijo/sufijo/icono), `TextArea` multilínea, `SearchBar`, `KeybindInput` (captura tecla/ratón, combinaciones) |
| Selección | `Dropdown<T>`/Select (búsqueda, render personalizado), `MultiSelect<T>` (chips), `EnumCycler`, `ListEditor` (lista de strings/valores: añadir/quitar/reordenar) |
| Color | `ColorPicker` (área SV + barra Hue + Alpha + input HEX + presets), `ColorSwatch` que abre el picker en popover |
| Layout | `Panel`/`Card`, `Stack` (vertical/horizontal con gap, usando `ChildBasedSizeConstraint`/`SiblingConstraint`), `ScrollPanel` (wrapper de `ScrollComponent` con scrollbar redondeada), `Tabs`, `Collapsible`/Accordion, `Divider`, `Sidebar` de navegación, `Grid` simple |
| Feedback / overlays | `Tooltip`, `Popover` (base para dropdown/color picker, posicionado y clip-aware), `Modal`/`Dialog` (confirmar/cancelar), `Toast` (cola de notificaciones), `ProgressBar`, `Spinner` |
| Display | `Label`, `Heading`, `Badge`, `Icon` (`UIImage` desde assets), `Chip` |

Los popovers/modals/tooltips se montan en una capa overlay de la `Window` raíz (no dentro del padre) para no ser recortados por `ScrollComponent`; heredan el tema del componente que los abrió (se les pasa el tema resuelto explícitamente).

## 5. Estado, configuración y persistencia
- `Observable<T>`: wrapper sobre `BasicState<T>` con `get/set/onChange`, `map`, y validadores.
- `Option<T>`: `id, name, description, defaultValue, Observable<T> value`, validador, `requiresRestart`, condición de visibilidad/habilitado (`dependsOn(otherOption, predicate)`), `reset()`.
- Tipos soportados: boolean, int, float, double, String, enum, Color, keybind, List<String>, Range.
- Dos formas de declarar:
  1. **Builder**: `ConfigSpec.create("mymod").category("General", c -> c.toggle("enabled", true).slider("speed", 1f, 0f, 5f, 0.1f)...)`.
  2. **Anotaciones** sobre una clase POJO: `@Category`, `@Toggle`, `@Slider(min,max,step)`, `@NumberField`, `@Text`, `@Dropdown`, `@ColorOption`, `@Keybind`, `@Description`, `@DependsOn` → escaneadas por reflexión y convertidas a `Option`s con binding bidireccional al campo.
- `ConfigManager`: carga/guarda JSON con Gson en `config/<modid>.json` (TypeAdapters para Color, keybind, enums), guardado al cerrar la pantalla o con debounce, migración por `version`.
- Mapeo `Option` → componente vía `ControlRegistry` (extensible: el mod usuario puede registrar controles para tipos propios).

## 6. Pantallas
- `MWScreen extends WindowScreen` (Elementa): crea `Window` + `ThemeRoot` raíz + capa overlay.
- `ConfigScreen.of(spec)`: layout auto — sidebar de categorías, barra de búsqueda que filtra opciones, contenido scrolleable de `SettingRow`s (título, descripción, control, botón reset si difiere del default, badge "requiere reinicio"), botones Guardar / Descartar / Restablecer todo con `Dialog` de confirmación.
- Integración ModMenu: `ModMenuIntegration` que devuelve la `ConfigScreen` del mod.

## 7. Orden de implementación (fases)
1. Gradle/Loom (MC 26.3, Java 25) + dependencias Elementa/UniversalCraft (verificar disponibilidad para 26.3) + testmod que abre una pantalla vacía con un `UIRoundedRectangle` con un comando/tecla.
2. Tema: `ThemeTokens`, `Themes`, `ThemeRoot`, `ThemeOverride`, `ThemeResolver`, `MWComponent`, `RoundedBox`, `Animator`, `FocusManager`.
3. Componentes básicos: Label, Button, Checkbox, Toggle, Slider, TextInput, NumberInput, Panel, Stack, ScrollPanel.
4. Overlays: Popover, Tooltip, Dropdown, Modal, Toast.
5. Avanzados: ColorPicker, KeybindInput, RangeSlider, MultiSelect, ListEditor, Tabs, Collapsible, SegmentedControl, TextArea.
6. Config: Observable, Option, builder, anotaciones, ConfigManager, ControlRegistry.
7. ConfigScreen + SettingRow + búsqueda + ModMenu.
8. Pulido: tema claro, accesibilidad por teclado, docs (README con ejemplos Java), publicación Maven local.

## Verificación
- `./gradlew build` compila y genera el jar con Elementa/UniversalCraft incluidos.
- `./gradlew runClient` con el testmod: pantalla **Galería** que muestra cada componente en todos sus estados (normal/hover/focus/disabled/error) dentro de dos `ThemeRoot` lado a lado (oscuro y claro) más un subárbol con `ThemeOverride` — comprobar que la herencia y el cambio de tema en caliente funcionan.
- Pantalla de config de ejemplo del testmod: cambiar valores, cerrar, reiniciar el cliente y verificar que `config/mwui-test.json` persiste y recarga; probar reset, búsqueda, dependencias entre opciones y validación de TextInput/NumberInput.
- Probar navegación por teclado (Tab/Enter/Esc), popovers dentro de ScrollPanel (no recortados) y escalas GUI 1–4.
- Tests JUnit (sin Minecraft) para `ThemeTokens` merge/override, `Option` validación/clamp y serialización JSON del `ConfigManager`.
