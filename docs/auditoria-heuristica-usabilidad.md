# Auditoría heurística de usabilidad

## Alcance

Revisión estática de las pantallas de acceso, mesas, órdenes, perfil y paneles MOD de inventario, catálogo, usuarios y cierre. Se recorrieron los flujos implementados en plantillas, JavaScript y controladores con las heurísticas de Nielsen, además de teclado, etiquetas accesibles, estados de carga, errores, diseño móvil y consistencia visual.

La revisión no equivale a una prueba con participantes ni a una sesión visual automatizada: este entorno no tiene navegador de pruebas; el wrapper Maven tampoco pudo arrancar (`Cannot start maven from wrapper`) y Node no está instalado. Por eso los hallazgos siguientes requieren una pasada funcional con la app conectada a Neon y una comprobación en móvil antes de cerrar la auditoría.

## Cambios aplicados en esta pasada

- Se sustituyeron los emojis de navegación, mesas, orden, usuarios, cierre y favicon por iconos SVG locales con trazos y escala comunes.
- Se sincronizó la representación inicial y la representación actualizada por WebSocket en las mesas, productos de orden y controles de contraseña.
- Se añadió un patrón de fondo sutil, animaciones breves para tarjetas, diálogos y avisos, y un indicador de carga giratorio en acciones. `prefers-reduced-motion` reduce estas animaciones.
- Se conservan los iconos originales al restaurar un botón tras un error y los diálogos usan la etiqueta accesible del botón cuando este solo tiene icono.
- Se quitó la carga duplicada de SockJS y STOMP en la vista de catálogo y los avisos de solicitudes ya no interrumpen con una región `assertive`.

## Hallazgos pendientes, priorizados

### P1 — Proteger la edición ante actualizaciones en vivo

1. **Inventario:** `actualizarVariante` cambia el valor del campo de ajuste cada vez que llega stock por WebSocket. Una edición del MOD puede desaparecer sin aviso. Mantener el valor local mientras el campo esté editado y mostrar el stock recibido aparte; reemplazarlo después de guardar o descartar explícitamente.
2. **Orden:** `renderLineas` reemplaza todas las líneas cuando llega una actualización en vivo. Si el MOD estaba escribiendo un precio directo, pierde foco y cambios sin guardar. Aplazar el render mientras haya un campo activo/editado y anunciar que hay cambios pendientes.
3. **Usuarios:** si falla `GET /mod/usuarios/vista`, `posTrasAccion` convierte la respuesta en una lista vacía y borra visualmente todo el equipo. Mantener la lista anterior y mostrar un error con botón para reintentar; no anunciar éxito hasta completar el refresco.

### P2 — Hacer visible el estado de conexión en vivo

Las vistas de mesas, orden, inventario y usuarios reintentan la conexión WebSocket sin informar si los datos pueden estar desactualizados. Añadir un estado compartido y discreto: conectado, reconectando y actualizado; anunciar cambios sin tomar el foco. El catálogo ya muestra una parte de este estado.

### P2 — Unificar la visibilidad de contraseñas

El perfil tiene control para mostrar/ocultar, pero el acceso, la creación de usuario y el reseteo de contraseña no. Reutilizar el mismo control y comportamiento accesible en todos esos campos.

### P2 — Ajustar mesas a pantallas móviles estrechas

En anchos de 600 px o menos se fuerzan tres columnas y textos de estado/acciones de aproximadamente 0,61–0,65 rem. Comprobar 320, 360 y 390 px; si los nombres o botones se comprimen, cambiar a dos columnas en los anchos más estrechos y conservar áreas táctiles de 44 px.

### P2 — Completar anuncios accesibles de actualizaciones

Las tarjetas de mesa y líneas de orden se actualizan visualmente por WebSocket, pero no existe una región de estado específica para anunciar cambios relevantes. Añadir mensajes breves y no intrusivos para mesa ocupada/liberada, stock agotado y cambio de estado de orden. No anunciar cada tic del contador de tiempo.

### P3 — Recuperación de errores y estados vacíos

Revisar en ejecución los fallos de red, sesión vencida, listas vacías y errores de servidor en inventario, catálogo y usuarios. Cada pantalla debe conservar los datos visibles cuando una recarga falla, explicar cómo reintentar y evitar mensajes de éxito prematuros. Las confirmaciones de cobro, anulación, cierre de día y borrado ya existen y deben validarse con usuarios.

### P3 — Verificar la jerarquía y legibilidad en móvil

Probar contraste real de texto secundario, estados, precios, avisos y botones en móvil; comprobar zoom al 200 %, orientación horizontal, teclado y foco visible. Ajustar tamaños o contraste donde las etiquetas pequeñas pierdan legibilidad.

## Pasada de validación necesaria

1. Ejecutar los recorridos completos de camarero y MOD con datos de prueba: iniciar sesión y primer cambio de credenciales; abrir, editar, cobrar y anular una orden; ajustar stock y disponibilidad; administrar catálogo y usuarios; exportar y cerrar el día.
2. Repetir con teclado solamente, lector de pantalla y viewport móvil estrecho; revisar foco al abrir/cerrar confirmaciones y cuando lleguen eventos en vivo.
3. Simular pérdida y recuperación de conexión, respuestas 4xx/5xx, sesión vencida y listas vacías; confirmar recuperación y que no se pierdan ediciones.
4. Realizar pruebas moderadas con camareros y MOD, registrando tarea, éxito, tiempo, errores y comentarios. Repriorizar los hallazgos según impacto observado.
