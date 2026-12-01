# Auditoría de accesibilidad, atajos y contraste en vistas JavaFX

Fecha de la auditoría: 2026-11-29.

## 1. Alcance y método

Se revisaron las 9 vistas de `src/main/resources/fxml/`, la hoja de estilos `src/main/resources/css/estante.css` y los puntos del código Java que cargan estilos o definen atajos (`App.java` y `PanelEditorSQLController.java`).

Es una auditoría estática: se leyó el código, no se probó con lector de pantalla ni en un monitor real de 1280x720 (ver sección 10). En las tablas, «Estimado» indica una conclusión por lectura de FXML, CSS o código; «Verificado» solo se usa cuando el dato sale de una búsqueda o cálculo concreto sobre los archivos. Ninguna celda de 1280x720 corresponde a una prueba en pantalla. Los contrastes se calcularon con la fórmula de luminancia relativa de WCAG 2.1; el umbral usado es AA, 4,5:1 para texto normal.

Documentos relacionados que esta auditoría no repite: `docs/accesibilidad.md` y `docs/atajos-teclado.md`.

Vistas revisadas: `BarraEstado`, `DialogoNuevaConexion`, `PanelArbolConexiones`, `PanelEditorSQL`, `PanelEstadisticas`, `PanelHistorial`, `PanelInfoTabla`, `PanelResultadoQuery` y `VentanaPrincipal`.

## 2. Resumen por vista

| Vista | Orden de tabulación | Atajos | Textos descriptivos | Contraste | 1280x720 (estimado, no verificado) |
| --- | --- | --- | --- | --- | --- |
| BarraEstado | Sin controles enfocables | No aplica | Etiquetas sin `accessibleText` | Correcto | Estimado: sin problemas detectados en el FXML |
| DialogoNuevaConexion | Orden natural | Sin `defaultButton` ni `cancelButton` en el FXML | Campos sin `accessibleText` ni `labelFor` | Sin colores propios | Estimado: sin problemas detectados en el FXML (400 px) |
| PanelArbolConexiones | Orden natural | Sin atajos | Botones `+`, `↺` y `−` sin descripción | Selección correcta | Estimado: sin problemas detectados en el FXML |
| PanelEditorSQL | Orden natural, revisar el editor | Ctrl+Enter (solo con foco en el editor) | Spinner y editor sin `accessibleText` | Comentarios SQL no cumplen AA | Estimado: sin problemas detectados en el FXML |
| PanelEstadisticas | Sin controles enfocables | No aplica | Valores sin asociar a su etiqueta | Sin colores propios | Estimado: sin problemas detectados en el FXML |
| PanelHistorial | Orden natural | Sin atajos | Botón "Limpiar" ambiguo, lista sin `accessibleText` | Hoja de estilos inexistente | Estimado: sin problemas detectados en el FXML |
| PanelInfoTabla | Orden natural | Sin atajos | Tabla sin `accessibleText` | Sin colores propios | Estimado: sin problemas detectados en el FXML (columnas suman 420 px) |
| PanelResultadoQuery | Orden natural, botón deshabilitado al inicio | Sin atajo para exportar | Botón con texto, tabla sin `accessibleText` | Sin colores propios | Estimado: sin problemas detectados en el FXML |
| VentanaPrincipal | Menú, árbol, editor, resultados, barra de estado | Menús sin `accelerator` ni mnemónicos | Menús con texto | No aplica | Ventana de 700 px de alto (ver H7) |

## 3. Orden de tabulación y foco

- Ningún FXML define `focusTraversable`. JavaFX usa el orden del grafo de escena y los controles estándar son enfocables por defecto, así que el orden depende del orden de declaración en cada archivo.
- En `VentanaPrincipal` el recorrido es: menú, árbol de conexiones, editor SQL, resultados y barra de estado.
- En `DialogoNuevaConexion` el recorrido es: Nombre, Motor, Host, Puerto, Base de datos, Usuario, Password, Probar conexión, Guardar y Cancelar.
- Por verificar: el editor SQL es un `CodeArea` (RichTextFX). En editores de código, la tecla Tab suele insertar una tabulación. Hay que comprobar manualmente que un usuario de teclado puede salir del editor.

## 4. Atajos de teclado

| Acción | Atajo actual | Dónde | Observación |
| --- | --- | --- | --- |
| Ejecutar query | Ctrl+Enter | `PanelEditorSQLController.java`, línea 92 | Solo con el foco en el editor y solo con Ctrl (no con Cmd en macOS) |
| Nueva conexión | Ninguno | Menú Archivo y botón `+` | El `MenuItem` no tiene `accelerator` |
| Exportar CSV | Ninguno | Botón "Exportar CSV..." | No hay atajo ni opción de menú |
| Refrescar árbol | Ninguno | Botón `↺` | `docs/atajos-teclado.md` lo plantea como F5 |
| Salir | Ninguno | Menú Archivo | Sin `accelerator` |

Coherencia con la documentación:

- `docs/atajos-teclado.md` declara a Ctrl+Enter como único atajo implementado: coincide con el código.
- `docs/aceptacion-mvp.md` menciona el botón "Ejecutar (Ctrl+Enter)" y el atajo: coincide con el texto del botón.
- Los atajos planificados en `docs/atajos-teclado.md` (Ctrl+W, Ctrl+/, Ctrl+Space y F5) no están implementados y no incluyen nueva conexión ni exportar.
- En `docs/atajos-teclado.md` el bloque de código de la sección 2 queda mal cerrado: el párrafo "Este fragmento..." aparece dentro del bloque.

## 5. Contraste de colores

| Elemento | Colores | Contraste | AA (4,5:1) |
| --- | --- | --- | --- |
| Palabra clave SQL | `#0000cc` sobre `#ffffff` | 11,2:1 | Cumple |
| Cadena SQL | `#008000` sobre `#ffffff` | 5,1:1 | Cumple |
| Comentario SQL | `#808080` sobre `#ffffff` | 3,95:1 | No cumple |
| Barra de estado (clase `.status-bar`) | `#ffffff` sobre `#2b2b2b` | 14,2:1 | Cumple |
| Barra de estado (FXML) | texto oscuro por defecto sobre `#e0e0e0` | 9,5:1 o más | Cumple |
| Selección en árbol y tabla | texto oscuro por defecto sobre `#cce5ff` | 9,8:1 o más | Cumple |
| Comentario SQL propuesto | `#6b6b6b` sobre `#ffffff` | 5,3:1 | Cumple |

Los contrastes con texto "oscuro por defecto" suponen el color de texto estándar de JavaFX y no están declarados en el CSS del proyecto.

## 6. Textos descriptivos

En ningún FXML aparece `Tooltip`, `accessibleText`, `accessibleHelp` ni `labelFor`.

- Los botones `+`, `↺` y `−` de `PanelArbolConexiones` solo tienen un símbolo como texto.
- El campo de búsqueda del árbol solo tiene `promptText`.
- El spinner de ejecución, el `CodeArea`, el `TreeView`, el `ListView` y las tablas no tienen texto accesible.
- Hay dos botones con el mismo texto "Limpiar": uno borra el editor y otro el historial.
- Se mezclan idiomas en las etiquetas: "Password" frente a etiquetas en español, y columnas "Nullable" y "Default".

## 7. Resolución 1280x720

Ninguna de las conclusiones de esta sección se comprobó en pantalla. Se distingue qué sale de la lectura del código y qué es una estimación:

| Aspecto | Tipo de evidencia | Fuente |
| --- | --- | --- |
| `VentanaPrincipal` fija `prefWidth="1100"` y `prefHeight="700"` | Verificado (lectura del FXML) | `VentanaPrincipal.fxml` |
| No hay `setMinWidth` ni `setMinHeight` | Verificado (búsqueda en el código) | `src/main/java` |
| El ancho de 1100 px cabe en 1280 px | Estimado | `prefWidth` frente a la resolución |
| El alto de 700 px más barra de título y de tareas supera 720 px | Estimado | no se midió en pantalla |
| Diálogo de 400 px y columnas de 420 px en total | Estimado | valores del FXML, sin renderizar |
| Resto de vistas con tamaños flexibles | Estimado | `VBox.vgrow="ALWAYS"` |
| Recorte real de la barra de herramientas al reducir la ventana | No verificado | requiere prueba en pantalla (ver sección 10) |

- `VentanaPrincipal.fxml` fija `prefWidth="1100"` y `prefHeight="700"`. El ancho cabe; el alto, sumado a la barra de título y a la barra de tareas, supera los 720 px (estimación, a confirmar en pantalla).
- No se encontró `setMinWidth` ni `setMinHeight` en el código: la ventana puede reducirse hasta recortar la barra de herramientas.
- El resto de vistas usa tamaños flexibles (`VBox.vgrow="ALWAYS"`) o anchos pequeños (diálogo de 400 px, columnas de 420 px en total).

## 8. Hallazgos priorizados

| ID | Prioridad | Vista | Hallazgo | Mejora propuesta |
| --- | --- | --- | --- | --- |
| H1 | Alta | PanelArbolConexiones | Los botones `+`, `↺` y `−` no tienen descripción | `Tooltip` y `accessibleText` (ver 9.1) |
| H2 | Alta | VentanaPrincipal, PanelResultadoQuery | Nueva conexión y exportar no tienen atajo; los menús no tienen `accelerator` | `accelerator` en el menú y opción de menú para exportar (ver 9.2) |
| H3 | Alta | PanelEditorSQL | Posible trampa de foco en el `CodeArea` (por verificar) | Comprobar manualmente y documentar o permitir salir del editor con teclado |
| H16 | Alta | App, PanelEditorSQL, PanelHistorial | `App.java` (líneas 122-125), `PanelEditorSQLController.java` (línea 102) y `PanelHistorial.fxml` (línea 14) cargan `/css/chuspadb.css`, pero en `src/main/resources/css/` solo existe `estante.css`. Consecuencia posible (estimada por lectura, no se ejecutó la aplicación): en `App.java` el recurso se pide con `Objects.requireNonNull`, por lo que se lanzaría un `NullPointerException` al crear la escena principal y la aplicación no abriría; en el editor SQL solo se registra una advertencia y queda sin estilos (sin los colores de sintaxis ni el contraste evaluado en H4); `PanelHistorial` quedaría sin estilos. | Unificar el nombre: renombrar `estante.css` a `chuspadb.css` con `git mv` (ningún archivo referencia `estante.css`) o cambiar las tres referencias a `estante.css`; después comprobar que la aplicación abre y que el editor aplica los estilos |
| H4 | Media | PanelEditorSQL | Comentarios SQL con contraste 3,95:1 | Cambiar `.comment` a `#6b6b6b` (ver 9.4) |
| H5 | Media | PanelEditorSQL | Ctrl+Enter solo funciona con el foco en el editor y solo con Ctrl | Registrar el atajo en la escena con `shortcut` (Ctrl o Cmd) |
| H6 | Media | DialogoNuevaConexion | Sin `defaultButton` ni `cancelButton`; campos sin texto accesible | Ver 9.3 |
| H7 | Media | VentanaPrincipal | Alto de 700 px y sin tamaño mínimo | Reducir `prefHeight` y definir un tamaño mínimo de ventana |
| H8 | Media | PanelHistorial | Referencia `../css/chuspadb.css` (ver H16) y la clase `button-secundario` no está definida | Resolver la hoja de estilos según H16 y definir la clase (ver 9.5) |
| H9 | Media | Varias | Controles sin `accessibleText`: spinner, editor, árbol, lista, tablas y búsqueda | Agregar `accessibleText` en cada control |
| H10 | Baja | DialogoNuevaConexion | El diálogo crea su `Scene` sin cargar la hoja de estilos (`App.java`, línea 292), por lo que usa otra fuente que el resto | Cargar la hoja de estilos principal (ver H16) también en el diálogo |
| H11 | Baja | PanelEditorSQL, PanelHistorial | Dos botones "Limpiar" iguales | `accessibleText` distinto: "Limpiar editor" y "Limpiar historial" |
| H12 | Baja | BarraEstado, PanelEstadisticas, Diálogo | Estilos en línea en el FXML y clases de `estante.css` (`.status-bar`, `.sql-editor`, `.results-table`) que no se usan desde el FXML | Mover los estilos al CSS y usar `styleClass` |
| H13 | Baja | Varias | Mezcla de idiomas ("Password", "Nullable", "Default") | Unificar en español |
| H14 | Baja | Documentación | `docs/atajos-teclado.md` tiene un bloque de código mal cerrado y `docs/accesibilidad.md` usa ejemplos de otro sistema (libros, registros) | Corregir en un issue aparte |
| H15 | Baja | PanelEstadisticas, PanelHistorial, PanelInfoTabla | Las tres vistas no se cargan desde ningún código Java | Confirmar con el equipo si se integrarán o se retirarán |

## 9. Propuestas concretas

Estas propuestas no se aplican en este cambio, porque el alcance es solo este documento.

### 9.1 Botones sin descripción (H1)

```xml
<!-- PanelArbolConexiones.fxml (agregar import javafx.scene.control.Tooltip) -->
<Button fx:id="btnNuevaConexion" text="+" accessibleText="Nueva conexión">
    <tooltip><Tooltip text="Nueva conexión"/></tooltip>
</Button>
<Button fx:id="btnRefrescar" text="↺" accessibleText="Refrescar conexiones">
    <tooltip><Tooltip text="Refrescar conexiones"/></tooltip>
</Button>
<Button fx:id="btnEliminar" text="−" accessibleText="Eliminar conexión">
    <tooltip><Tooltip text="Eliminar conexión"/></tooltip>
</Button>
```

### 9.2 Atajo para nueva conexión (H2)

```xml
<!-- VentanaPrincipal.fxml (agregar import javafx.scene.input.KeyCodeCombination) -->
<MenuItem fx:id="menuNuevaConexion" text="Nueva conexión...">
    <accelerator>
        <KeyCodeCombination alt="UP" code="N" control="UP" meta="UP" shift="UP" shortcut="DOWN"/>
    </accelerator>
</MenuItem>
```

Con `shortcut="DOWN"` el atajo es Ctrl+N en Windows y Linux, y Cmd+N en macOS. Se puede aplicar el mismo patrón a "Exportar CSV..." (por ejemplo Ctrl+E) agregando una opción de menú.

### 9.3 Diálogo de conexión (H6)

```xml
<TextField fx:id="campoNombre" accessibleText="Nombre de la conexión" ... />
<Button fx:id="botonGuardar" text="Guardar" defaultButton="true" />
<Button fx:id="botonCancelar" text="Cancelar" cancelButton="true" />
```

Así Enter activa Guardar y Escape activa Cancelar. Para asociar etiquetas y campos también se puede usar `setLabelFor` desde el controlador.

### 9.4 Contraste de comentarios (H4)

```css
.comment {
    -fx-fill: #6b6b6b; /* 5,3:1 sobre blanco */
    -fx-font-style: italic;
}
```

### 9.5 Hoja de estilos del historial (H8)

```xml
<!-- PanelHistorial.fxml -->
stylesheets="@../css/estante.css"
```

Además hay que definir la clase `.button-secundario` en `estante.css` o quitar el `styleClass`.

### 9.6 Tamaño de la ventana (H7)

```xml
<!-- VentanaPrincipal.fxml -->
prefWidth="1100.0" prefHeight="640.0"
```

En `App.java` se puede definir además un tamaño mínimo con `stage.setMinWidth(900)` y `stage.setMinHeight(520)`.

## 10. Limitaciones y verificación manual

- La auditoría es estática: no se probó con lectores de pantalla (NVDA, Orca) ni con el teclado sobre la aplicación en ejecución.
- La búsqueda de `Tooltip`, `accessibleText` y `defaultButton` se hizo en los FXML; los controladores Java podrían agregarlos por código.
- No se verificó en un monitor real de 1280x720 ni con escalado de pantalla del sistema; por eso las conclusiones de 1280x720 de las secciones 2 y 7 son estimaciones.
- Pendiente de prueba manual: salida del `CodeArea` con el teclado (H3), efecto real de Enter y Escape en el diálogo (H6) y tamaño de la ventana en 1280x720 (H7) y efecto real de la hoja de estilos inexistente al ejecutar la aplicación (H16).
